package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The read-only all-lands controller over the in-memory store: the card and the detail are one
 * projection of the pure totals, breakdown and general-share helpers, and opening, choosing a
 * campaña, retrying and refreshing write nothing.
 */
class AllLandsControllerTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val llano = land("land-1", "El Llano")
    private val loma = land("land-2", "La Loma")
    private val cerro = land("land-3", "El Cerro")
    private val olivar = land("land-removed", "El Olivar")
    private val vacant = land("land-empty", "La Cañada")

    private fun controller(
        repository: CuadernoRepository,
        onCampaignChosen: (CampaignChoice) -> Unit = {},
    ): AllLandsController = AllLandsController(
        repository = repository,
        clock = { today },
        onCampaignChosen = onCampaignChosen,
    )

    /** Two campaigns; both money sides, one general gasto, a removed land and an orphan land id. */
    private fun populatedStorage(): MemoryCuadernoStorage {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val current = repository.campaignId()
        repository.createCampaign(marchDraft("2025/2026"))
        val previous = repository.campaignId("2025/2026")
        repository.createGasto(gastoDraft(current, landId = llano.id, amount = "900,00"))
        repository.createGasto(gastoDraft(current, landId = loma.id, amount = "700,00"))
        repository.createGasto(gastoDraft(current, landId = null, amount = "100,00"))
        repository.createGasto(gastoDraft(current, landId = olivar.id, amount = "1600,00"))
        repository.createIngreso(ingresoDraft(current, landId = llano.id, amount = "1450,00"))
        repository.createIngreso(ingresoDraft(current, landId = "land-gone", amount = "1300,00"))
        repository.createGasto(gastoDraft(previous, landId = llano.id, amount = "10,00"))
        return storage
    }

    @Test
    fun opening_composes_the_card_and_the_detail_from_the_pure_helpers_and_writes_nothing() {
        val storage = populatedStorage()
        val writes = storage.primaryWrites
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)

        controller.open(listOf(llano, loma, cerro), listOf(olivar, vacant))

        val state = controller.state
        assertEquals(today, state.today)
        assertEquals("2026/2027", state.campaignLabel)
        assertEquals(AllLandsApiState.READY, state.apiState)
        assertEquals(CuadernoTotals(gastosCents = 330_000, ingresosCents = 275_000), state.totals)
        assertEquals(10_000L, state.generalCents)
        assertEquals(
            listOf(
                Triple(BreakdownRowKind.LAND, "land-1", "El Llano"),
                Triple(BreakdownRowKind.LAND, "land-2", "La Loma"),
                Triple(BreakdownRowKind.LAND, "land-3", "El Cerro"),
                Triple(BreakdownRowKind.REMOVED, "land-removed", "El Olivar"),
                Triple(BreakdownRowKind.UNKNOWN, "land-gone", null),
                Triple(BreakdownRowKind.GENERAL, null, null),
            ),
            state.breakdown.map { Triple(it.kind, it.landId, it.landName) },
        )
        val card = requireNotNull(state.cardState)
        assertEquals(state.totals, card.totals)
        assertEquals("2026/2027", card.campaignLabel)
        assertFalse(card.isEmpty)
        assertTrue(
            state.breakdown.none { it.landId == vacant.id },
            "a removed land with no records adds no row",
        )
        assertEquals(writes, storage.primaryWrites, "opening reads only")
    }

    @Test
    fun one_money_side_is_kept_and_the_estimate_stays_absent() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, landId = llano.id, amount = "90,00"))
        val controller = controller(repository)

        controller.open(listOf(llano), emptyList())

        assertEquals(CuadernoTotals(gastosCents = 9_000), controller.state.totals)
        assertNull(controller.state.totals.ingresosCents)
        assertNull(controller.state.totals.rentabilidadCents)
        assertNull(controller.state.generalCents)
        assertEquals(1, controller.state.breakdown.size)
        assertEquals(BreakdownRowKind.LAND, controller.state.breakdown.single().kind)
    }

    @Test
    fun a_campaign_without_apuntes_lists_every_active_land_and_never_a_zero() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val controller = controller(repository)

        controller.open(listOf(llano, loma), emptyList())

        assertEquals(CuadernoTotals(), controller.state.totals)
        assertEquals(listOf(BreakdownRowKind.LAND, BreakdownRowKind.LAND), controller.state.breakdown.map { it.kind })
        assertTrue(controller.state.breakdown.none { it.hasRecords })
        assertTrue(requireNotNull(controller.state.cardState).isEmpty)
    }

    @Test
    fun with_no_stored_campaign_the_card_names_none() {
        val controller = controller(testCuadernoRepository(MemoryCuadernoStorage()))

        controller.open(listOf(llano), emptyList())

        val card = requireNotNull(controller.state.cardState)
        assertNull(card.selected)
        assertNull(card.campaignLabel)
        assertTrue(card.isEmpty)
        assertTrue(controller.state.breakdown.isEmpty())
        assertNull(controller.state.generalCents)
    }

    @Test
    fun an_unreadable_store_hides_the_card_and_a_retry_reads_again() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        storage.refuseMarkerReadAfter = 0
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open(listOf(llano, loma), listOf(olivar))

        assertEquals(AllLandsApiState.UNREADABLE, controller.state.apiState)
        assertNull(controller.state.cardState, "the card never guesses from an unread store")
        assertTrue(controller.state.campaigns.isEmpty())
        assertTrue(controller.state.breakdown.isEmpty())
        assertEquals(writes, storage.primaryWrites)

        storage.refuseMarkerReadAfter = null
        controller.onAction(AllLandsAction.Retry)

        assertEquals(AllLandsApiState.READY, controller.state.apiState)
        assertEquals(CuadernoTotals(gastosCents = 330_000, ingresosCents = 275_000), controller.state.totals)
        assertEquals(2, controller.state.campaigns.size)
    }

    @Test
    fun choosing_a_campaign_re_reads_every_land_and_reports_the_resolved_choice() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val reported = mutableListOf<CampaignChoice>()
        val controller = controller(repository) { reported += it }
        controller.open(listOf(llano, loma), listOf(olivar))
        val writes = storage.primaryWrites
        val previous = repository.snapshot().campaigns.first { it.label == "2025/2026" }

        controller.onAction(AllLandsAction.SelectCampaign(CampaignChoice.Stored(previous)))

        assertEquals(CampaignChoice.Stored(previous), controller.state.selected)
        assertEquals("2025/2026", controller.state.campaignLabel)
        assertEquals(CuadernoTotals(gastosCents = 1_000), controller.state.totals)
        assertNull(controller.state.generalCents)
        assertEquals(
            listOf(BreakdownRowKind.LAND, BreakdownRowKind.LAND),
            controller.state.breakdown.map { it.kind },
        )
        assertEquals(listOf<CampaignChoice>(CampaignChoice.Stored(previous)), reported)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun refresh_rereads_with_the_loaded_lands_so_a_new_general_gasto_counts() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)
        controller.open(listOf(llano, loma, cerro), listOf(olivar, vacant))
        val writes = storage.primaryWrites

        repository.createGasto(gastoDraft(repository.campaignId(), landId = null, amount = "50,00"))
        controller.refresh()

        assertEquals(15_000L, controller.state.generalCents)
        assertEquals(335_000L, controller.state.totals.gastosCents)
        assertEquals(CuadernoTotals(gastosCents = 15_000), controller.state.breakdown.last().totals)
        assertEquals(3, controller.state.breakdown.count { it.kind == BreakdownRowKind.LAND })
        assertEquals(writes + 1, storage.primaryWrites, "the refresh itself writes nothing")
    }

    private fun land(id: String, name: String): Land = Land(
        id = id,
        name = name,
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )

    @Test
    fun the_categories_cover_every_land_and_the_general_gastos_and_reset_when_unreadable() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)
        controller.open(listOf(llano, loma), listOf(olivar))

        assertEquals(
            CategoryTotals(
                gastos = listOf(CategoryTotal("abonos", "Abonos", 330_000L)),
                ingresos = listOf(CategoryTotal("venta_aceituna", "Venta de aceituna", 275_000L)),
            ),
            controller.state.categories,
        )

        storage.refuseMarkerReadAfter = 0
        controller.onAction(AllLandsAction.Retry)
        assertEquals(CategoryTotals(), controller.state.categories)
        assertNull(controller.state.cardState)
    }

    @Test
    fun the_comparison_covers_every_land_and_general_gastos_and_resets_with_the_campaign() {
        val storage = populatedStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)
        controller.open(listOf(llano, loma), listOf(olivar))

        assertEquals(ComparisonMode.SAME_DATE, controller.state.comparison?.mode)
        val writes = storage.primaryWrites
        controller.onAction(AllLandsAction.SelectComparison(ComparisonMode.WHOLE))
        assertEquals(CuadernoTotals(gastosCents = 1_000L), controller.state.comparison?.totals)
        assertEquals(controller.state.cardState?.totals, controller.state.totals, "the card is unchanged")
        assertEquals(writes, storage.primaryWrites)

        val previous = repository.snapshot().campaigns.first { it.label == "2025/2026" }
        controller.onAction(AllLandsAction.SelectCampaign(CampaignChoice.Stored(previous)))
        assertNull(controller.state.comparisonMode)
        assertNull(controller.state.comparison)

        storage.refuseMarkerReadAfter = 0
        controller.onAction(AllLandsAction.Retry)
        assertNull(controller.state.comparison)
    }
}
