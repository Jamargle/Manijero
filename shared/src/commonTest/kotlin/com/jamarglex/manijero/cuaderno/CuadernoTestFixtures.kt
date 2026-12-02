package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land

/**
 * Test support for the cuaderno: an in-memory store with the two adapters' contract, refusal
 * switches for each write path, and the small drafts the suites share. No file, device, or clock is
 * involved.
 */
internal class MemoryCuadernoStorage : CuadernoStorage, CuadernoSnapshotStorage {
    var primary: String? = null
    val copies: MutableList<String> = mutableListOf()
    var purgeMarker: String? = null
    var primaryWrites: Int = 0
    var copyWrites: Int = 0
    var refusePrimaryWrite: Boolean = false
    var refuseCopyWrite: Boolean = false

    /** Refuses only [replaceSnapshots], so a restore can add a copy and still fail to sanitize. */
    var refuseCopyRewrite: Boolean = false
    var refuseMarkerWrite: Boolean = false

    /**
     * The marker reads that succeed after this switch is armed, before a read throws, like a file
     * that can no longer be opened. `0` fails the first read; `1` fails the second, so a test can
     * let the snapshot read pass. Arming the switch restarts the count.
     */
    var refuseMarkerReadAfter: Int? = null
        set(value) {
            field = value
            markerReads = 0
        }
    private var markerReads: Int = 0

    override fun read(): String? = primary

    override fun write(value: String) {
        if (refusePrimaryWrite) error("The device refused the cuaderno write")
        primary = value
        primaryWrites++
    }

    override fun readSnapshots(): List<String> = copies.toList()

    override fun writeSnapshot(value: String) {
        if (refuseCopyWrite) error("The device refused the cuaderno copy")
        copies.add(0, value)
        while (copies.size > MAX_AUTOMATIC_CUADERNO_SNAPSHOTS) copies.removeAt(copies.lastIndex)
        copyWrites++
    }

    override fun replaceSnapshots(values: List<String>) {
        if (refuseCopyWrite || refuseCopyRewrite) error("The device refused the cuaderno copies")
        copies.clear()
        copies += values.take(MAX_AUTOMATIC_CUADERNO_SNAPSHOTS)
        copyWrites++
    }

    override fun readPurgeMarker(): String? {
        refuseMarkerReadAfter?.let { allowed ->
            if (markerReads++ >= allowed) error("The device refused the cuaderno purge marker read")
        }
        return purgeMarker
    }

    override fun writePurgeMarker(value: String?) {
        if (refuseMarkerWrite) error("The device refused the cuaderno purge marker")
        purgeMarker = value
    }
}

/** A deterministic id generator shared by every repository that opens the same store. */
internal class CuadernoIds {
    private var next = 0

    fun next(prefix: String): String = "$prefix-${next++}"
}

/** A repository over [storage] whose ids are predictable and unique for one test. */
internal fun testCuadernoRepository(
    storage: CuadernoStorage,
    ids: CuadernoIds = CuadernoIds(),
    automaticSnapshots: CuadernoSnapshotStorage? = storage as? CuadernoSnapshotStorage,
): CuadernoRepository = CuadernoRepository(
    storage = storage,
    automaticSnapshots = automaticSnapshots,
    idGenerator = ids::next,
)

/** The March draft of [label]; the label must already be a valid `YYYY/YYYY`. */
internal fun marchDraft(label: String = "2026/2027"): CampaignDraft {
    val years = requireNotNull(CampaignLabel.parse(label)) { "not a campaign label: $label" }
    return CampaignDraft(label = label, start = years.defaultStart, end = years.defaultEnd)
}

/** The id of the stored campaign labelled [label]. */
internal fun CuadernoRepository.campaignId(label: String = "2026/2027"): String =
    snapshot().campaigns.first { it.label == label }.id

/** The id of the stored custom category named [name]. */
internal fun CuadernoRepository.categoryId(name: String = "Vivero"): String =
    snapshot().categories.first { it.name == name }.id

/** The one land of an ordinary (single-land) record, or `null` when the record is shared. */
internal val SharedRecord.onlyLandId: String? get() = shares.singleOrNull()?.landId

internal fun gastoDraft(
    campaignId: String,
    categoryId: String = "abonos",
    landId: String = "land-1",
    amount: String? = "10,00",
): GastoDraft = GastoDraft(
    campaignId = campaignId,
    date = CuadernoDate(2026, 4, 2),
    categoryId = categoryId,
    landId = landId,
    amount = amount,
)

/** A gasto of two lands, split equally: the shared record that replaced the old general gasto. */
internal fun sharedGastoDraft(
    campaignId: String,
    landIds: List<String> = listOf("land-1", "land-2"),
    split: SplitMode = SplitMode.EQUAL,
    categoryId: String = "abonos",
    amount: String? = "10,00",
): GastoDraft = GastoDraft(
    campaignId = campaignId,
    date = CuadernoDate(2026, 4, 2),
    categoryId = categoryId,
    lands = landIds.map { LandTarget(it, trees = if (split == SplitMode.TREES) 10 else null) },
    split = split,
    amount = amount,
)

internal fun entregaDraft(
    campaignId: String,
    landId: String = "land-1",
    weightKilos: String = "1234,5",
    rendimiento: String? = null,
): EntregaDraft = EntregaDraft(
    campaignId = campaignId,
    landId = landId,
    date = CuadernoDate(2026, 12, 3),
    weightKilos = weightKilos,
    origin = EntregaOrigin.VUELO,
    rendimiento = rendimiento,
)

internal fun ingresoDraft(
    campaignId: String,
    landId: String = "land-1",
    amount: String = "500,00",
    categoryId: String = "venta_aceituna",
): IngresoDraft = IngresoDraft(
    campaignId = campaignId,
    landId = landId,
    date = CuadernoDate(2027, 1, 20),
    categoryId = categoryId,
    amount = amount,
)

/** A dinero recibido of two lands, split equally. */
internal fun sharedIngresoDraft(
    campaignId: String,
    landIds: List<String> = listOf("land-1", "land-2"),
    amount: String = "500,00",
): IngresoDraft = IngresoDraft(
    campaignId = campaignId,
    lands = landIds.map { LandTarget(it) },
    date = CuadernoDate(2027, 1, 20),
    categoryId = "venta_aceituna",
    amount = amount,
)

/** The equal shares of [cents] over [landIds], as a shared record stores them. */
internal fun sharedLandShares(cents: Long, landIds: List<String> = listOf("land-1", "land-2")): List<LandShare> =
    requireNotNull(splitCents(cents, landIds.map { LandTarget(it) }, SplitMode.EQUAL))

/** The active lands the forms offer in tests: `land-1` with trees, `land-2` without, created long ago. */
internal fun testLands(): List<Land> = listOf(
    Land(
        id = "land-1", name = "El Llano", zone = "Camino de la Fuente", treeCount = 100,
        createdAtEpochMillis = 0, updatedAtEpochMillis = 0,
    ),
    Land(
        id = "land-2", name = "La Loma", zone = "Camino de la Fuente", treeCount = null,
        createdAtEpochMillis = 0, updatedAtEpochMillis = 0,
    ),
)

/** A picker over the two [testLands] with only [landId] ticked, as the one-land entries open it. */
internal fun singleLandPicker(landId: String = "land-1"): LandPickerState = LandPickerState.forLand(
    listOf(PickerLand("land-1", "El Llano", 100, null), PickerLand("land-2", "La Loma", null, null)),
    landId,
)
