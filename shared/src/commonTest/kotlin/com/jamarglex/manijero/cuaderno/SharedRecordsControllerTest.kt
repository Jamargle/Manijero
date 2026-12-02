package com.jamarglex.manijero.cuaderno

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The gasto and dinero recibido controllers with several lands: the default ticks of each entry,
 * saving the previewed shares, editing and deleting the whole record, and every refusal.
 */
class SharedRecordsControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun TestScope.gastos(
        repository: CuadernoRepository,
        lands: () -> List<com.jamarglex.manijero.lands.Land>? = { testLands() },
    ) = GastosController(repository = repository, clock = { today }, scope = this, landsProvider = lands)

    private fun TestScope.ingresos(repository: CuadernoRepository) =
        IngresosController(repository = repository, clock = { today }, scope = this, landsProvider = { testLands() })

    private fun repository(storage: MemoryCuadernoStorage = MemoryCuadernoStorage()): CuadernoRepository =
        testCuadernoRepository(storage).also { it.createCampaign(marchDraft()) }

    private fun GastosController.fill(amount: String) {
        onFormAction(GastoFormAction.DayChanged("2"))
        onFormAction(GastoFormAction.MonthChanged("4"))
        onFormAction(GastoFormAction.YearChanged("2026"))
        onFormAction(GastoFormAction.CategorySelected(GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0])))
        onFormAction(GastoFormAction.AmountChanged(amount))
    }

    private fun IngresosController.fill(amount: String) {
        onFormAction(IngresoFormAction.DayChanged("20"))
        onFormAction(IngresoFormAction.MonthChanged("1"))
        onFormAction(IngresoFormAction.YearChanged("2027"))
        onFormAction(IngresoFormAction.AmountChanged(amount))
    }

    @Test
    fun a_lands_screen_ticks_that_land_and_the_all_lands_entry_ticks_by_the_date() = runTest {
        val controller = gastos(repository())

        controller.open("land-2", "La Loma")
        controller.onAction(GastosAction.StartAdd)
        assertEquals(setOf("land-2"), requireNotNull(controller.formState).picker.ticked)

        controller.openShared()
        controller.onAction(GastosAction.StartAdd)
        // Both test lands were created long before the date, so both are ticked.
        assertEquals(setOf("land-1", "land-2"), requireNotNull(controller.formState).picker.ticked)
    }

    @Test
    fun an_equal_save_stores_the_previewed_shares_and_nothing_is_written_before_guardar() = runTest {
        val storage = MemoryCuadernoStorage()
        val controller = gastos(repository(storage))
        controller.startSharedAdd()
        controller.fill("100,01")
        val before = storage.primaryWrites

        val form = requireNotNull(controller.formState)
        assertEquals(
            listOf(5_001L, 5_000L),
            form.picker.preview(form.validation().previewCents)?.map { it.cents },
        )
        assertEquals(before, storage.primaryWrites, "typing writes nothing")
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = controller.listState.rows.single().gasto
        assertEquals(listOf("land-1" to 5_001L, "land-2" to 5_000L), stored.shares.map { it.landId to it.cents })
        assertNull(controller.formState)
    }

    @Test
    fun a_trees_save_stores_the_tree_counts_used() = runTest {
        val controller = gastos(repository(), lands = { testLands().map { it.copy(treeCount = if (it.id == "land-1") 100 else 300) } })
        controller.startSharedAdd()
        controller.fill("100,00")
        controller.onFormAction(GastoFormAction.SplitChosen(SplitMode.TREES))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = controller.listState.rows.single().gasto
        assertEquals(SplitMode.TREES, stored.split)
        assertEquals(listOf(LandShare("land-1", 2_500, 100), LandShare("land-2", 7_500, 300)), stored.shares)
    }

    @Test
    fun a_missing_tree_count_or_no_land_is_refused_and_writes_nothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val controller = gastos(repository(storage))
        controller.startSharedAdd()
        controller.fill("100,00")
        val writes = storage.primaryWrites

        controller.onFormAction(GastoFormAction.SplitChosen(SplitMode.TREES))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertIs<LandPickerProblem.MissingTrees>(requireNotNull(controller.formState).validation().landProblem)

        controller.onFormAction(GastoFormAction.LandToggled("land-1"))
        controller.onFormAction(GastoFormAction.LandToggled("land-2"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(LandPickerProblem.NoLand, requireNotNull(controller.formState).validation().landProblem)
        assertEquals(writes, storage.primaryWrites)
        assertEquals("100,00", requireNotNull(controller.formState).amount, "typed values are kept")
    }

    @Test
    fun a_shared_row_opens_from_another_lands_list_with_all_its_lands_and_changes_in_place() = runTest {
        val repository = repository()
        repository.createGasto(sharedGastoDraft(repository.campaignId(), amount = "10,00"))
        val id = repository.snapshot().gastos.single().id
        val controller = gastos(repository)

        controller.open("land-2", "La Loma")
        advanceUntilIdle()
        assertEquals(1_000L, controller.listState.rows.single().gasto.totalCents)
        assertEquals(500L, controller.listState.rows.single().amountCents, "the land's own share")
        controller.onAction(GastosAction.StartEdit(id))
        assertEquals(setOf("land-1", "land-2"), requireNotNull(controller.formState).picker.ticked)
        controller.onFormAction(GastoFormAction.AmountChanged("20,00"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().gastos.single()
        assertEquals(id, stored.id)
        assertEquals(2_000L, stored.totalCents)
    }

    @Test
    fun deleting_a_shared_row_removes_the_whole_record() = runTest {
        val repository = repository()
        repository.createGasto(sharedGastoDraft(repository.campaignId()))
        val id = repository.snapshot().gastos.single().id
        val controller = gastos(repository)
        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        controller.onAction(GastosAction.AskDelete(id))
        assertEquals(1, repository.snapshot().gastos.size, "asking writes nothing")
        controller.onAction(GastosAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(repository.snapshot().gastos.isEmpty())
    }

    @Test
    fun a_refused_write_keeps_the_form_and_never_reads_as_saved() = runTest {
        val storage = MemoryCuadernoStorage()
        val controller = gastos(repository(storage))
        controller.startSharedAdd()
        controller.fill("100,00")
        storage.refusePrimaryWrite = true

        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertTrue(requireNotNull(controller.formState).storageFailed)
        assertNull(controller.listState.notice)
    }

    @Test
    fun an_unreadable_land_list_offers_no_form() = runTest {
        val controller = gastos(repository(), lands = { null })

        controller.startSharedAdd()
        advanceUntilIdle()

        assertNull(controller.formState)
        assertEquals(GastosApiState.UNREADABLE, controller.listState.apiState)
    }

    @Test
    fun an_unreadable_store_offers_no_form() = runTest {
        val storage = MemoryCuadernoStorage().also { it.primary = "damaged" }
        val controller = gastos(testCuadernoRepository(storage))

        controller.startSharedAdd()
        advanceUntilIdle()

        assertNull(controller.formState)
        assertEquals(GastosApiState.UNREADABLE, controller.listState.apiState)
    }

    @Test
    fun dinero_recibido_saves_edits_and_deletes_a_shared_record_the_same_way() = runTest {
        val repository = repository()
        val controller = ingresos(repository)
        controller.startSharedAdd()
        assertEquals(setOf("land-1", "land-2"), requireNotNull(controller.formState).picker.ticked)
        controller.fill("50,01")
        controller.onFormAction(IngresoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().ingresos.single()
        assertEquals(listOf(2_501L, 2_500L), stored.shares.map { it.cents })

        controller.open("land-2", "La Loma")
        advanceUntilIdle()
        assertEquals(2_500L, controller.listState.rows.single().amountCents)
        controller.onAction(IngresosAction.StartEdit(stored.id))
        assertEquals(setOf("land-1", "land-2"), requireNotNull(controller.formState).picker.ticked)
        controller.cancelForm()
        controller.onAction(IngresosAction.AskDelete(stored.id))
        controller.onAction(IngresosAction.ConfirmDelete)
        advanceUntilIdle()
        assertTrue(repository.snapshot().ingresos.isEmpty())
    }

    @Test
    fun a_date_change_re_applies_the_date_ticks_only_before_a_box_is_touched() = runTest {
        val controller = gastos(repository())
        controller.startSharedAdd()
        controller.onFormAction(GastoFormAction.LandToggled("land-2"))

        controller.onFormAction(GastoFormAction.YearChanged("2025"))

        assertEquals(setOf("land-1"), requireNotNull(controller.formState).picker.ticked, "a touched box is kept")
        assertNotNull(controller.formState)
    }

    private fun unassignedRepository(): CuadernoRepository {
        val storage = MemoryCuadernoStorage().also {
            it.primary = listOf(
                "cuaderno-store-v2", "campaigns", "campaign-0|2026/2027|2026-03-01|2027-02-28", "categories", "gastos",
                "gasto-g|campaign-0||2026-04-02|seguros||10001|||0", "entregas", "ingresos",
            ).joinToString("\n")
        }
        return CuadernoRepository(storage, storage, CuadernoIds()::next)
    }

    @Test
    fun an_unassigned_gasto_can_be_changed_and_saved_while_no_active_land_exists_and_stays_unassigned() = runTest {
        val repository = unassignedRepository()
        val controller = gastos(repository, lands = { emptyList() })
        controller.openShared()
        advanceUntilIdle()
        assertTrue(controller.listState.rows.single().gasto.isUnassigned)

        controller.onAction(GastosAction.StartEdit("gasto-g"))
        controller.onFormAction(GastoFormAction.DescriptionChanged("Seguro del tractor"))
        controller.onFormAction(GastoFormAction.AmountChanged("120,00"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().gastos.single()
        assertTrue(stored.isUnassigned)
        assertEquals("Seguro del tractor", stored.description)
        assertEquals(12_000L, stored.totalCents)
        assertNull(controller.formState)
    }

    @Test
    fun once_a_land_exists_an_unassigned_gasto_needs_a_ticked_land_and_then_gets_lands() = runTest {
        val repository = unassignedRepository()
        val controller = gastos(repository)
        controller.openShared()
        controller.onAction(GastosAction.StartEdit("gasto-g"))
        assertTrue(requireNotNull(controller.formState).picker.ticked.isEmpty())

        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()
        assertEquals(LandPickerProblem.NoLand, requireNotNull(controller.formState).validation().landProblem)
        assertTrue(repository.snapshot().gastos.single().isUnassigned)

        controller.onFormAction(GastoFormAction.LandToggled("land-1"))
        controller.onFormAction(GastoFormAction.LandToggled("land-2"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertEquals(listOf("land-1", "land-2"), repository.snapshot().gastos.single().landIds)
    }
}
