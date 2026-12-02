package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.LandSnapshot
import kotlin.random.Random

/** What one create, update, or delete did. Only [Done] means the store now holds the change. */
sealed interface CuadernoWriteResult {
    /** The whole aggregate was written. */
    data object Done : CuadernoWriteResult

    /** The record or reference the write needed is not in the store, so nothing was written. */
    data object Missing : CuadernoWriteResult

    /** The store could not be read or the device refused a write; nothing was saved. */
    data object StorageFailed : CuadernoWriteResult
}

/** What one permanent land deletion of the cuaderno records did. */
enum class CuadernoPurgeResult {
    /** Every record of the land is gone from the primary store and from every retained copy. */
    Done,

    /**
     * The durable marker holds the land, so its records are already invisible to every read, but a
     * copy could not be rewritten yet. A later [CuadernoRepository.purgeLand] retries every mark.
     */
    Pending,

    /** The store could not be read or the marker could not be written; no record was hidden. */
    StorageFailed,
}

/** What [CuadernoRepository.replaceAll] did. Only [Replaced] means the store now holds the file. */
enum class CuadernoReplaceResult {
    /** A pre-restore copy was kept and the primary now holds exactly the file's records. */
    Replaced,

    /** The current store could not be read, so it was not overwritten. */
    CurrentUnreadable,

    /** The device refused a write; the primary aggregate still holds the previous cuaderno. */
    StorageFailed,
}

/**
 * The local cuaderno store: one aggregate of campañas, custom categories, gastos, entregas, and
 * ingresos, grouped by campaña.
 *
 * Every write replaces the whole aggregate with one encoded snapshot, so no operation leaves a half
 * updated store. A create, update, or delete reports [CuadernoWriteResult], so a missing record, a
 * missing campaña or category, and a refused write are never presented as a save. Invalid drafts
 * throw before the store is touched, referential checks read the current snapshot first, and no
 * stored field is defaulted or inferred.
 *
 * [automaticSnapshots] keeps bounded same-device copies of the aggregate. A copy is written only
 * after the primary write succeeded, and a refused copy never turns a completed save into a reported
 * failure. When the primary store cannot be read, the newest fully valid copy is restored and
 * reported through [consumeRecovery]; with no valid copy the read fails with
 * [CuadernoStoreUnreadableException] instead of opening an empty cuaderno.
 *
 * An older store (`v1`/`v2`) is migrated when it is first read: its general gastos become shared
 * gastos over the lands [landsForMigration] returns, a same-device copy of the old store is kept, and
 * the `v4` store is written before the read returns. A `v3` store reads as ordinary (not spread)
 * gastos and is written back as `v4` the same way. A land list or a write that cannot be had makes
 * the cuaderno unreadable ([CuadernoStoreUnreadableException]) and writes nothing else, never empty.
 *
 * [purgeLand] is the durable side of a permanent land deletion: a marker first, then the primary
 * aggregate, then every retained copy. Every read filters the marked land ids, so even a copy that
 * could not be rewritten can never bring back a purged record.
 *
 * Nothing here reads a clock, and nothing here touches a network, an account, or a cloud backup
 * destination: dates are passed in and every value stays on this device.
 */
class CuadernoRepository(
    private val storage: CuadernoStorage,
    private val automaticSnapshots: CuadernoSnapshotStorage? = storage as? CuadernoSnapshotStorage,
    private val idGenerator: (String) -> String = { prefix -> generateCuadernoId(prefix) },
    private val landsForMigration: () -> LandSnapshot = { LandSnapshot() },
) {
    private var pendingRecovery: CuadernoStoreRecovery? = null

    /**
     * The whole aggregate in its stored order: campañas, custom categories, gastos, entregas, and
     * ingresos. Records of a land held by the purge marker are never included. A store that cannot
     * be read throws instead of looking empty.
     */
    fun snapshot(): CuadernoSnapshot = readSnapshot()

    /**
     * [snapshot] with each spread gasto replaced by its yearly parts ([expandSpread]) over the land
     * history [landsForMigration] returns: the one read every figure, chart, comparison and list
     * uses. It is for reading only: never write it back, because a part is not a stored gasto. The
     * land source is read only when a spread gasto exists, and one that cannot be read makes the
     * cuaderno unreadable ([CuadernoStoreUnreadableException]), never a guess.
     */
    fun effectiveSnapshot(): CuadernoSnapshot {
        val raw = readSnapshot()
        if (raw.gastos.none { it.spread != null }) return raw
        val lands = try {
            landsForMigration()
        } catch (_: Exception) {
            throw CuadernoStoreUnreadableException()
        }
        return expandSpread(raw, lands)
    }

    /** The recovery the app has not told the person about yet, consumed so it is announced once. */
    fun consumeRecovery(): CuadernoStoreRecovery? = pendingRecovery.also { pendingRecovery = null }

    /** [adviseCampaign] over the stored campañas; it never creates or changes one. */
    fun adviseCampaign(today: CuadernoDate): CampaignAdvice =
        adviseCampaign(snapshot().campaigns, today)

    /** [landTotals] over the effective records: a spread gasto counts only its yearly part. */
    fun landTotals(campaignId: String, landId: String): CuadernoTotals =
        landTotals(effectiveSnapshot(), campaignId, landId)

    /** [campaignTotals] over the effective records: every record once, a spread gasto by its part. */
    fun campaignTotals(campaignId: String): CuadernoTotals =
        campaignTotals(effectiveSnapshot(), campaignId)

    fun createCampaign(draft: CampaignDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val campaign = draft.toCampaña(uniqueId(CAMPAIGN_PREFIX, snapshot))
        requireCampaignFits(snapshot.campaigns, campaign)
        return writeSnapshot(snapshot.copy(campaigns = snapshot.campaigns + campaign))
    }

    fun updateCampaign(id: String, draft: CampaignDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val index = snapshot.campaigns.indexOfFirst { it.id == id }
        if (index < 0) return CuadernoWriteResult.Missing
        val campaign = draft.toCampaña(id)
        requireCampaignFits(snapshot.campaigns, campaign)
        return writeSnapshot(
            snapshot.copy(
                campaigns = snapshot.campaigns.toMutableList().also { it[index] = campaign },
            ),
        )
    }

    fun createCategory(draft: CategoryDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val category = draft.toCategory(uniqueId(CATEGORY_PREFIX, snapshot))
        requireCategoryNameFits(snapshot.categories, category)
        return writeSnapshot(snapshot.copy(categories = snapshot.categories + category))
    }

    /** Renames exactly one custom category; every gasto that references its id follows the rename. */
    fun renameCategory(id: String, name: String): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val index = snapshot.categories.indexOfFirst { it.id == id }
        if (index < 0) return CuadernoWriteResult.Missing
        val category = CategoryDraft(name).toCategory(id)
        requireCategoryNameFits(snapshot.categories, category)
        return writeSnapshot(
            snapshot.copy(
                categories = snapshot.categories.toMutableList().also { it[index] = category },
            ),
        )
    }

    fun createGasto(draft: GastoDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val gasto = draft.toGasto(uniqueId(GASTO_PREFIX, snapshot))
        writeGuard { snapshot.accepts(gasto) }?.let { return it }
        return writeSnapshot(snapshot.copy(gastos = snapshot.gastos + gasto))
    }

    fun updateGasto(id: String, draft: GastoDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val index = snapshot.gastos.indexOfFirst { it.id == id }
        if (index < 0) return CuadernoWriteResult.Missing
        val gasto = draft.toGasto(id, allowUnassigned = snapshot.gastos[index].isUnassigned)
        writeGuard { snapshot.accepts(gasto) }?.let { return it }
        return writeSnapshot(
            snapshot.copy(gastos = snapshot.gastos.toMutableList().also { it[index] = gasto }),
        )
    }

    fun deleteGasto(id: String): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        if (snapshot.gastos.none { it.id == id }) return CuadernoWriteResult.Missing
        return writeSnapshot(snapshot.copy(gastos = snapshot.gastos.filterNot { it.id == id }))
    }

    fun createEntrega(draft: EntregaDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val entrega = draft.toEntrega(uniqueId(ENTREGA_PREFIX, snapshot))
        writeGuard { snapshot.accepts(entrega) }?.let { return it }
        return writeSnapshot(snapshot.copy(entregas = snapshot.entregas + entrega))
    }

    fun updateEntrega(id: String, draft: EntregaDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val index = snapshot.entregas.indexOfFirst { it.id == id }
        if (index < 0) return CuadernoWriteResult.Missing
        val entrega = draft.toEntrega(id)
        writeGuard { snapshot.accepts(entrega) }?.let { return it }
        return writeSnapshot(
            snapshot.copy(entregas = snapshot.entregas.toMutableList().also { it[index] = entrega }),
        )
    }

    fun deleteEntrega(id: String): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        if (snapshot.entregas.none { it.id == id }) return CuadernoWriteResult.Missing
        return writeSnapshot(snapshot.copy(entregas = snapshot.entregas.filterNot { it.id == id }))
    }

    fun createIngreso(draft: IngresoDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val ingreso = draft.toIngreso(uniqueId(INGRESO_PREFIX, snapshot))
        writeGuard { snapshot.accepts(ingreso) }?.let { return it }
        return writeSnapshot(snapshot.copy(ingresos = snapshot.ingresos + ingreso))
    }

    fun updateIngreso(id: String, draft: IngresoDraft): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        val index = snapshot.ingresos.indexOfFirst { it.id == id }
        if (index < 0) return CuadernoWriteResult.Missing
        val ingreso = draft.toIngreso(id)
        writeGuard { snapshot.accepts(ingreso) }?.let { return it }
        return writeSnapshot(
            snapshot.copy(ingresos = snapshot.ingresos.toMutableList().also { it[index] = ingreso }),
        )
    }

    fun deleteIngreso(id: String): CuadernoWriteResult {
        val snapshot = readForWrite() ?: return CuadernoWriteResult.StorageFailed
        if (snapshot.ingresos.none { it.id == id }) return CuadernoWriteResult.Missing
        return writeSnapshot(snapshot.copy(ingresos = snapshot.ingresos.filterNot { it.id == id }))
    }

    /**
     * Removes every gasto, entrega, and ingreso of [landId] from this device, durably.
     *
     * A land with no records and no pending marker is `Done` without any write. Otherwise the marker
     * is written first, the primary aggregate is rewritten without every marked land's records, and
     * every retained copy is sanitized; the marker is cleared only when all are clean. A refused
     * primary write or copy rewrite still hides the records through the marker and reports
     * [CuadernoPurgeResult.Pending]; a store that cannot be read, or a marker that cannot be
     * written, reports [CuadernoPurgeResult.StorageFailed] and hides nothing.
     */
    fun purgeLand(landId: String): CuadernoPurgeResult {
        require(landId.isNotBlank()) { "A permanent deletion needs its land" }
        val snapshot = try {
            readSnapshot()
        } catch (_: Exception) {
            return CuadernoPurgeResult.StorageFailed
        }
        val marked = try {
            purgedIds()
        } catch (_: Exception) {
            return CuadernoPurgeResult.StorageFailed
        }
        val nextMarker = marked + landId
        val cleaned = snapshot.withoutLands(nextMarker)
        val hadRecords = cleaned != snapshot
        if (!hadRecords && landId !in marked) return CuadernoPurgeResult.Done
        try {
            writePurgeMarker(nextMarker)
        } catch (_: Exception) {
            return CuadernoPurgeResult.StorageFailed
        }
        val primaryWritten = runCatching {
            storage.write(CuadernoStoreFormat.encode(cleaned))
            recordAutomaticCopy(cleaned)
        }.isSuccess
        if (!primaryWritten) return CuadernoPurgeResult.Pending
        return if (sanitizeSnapshots(nextMarker)) {
            clearPurgeMarker()
            CuadernoPurgeResult.Done
        } else {
            CuadernoPurgeResult.Pending
        }
    }

    /**
     * Replaces the whole cuaderno with a validated portable file: the cuaderno half of a confirmed
     * restore. Nothing is merged; every current record is replaced, in the file's order.
     *
     * [fileLandIds] is every land id the file names (its land lists and its cuaderno records). The
     * durable purge marker is narrowed to the ids it holds that the file mentions nowhere, so a
     * restored record is never hidden while an id the file does not mention stays purged.
     *
     * The order is: read the current aggregate ([CurrentUnreadable] when it cannot be read), read the
     * marker ([StorageFailed] when it cannot be read), keep one same-device pre-restore copy, write
     * the narrowed marker, write the primary, then rewrite the retained copies and clear the marker
     * only when they are clean. A refused write after the marker was written restores that marker
     * best-effort and reports [StorageFailed]; the primary then still holds the previous cuaderno.
     */
    fun replaceAll(replacement: CuadernoSnapshot, fileLandIds: Set<String>): CuadernoReplaceResult {
        val current = try {
            readSnapshot()
        } catch (_: Exception) {
            // The read may have failed on the aggregate or on the marker it filters by; a marker we
            // cannot read is a storage failure, anything else is an aggregate we must not overwrite.
            return if (runCatching { purgedIds() }.isFailure) {
                CuadernoReplaceResult.StorageFailed
            } else {
                CuadernoReplaceResult.CurrentUnreadable
            }
        }
        val marked = try {
            purgedIds()
        } catch (_: Exception) {
            return CuadernoReplaceResult.StorageFailed
        }
        val copies = automaticSnapshots
        try {
            copies?.writeSnapshot(CuadernoSnapshotFormat.wrap(CuadernoStoreFormat.encode(current)))
        } catch (_: Exception) {
            return CuadernoReplaceResult.StorageFailed
        }
        val nextMarker = marked - fileLandIds
        try {
            // Written even when empty: clearing before the copies are rewritten would claim a
            // cleanliness they do not have yet.
            copies?.writePurgeMarker(CuadernoPurgeMarkerFormat.encode(nextMarker))
        } catch (_: Exception) {
            restoreMarker(marked)
            return CuadernoReplaceResult.StorageFailed
        }
        val restored = replacement.withoutLands(nextMarker)
        try {
            storage.write(CuadernoStoreFormat.encode(restored))
        } catch (_: Exception) {
            restoreMarker(marked)
            return CuadernoReplaceResult.StorageFailed
        }
        val clean = runCatching {
            if (copies == null) return@runCatching true
            // The restored state becomes the newest copy, so a later recovery never opens the
            // pre-restore cuaderno by surprise, and every retained copy is rewritten without the
            // land ids the marker still holds.
            copies.writeSnapshot(CuadernoSnapshotFormat.wrap(CuadernoStoreFormat.encode(restored)))
            sanitizeSnapshots(nextMarker)
        }.getOrDefault(false)
        if (clean) runCatching { copies?.writePurgeMarker(null) }
        return CuadernoReplaceResult.Replaced
    }

    /** Best-effort return of the marker to what it held before a refused restore wrote anything. */
    private fun restoreMarker(ids: Set<String>) {
        runCatching {
            automaticSnapshots?.writePurgeMarker(CuadernoPurgeMarkerFormat.encode(ids).ifEmpty { null })
        }
    }

    private fun readForWrite(): CuadernoSnapshot? = try {
        readSnapshot()
    } catch (_: Exception) {
        null
    }

    /**
     * Whether a write may go ahead: `null` when [allowed] accepts the record, [CuadernoWriteResult.Missing]
     * when it refuses, and [CuadernoWriteResult.StorageFailed] when the purge marker cannot be read.
     * A marker that cannot be read must never look like a free land.
     */
    private fun writeGuard(allowed: () -> Boolean): CuadernoWriteResult? = try {
        if (allowed()) null else CuadernoWriteResult.Missing
    } catch (_: Exception) {
        CuadernoWriteResult.StorageFailed
    }

    private fun readSnapshot(): CuadernoSnapshot {
        val stored = storage.read()
        val purged = purgedIds()
        val decoded = CuadernoStoreFormat.decode(stored, migrationLands = ::migrationLands)
        if (decoded != null) {
            val filtered = decoded.withoutLands(purged)
            if (CuadernoStoreFormat.isLegacy(stored)) persistMigration(requireNotNull(stored), filtered)
            return filtered
        }
        if (stored == null) {
            // No primary store yet: a first run, not a damaged one. A copy left by an earlier
            // install is still recovered below before this is accepted as empty.
            return restoreFromAutomaticCopies(purged) ?: CuadernoSnapshot()
        }
        return restoreFromAutomaticCopies(purged) ?: throw CuadernoStoreUnreadableException()
    }

    /** The lands an older store's general gastos are shared over; a failure reads as an unreadable cuaderno. */
    private fun migrationLands(): List<ShareLand> {
        val lands = try {
            landsForMigration()
        } catch (_: Exception) {
            throw CuadernoStoreUnreadableException()
        }
        return lands.active.toShareLands(active = true) + lands.removed.map { it.land }.toShareLands(active = false)
    }

    /**
     * Writes the migrated `v4` store, after keeping the old store as a same-device automatic copy so
     * a migration can never lose data irrecoverably. A refused copy or write is an unreadable
     * cuaderno: nothing is presented as migrated and the old store is still the primary.
     */
    private fun persistMigration(oldStore: String, migrated: CuadernoSnapshot) {
        try {
            automaticSnapshots?.let { copies ->
                val kept = CuadernoSnapshotFormat.wrap(oldStore)
                if (copies.readSnapshots().firstOrNull() != kept) copies.writeSnapshot(kept)
            }
            storage.write(CuadernoStoreFormat.encode(migrated))
        } catch (_: Exception) {
            throw CuadernoStoreUnreadableException()
        }
        recordAutomaticCopy(migrated)
    }

    /**
     * The newest fully valid automatic copy, already filtered by the purge marker, written back as
     * the primary store. Returns `null` when no copy is valid, so the caller can report a failure.
     */
    private fun restoreFromAutomaticCopies(purged: Set<String>): CuadernoSnapshot? {
        val copies = automaticSnapshots ?: return null
        val recovered = copies.readSnapshots()
            .firstNotNullOfOrNull { stored ->
                // A copy whose lands cannot be read is skipped, never partly migrated.
                runCatching { CuadernoSnapshotFormat.unwrap(stored, ::migrationLands) }.getOrNull()
            }
            ?: return null
        val filtered = recovered.withoutLands(purged)
        // A refused rebuild propagates: the app must not open the cuaderno as if it were recovered.
        storage.write(CuadernoStoreFormat.encode(filtered))
        pendingRecovery = CuadernoStoreRecovery.RESTORED_FROM_AUTOMATIC_COPY
        recordAutomaticCopy(filtered)
        if (sanitizeSnapshots(purged)) clearPurgeMarker()
        return filtered
    }

    private fun writeSnapshot(snapshot: CuadernoSnapshot): CuadernoWriteResult = try {
        val cleaned = snapshot.withoutLands(purgedIds())
        storage.write(CuadernoStoreFormat.encode(cleaned))
        recordAutomaticCopy(cleaned)
        CuadernoWriteResult.Done
    } catch (_: Exception) {
        CuadernoWriteResult.StorageFailed
    }

    /**
     * Adds one automatic copy of an already written aggregate. A refused copy is not reported as a
     * failed save: the primary store already holds the change.
     */
    private fun recordAutomaticCopy(snapshot: CuadernoSnapshot) {
        val copies = automaticSnapshots ?: return
        runCatching { copies.writeSnapshot(CuadernoSnapshotFormat.wrap(CuadernoStoreFormat.encode(snapshot))) }
    }

    /**
     * Rewrites every retained copy without [excludedIds], dropping copies that are not fully valid,
     * and reports whether the retained set is now clean.
     */
    private fun sanitizeSnapshots(excludedIds: Set<String>): Boolean {
        val copies = automaticSnapshots ?: return true
        return runCatching {
            val sanitized = copies.readSnapshots().mapNotNull { stored ->
                val snapshot = CuadernoSnapshotFormat.unwrap(stored, ::migrationLands) ?: return@mapNotNull null
                val kept = snapshot.withoutLands(excludedIds)
                if (kept == snapshot) stored else CuadernoSnapshotFormat.wrap(CuadernoStoreFormat.encode(kept))
            }
            copies.replaceSnapshots(sanitized)
            true
        }.getOrDefault(false)
    }

    private fun purgedIds(): Set<String> =
        CuadernoPurgeMarkerFormat.decode(automaticSnapshots?.readPurgeMarker())

    private fun writePurgeMarker(ids: Set<String>) {
        automaticSnapshots?.writePurgeMarker(
            CuadernoPurgeMarkerFormat.encode(ids).ifEmpty { null },
        )
    }

    private fun clearPurgeMarker() {
        runCatching { automaticSnapshots?.writePurgeMarker(null) }
    }

    private fun uniqueId(prefix: String, snapshot: CuadernoSnapshot): String {
        val taken = buildSet {
            snapshot.campaigns.forEach { add(it.id) }
            snapshot.categories.forEach { add(it.id) }
            snapshot.gastos.forEach { add(it.id) }
            snapshot.entregas.forEach { add(it.id) }
            snapshot.ingresos.forEach { add(it.id) }
        }
        var id = idGenerator(prefix)
        while (id in taken) id = idGenerator(prefix)
        return id
    }

    /** Whether [snapshot] can hold this gasto: its campaña and category exist and its land is free. */
    private fun CuadernoSnapshot.accepts(gasto: Gasto): Boolean =
        hasCampaign(gasto.campaignId) &&
            endingInsideSeries(gasto) &&
            hasCategory(gasto.categoryId) &&
            areLandsWritable(gasto.landIds)

    private fun CuadernoSnapshot.accepts(entrega: Entrega): Boolean =
        hasCampaign(entrega.campaignId) && areLandsWritable(listOf(entrega.landId))

    private fun CuadernoSnapshot.accepts(ingreso: Ingreso): Boolean =
        hasCampaign(ingreso.campaignId) &&
            BUILT_IN_INGRESO_CATEGORIES.any { it.id == ingreso.categoryId } &&
            areLandsWritable(ingreso.landIds)

    /** A spread gasto's ending campaña must fall inside the campañas the gasto covers. */
    private fun CuadernoSnapshot.endingInsideSeries(gasto: Gasto): Boolean {
        val plan = gasto.spread ?: return true
        if (plan.endedCampaign == null) return true
        val first = campaigns.firstOrNull { it.id == gasto.campaignId }?.let { CampaignLabel.parse(it.label) } ?: return false
        return plan.endedPart(first) != null
    }

    private fun CuadernoSnapshot.hasCampaign(id: String): Boolean = campaigns.any { it.id == id }

    private fun CuadernoSnapshot.hasCategory(id: String): Boolean =
        BUILT_IN_GASTO_CATEGORIES.any { it.id == id } || categories.any { it.id == id }

    /** A record naming a land id still held by the purge marker would lose that land at once. */
    private fun areLandsWritable(landIds: List<String>): Boolean {
        val purged = purgedIds()
        return landIds.none { it in purged }
    }

    private fun requireCampaignFits(campaigns: List<Campaña>, candidate: Campaña) {
        campaigns.forEach { existing ->
            if (existing.id != candidate.id) {
                require(existing.label != candidate.label) { "That campaña already exists" }
                require(existing.start > candidate.end || existing.end < candidate.start) {
                    "That campaña overlaps another one"
                }
            }
        }
    }

    private fun requireCategoryNameFits(categories: List<GastoCategory>, candidate: GastoCategory) {
        require(
            categories.none { it.id != candidate.id && it.name.equals(candidate.name, ignoreCase = true) },
        ) { "That category already exists" }
    }

    private companion object {
        const val CAMPAIGN_PREFIX = "campaign"
        const val CATEGORY_PREFIX = "cat"
        const val GASTO_PREFIX = "gasto"
        const val ENTREGA_PREFIX = "entrega"
        const val INGRESO_PREFIX = "ingreso"
    }
}

/**
 * The same aggregate after a permanent land deletion: the records of the lands in [ids] are gone, and
 * a shared gasto or ingreso drops them from its shares and is split again among the lands left (a
 * record left with no land is deleted). Applying it again changes nothing, so every read, copy and
 * retried purge agrees.
 */
private fun CuadernoSnapshot.withoutLands(ids: Set<String>): CuadernoSnapshot =
    if (ids.isEmpty()) {
        this
    } else {
        copy(
            gastos = gastos.mapNotNull { gasto ->
                if (gasto.landIds.none { it in ids }) {
                    gasto
                } else {
                    resplitWithout(gasto.shares, gasto.split, ids)?.let { gasto.copy(shares = it) }
                }
            },
            entregas = entregas.filterNot { entrega -> entrega.landId in ids },
            ingresos = ingresos.mapNotNull { ingreso ->
                if (ingreso.landIds.none { it in ids }) {
                    ingreso
                } else {
                    resplitWithout(ingreso.shares, ingreso.split, ids)?.let { ingreso.copy(shares = it) }
                }
            },
        )
    }

private fun generateCuadernoId(prefix: String): String = "$prefix-${Random.nextLong().toString(16)}"
