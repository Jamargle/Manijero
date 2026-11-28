package com.jamarglex.manijero.cuaderno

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

private fun sumOrNull(values: List<Long>): Long? = values.takeIf { it.isNotEmpty() }?.sum()
