package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.BUILT_IN_GASTO_CATEGORIES
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.Gasto
import com.jamarglex.manijero.cuaderno.IngresoFormState
import com.jamarglex.manijero.cuaderno.LandShare
import com.jamarglex.manijero.cuaderno.SplitMode
import com.jamarglex.manijero.cuaderno.LandPickerState
import com.jamarglex.manijero.cuaderno.PickerLand
import com.jamarglex.manijero.cuaderno.singleLandPicker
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
        picker = singleLandPicker(),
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

    private val twoLands = listOf(
        PickerLand("land-1", "El Llano", 100, null),
        PickerLand("land-2", "La Loma", 300, null),
    )

    /** The gasto form opened from the all-lands entry: both lands ticked, split by trees, preview on. */
    val sharedForm: GastoFormState = GastoFormState.newFor(
        picker = LandPickerState.forLand(twoLands, "land-1").toggle("land-2").withSplit(SplitMode.TREES),
        landName = null,
        today = today,
        campaigns = listOf(campaign),
        categories = emptyList(),
        selected = CampaignChoice.Stored(campaign),
    ).copy(
        day = "2",
        month = "4",
        year = "2026",
        category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        amount = "100,00",
    )

    /** The dinero recibido form with a missing-trees refusal showing for `La Loma`. */
    val sharedIngresoForm: IngresoFormState = IngresoFormState.newFor(
        picker = LandPickerState.forLand(
            listOf(PickerLand("land-1", "El Llano", 100, null), PickerLand("land-2", "La Loma", null, null)),
            "land-1",
        ).toggle("land-2").withSplit(SplitMode.TREES),
        landName = null,
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
    ).copy(day = "20", month = "1", year = "2027", amount = "500,00", showProblems = true)

    /** One land's list with an ordinary gasto and a shared one, which shows the land's share and `General`. */
    val sharedList: GastosListState = run {
        val shared = Gasto(
            id = "g-shared",
            campaignId = campaign.id,
            shares = listOf(LandShare("land-1", 5_001), LandShare("land-2", 5_000)),
            split = SplitMode.EQUAL,
            date = CuadernoDate(2026, 5, 4),
            categoryId = "abonos",
            description = "Seguro del tractor",
            amountCents = 10_001,
            productLines = emptyList(),
            jornales = null,
        )
        val own = Gasto(
            id = "g-own",
            campaignId = campaign.id,
            landId = "land-1",
            date = CuadernoDate(2026, 4, 2),
            categoryId = "recoleccion",
            description = "Aceite y filtro",
            amountCents = 25_050,
            productLines = emptyList(),
            jornales = null,
        )
        val rows = listOf(
            GastoRowState(shared, "Abonos", amountCents = 5_001),
            GastoRowState(own, "Recolección"),
        )
        GastosListState(
            landId = "land-1",
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign),
            selected = CampaignChoice.Stored(campaign),
            rows = rows,
            totalCents = rows.sumOf { it.amountCents },
        )
    }

    /** The gasto form with `Repartir en varias campañas` on, three campañas, and the first one chosen. */
    val spreadForm: GastoFormState = sharedForm.copy(
        picker = singleLandPicker("land-1"),
        amount = "30000,00",
        spreadEnabled = true,
        spreadCount = "10",
    )

    /** The same form being changed on a spread gasto: `Terminar` with a date outside the series refused. */
    val spreadTerminateForm: GastoFormState = spreadForm.copy(
        editingId = "g-truck",
        spreadOriginal = com.jamarglex.manijero.cuaderno.SpreadPlan(10, "2026/2027"),
        spreadEndDay = "1",
        spreadEndMonth = "5",
        spreadEndYear = "2040",
        showProblems = true,
    )

    /** A land's list with the third part of a truck, one part that also holds the remaining parts. */
    val spreadList: GastosListState = run {
        fun part(number: Int, includes: Boolean) = Gasto(
            id = "g-truck",
            campaignId = campaign.id,
            shares = listOf(LandShare("land-1", 300_000)),
            split = SplitMode.EQUAL,
            date = CuadernoDate(2026, 3, 1),
            categoryId = "maquinaria_reparaciones",
            description = "Camión",
            amountCents = 3_000_000,
            productLines = emptyList(),
            jornales = null,
            spread = com.jamarglex.manijero.cuaderno.SpreadPlan(10),
            part = com.jamarglex.manijero.cuaderno.SpreadPart(number, 10, 3_000_000, 300_000, includes),
        )
        val rows = listOf(
            GastoRowState(part(3, false), "Maquinaria y reparaciones", amountCents = 300_000),
            GastoRowState(part(4, true), "Maquinaria y reparaciones", amountCents = 300_000),
        )
        GastosListState(
            landId = "land-1", landName = "El Llano", today = today, campaigns = listOf(campaign),
            selected = CampaignChoice.Stored(campaign), rows = rows, totalCents = rows.sumOf { it.amountCents },
        )
    }
}
