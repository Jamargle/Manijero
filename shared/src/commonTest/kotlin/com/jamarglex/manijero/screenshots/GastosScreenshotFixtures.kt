package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.BUILT_IN_GASTO_CATEGORIES
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.Gasto
import com.jamarglex.manijero.cuaderno.GastoCategory
import com.jamarglex.manijero.cuaderno.GastoCategoryChoice
import com.jamarglex.manijero.cuaderno.GastoFormState
import com.jamarglex.manijero.cuaderno.GastoRowState
import com.jamarglex.manijero.cuaderno.GastosListState
import com.jamarglex.manijero.cuaderno.Jornales
import com.jamarglex.manijero.cuaderno.ProductLine

/**
 * Fixed data for the two gasto goldens on both hosts. All of it is code-owned: no store, no clock,
 * no network. The list is newest first, the order `GastosController` renders; it mixes a direct
 * amount, a product line plus jornales, and a third row so the header count, the total, and both row
 * summaries share one frame.
 */
internal object GastosScreenshotFixtures {
    private val today = CuadernoDate(2026, 11, 29)

    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )

    val list: GastosListState = run {
        val rows = listOf(
            GastoRowState(
                gasto = Gasto(
                    id = "g-3",
                    campaignId = campaign.id,
                    landId = "land-1",
                    date = CuadernoDate(2027, 2, 3),
                    categoryId = "poda",
                    description = "Poda de renovación",
                    amountCents = 120_000,
                    productLines = emptyList(),
                    jornales = null,
                ),
                categoryLabel = "Poda",
            ),
            GastoRowState(
                gasto = Gasto(
                    id = "g-2",
                    campaignId = campaign.id,
                    landId = "land-1",
                    date = CuadernoDate(2026, 11, 9),
                    categoryId = "cat-vivero",
                    description = null,
                    amountCents = null,
                    productLines = listOf(ProductLine("Plantones", 20_000, "ud", 450)),
                    jornales = Jornales(3_500, 4_500),
                ),
                categoryLabel = "Vivero",
            ),
            GastoRowState(
                gasto = Gasto(
                    id = "g-1",
                    campaignId = campaign.id,
                    landId = "land-1",
                    date = CuadernoDate(2026, 4, 2),
                    categoryId = "recoleccion",
                    description = "Aceite y filtro",
                    amountCents = 25_050,
                    productLines = emptyList(),
                    jornales = null,
                ),
                categoryLabel = "Recolección",
            ),
        )
        GastosListState(
            landId = "land-1",
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign),
            categories = listOf(GastoCategory("cat-vivero", "Vivero")),
            selected = CampaignChoice.Stored(campaign),
            rows = rows,
            totalCents = rows.sumOf { it.gasto.totalCents },
        )
    }

    val form: GastoFormState = GastoFormState.newFor(
        landId = "land-1",
        landName = "El Llano",
        today = today,
        campaigns = listOf(campaign),
        categories = emptyList(),
        selected = CampaignChoice.Stored(campaign),
    ).copy(
        day = "2",
        month = "4",
        year = "2026",
        category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        description = "Aceite para el tractor",
        amount = "250,50",
    )
}
