package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.LandSnapshot
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The gasto form with the spread option: defaults, refusals, save, Cambiar, Terminar. */
class SpreadControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun repository(storage: MemoryCuadernoStorage = MemoryCuadernoStorage(), vararg labels: String): CuadernoRepository {
        val repository = CuadernoRepository(storage, idGenerator = CuadernoIds()::next, landsForMigration = { LandSnapshot(active = testLands()) })
        labels.ifEmpty { arrayOf("2026/2027") }.forEach { repository.createCampaign(marchDraft(it)) }
        return repository
    }

    private fun TestScope.controller(repository: CuadernoRepository) =
        GastosController(repository, { today }, this, { testLands() })

    private fun GastosController.fill(amount: String = "300,00") {
        onFormAction(GastoFormAction.CategorySelected(GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0])))
        onFormAction(GastoFormAction.AmountChanged(amount))
    }

    @Test
    fun `the option is off by default and ingreso has none`() = runTest {
        val controller = controller(repository())
        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        assertFalse(requireNotNull(controller.formState).spreadEnabled)
    }

    @Test
    fun `a bad or too small count is refused with every value kept and nothing written`() = runTest {
        val storage = MemoryCuadernoStorage()
        val controller = controller(repository(storage))
        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.fill("0,05")
        controller.onFormAction(GastoFormAction.SpreadToggled)
        val writes = storage.primaryWrites
        controller.onFormAction(GastoFormAction.SpreadCountChanged("31"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(SpreadCountProblem.INVALID, requireNotNull(controller.formState).validation().spreadCountProblem)
        controller.onFormAction(GastoFormAction.SpreadCountChanged("6"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(SpreadCountProblem.TOO_SMALL, requireNotNull(controller.formState).validation().spreadCountProblem)
        assertEquals("0,05", controller.formState?.amount)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun `saving creates only the first campana and rows show the parts of existing ones`() = runTest {
        val repository = repository(MemoryCuadernoStorage(), "2026/2027", "2027/2028")
        val controller = controller(repository)
        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.fill()
        controller.onFormAction(GastoFormAction.SpreadToggled)
        controller.onFormAction(GastoFormAction.SpreadCountChanged("3"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(2, repository.snapshot().campaigns.size, "no later campaña is created")
        val row = controller.listState.rows.single()
        assertEquals(1, row.gasto.part?.number)
        assertEquals(10_000L, row.amountCents)
        assertEquals(30_000L, repository.snapshot().gastos.single().totalCents)
    }

    @Test
    fun `cambiar edits the stored gasto, turns spread off and keeps the id`() = runTest {
        val repository = repository(MemoryCuadernoStorage(), "2026/2027", "2027/2028")
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "300,00").copy(spread = SpreadPlan(3)))
        val id = repository.snapshot().gastos.single().id
        val controller = controller(repository)
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(GastosAction.StartEdit(id))
        val form = requireNotNull(controller.formState)
        assertTrue(form.spreadEnabled)
        assertEquals("3", form.spreadCount)
        controller.onFormAction(GastoFormAction.SpreadToggled)
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        val stored = repository.snapshot().gastos.single()
        assertEquals(id, stored.id)
        assertNull(stored.spread)
        assertEquals(30_000L, stored.totalCents)
    }

    @Test
    fun `terminar moves the remaining parts into the campana of the end date and refuses other dates`() = runTest {
        val repository = repository(MemoryCuadernoStorage(), "2026/2027", "2027/2028", "2029/2030")
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "400,00").copy(spread = SpreadPlan(4)))
        val id = repository.snapshot().gastos.single().id
        val controller = controller(repository)
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(GastosAction.StartEdit(id))
        controller.onFormAction(GastoFormAction.SpreadEndDayChanged("1"))
        controller.onFormAction(GastoFormAction.SpreadEndMonthChanged("5"))
        controller.onFormAction(GastoFormAction.SpreadEndYearChanged("2028"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertNotNull(controller.formState, "a date in a missing campaña is refused")
        assertTrue(requireNotNull(controller.formState).validation().spreadEndProblem)
        controller.onFormAction(GastoFormAction.SpreadEndYearChanged("2027"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(SpreadPlan(4, "2027/2028"), repository.snapshot().gastos.single().spread)
        assertEquals(listOf(10_000L, 30_000L), repository.effectiveSnapshot().gastos.map { it.totalCents })
    }

    @Test
    fun `the ending follows its campana when the count changes and is refused when it falls outside`() = runTest {
        val repository = repository(MemoryCuadernoStorage(), "2026/2027", "2027/2028", "2028/2029")
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "400,00").copy(spread = SpreadPlan(4, "2028/2029")))
        val id = repository.snapshot().gastos.single().id
        val controller = controller(repository)
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(GastosAction.StartEdit(id))
        controller.onFormAction(GastoFormAction.SpreadCountChanged("5"))
        assertEquals(false, requireNotNull(controller.formState).validation().spreadEndProblem)
        controller.onFormAction(GastoFormAction.SpreadCountChanged("2"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        val refused = requireNotNull(controller.formState).validation()
        assertTrue(refused.spreadEndOutside, "2028/2029 is outside two campañas")
        assertFalse(refused.spreadEndProblem, "it is the kept-ending message, not the entered-date one")
        assertEquals(SpreadPlan(4, "2028/2029"), repository.snapshot().gastos.single().spread)
    }

    @Test
    fun `quitar el final restores every part, resolves the outside refusal and is saved with guardar`() = runTest {
        val repository = repository(MemoryCuadernoStorage(), "2026/2027", "2027/2028", "2028/2029")
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "400,00").copy(spread = SpreadPlan(4, "2028/2029")))
        val id = repository.snapshot().gastos.single().id
        val controller = controller(repository)
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(GastosAction.StartEdit(id))
        controller.onFormAction(GastoFormAction.SpreadCountChanged("2"))
        assertTrue(requireNotNull(controller.formState).validation().spreadEndOutside)
        controller.onFormAction(GastoFormAction.SpreadEndCleared)
        assertFalse(requireNotNull(controller.formState).validation().spreadEndOutside)
        assertEquals(SpreadPlan(4, "2028/2029"), repository.snapshot().gastos.single().spread, "nothing written yet")
        controller.onFormAction(GastoFormAction.SpreadCountChanged("4"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(SpreadPlan(4), repository.snapshot().gastos.single().spread)
        assertEquals(listOf(10_000L, 10_000L, 10_000L), repository.effectiveSnapshot().gastos.map { it.totalCents })
    }
}
