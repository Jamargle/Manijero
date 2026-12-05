package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The read-only summary controller over the in-memory store: one land's gastos, ingresos and
 * estimated rentabilidad of the viewed campaña, taken from `landTotals` and from nothing else.
 *
 * Every case also pins that opening, reading, retrying and choosing a campaña write nothing.
 */
class ProfitabilityControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun controller(
        repository: CuadernoRepository,
        onCampaignChosen: (CampaignChoice) -> Unit = {},
    ): ProfitabilityController = ProfitabilityController(
        repository = repository,
        clock = { today },
        onCampaignChosen = onCampaignChosen,
    )

    /** A store with this land's two sides, a gasto shared with another land, another land and an older campaña. */
    private fun populatedStorage(): MemoryCuadernoStorage {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val current = repository.campaignId()
        repository.createCampaign(marchDraft("2025/2026"))
        val previous = repository.campaignId("2025/2026")
        repository.createGasto(gastoDraft(current, landId = "land-1", amount = "900,00"))
        repository.createGasto(sharedGastoDraft(current, amount = "100,00"))
        repository.createGasto(gastoDraft(current, landId = "land-2", amount = "700,00"))
        repository.createIngreso(ingresoDraft(current, landId = "land-1", amount = "1450,00"))
        repository.createIngreso(ingresoDraft(current, landId = "land-2", amount = "5000,00"))
        repository.createIngreso(ingresoDraft(previous, landId = "land-1", amount = "99,00"))
        return storage
    }

    @Test
    fun opening_reads_only_this_lands_viewed_campaign_and_writes_nothing() {
        val storage = populatedStorage()
        val writes = storage.primaryWrites
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        val state = controller.state

        assertEquals("land-1", state.landId)
        assertEquals("El Llano", state.landName)
        assertEquals(CuadernoDate(2026, 11, 29), state.today)
        assertEquals("2026/2027", state.campaignLabel)
        assertEquals(CuadernoTotals(gastosCents = 95_000L, ingresosCents = 145_000L), state.totals)
        assertEquals(50_000L, state.totals.rentabilidadCents)
        assertEquals(ProfitabilityNudge.NONE, state.nudge)
        assertEquals(ProfitabilityApiState.READY, state.apiState)
        assertEquals(writes, storage.primaryWrites, "opening reads only")
    }

    @Test
    fun a_negative_difference_is_the_estimate_and_never_zero() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val campaign = repository.campaignId()
        repository.createGasto(gastoDraft(campaign, amount = "2000,00"))
        repository.createIngreso(ingresoDraft(campaign, amount = "500,00"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")

        assertEquals(-150_000L, controller.state.totals.rentabilidadCents)
        assertEquals(ProfitabilityNudge.NONE, controller.state.nudge)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun an_empty_campaign_has_no_figures_and_names_itself() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")

        assertEquals(CuadernoTotals(), controller.state.totals)
        assertNull(controller.state.totals.gastosCents)
        assertNull(controller.state.totals.ingresosCents)
        assertNull(controller.state.totals.rentabilidadCents)
        assertEquals(ProfitabilityNudge.EMPTY, controller.state.nudge)
        assertEquals("2026/2027", controller.state.campaignLabel)
    }

    @Test
    fun with_no_stored_campaign_there_is_no_label_to_name() {
        val controller = controller(testCuadernoRepository(MemoryCuadernoStorage()))

        controller.open("land-1", "El Llano")

        assertNull(controller.state.campaignLabel)
        assertNull(controller.state.selected)
        assertEquals(ProfitabilityNudge.EMPTY, controller.state.nudge)
    }

    @Test
    fun only_gastos_names_the_missing_money_and_leaves_the_estimate_absent() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "900,00"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")

        assertEquals(90_000L, controller.state.totals.gastosCents)
        assertNull(controller.state.totals.ingresosCents)
        assertNull(controller.state.totals.rentabilidadCents)
        assertEquals(ProfitabilityNudge.MISSING_INGRESOS, controller.state.nudge)
    }

    @Test
    fun only_ingresos_names_the_missing_spending_and_leaves_the_estimate_absent() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createIngreso(ingresoDraft(repository.campaignId(), amount = "1450,00"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")

        assertNull(controller.state.totals.gastosCents)
        assertEquals(145_000L, controller.state.totals.ingresosCents)
        assertNull(controller.state.totals.rentabilidadCents)
        assertEquals(ProfitabilityNudge.MISSING_GASTOS, controller.state.nudge)
    }

    @Test
    fun an_unreadable_store_claims_nothing_and_a_retry_reads_again() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        storage.refuseMarkerReadAfter = 0
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        assertEquals(ProfitabilityApiState.UNREADABLE, controller.state.apiState)
        assertEquals(CuadernoTotals(), controller.state.totals)
        assertTrue(controller.state.campaigns.isEmpty())

        storage.refuseMarkerReadAfter = null
        controller.onAction(ProfitabilityAction.Retry)

        assertEquals(ProfitabilityApiState.READY, controller.state.apiState)
        assertEquals(CuadernoTotals(gastosCents = 95_000L, ingresosCents = 145_000L), controller.state.totals)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun choosing_a_campaign_re_reads_the_same_land_and_reports_the_resolved_choice() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val reported = mutableListOf<CampaignChoice>()
        val controller = controller(repository) { reported += it }
        controller.open("land-1", "El Llano")
        val writes = storage.primaryWrites
        val previous = repository.snapshot().campaigns.first { it.label == "2025/2026" }

        controller.onAction(ProfitabilityAction.SelectCampaign(CampaignChoice.Stored(previous)))

        assertEquals(CuadernoTotals(ingresosCents = 9_900L), controller.state.totals)
        assertEquals("2025/2026", controller.state.campaignLabel)
        assertEquals(listOf<CampaignChoice>(CampaignChoice.Stored(previous)), reported)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun the_campaign_the_caller_was_viewing_is_kept_across_a_reopen() {
        val repository = testCuadernoRepository(populatedStorage())
        val previous = repository.snapshot().campaigns.first { it.label == "2025/2026" }
        val controller = controller(repository)

        controller.open("land-1", "El Llano", CampaignChoice.Stored(previous))

        assertEquals("2025/2026", controller.state.campaignLabel)
        assertEquals(9_900L, controller.state.totals.ingresosCents)
        assertNull(controller.state.totals.gastosCents)
    }

    @Test
    fun a_campaign_the_store_no_longer_holds_falls_back_to_the_advised_one() {
        val repository = testCuadernoRepository(populatedStorage())
        val gone = Campaña(
            id = "c-gone",
            label = "2024/2025",
            start = CuadernoDate(2024, 3, 1),
            end = CuadernoDate(2025, 2, 28),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano", CampaignChoice.Stored(gone))

        assertEquals("2026/2027", controller.state.campaignLabel)
        assertEquals(145_000L, controller.state.totals.ingresosCents)
    }

    @Test
    fun the_categories_follow_this_land_and_the_chosen_campaign_and_reset_when_unreadable() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)
        controller.open("land-1", "El Llano")

        assertEquals(
            CategoryTotals(
                gastos = listOf(CategoryTotal("abonos", "Abonos", 95_000L)),
                ingresos = listOf(CategoryTotal("venta_aceituna", "Venta de aceituna", 145_000L)),
            ),
            controller.state.categories,
        )

        val previous = repository.snapshot().campaigns.first { it.label == "2025/2026" }
        controller.onAction(ProfitabilityAction.SelectCampaign(CampaignChoice.Stored(previous)))
        assertEquals(
            CategoryTotals(
                ingresos = listOf(CategoryTotal("venta_aceituna", "Venta de aceituna", 9_900L)),
            ),
            controller.state.categories,
        )

        storage.refuseMarkerReadAfter = 0
        controller.onAction(ProfitabilityAction.Retry)
        assertEquals(CategoryTotals(), controller.state.categories)
    }

    @Test
    fun the_comparison_defaults_to_same_date_follows_the_choice_and_resets_with_the_campaign() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)
        controller.open("land-1", "El Llano")

        val byDefault = controller.state.comparison!!
        assertEquals(ComparisonMode.SAME_DATE, byDefault.mode)
        assertEquals(CuadernoTotals(), byDefault.totals, "the earlier record is dated after the cut-off")

        val writes = storage.primaryWrites
        controller.onAction(ProfitabilityAction.SelectComparison(ComparisonMode.WHOLE))
        assertEquals(CuadernoTotals(ingresosCents = 9_900L), controller.state.comparison?.totals)
        controller.onAction(ProfitabilityAction.SelectComparison(ComparisonMode.OFF))
        assertEquals(ComparisonMode.OFF, controller.state.comparison?.mode)
        assertEquals(writes, storage.primaryWrites, "the choice is never stored")

        val previous = repository.snapshot().campaigns.first { it.label == "2025/2026" }
        controller.onAction(ProfitabilityAction.SelectCampaign(CampaignChoice.Stored(previous)))
        assertNull(controller.state.comparisonMode)
        assertNull(controller.state.comparison, "2024/2025 is not stored")
    }

    @Test
    fun a_land_with_no_earlier_records_has_no_comparison_and_an_unreadable_store_clears_it() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)

        controller.open("land-9", "El Nuevo")
        assertNull(controller.state.comparison)

        controller.open("land-1", "El Llano")
        assertTrue(controller.state.comparison != null)
        storage.refuseMarkerReadAfter = 0
        controller.onAction(ProfitabilityAction.Retry)
        assertNull(controller.state.comparison)
    }
}
