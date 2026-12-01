package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoSnapshot
import com.jamarglex.manijero.cuaderno.Gasto
import com.jamarglex.manijero.cuaderno.GastoCategory
import com.jamarglex.manijero.cuaderno.Ingreso
import com.jamarglex.manijero.cuaderno.ProfitabilityState
import com.jamarglex.manijero.cuaderno.landCategoryTotals
import com.jamarglex.manijero.cuaderno.landTotals

/**
 * Fixed data for the `Resumen` goldens on both hosts: one land of the viewed campaña with both
 * money sides, seven gasto categories (one of them the person's own) that add up to 900,00 € and
 * two ingreso categories that add up to 1 450,00 €, all derived by the pure helpers so the figures
 * card and the charts cannot disagree. No store and no clock is involved.
 */
internal object ResumenScreenshotFixtures {
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )

    private val snapshot = CuadernoSnapshot(
        campaigns = listOf(campaign),
        categories = listOf(GastoCategory("custom-gestor", "Gestor del olivar")),
        gastos = listOf(
            gasto("g-1", "recoleccion", 30_000L),
            gasto("g-2", "fitosanitarios", 20_000L),
            gasto("g-3", "abonos", 15_000L),
            gasto("g-4", "riegos", 10_000L),
            gasto("g-5", "custom-gestor", 8_000L),
            gasto("g-6", "poda", 4_000L),
            gasto("g-7", "seguros", 3_000L),
        ),
        ingresos = listOf(
            ingreso("i-1", "venta_aceite", 120_000L),
            ingreso("i-2", "subvenciones_ayudas", 25_000L),
        ),
    )

    val populated = ProfitabilityState(
        landId = "land-1",
        landName = "El Llano",
        today = CuadernoDate(2026, 11, 29),
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        totals = landTotals(snapshot, campaign.id, "land-1"),
        categories = landCategoryTotals(snapshot, campaign.id, "land-1"),
    )

    private fun gasto(id: String, categoryId: String, amountCents: Long): Gasto = Gasto(
        id = id,
        campaignId = campaign.id,
        landId = "land-1",
        date = CuadernoDate(2026, 4, 2),
        categoryId = categoryId,
        description = null,
        amountCents = amountCents,
        productLines = emptyList(),
        jornales = null,
    )

    private fun ingreso(id: String, categoryId: String, amountCents: Long): Ingreso =
        Ingreso(id, campaign.id, "land-1", CuadernoDate(2027, 1, 20), categoryId, amountCents)
}
