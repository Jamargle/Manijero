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
 * One land's totals in one campaña: exactly the land's stored share of every gasto and ingreso that
 * includes it, so a shared record counts its part and an ordinary one counts in full. Other lands and
 * other campañas never leak in.
 */
fun landTotals(snapshot: CuadernoSnapshot, campaignId: String, landId: String): CuadernoTotals {
    val gastos = snapshot.gastos.filter { it.campaignId == campaignId && it.includes(landId) }
    val ingresos = snapshot.ingresos.filter { it.campaignId == campaignId && it.includes(landId) }
    return CuadernoTotals(
        gastosCents = sumOrNull(gastos.map { it.shareOf(landId) }),
        ingresosCents = sumOrNull(ingresos.map { it.shareOf(landId) }),
    )
}

/** The campaña's totals: every record once, at its full amount, whatever lands share it. */
fun campaignTotals(snapshot: CuadernoSnapshot, campaignId: String): CuadernoTotals =
    CuadernoTotals(
        gastosCents = sumOrNull(
            snapshot.gastos.filter { it.campaignId == campaignId }.map { it.totalCents },
        ),
        ingresosCents = sumOrNull(
            snapshot.ingresos.filter { it.campaignId == campaignId }.map { it.amountCents },
        ),
    )

/** Which collection a [BreakdownRow] stands for, so the screen can name it without guessing. */
enum class BreakdownRowKind {
    /** A land of `Mis terrenos`; always listed, even when it has no record of the campaña. */
    LAND,

    /** A removed land, listed only while it still has records of the campaña. */
    REMOVED,

    /** Records naming a land neither list holds any more, grouped as `Otros terrenos`. */
    UNKNOWN,

    /** Old general gastos that no land holds yet; listed only while such gastos exist. */
    GENERAL,
}

/**
 * One row of the all-lands breakdown: a land or the unknown lands, with the figures of exactly that
 * one group of shares.
 *
 * [landName] is the stored name for a land row and `null` for the unknown row, which the screen
 * names with its own copy. A row with both sides `null` is a land with no record of the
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
 * The per-land rows of one campaña, derived so they cannot disagree with the campaign total: every
 * land of `Mis terrenos` in its own order, then every removed land that still has a record, then one
 * `Otros terrenos` row for the ids neither list holds. Each land row is exactly [landTotals] for that
 * land, so the rows always add up to [campaignTotals] (every record's shares sum to its amount) and
 * a land row always reads the same as its `Resumen`.
 *
 * A removed land's shares stay counted until the land is deleted for good.
 */
fun campaignBreakdown(
    snapshot: CuadernoSnapshot,
    campaignId: String,
    activeLands: List<Land>,
    removedLands: List<Land>,
): List<BreakdownRow> {
    val recordedLandIds: Set<String> = buildSet {
        snapshot.gastos.filter { it.campaignId == campaignId }.forEach { addAll(it.landIds) }
        snapshot.ingresos.filter { it.campaignId == campaignId }.forEach { addAll(it.landIds) }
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
    val unassigned = snapshot.gastos.filter { it.campaignId == campaignId && it.isUnassigned }
    val generalRows = if (unassigned.isEmpty()) {
        emptyList()
    } else {
        listOf(
            BreakdownRow(
                kind = BreakdownRowKind.GENERAL,
                landId = null,
                landName = null,
                totals = CuadernoTotals(gastosCents = unassigned.sumOf { it.totalCents }),
            ),
        )
    }
    return activeRows + removedRows + unknownRows + generalRows
}

/**
 * How many cuaderno records go with one land, counted across every campaña and all three kinds:
 * gastos and ingresos that include the land (a shared one counts here too), and its entregas. [shared]
 * is how many of those gastos and ingresos also belong to other lands, which a deletion re-splits
 * instead of removing.
 */
data class LandRecordCounts(
    val gastos: Int = 0,
    val entregas: Int = 0,
    val ingresos: Int = 0,
    val shared: Int = 0,
) {
    /** `true` when the land owns no cuaderno record, so a deletion takes no apunte with it. */
    val isEmpty: Boolean
        get() = gastos == 0 && entregas == 0 && ingresos == 0
}

/** Counts every record [landId] owns, across every campaña, so a deletion warning can name them. */
fun landRecordCounts(snapshot: CuadernoSnapshot, landId: String): LandRecordCounts =
    LandRecordCounts(
        gastos = snapshot.gastos.count { it.includes(landId) },
        entregas = snapshot.entregas.count { it.landId == landId },
        ingresos = snapshot.ingresos.count { it.includes(landId) },
        shared = snapshot.gastos.count { it.includes(landId) && it.isShared } +
            snapshot.ingresos.count { it.includes(landId) && it.isShared },
    )

private fun sumOrNull(values: List<Long>): Long? = values.takeIf { it.isNotEmpty() }?.sum()
