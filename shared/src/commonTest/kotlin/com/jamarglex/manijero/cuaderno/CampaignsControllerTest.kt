package com.jamarglex.manijero.cuaderno

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class CampaignsControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun TestScope.controller(repository: CuadernoRepository): CampaignsController =
        CampaignsController(repository = repository, clock = { today }, scope = this)

    private fun repository(storage: MemoryCuadernoStorage = MemoryCuadernoStorage()) =
        testCuadernoRepository(storage)

    private fun campaignDraft(label: String): CampaignDraft {
        val years = requireNotNull(CampaignLabel.parse(label))
        return CampaignDraft(label = label, start = years.defaultStart, end = years.defaultEnd)
    }

    @Test
    fun opening_reads_the_list_and_creates_nothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        val controller = controller(repository)

        controller.open()
        advanceUntilIdle()

        assertEquals(CampaignsApiState.READY, controller.state.apiState)
        assertEquals(today, controller.state.today)
        assertEquals(emptyList(), controller.state.campaigns)
        assertNull(storage.primary, "opening an empty cuaderno never creates the advised campaña")
        assertEquals(0, storage.primaryWrites)
        assertEquals(0, storage.copyWrites)
        assertEquals(emptyList(), storage.copies)
    }

    @Test
    fun an_unreadable_store_is_named_and_nothing_is_written() = runTest {
        val storage = MemoryCuadernoStorage()
        storage.refuseMarkerReadAfter = 0
        val controller = controller(repository(storage))

        controller.open()
        advanceUntilIdle()

        assertEquals(CampaignsApiState.UNREADABLE, controller.state.apiState)
        assertEquals(emptyList(), controller.state.campaigns)
        assertEquals(0, storage.primaryWrites)
    }

    @Test
    fun opening_the_editor_and_cancelling_never_write() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val id = repository.campaignId()
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open()
        controller.onAction(CampaignsAction.StartEdit(id))
        assertEquals("1", controller.state.startDay)
        controller.onAction(CampaignsAction.CancelEdit)
        advanceUntilIdle()

        assertNull(controller.state.editingId)
        assertEquals(before, storage.primary)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun saving_a_fitting_range_updates_dates_and_leaves_every_record_where_it_is() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val id = repository.campaignId()
        repository.createGasto(gastoDraft(id, amount = "10,00"))
        repository.createGasto(
            GastoDraft(id, CuadernoDate(2026, 4, 3), "abonos", landId = "land-1", amount = "20,00"),
        )
        repository.createEntrega(
            EntregaDraft(id, "land-1", CuadernoDate(2027, 2, 28), "900", EntregaOrigin.VUELO),
        )
        val recordsBefore = repository.snapshot()
        val controller = controller(repository)

        controller.open()
        controller.onAction(CampaignsAction.StartEdit(id))
        controller.onAction(CampaignsAction.EndYearChanged("2026"))
        controller.onAction(CampaignsAction.EndMonthChanged("12"))
        controller.onAction(CampaignsAction.EndDayChanged("31"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        val saved = repository.snapshot()
        val campaign = saved.campaigns.single()
        assertEquals(CuadernoDate(2026, 12, 31), campaign.end)
        assertEquals(true, campaign.datesAdjusted)
        assertEquals(recordsBefore.gastos, saved.gastos, "no gasto is re-dated or moved")
        assertEquals(recordsBefore.entregas, saved.entregas, "no entrega is re-dated or moved")
        assertEquals(recordsBefore.ingresos, saved.ingresos)
        assertEquals(CampaignsNotice.SAVED, controller.state.notice)
        assertNull(controller.state.editingId)
        assertEquals("", controller.state.endDay)
        assertEquals(1, controller.state.outsideRecords[id], "the entrega on 28/2/2027 is outside")
        assertEquals(controller.state.campaigns.single(), campaign)
    }

    @Test
    fun an_impossible_or_incomplete_day_keeps_the_editor_open_and_writes_nothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val id = repository.campaignId()
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open()
        controller.onAction(CampaignsAction.StartEdit(id))
        controller.onAction(CampaignsAction.StartDayChanged("31"))
        controller.onAction(CampaignsAction.StartMonthChanged("2"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignDateProblem.IMPOSSIBLE, controller.state.startProblem)
        assertEquals(id, controller.state.editingId)
        assertNull(controller.state.notice)
        assertEquals(before, storage.primary)
        assertEquals(writes, storage.primaryWrites)

        controller.onAction(CampaignsAction.StartDayChanged(""))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignDateProblem.INCOMPLETE, controller.state.startProblem, "the blank field is reported")
        assertEquals(id, controller.state.editingId)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun a_range_that_ends_before_it_starts_is_refused_without_a_write() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val id = repository.campaignId()
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open()
        controller.onAction(CampaignsAction.StartEdit(id))
        controller.onAction(CampaignsAction.EndYearChanged("2026"))
        controller.onAction(CampaignsAction.EndMonthChanged("1"))
        controller.onAction(CampaignsAction.EndDayChanged("1"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignRangeError.Order, controller.state.rangeError)
        assertEquals(id, controller.state.editingId)
        assertNull(controller.state.notice)
        assertEquals(before, storage.primary)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun an_overlapping_range_names_the_other_campaign_and_writes_nothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createCampaign(campaignDraft("2027/2028"))
        val id = repository.campaignId("2026/2027")
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open()
        controller.onAction(CampaignsAction.StartEdit(id))
        controller.onAction(CampaignsAction.EndMonthChanged("3"))
        controller.onAction(CampaignsAction.EndDayChanged("15"))
        controller.onAction(CampaignsAction.EndYearChanged("2027"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignRangeError.Overlap("2027/2028"), controller.state.rangeError)
        assertEquals(id, controller.state.editingId)
        assertEquals("15", controller.state.endDay, "the typed values stay")
        assertEquals(before, storage.primary, "the store is unchanged byte for byte")
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun a_refused_write_keeps_the_editor_open_and_never_reads_as_saved() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val id = repository.campaignId()
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open()
        controller.onAction(CampaignsAction.StartEdit(id))
        controller.onAction(CampaignsAction.EndDayChanged("15"))
        storage.refusePrimaryWrite = true
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignsNotice.SAVE_FAILED, controller.state.notice)
        assertEquals(id, controller.state.editingId)
        assertEquals("15", controller.state.endDay)
        assertEquals(before, storage.primary)
        assertEquals(writes, storage.primaryWrites)
        assertEquals(CuadernoDate(2027, 2, 28), repository.snapshot().campaigns.single().end)
    }

    @Test
    fun retrying_after_failure_reads_again_without_writing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        storage.refuseMarkerReadAfter = 0
        val controller = controller(repository)

        controller.open()
        assertEquals(CampaignsApiState.UNREADABLE, controller.state.apiState)

        storage.refuseMarkerReadAfter = null
        controller.onAction(CampaignsAction.Retry)
        advanceUntilIdle()

        assertEquals(CampaignsApiState.READY, controller.state.apiState)
        assertEquals(1, controller.state.campaigns.size)
        assertEquals(1, storage.primaryWrites, "only the seed campaign wrote")
    }

    private fun TestScope.openedAdd(repository: CuadernoRepository): CampaignsController {
        val controller = controller(repository)
        controller.open()
        controller.onAction(CampaignsAction.StartAdd)
        return controller
    }

    @Test
    fun opening_the_add_form_and_changing_fields_write_nothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = openedAdd(repository)

        assertEquals("2027", controller.state.newYear)
        controller.onAction(CampaignsAction.NewYearChanged("2024"))
        controller.onAction(CampaignsAction.EndDayChanged("10"))
        controller.onAction(CampaignsAction.CancelEdit)
        advanceUntilIdle()

        assertEquals(false, controller.state.adding)
        assertEquals(before, storage.primary)
        assertEquals(writes, storage.primaryWrites)
        assertEquals(1, repository.snapshot().campaigns.size)
    }

    @Test
    fun saving_a_past_and_a_future_label_stores_one_campaign_each() = runTest {
        val repository = repository()
        repository.createCampaign(campaignDraft("2026/2027"))
        val controller = openedAdd(repository)

        controller.onAction(CampaignsAction.NewYearChanged("2024"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignsNotice.ADDED, controller.state.notice)
        assertEquals(false, controller.state.adding)
        assertEquals(2, repository.snapshot().campaigns.size)
        val past = repository.snapshot().campaigns.single { it.label == "2024/2025" }
        assertEquals(CuadernoDate(2024, 3, 1), past.start)
        assertEquals(CuadernoDate(2025, 2, 28), past.end)

        controller.onAction(CampaignsAction.StartAdd)
        assertEquals("2027", controller.state.newYear)
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()
        assertEquals(listOf("2024/2025", "2026/2027", "2027/2028"), repository.snapshot().campaigns.map { it.label }.sorted())
    }

    @Test
    fun the_first_campaign_of_an_empty_store_and_adjusted_dates_are_stored_as_typed() = runTest {
        val repository = repository()
        val controller = openedAdd(repository)
        assertEquals("2026", controller.state.newYear)

        controller.onAction(CampaignsAction.EndMonthChanged("6"))
        controller.onAction(CampaignsAction.EndDayChanged("30"))
        controller.onAction(CampaignsAction.EndYearChanged("2027"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        val saved = repository.snapshot().campaigns.single()
        assertEquals("2026/2027", saved.label)
        assertEquals(CuadernoDate(2027, 6, 30), saved.end)
        assertEquals(true, saved.datesAdjusted)
    }

    @Test
    fun a_stored_label_is_refused_keeping_every_typed_value() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val writes = storage.primaryWrites
        val controller = openedAdd(repository)
        controller.onAction(CampaignsAction.NewYearChanged("2026"))
        controller.onAction(CampaignsAction.EndDayChanged("10"))

        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(NewCampaignLabelProblem.TAKEN, controller.state.labelProblem)
        assertEquals(true, controller.state.adding)
        assertEquals("10", controller.state.endDay)
        assertNull(controller.state.notice)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun overlap_names_the_other_campaign_and_adjacent_ranges_are_allowed() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val writes = storage.primaryWrites
        val controller = openedAdd(repository)
        controller.onAction(CampaignsAction.NewYearChanged("2025"))
        controller.onAction(CampaignsAction.EndYearChanged("2026"))
        controller.onAction(CampaignsAction.EndMonthChanged("3"))
        controller.onAction(CampaignsAction.EndDayChanged("1"))

        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()
        assertEquals(CampaignRangeError.Overlap("2026/2027"), controller.state.rangeError)
        assertEquals(writes, storage.primaryWrites)

        controller.onAction(CampaignsAction.EndDayChanged("28"))
        controller.onAction(CampaignsAction.EndMonthChanged("2"))
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()
        assertEquals(CampaignsNotice.ADDED, controller.state.notice)
        assertEquals(2, repository.snapshot().campaigns.size)
    }

    @Test
    fun field_and_order_refusals_write_nothing_and_can_show_with_a_label_problem() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val writes = storage.primaryWrites
        val controller = openedAdd(repository)

        controller.onAction(CampaignsAction.StartDayChanged("31"))
        controller.onAction(CampaignsAction.StartMonthChanged("2"))
        controller.onAction(CampaignsAction.Save)
        assertEquals(CampaignDateProblem.IMPOSSIBLE, controller.state.startProblem)

        controller.onAction(CampaignsAction.StartDayChanged(""))
        controller.onAction(CampaignsAction.Save)
        assertEquals(CampaignDateProblem.INCOMPLETE, controller.state.startProblem)

        controller.onAction(CampaignsAction.StartDayChanged("1"))
        controller.onAction(CampaignsAction.StartMonthChanged("3"))
        controller.onAction(CampaignsAction.EndYearChanged("2027"))
        controller.onAction(CampaignsAction.EndMonthChanged("3"))
        controller.onAction(CampaignsAction.EndDayChanged("1"))
        controller.onAction(CampaignsAction.NewYearChanged("20"))
        controller.onAction(CampaignsAction.Save)
        assertEquals(NewCampaignLabelProblem.YEAR, controller.state.labelProblem)
        assertEquals(true, controller.state.adding)

        controller.onAction(CampaignsAction.NewYearChanged("2027"))
        controller.onAction(CampaignsAction.StartYearChanged("2027"))
        controller.onAction(CampaignsAction.EndYearChanged("2027"))
        controller.onAction(CampaignsAction.EndDayChanged("28"))
        controller.onAction(CampaignsAction.Save)
        assertEquals(CampaignRangeError.Order, controller.state.rangeError)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun a_failed_write_keeps_the_form_and_a_retry_creates_exactly_one() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = repository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val writes = storage.primaryWrites
        val controller = openedAdd(repository)
        controller.onAction(CampaignsAction.EndDayChanged("27"))
        storage.refusePrimaryWrite = true

        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()

        assertEquals(CampaignsNotice.ADD_FAILED, controller.state.notice)
        assertEquals(true, controller.state.adding)
        assertEquals("27", controller.state.endDay)
        assertEquals(writes, storage.primaryWrites)
        assertEquals(1, repository.snapshot().campaigns.size)

        storage.refusePrimaryWrite = false
        controller.onAction(CampaignsAction.Save)
        advanceUntilIdle()
        assertEquals(CampaignsNotice.ADDED, controller.state.notice)
        assertEquals(2, repository.snapshot().campaigns.size)
    }

    @Test
    fun an_unreadable_store_offers_no_add_form() = runTest {
        val storage = MemoryCuadernoStorage()
        storage.refuseMarkerReadAfter = 0
        val controller = controller(repository(storage))

        controller.open()
        controller.onAction(CampaignsAction.StartAdd)

        assertEquals(false, controller.state.adding)
    }
}
