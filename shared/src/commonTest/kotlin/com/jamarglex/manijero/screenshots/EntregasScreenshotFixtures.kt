package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.Entrega
import com.jamarglex.manijero.cuaderno.EntregaFormState
import com.jamarglex.manijero.cuaderno.EntregaOrigin
import com.jamarglex.manijero.cuaderno.EntregasListState

/**
 * Fixed data for the delivery goldens on both hosts: no store, no clock, no network. The list mixes
 * a known prueba with a pending one so the kilos, the partial litres clause and the one-tap
 * `Completar la prueba` action share one frame.
 */
internal object EntregasScreenshotFixtures {
    private val today = CuadernoDate(2026, 11, 29)

    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )

    val list: EntregasListState = run {
        val rows = listOf(
            Entrega(
                id = "e-2",
                campaignId = campaign.id,
                landId = "land-1",
                date = CuadernoDate(2026, 12, 9),
                weightGrams = 2_000_000,
                rendimientoTenths = 215,
                origin = EntregaOrigin.SUELO,
            ),
            Entrega(
                id = "e-1",
                campaignId = campaign.id,
                landId = "land-1",
                date = CuadernoDate(2026, 12, 3),
                weightGrams = 1_234_500,
                rendimientoTenths = null,
                origin = EntregaOrigin.VUELO,
            ),
        )
        EntregasListState(
            landId = "land-1",
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign),
            selected = CampaignChoice.Stored(campaign),
            rows = rows,
            kgTotalGrams = rows.sumOf { it.weightGrams },
            litresTenthsOfKnown = rows.mapNotNull { it.litresTenths }.sum(),
            pendingPruebas = 1,
            oldestPendingId = "e-1",
        )
    }

    val form: EntregaFormState = EntregaFormState.newFor(
        landId = "land-1",
        landName = "El Llano",
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
    ).copy(
        day = "3",
        month = "12",
        year = "2026",
        origin = EntregaOrigin.VUELO,
        weight = "1234,5",
        prueba = "21,5",
    )
}
