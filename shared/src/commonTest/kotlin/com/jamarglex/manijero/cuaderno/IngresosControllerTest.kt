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
 * The money controller over the in-memory store: one land's amounts of the viewed campaña, newest
 * first, the total from `landTotals`, one write per confirmed action, and the rule that money and
 * deliveries never change each other.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IngresosControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun TestScope.controller(
        repository: CuadernoRepository,
        onSaved: () -> Unit = {},
    ): IngresosController = IngresosController(
        repository = repository,
        landsProvider = { testLands() },
        clock = { today },
        scope = this,
        onSaved = onSaved,
    )

    private fun form(state: IngresosController): IngresoFormState = requireNotNull(state.formState)

    @Test
    fun ingresos_on_the_same_date_list_the_most_recently_entered_first_and_an_edit_keeps_its_place() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        listOf("1,00", "2,00", "3,00").forEach { repository.createIngreso(ingresoDraft(campaignId, amount = it)) }
        repository.createIngreso(
            IngresoDraft(campaignId, "land-1", CuadernoDate(2027, 2, 3), "venta_aceituna", "4,00"),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(listOf(400L, 300L, 200L, 100L), controller.listState.rows.map { it.amountCents })

        val oldest = repository.snapshot().ingresos.first()
        repository.updateIngreso(oldest.id, ingresoDraft(campaignId, amount = "9,00"))
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(listOf(400L, 300L, 200L, 900L), controller.listState.rows.map { it.amountCents })
    }

    @Test
    fun opening_reads_one_lands_viewed_campaign_newest_first_without_writing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        val currentId = repository.campaignId()
        repository.createCampaign(marchDraft("2025/2026"))
        val previousId = repository.campaignId("2025/2026")
        repository.createIngreso(ingresoDraft(currentId, amount = "500,00"))
        repository.createIngreso(
            IngresoDraft(currentId, "land-1", CuadernoDate(2027, 2, 3), "venta_aceituna", "1200,00"),
        )
        repository.createIngreso(ingresoDraft(currentId, landId = "land-2", amount = "7,00"))
        repository.createIngreso(ingresoDraft(previousId, amount = "9,00"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertEquals(
            listOf(CuadernoDate(2027, 2, 3), CuadernoDate(2027, 1, 20)),
            controller.listState.rows.map { it.ingreso.date },
        )
        assertEquals(170_000L, controller.listState.ingresosCents)
        assertEquals(IngresosApiState.READY, controller.listState.apiState)
        assertEquals(writes, storage.primaryWrites, "opening reads only")
    }

    @Test
    fun aCampaignWithoutMoneyShowsNoTotalAndNeverZero() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertTrue(controller.listState.rows.isEmpty())
        assertNull(controller.listState.ingresosCents)
    }

    @Test
    fun savingOneAmountWritesOnlyThatAmount() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        var saved = 0
        val controller = controller(repository) { saved++ }

        controller.open("land-1", "El Llano")
        controller.onAction(IngresosAction.StartAdd)
        controller.onFormAction(IngresoFormAction.DayChanged("20"))
        controller.onFormAction(IngresoFormAction.MonthChanged("1"))
        controller.onFormAction(IngresoFormAction.YearChanged("2027"))
        controller.onFormAction(IngresoFormAction.AmountChanged("500"))
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().ingresos.single()
        assertEquals(50_000L, stored.amountCents)
        assertEquals(campaignId, stored.campaignId)
        assertEquals(CuadernoDate(2027, 1, 20), stored.date)
        assertEquals(IngresosNotice.SAVED, controller.listState.notice)
        assertEquals(1, saved)
        assertNull(controller.formState)
        assertEquals(50_000L, controller.listState.ingresosCents)
    }

    @Test
    fun aBlankAmountIsRefusedAndWritesNothing() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val before = repository.snapshot()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(IngresosAction.StartAdd)
        controller.onFormAction(IngresoFormAction.DayChanged("20"))
        controller.onFormAction(IngresoFormAction.MonthChanged("1"))
        controller.onFormAction(IngresoFormAction.YearChanged("2027"))
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()

        assertEquals(before, repository.snapshot())
        assertTrue(form(controller).showProblems)
        assertNull(form(controller).validation().amountCents)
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
        controller.onAction(IngresosAction.StartAdd)
        controller.onFormAction(IngresoFormAction.DayChanged("20"))
        controller.onFormAction(IngresoFormAction.MonthChanged("1"))
        controller.onFormAction(IngresoFormAction.YearChanged("2027"))
        controller.onFormAction(IngresoFormAction.AmountChanged("500"))
        storage.refusePrimaryWrite = true
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()

        assertNotNull(controller.formState)
        assertTrue(form(controller).storageFailed)
        assertNull(controller.listState.notice)
        assertEquals(before, repository.snapshot())
    }

    @Test
    fun editingKeepsTheSameIdAndRecomputesTheTotal() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createIngreso(ingresoDraft(campaignId, amount = "500,00"))
        val edited = repository.snapshot().ingresos.single()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(IngresosAction.StartEdit(edited.id))
        assertEquals("500,00", form(controller).amount)
        controller.onFormAction(IngresoFormAction.AmountChanged("750,25"))
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().ingresos.single()
        assertEquals(edited.id, stored.id)
        assertEquals(75_025L, stored.amountCents)
        assertEquals(IngresosNotice.CHANGED, controller.listState.notice)
        assertEquals(75_025L, controller.listState.ingresosCents)
    }

    @Test
    fun deletingAsksFirstAndWritesNothingUntilItIsConfirmed() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createIngreso(ingresoDraft(repository.campaignId()))
        val ingresoId = repository.snapshot().ingresos.single().id
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(IngresosAction.AskDelete(ingresoId))
        assertEquals(ingresoId, controller.listState.deleteId)
        assertEquals(writes, storage.primaryWrites, "opening the question writes nothing")

        controller.onAction(IngresosAction.CancelDelete)
        assertNull(controller.listState.deleteId)
        assertEquals(writes, storage.primaryWrites)

        controller.onAction(IngresosAction.AskDelete(ingresoId))
        controller.onAction(IngresosAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(repository.snapshot().ingresos.isEmpty())
        assertEquals(IngresosNotice.REMOVED, controller.listState.notice)
        assertNull(controller.listState.ingresosCents)
        assertNull(controller.listState.deleteId)
    }

    @Test
    fun aRefusedDeleteKeepsTheRowAndNamesTheFailure() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createIngreso(ingresoDraft(repository.campaignId()))
        val ingresoId = repository.snapshot().ingresos.single().id
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(IngresosAction.AskDelete(ingresoId))
        storage.refusePrimaryWrite = true
        controller.onAction(IngresosAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(controller.listState.deleteFailed)
        assertEquals(ingresoId, controller.listState.deleteId)
        assertEquals(1, controller.listState.rows.size)
        assertEquals(ingresoId, repository.snapshot().ingresos.single().id)
        assertNull(controller.listState.notice)
    }

    @Test
    fun moneyAndDeliveriesNeverChangeEachOther() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createEntrega(entregaDraft(campaignId, rendimiento = "21,5"))
        repository.createIngreso(ingresoDraft(campaignId, amount = "500,00"))
        val entregaBefore = repository.snapshot().entregas.single()
        val ingresoBefore = repository.snapshot().ingresos.single()
        val entregas = EntregasController(repository, clock = { today }, scope = this)
        val ingresos = controller(repository)

        entregas.open("land-1", "El Llano")
        ingresos.open("land-1", "El Llano")
        entregas.onAction(EntregasAction.StartEdit(entregaBefore.id))
        entregas.onFormAction(EntregaFormAction.WeightChanged("2222"))
        entregas.onFormAction(EntregaFormAction.Save)
        advanceUntilIdle()

        assertEquals(ingresoBefore, repository.snapshot().ingresos.single())
        assertEquals(50_000L, ingresos.listState.ingresosCents, "a delivery never moves the money")

        ingresos.onAction(IngresosAction.StartAdd)
        ingresos.onFormAction(IngresoFormAction.DayChanged("2"))
        ingresos.onFormAction(IngresoFormAction.MonthChanged("2"))
        ingresos.onFormAction(IngresoFormAction.YearChanged("2027"))
        ingresos.onFormAction(IngresoFormAction.AmountChanged("300"))
        ingresos.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()

        assertEquals(1, repository.snapshot().entregas.size)
        assertEquals(
            entregaBefore.copy(weightGrams = 2_222_000),
            repository.snapshot().entregas.single(),
            "money never changes a delivery",
        )
    }

    @Test
    fun anUnreadableStoreIsNamedAndRetryReadsAgain() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft("2026/2027"))
        repository.createIngreso(ingresoDraft(repository.campaignId()))
        storage.refuseMarkerReadAfter = 0
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(IngresosApiState.UNREADABLE, controller.listState.apiState)
        assertTrue(controller.listState.rows.isEmpty())
        assertNull(controller.listState.ingresosCents)

        storage.refuseMarkerReadAfter = null
        controller.onAction(IngresosAction.Retry)
        advanceUntilIdle()

        assertEquals(IngresosApiState.READY, controller.listState.apiState)
        assertEquals(1, controller.listState.rows.size)
        assertEquals(50_000L, controller.listState.ingresosCents)
    }

    @Test
    fun theCategoryIsSavedKeptOnEditAndRefusedWhenBlank() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(IngresosAction.StartAdd)
        controller.onFormAction(IngresoFormAction.DayChanged("20"))
        controller.onFormAction(IngresoFormAction.MonthChanged("1"))
        controller.onFormAction(IngresoFormAction.YearChanged("2027"))
        controller.onFormAction(IngresoFormAction.AmountChanged("500"))
        controller.onFormAction(IngresoFormAction.CategorySelected(""))
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()
        assertTrue(repository.snapshot().ingresos.isEmpty())
        assertTrue(form(controller).showProblems)

        controller.onFormAction(IngresoFormAction.CategorySelected("venta_aceite"))
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()
        val stored = repository.snapshot().ingresos.single()
        assertEquals("venta_aceite", stored.categoryId)

        controller.onAction(IngresosAction.StartEdit(stored.id))
        assertEquals("venta_aceite", form(controller).category)
        controller.onFormAction(IngresoFormAction.AmountChanged("600"))
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()
        val edited = repository.snapshot().ingresos.single()
        assertEquals("venta_aceite", edited.categoryId)
        assertEquals(60_000L, edited.amountCents)
        assertEquals(60_000L, controller.listState.ingresosCents, "the total adds the same amounts")
    }
}
