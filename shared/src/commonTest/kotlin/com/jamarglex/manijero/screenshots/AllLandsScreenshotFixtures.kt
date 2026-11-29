package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.AllLandsCardState
import com.jamarglex.manijero.cuaderno.AllLandsState
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoSnapshot
import com.jamarglex.manijero.cuaderno.Gasto
import com.jamarglex.manijero.cuaderno.GastoRowState
import com.jamarglex.manijero.cuaderno.GastosListState
import com.jamarglex.manijero.cuaderno.Ingreso
import com.jamarglex.manijero.cuaderno.campaignBreakdown
import com.jamarglex.manijero.cuaderno.campaignTotals
import com.jamarglex.manijero.cuaderno.generalGastosCents
import com.jamarglex.manijero.lands.Land

/**
 * Fixed data for the all-lands card and detail goldens: the same campaña, two active lands, a
 * removed land with records, an orphan land id and one general gasto, all derived by the pure
 * helpers so the card and the detail cannot disagree. No store and no clock is involved.
 *
 * The card is also the one passed to every `Mis terrenos` capture, so the lane's goldens show the
 * real card above the same two lands [ScreenshotFixtures.twoLands] already renders.
 */
internal object AllLandsScreenshotFixtures {
    private val today = CuadernoDate(2026, 11, 29)
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )
    private val llano = land("land-1", "Los Olivos")
    private val loma = land("land-2", "La Loma")
    private val removed = land("land-removed", "La Cañada")

    private val generalGasto = Gasto(
        id = "g-general",
        campaignId = campaign.id,
        landId = null,
        date = CuadernoDate(2026, 5, 4),
        categoryId = "seguros",
        description = "Seguro del tractor",
        amountCents = 90_000L,
        productLines = emptyList(),
        jornales = null,
    )

    private val snapshot = CuadernoSnapshot(
        campaigns = listOf(campaign),
        gastos = listOf(
            gasto("g-llano", llano.id, 150_000L),
            gasto("g-loma", loma.id, 45_000L),
            gasto("g-removed", removed.id, 60_000L),
            generalGasto,
        ),
        ingresos = listOf(
            ingreso("i-llano", llano.id, 300_000L),
            ingreso("i-loma", loma.id, 145_000L),
            ingreso("i-gone", "land-gone", 20_000L),
        ),
    )

    /** The all-lands card above `Mis terrenos`, with both sides and a general gasto counted. */
    val card = AllLandsCardState(
        campaigns = listOf(campaign),
        today = today,
        selected = CampaignChoice.Stored(campaign),
        totals = campaignTotals(snapshot, campaign.id),
    )

    /** The detail: every row kind once, so `Terreno quitado`, `Otros terrenos` and the general show. */
    val detail = AllLandsState(
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        totals = campaignTotals(snapshot, campaign.id),
        breakdown = campaignBreakdown(snapshot, campaign.id, listOf(llano, loma), listOf(removed)),
        generalCents = generalGastosCents(snapshot, campaign.id),
    )

    /** The general section with its one stored general gasto. */
    val general = GastosListState(
        general = true,
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        rows = listOf(GastoRowState(generalGasto, "Seguros")),
        totalCents = generalGasto.totalCents,
    )

    private fun gasto(id: String, landId: String, amountCents: Long): Gasto = Gasto(
        id = id,
        campaignId = campaign.id,
        landId = landId,
        date = CuadernoDate(2026, 4, 2),
        categoryId = "abonos",
        description = null,
        amountCents = amountCents,
        productLines = emptyList(),
        jornales = null,
    )

    private fun ingreso(id: String, landId: String, amountCents: Long): Ingreso =
        Ingreso(id, campaign.id, landId, CuadernoDate(2027, 1, 20), "venta_aceituna", amountCents)

    private fun land(id: String, name: String): Land = Land(
        id = id,
        name = name,
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )
}
