package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.ProfitabilityState

/**
 * Fixed data for the two `Resumen` goldens on both hosts: one land of the viewed campaña with both
 * money sides, so the three lines, the estimate sentence and the standing general-gastos line share
 * one frame. No store and no clock is involved.
 */
internal object ResumenScreenshotFixtures {
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )

    val populated = ProfitabilityState(
        landId = "land-1",
        landName = "El Llano",
        today = CuadernoDate(2026, 11, 29),
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        totals = CuadernoTotals(gastosCents = 90_000L, ingresosCents = 145_000L),
    )
}
