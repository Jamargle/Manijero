package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land

/**
 * The two sides of a campaña or land total, in whole céntimos, derived on every read.
 *
 * `null` means "no data" (`Sin datos`), never zero: a side with no records is absent, so an empty
 * campaña cannot read as a verified `0 €`. [rentabilidadCents] exists only when both sides exist and
 * may be negative.
 */
data class CuadernoTotals(val gastosCents: Long? = null, val ingresosCents: Long? = null) {
    val rentabilidadCents: Long?
        get() = if (gastosCents != null && ingresosCents != null) {
            ingresosCents - gastosCents
        } else {
            null
        }
}

/**
 * One land's totals in one campaña: only that land's gastos and ingresos. General gastos, other
 * lands, and other campañas never leak in.
 */
fun landTotals(snapshot: CuadernoSnapshot, campaignId: String, landId: String): CuadernoTotals {
    val gastos = snapshot.gastos.filter { it.campaignId == campaignId && it.landId == landId }
    val ingresos = snapshot.ingresos.filter { it.campaignId == campaignId && it.landId == landId }
    return CuadernoTotals(
        gastosCents = sumOrNull(gastos.map { it.totalCents }),
        ingresosCents = sumOrNull(ingresos.map { it.amountCents }),
    )
}

/** The campaña's totals, general gastos included, so it matches what the person spent that year. */
fun campaignTotals(snapshot: CuadernoSnapshot, campaignId: String): CuadernoTotals =
    CuadernoTotals(
        gastosCents = sumOrNull(
            snapshot.gastos.filter { it.campaignId == campaignId }.map { it.totalCents },
        ),
        ingresosCents = sumOrNull(
            snapshot.ingresos.filter { it.campaignId == campaignId }.map { it.amountCents },
        ),
    )

/** The general (no land) gastos of one campaña, or `null` when there are none. */
fun generalGastosCents(snapshot: CuadernoSnapshot, campaignId: String): Long? = sumOrNull(
    snapshot.gastos
        .filter { it.campaignId == campaignId && it.landId == null }
        .map { it.totalCents },
)

/** Which collection a [BreakdownRow] stands for, so the screen can name it without guessing. */
enum class BreakdownRowKind {
    /** A land of `Mis terrenos`; always listed, even when it has no record of the campaña. */
    LAND,

    /** A removed land, listed only while it still has records of the campaña. */
    REMOVED,

    /** Records naming a land neither list holds any more, grouped as `Otros terrenos`. */
    UNKNOWN,

    /** The general gastos of the campaña, which belong to no land. */
    GENERAL,
}

/**
 * One row of the all-lands breakdown: a land, the unknown lands, or the general gastos, with the
 * figures of exactly that one group of records.
 *
 * [landName] is the stored name for a land row and `null` for the general or unknown rows, which
 * the screen names with its own copy. A row with both sides `null` is a land with no record of the
 * campaña; it is listed so a land never disappears from the breakdown.
 */
data class BreakdownRow(
    val kind: BreakdownRowKind,
    val landId: String?,
    val landName: String?,
    val totals: CuadernoTotals,
) {
    /** Whether any record of the campaña belongs to this row. */
    val hasRecords: Boolean
        get() = totals.gastosCents != null || totals.ingresosCents != null
}

/**
 * The per-land rows of one campaña plus its general row, derived so they cannot disagree with the
 * campaign total: every land of `Mis terrenos` in its own order, then every removed land that still
 * has a record, then one `Otros terrenos` row for the ids neither list holds, then the general
 * gastos. Each land row is exactly [landTotals] for that land, so the rows plus the general row
 * always add up to [campaignTotals] and a land row always reads the same as its `Resumen`.
 *
 * A general gasto belongs to no land, so it is only ever in the general row; a removed land's
 * records stay counted until the land is deleted for good.
 */
fun campaignBreakdown(
    snapshot: CuadernoSnapshot,
    campaignId: String,
    activeLands: List<Land>,
    removedLands: List<Land>,
): List<BreakdownRow> {
    val recordedLandIds: Set<String> = buildSet {
        snapshot.gastos
            .filter { it.campaignId == campaignId }
            .mapNotNullTo(this) { it.landId }
        snapshot.ingresos
            .filter { it.campaignId == campaignId }
            .mapTo(this) { it.landId }
    }
    val activeIds = activeLands.mapTo(mutableSetOf()) { it.id }
    val activeRows = activeLands.map { land ->
        BreakdownRow(
            kind = BreakdownRowKind.LAND,
            landId = land.id,
            landName = land.name,
            totals = landTotals(snapshot, campaignId, land.id),
        )
    }
    val removedRows = removedLands
        .filter { it.id !in activeIds && it.id in recordedLandIds }
        .map { land ->
            BreakdownRow(
                kind = BreakdownRowKind.REMOVED,
                landId = land.id,
                landName = land.name,
                totals = landTotals(snapshot, campaignId, land.id),
            )
        }
    val listedIds = activeIds + removedRows.mapNotNullTo(mutableSetOf()) { it.landId }
    val unknownRows = (recordedLandIds - listedIds).sorted().map { landId ->
        BreakdownRow(
            kind = BreakdownRowKind.UNKNOWN,
            landId = landId,
            landName = null,
            totals = landTotals(snapshot, campaignId, landId),
        )
    }
    val general = generalGastosCents(snapshot, campaignId)
    val generalRows = if (general == null) {
        emptyList()
    } else {
        listOf(
            BreakdownRow(
                kind = BreakdownRowKind.GENERAL,
                landId = null,
                landName = null,
                totals = CuadernoTotals(gastosCents = general),
            ),
        )
    }
    return activeRows + removedRows + unknownRows + generalRows
}

/**
 * How many cuaderno records one land owns, counted across every campaña and both of its kinds:
 * gastos, entregas and ingresos. General gastos (`landId == null`) and every other land stay out.
 */
data class LandRecordCounts(
    val gastos: Int = 0,
    val entregas: Int = 0,
    val ingresos: Int = 0,
) {
    /** `true` when the land owns no cuaderno record, so a deletion takes no apunte with it. */
    val isEmpty: Boolean
        get() = gastos == 0 && entregas == 0 && ingresos == 0
}

/** Counts every record [landId] owns, across every campaña, so a deletion warning can name them. */
fun landRecordCounts(snapshot: CuadernoSnapshot, landId: String): LandRecordCounts =
    LandRecordCounts(
        gastos = snapshot.gastos.count { it.landId == landId },
        entregas = snapshot.entregas.count { it.landId == landId },
        ingresos = snapshot.ingresos.count { it.landId == landId },
    )

private fun sumOrNull(values: List<Long>): Long? = values.takeIf { it.isNotEmpty() }?.sum()
