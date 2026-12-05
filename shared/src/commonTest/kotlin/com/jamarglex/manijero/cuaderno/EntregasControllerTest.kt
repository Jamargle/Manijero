package com.jamarglex.manijero.cuaderno

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The delivery controller over the in-memory store: what a read shows, the kilos and the honest
 * litres total, the pending completion path, one write per confirmed action, and every refusal,
 * with the injected day 29/11/2026 and no clock read.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EntregasControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun TestScope.controller(
        repository: CuadernoRepository,
        onSaved: () -> Unit = {},
    ): EntregasController = EntregasController(
        repository = repository,
        clock = { today },
        scope = this,
        onSaved = onSaved,
    )

    private fun form(state: EntregasController): EntregaFormState = requireNotNull(state.formState)

    @Test
    fun opening_reads_one_lands_viewed_campaign_newest_first_without_writing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val currentId = repository.campaignId()
        repository.createCampaign(marchDraft("2025/2026"))
        val previousId = repository.campaignId("2025/2026")
        repository.createEntrega(entregaDraft(currentId, weightKilos = "1000", rendimiento = "21,5"))
        repository.createEntrega(
            EntregaDraft(currentId, "land-1", CuadernoDate(2026, 12, 9), "2000", EntregaOrigin.SUELO),
        )
        repository.createEntrega(entregaDraft(currentId, landId = "land-2", weightKilos = "5"))
        repository.createEntrega(entregaDraft(previousId, weightKilos = "7"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertEquals(
            listOf(CuadernoDate(2026, 12, 9), CuadernoDate(2026, 12, 3)),
            controller.listState.rows.map { it.date },
        )
        assertEquals(3_000_000L, controller.listState.kgTotalGrams)
        assertEquals(2_150L, controller.listState.litresTenthsOfKnown, "only the known prueba is summed")
        assertEquals(1, controller.listState.pendingPruebas)
        assertEquals(
            controller.listState.rows.first { it.rendimientoTenths == null }.id,
            controller.listState.oldestPendingId,
            "the earliest pending delivery is the completion target",
        )
        assertNotNull(controller.listState.oldestPending)
        assertEquals(EntregasApiState.READY, controller.listState.apiState)
        assertEquals(writes, storage.primaryWrites, "opening reads only")
    }

    @Test
    fun entregas_on_the_same_date_list_the_most_recently_entered_first_and_an_edit_keeps_its_place() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        listOf("100", "200", "300").forEach { repository.createEntrega(entregaDraft(campaignId, weightKilos = it)) }
        repository.createEntrega(
            EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 20), "400", EntregaOrigin.SUELO),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(listOf(400_000L, 300_000L, 200_000L, 100_000L), controller.listState.rows.map { it.weightGrams })

        val oldest = repository.snapshot().entregas.first()
        repository.updateEntrega(oldest.id, entregaDraft(campaignId, weightKilos = "900"))
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(listOf(400_000L, 300_000L, 200_000L, 900_000L), controller.listState.rows.map { it.weightGrams })
    }

    @Test
    fun aCampaignWithoutEntregasShowsNoTotals() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertTrue(controller.listState.rows.isEmpty())
        assertNull(controller.listState.kgTotalGrams)
        assertNull(controller.listState.litresTenthsOfKnown)
        assertEquals(0, controller.listState.pendingPruebas)
        assertNull(controller.listState.oldestPending)
    }

    @Test
    fun selectingAnotherCampaignRerendersThatCampaignWithoutWriting() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val currentId = repository.campaignId()
        repository.createCampaign(marchDraft("2025/2026"))
        val previousId = repository.campaignId("2025/2026")
        repository.createEntrega(entregaDraft(currentId, weightKilos = "1000"))
        repository.createEntrega(entregaDraft(previousId, weightKilos = "2000"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        val previous = requireNotNull(controller.listState.campaigns.firstOrNull { it.id == previousId })
        controller.onAction(EntregasAction.SelectCampaign(CampaignChoice.Stored(previous)))
        advanceUntilIdle()

        assertEquals(CampaignChoice.Stored(previous), controller.listState.selected)
        assertEquals(2_000_000L, controller.listState.kgTotalGrams)
        assertEquals(1, controller.listState.rows.size)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun savingWithoutAPruebaStoresItPendingAndNeverZero() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        var saved = 0
        val controller = controller(repository) { saved++ }

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartAdd)
        controller.onFormAction(EntregaFormAction.DayChanged("3"))
        controller.onFormAction(EntregaFormAction.MonthChanged("12"))
        controller.onFormAction(EntregaFormAction.YearChanged("2026"))
        controller.onFormAction(EntregaFormAction.OriginSelected(EntregaOrigin.VUELO))
        controller.onFormAction(EntregaFormAction.WeightChanged("1234,5"))
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().entregas.single()
        assertNull(stored.rendimientoTenths)
        assertNull(stored.litresTenths, "a pending prueba never reads as 0 l")
        assertEquals(1_234_500L, stored.weightGrams)
        assertEquals(campaignId, stored.campaignId)
        assertEquals(EntregasNotice.SAVED, controller.listState.notice)
        assertEquals(1, saved)
        assertNull(controller.formState)
        assertEquals(1_234_500L, controller.listState.kgTotalGrams)
        assertNull(controller.listState.litresTenthsOfKnown)
        assertEquals(1, controller.listState.pendingPruebas)
        assertEquals(stored.id, controller.listState.oldestPendingId)
    }

    @Test
    fun savingWithAPruebaStoresTheLitresAndClearsThePendingCount() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartAdd)
        controller.onFormAction(EntregaFormAction.DayChanged("3"))
        controller.onFormAction(EntregaFormAction.MonthChanged("12"))
        controller.onFormAction(EntregaFormAction.YearChanged("2026"))
        controller.onFormAction(EntregaFormAction.OriginSelected(EntregaOrigin.SUELO))
        controller.onFormAction(EntregaFormAction.WeightChanged("1234,5"))
        controller.onFormAction(EntregaFormAction.PruebaChanged("21,5"))
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        assertEquals(215L, repository.snapshot().entregas.single().rendimientoTenths)
        assertEquals(2_654L, controller.listState.litresTenthsOfKnown)
        assertEquals(0, controller.listState.pendingPruebas)
        assertNull(controller.listState.oldestPendingId)
    }

    @Test
    fun completingTheOldestPendingPruebaIsOneActionAndLeavesTheRestPending() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createEntrega(
            EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 9), "2000", EntregaOrigin.SUELO),
        )
        repository.createEntrega(
            EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 3), "1000", EntregaOrigin.VUELO),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(EntregasAction.StartOldestPending)

        val form = form(controller)
        assertEquals("3", form.day)
        assertEquals(EntregaOrigin.VUELO, form.origin)
        assertEquals("1000", form.weight)
        assertEquals("", form.prueba)

        controller.onFormAction(EntregaFormAction.PruebaChanged("20"))
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        assertEquals(EntregasNotice.CHANGED, controller.listState.notice)
        assertEquals(1, controller.listState.pendingPruebas)
        assertEquals(2_000L, controller.listState.litresTenthsOfKnown)
        assertEquals(3_000_000L, controller.listState.kgTotalGrams)
        assertNotNull(controller.listState.oldestPendingId)
    }

    @Test
    fun editingKeepsTheSameIdAndCanReturnAPruebaToPending() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createEntrega(entregaDraft(campaignId, rendimiento = "21,5"))
        val edited = repository.snapshot().entregas.single()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartEdit(edited.id))
        assertEquals("21,5", form(controller).prueba)
        controller.onFormAction(EntregaFormAction.PruebaChanged(""))
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().entregas.single()
        assertEquals(edited.id, stored.id)
        assertNull(stored.rendimientoTenths, "clearing a wrong cooperative figure is allowed")
        assertEquals(EntregasNotice.CHANGED, controller.listState.notice)
        assertEquals(1, controller.listState.pendingPruebas)
        assertNull(controller.listState.litresTenthsOfKnown)
    }

    @Test
    fun aRefusedSaveWritesNothingAndKeepsEveryTypedValue() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val before = repository.snapshot()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartAdd)
        controller.onFormAction(EntregaFormAction.DayChanged("3"))
        controller.onFormAction(EntregaFormAction.MonthChanged(""))
        controller.onFormAction(EntregaFormAction.WeightChanged("1234,5"))
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        assertEquals(before, repository.snapshot())
        assertTrue(form(controller).showProblems)
        assertEquals("3", form(controller).day)
        assertEquals("1234,5", form(controller).weight)
        assertEquals(RecordDateProblem.INCOMPLETE, form(controller).validation().dateProblem)
        assertNull(controller.listState.notice)
    }

    @Test
    fun aDeviceRefusalNeverReadsAsSaved() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val before = repository.snapshot()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartAdd)
        controller.onFormAction(EntregaFormAction.DayChanged("3"))
        controller.onFormAction(EntregaFormAction.MonthChanged("12"))
        controller.onFormAction(EntregaFormAction.YearChanged("2026"))
        controller.onFormAction(EntregaFormAction.OriginSelected(EntregaOrigin.VUELO))
        controller.onFormAction(EntregaFormAction.WeightChanged("1000"))
        storage.refusePrimaryWrite = true
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        assertNotNull(controller.formState)
        assertTrue(form(controller).storageFailed)
        assertNull(controller.listState.notice)
        assertEquals(before, repository.snapshot())
    }

    @Test
    fun deletingAsksFirstAndWritesNothingUntilItIsConfirmed() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createEntrega(entregaDraft(repository.campaignId()))
        val entregaId = repository.snapshot().entregas.single().id
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.AskDelete(entregaId))
        assertEquals(entregaId, controller.listState.deleteId)
        assertEquals(writes, storage.primaryWrites, "opening the question writes nothing")

        controller.onAction(EntregasAction.CancelDelete)
        assertNull(controller.listState.deleteId)
        assertEquals(writes, storage.primaryWrites)

        controller.onAction(EntregasAction.AskDelete(entregaId))
        controller.onAction(EntregasAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(repository.snapshot().entregas.isEmpty())
        assertEquals(EntregasNotice.REMOVED, controller.listState.notice)
        assertNull(controller.listState.kgTotalGrams)
        assertNull(controller.listState.deleteId)
    }

    @Test
    fun aRefusedDeleteKeepsTheRowAndNamesTheFailure() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createEntrega(entregaDraft(repository.campaignId()))
        val entregaId = repository.snapshot().entregas.single().id
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.AskDelete(entregaId))
        storage.refusePrimaryWrite = true
        controller.onAction(EntregasAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(controller.listState.deleteFailed)
        assertEquals(entregaId, controller.listState.deleteId)
        assertEquals(1, controller.listState.rows.size)
        assertEquals(entregaId, repository.snapshot().entregas.single().id)
        assertNull(controller.listState.notice)
    }

    @Test
    fun aValidSaveCreatesTheCampaignFirstAndThenTheEntrega() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartAdd)
        assertNull(form(controller).selected, "no campaign exists yet, so none is preselected")
        assertNotNull(form(controller).includeNew)
        controller.onFormAction(EntregaFormAction.DayChanged("3"))
        controller.onFormAction(EntregaFormAction.MonthChanged("12"))
        controller.onFormAction(EntregaFormAction.YearChanged("2026"))
        controller.onFormAction(EntregaFormAction.OriginSelected(EntregaOrigin.VUELO))
        controller.onFormAction(EntregaFormAction.WeightChanged("1000"))
        controller.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        val snapshot = repository.snapshot()
        assertEquals("2026/2027", snapshot.campaigns.single().label)
        assertEquals(snapshot.campaigns.single().id, snapshot.entregas.single().campaignId)
        assertEquals(2, storage.primaryWrites, "campaign, then entrega")
        assertEquals(EntregasNotice.SAVED, controller.listState.notice)
    }

    @Test
    fun anUnreadableStoreIsNamedAndRetryReadsAgain() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createEntrega(entregaDraft(repository.campaignId()))
        storage.refuseMarkerReadAfter = 0
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(EntregasApiState.UNREADABLE, controller.listState.apiState)
        assertTrue(controller.listState.rows.isEmpty())

        storage.refuseMarkerReadAfter = null
        controller.onAction(EntregasAction.Retry)
        advanceUntilIdle()

        assertEquals(EntregasApiState.READY, controller.listState.apiState)
        assertEquals(1, controller.listState.rows.size)
    }

    @Test
    fun abandoningTheDraftWritesNothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(EntregasAction.StartAdd)
        controller.onFormAction(EntregaFormAction.WeightChanged("1000"))
        controller.cancelForm()

        assertNull(controller.formState)
        assertEquals(writes, storage.primaryWrites)
    }
}
