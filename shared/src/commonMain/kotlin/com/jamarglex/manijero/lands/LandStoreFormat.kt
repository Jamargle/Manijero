package com.jamarglex.manijero.lands

/**
 * The local land store: one versioned aggregate with an active section and a removed section.
 *
 * Current format (`land-store-v3`):
 *
 * ```text
 * land-store-v3
 * active
 * id|name|zone|municipality|waterRegime|productionMethod|variety|varietyOther|areaHectares|treeCount|notes|createdAt|updatedAt
 * removed
 * id|name|zone|municipality|waterRegime|productionMethod|variety|varietyOther|areaHectares|treeCount|notes|createdAt|updatedAt|removedAt
 * absences
 * landId|removedAt|recoveredAt
 * ```
 *
 * All three section markers are always written, so an empty store is the four header lines and a
 * reader can tell a complete aggregate from a truncated one. `land-store-v2` (no `absences` section)
 * is still read, with an empty history, and reported by [isLegacyAggregate] so a read writes it back
 * as `v3`. A record line that cannot be decoded is skipped
 * whole, exactly as this format has always read it; a store with an unrecognised header, a missing
 * section marker, or a repeated removed marker is not a current store at all.
 *
 * [decode] reads only this current format. [decodeLegacy] reads the pre-lifecycle `land-store-v1`
 * snapshot — the old 13-field lines after that header — as the **one-time migration input**; a v1
 * store is never read as a current store, so after migration there is exactly one live decoder.
 */
internal object LandStoreFormat {
    private const val HEADER = "land-store-v3"
    private const val HEADER_V2 = "land-store-v2"
    private const val LEGACY_HEADER = "land-store-v1"
    private const val ACTIVE_SECTION = "active"
    private const val REMOVED_SECTION = "removed"
    private const val ABSENCES_SECTION = "absences"
    private const val ABSENCE_FIELD_COUNT = 3
    private const val SEPARATOR = "|"
    private const val FIELD_COUNT = 13
    private const val REMOVED_FIELD_COUNT = FIELD_COUNT + 1

    fun encode(snapshot: LandSnapshot): String = buildString {
        append(HEADER)
        append('\n')
        append(ACTIVE_SECTION)
        snapshot.active.forEach { land ->
            append('\n')
            append(encodeLine(landFields(land)))
        }
        append('\n')
        append(REMOVED_SECTION)
        snapshot.removed.forEach { removed ->
            append('\n')
            append(
                encodeLine(landFields(removed.land) + removed.removedAtEpochMillis.toString()),
            )
        }
        append('\n')
        append(ABSENCES_SECTION)
        snapshot.absences.forEach { absence ->
            append('\n')
            append(
                encodeLine(
                    listOf(
                        absence.landId,
                        absence.removedAtEpochMillis.toString(),
                        absence.recoveredAtEpochMillis.toString(),
                    ),
                ),
            )
        }
    }

    /** `true` when [value] is a `land-store-v2` aggregate, which a read must write back as `v3`. */
    fun isLegacyAggregate(value: String?): Boolean = value?.lineSequence()?.firstOrNull() == HEADER_V2

    /**
     * Reads one complete current store, or `null` when [value] is not one.
     *
     * A missing header, a missing `active`/`removed` marker, or a repeated `removed` marker means the
     * aggregate is truncated or damaged, not that a section is empty: both markers are always written.
     * A caller must therefore recover or report a failed read instead of opening an empty store.
     *
     * A record line that cannot be decoded is skipped whole, as this format documents. With
     * [requireEveryRecord] — the mode automatic copies use — any undecodable line makes the whole
     * value `null`, so a partial copy is never restored as a complete one.
     */
    fun decode(value: String?, requireEveryRecord: Boolean = false): LandSnapshot? {
        if (value.isNullOrEmpty()) return null
        val lines = value.lineSequence().toList()
        val current = lines.firstOrNull() == HEADER
        if (!current && lines.firstOrNull() != HEADER_V2) return null
        val body = lines.drop(1)
        if (body.firstOrNull() != ACTIVE_SECTION) return null
        val removedStart = body.indexOf(REMOVED_SECTION)
        if (removedStart < 0) return null
        val absencesStart = if (current) body.indexOf(ABSENCES_SECTION) else body.size
        if (absencesStart < removedStart) return null
        if (body.drop(removedStart + 1).contains(REMOVED_SECTION)) return null
        if (current && body.drop(absencesStart + 1).contains(ABSENCES_SECTION)) return null
        if (current && body.drop(removedStart + 1).take(absencesStart - removedStart - 1).contains(ABSENCES_SECTION)) return null
        val active = body.subList(1, removedStart).map(::decodeLand)
        val removed = body.subList(removedStart + 1, absencesStart).map(::decodeRemoved)
        val absences = if (current) body.drop(absencesStart + 1).map(::decodeAbsence) else emptyList()
        if (requireEveryRecord && (active.any { it == null } || removed.any { it == null } || absences.any { it == null })) {
            return null
        }
        return LandSnapshot(
            active = active.filterNotNull(),
            removed = removed.filterNotNull(),
            absences = absences.filterNotNull(),
        )
    }

    /**
     * The old active-only snapshot, or `null` when [value] is not a v1 store. Returning `null` is what
     * keeps this a migration input: only a store that still carries the v1 header is decoded this way.
     */
    fun decodeLegacy(value: String?): List<Land>? {
        if (value.isNullOrEmpty()) return null
        val lines = value.lineSequence().toList()
        if (lines.firstOrNull() != LEGACY_HEADER) return null
        return lines.drop(1).mapNotNull(::decodeLand)
    }

    private fun encodeLine(fields: List<String>): String =
        fields.joinToString(SEPARATOR, transform = ::escapeToken)

    private fun decodeLand(line: String): Land? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == FIELD_COUNT)
        decodeFields(fields)
    }.getOrNull()

    private fun decodeRemoved(line: String): RemovedLand? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == REMOVED_FIELD_COUNT)
        val land = decodeFields(fields.take(FIELD_COUNT)) ?: return null
        RemovedLand(land = land, removedAtEpochMillis = fields[FIELD_COUNT].toLong())
    }.getOrNull()

    private fun decodeAbsence(line: String): LandAbsence? = runCatching {
        val fields = line.split(SEPARATOR).map(::unescapeToken)
        require(fields.size == ABSENCE_FIELD_COUNT)
        LandAbsence(fields[0], fields[1].toLong(), fields[2].toLong())
    }.getOrNull()

    private fun landFields(land: Land): List<String> = listOf(
        land.id,
        land.name,
        land.zone,
        land.municipality.orEmpty(),
        land.waterRegime.name,
        land.productionMethod.name,
        land.variety.name,
        land.varietyOther.orEmpty(),
        land.areaHectares?.toString().orEmpty(),
        land.treeCount?.toString().orEmpty(),
        land.notes.orEmpty(),
        land.createdAtEpochMillis.toString(),
        land.updatedAtEpochMillis.toString(),
    )

    @Suppress("LongParameterList")
    private fun decodeFields(fields: List<String>): Land? {
        val id = fields[0]
        val name = fields[1]
        val zone = fields[2]
        if (id.isEmpty() || name.isEmpty() || zone.isBlank()) return null
        val areaHectares = fields[8].ifEmpty { null }?.toDouble()
        // A record whose stored area is not finite is corrupt whole, never a value to guess.
        if (areaHectares != null && !areaHectares.isFinite()) return null
        return Land(
            id = id,
            name = name,
            zone = zone,
            municipality = fields[3].ifEmpty { null },
            waterRegime = WaterRegime.valueOf(fields[4]),
            productionMethod = ProductionMethod.valueOf(fields[5]),
            variety = LandVariety.valueOf(fields[6]),
            varietyOther = fields[7].ifEmpty { null },
            areaHectares = areaHectares,
            treeCount = fields[9].ifEmpty { null }?.toInt(),
            notes = fields[10].ifEmpty { null },
            createdAtEpochMillis = fields[11].toLong(),
            updatedAtEpochMillis = fields[12].toLong(),
        )
    }

    /** Escapes one field/identifier of the line format. Shared with the durable purge marker. */
    internal fun escapeToken(value: String): String = value
        .replace("%", "%25")
        .replace(SEPARATOR, "%7C")
        .replace("\n", "%0A")
        .replace("\r", "%0D")

    internal fun unescapeToken(value: String): String = value
        .replace("%0D", "\r")
        .replace("%0A", "\n")
        .replace("%7C", SEPARATOR)
        .replace("%25", "%")
}
