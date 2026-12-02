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
import com.jamarglex.manijero.cuaderno.campaignCategoryTotals
import com.jamarglex.manijero.cuaderno.campaignComparison
import com.jamarglex.manijero.cuaderno.campaignTotals
import com.jamarglex.manijero.cuaderno.IngresoRowState
import com.jamarglex.manijero.cuaderno.IngresosListState
import com.jamarglex.manijero.cuaderno.LandShare
import com.jamarglex.manijero.cuaderno.SplitMode
import com.jamarglex.manijero.cuaderno.sharedLandShares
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
        shares = sharedLandShares(90_000L),
        split = SplitMode.EQUAL,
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
            gasto("g-llano-1", llano.id, 70_000L, "recoleccion"),
            gasto("g-llano-2", llano.id, 40_000L, "fitosanitarios"),
            gasto("g-llano-3", llano.id, 25_000L, "poda"),
            gasto("g-llano-4", llano.id, 15_000L, "combustible"),
            gasto("g-loma", loma.id, 45_000L, "abonos"),
            gasto("g-removed", removed.id, 60_000L, "riegos"),
            generalGasto,
        ),
        ingresos = listOf(
            ingreso("i-llano", llano.id, 300_000L, "venta_aceite"),
            ingreso("i-loma", loma.id, 145_000L, "venta_aceituna"),
            ingreso("i-gone", "land-gone", 20_000L, "venta_aceituna"),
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
        categories = campaignCategoryTotals(snapshot, campaign.id),
    )

    private val earlier = Campaña(
        id = "c-before",
        label = "2025/2026",
        start = CuadernoDate(2025, 3, 1),
        end = CuadernoDate(2026, 2, 28),
    )

    /**
     * The same campaña plus `2025/2026`: records up to 29/11/2025 count in the same-date comparison
     * (one on a removed land and one general gasto included), a January gasto does not, and one
     * category exists only earlier.
     */
    private val comparingSnapshot = snapshot.copy(
        campaigns = listOf(campaign, earlier),
        gastos = snapshot.gastos + listOf(
            earlierGasto("e-1", llano.id, 55_000L, "recoleccion", CuadernoDate(2025, 10, 20)),
            earlierGasto("e-2", removed.id, 30_000L, "riegos", CuadernoDate(2025, 7, 2)),
            earlierGasto("e-3", null, 80_000L, "seguros", CuadernoDate(2025, 5, 4)),
            earlierGasto("e-4", loma.id, 12_000L, "combustible", CuadernoDate(2025, 9, 9)),
            earlierGasto("e-5", llano.id, 90_000L, "poda", CuadernoDate(2026, 1, 15)),
        ),
        ingresos = snapshot.ingresos + listOf(
            Ingreso("ei-1", earlier.id, llano.id, CuadernoDate(2025, 11, 10), "venta_aceite", 250_000L),
            Ingreso("ei-2", earlier.id, loma.id, CuadernoDate(2026, 1, 20), "venta_aceite", 70_000L),
        ),
    )

    /** The detail with the same-date comparison on, the default while the campaña runs. */
    val comparingDetail = detail.copy(
        campaigns = comparingSnapshot.campaigns,
        comparison = campaignComparison(comparingSnapshot, campaign, today, null),
    )

    private fun earlierGasto(
        id: String,
        landId: String?,
        amountCents: Long,
        categoryId: String,
        date: CuadernoDate,
    ): Gasto = Gasto(
        id = id,
        campaignId = earlier.id,
        shares = landId?.let { listOf(LandShare(it, amountCents)) } ?: sharedLandShares(amountCents),
        split = SplitMode.EQUAL,
        date = date,
        categoryId = categoryId,
        description = null,
        amountCents = amountCents,
        productLines = emptyList(),
        jornales = null,
    )

    /** The general section with its one stored general gasto. */
    val sharedGastos = GastosListState(
        shared = true,
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        rows = listOf(GastoRowState(generalGasto, "Seguros")),
        totalCents = generalGasto.totalCents,
    )

    /** The shared money section with one amount received by both lands. */
    private val sharedIngreso = Ingreso(
        id = "i-shared",
        campaignId = campaign.id,
        shares = sharedLandShares(80_000L),
        split = SplitMode.EQUAL,
        date = CuadernoDate(2027, 1, 12),
        categoryId = "venta_aceituna",
        amountCents = 80_000L,
    )

    val sharedIngresos = IngresosListState(
        shared = true,
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        rows = listOf(IngresoRowState(sharedIngreso)),
        ingresosCents = sharedIngreso.amountCents,
    )

    private fun gasto(id: String, landId: String, amountCents: Long, categoryId: String): Gasto = Gasto(
        id = id,
        campaignId = campaign.id,
        shares = listOf(LandShare(landId, amountCents)),
        split = SplitMode.EQUAL,
        date = CuadernoDate(2026, 4, 2),
        categoryId = categoryId,
        description = null,
        amountCents = amountCents,
        productLines = emptyList(),
        jornales = null,
    )

    private fun ingreso(id: String, landId: String, amountCents: Long, categoryId: String): Ingreso =
        Ingreso(id, campaign.id, landId, CuadernoDate(2027, 1, 20), categoryId, amountCents)

    private fun land(id: String, name: String): Land = Land(
        id = id,
        name = name,
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )
}
