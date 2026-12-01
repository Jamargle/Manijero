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
import com.jamarglex.manijero.cuaderno.landComparison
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

    private val earlier = Campaña(
        id = "c-before",
        label = "2025/2026",
        start = CuadernoDate(2025, 3, 1),
        end = CuadernoDate(2026, 2, 28),
    )

    /**
     * The same campaña plus `2025/2026`: records before 29/11/2025 count in the same-date
     * comparison, the later ones (a recolección in January, an oil sale in January) do not, one gasto
     * category exists only earlier (`combustible`) and one ingreso category only earlier.
     */
    private val comparingSnapshot = snapshot.copy(
        campaigns = listOf(campaign, earlier),
        gastos = snapshot.gastos + listOf(
            earlierGasto("e-1", "recoleccion", 25_000L, CuadernoDate(2025, 10, 20)),
            earlierGasto("e-2", "fitosanitarios", 15_000L, CuadernoDate(2025, 6, 10)),
            earlierGasto("e-3", "combustible", 5_000L, CuadernoDate(2025, 8, 2)),
            earlierGasto("e-4", "recoleccion", 40_000L, CuadernoDate(2026, 1, 15)),
        ),
        ingresos = snapshot.ingresos + listOf(
            earlierIngreso("ei-1", "venta_aceite", 100_000L, CuadernoDate(2025, 11, 10)),
            earlierIngreso("ei-2", "venta_aceituna", 10_000L, CuadernoDate(2025, 10, 5)),
            earlierIngreso("ei-3", "venta_aceite", 80_000L, CuadernoDate(2026, 1, 20)),
        ),
    )

    /** The `Resumen` with the same-date comparison on, the default while the campaña runs. */
    val comparing = populated.copy(
        campaigns = comparingSnapshot.campaigns,
        comparison = landComparison(comparingSnapshot, campaign, "land-1", populated.today, null),
    )

    private fun earlierGasto(id: String, categoryId: String, amountCents: Long, date: CuadernoDate) = Gasto(
        id = id,
        campaignId = earlier.id,
        landId = "land-1",
        date = date,
        categoryId = categoryId,
        description = null,
        amountCents = amountCents,
        productLines = emptyList(),
        jornales = null,
    )

    private fun earlierIngreso(id: String, categoryId: String, amountCents: Long, date: CuadernoDate) =
        Ingreso(id, earlier.id, "land-1", date, categoryId, amountCents)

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
