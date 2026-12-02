package com.jamarglex.manijero.cuaderno

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The gasto controller over the in-memory store: what a read shows, the order and scope of the
 * rows, the one write per action, the campaign → category → gasto save order, and every refusal
 * path, all with the injected day 29/11/2026 and no clock read.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GastosControllerTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun TestScope.controller(
        repository: CuadernoRepository,
        onChanged: () -> Unit = {},
        onSaved: () -> Unit = {},
    ): GastosController = GastosController(
        repository = repository,
        clock = { today },
        scope = this,
        onSaved = onSaved,
        onChanged = onChanged,
    )

    private fun campaignDraft(label: String): CampaignDraft {
        val years = requireNotNull(CampaignLabel.parse(label))
        return CampaignDraft(label, years.defaultStart, years.defaultEnd)
    }

    private fun form(state: GastosController): GastoFormState = requireNotNull(state.formState)

    @Test
    fun opening_reads_one_lands_viewed_campaign_newest_first_without_writing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createCampaign(campaignDraft("2025/2026"))
        val previousCampaignId = repository.campaignId("2025/2026")
        repository.createGasto(
            GastoDraft(campaignId, CuadernoDate(2026, 4, 2), "recoleccion", "land-1", amount = "1000,00"),
        )
        repository.createGasto(
            GastoDraft(campaignId, CuadernoDate(2026, 11, 9), "riegos", "land-1", amount = "200,00"),
        )
        repository.createGasto(
            GastoDraft(campaignId, CuadernoDate(2027, 2, 3), "poda", "land-1", amount = "34,56"),
        )
        repository.createGasto(
            GastoDraft(campaignId, CuadernoDate(2026, 9, 9), "poda", "land-2", amount = "10,00"),
        )
        repository.createGasto(
            GastoDraft(previousCampaignId, CuadernoDate(2026, 1, 1), "poda", "land-1", amount = "10,00"),
        )
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertEquals(listOf("Poda", "Riegos", "Recolección"), controller.listState.rows.map { it.categoryLabel })
        assertEquals(
            listOf(CuadernoDate(2027, 2, 3), CuadernoDate(2026, 11, 9), CuadernoDate(2026, 4, 2)),
            controller.listState.rows.map { it.gasto.date },
        )
        assertEquals(123_456L, controller.listState.totalCents)
        assertEquals("El Llano", controller.listState.landName)
        assertEquals(GastosApiState.READY, controller.listState.apiState)
        assertEquals(writes, storage.primaryWrites, "opening reads only")
        assertEquals(3, controller.listState.rows.size)
    }

    @Test
    fun gastos_on_the_same_date_list_the_most_recently_entered_first_and_an_edit_keeps_its_place() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        listOf("1,00", "2,00", "3,00").forEach { repository.createGasto(gastoDraft(campaignId, amount = it)) }
        repository.createGasto(
            GastoDraft(campaignId, CuadernoDate(2026, 12, 1), "abonos", "land-1", amount = "4,00"),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(listOf(400L, 300L, 200L, 100L), controller.listState.rows.map { it.gasto.totalCents })

        val oldest = repository.snapshot().gastos.first()
        repository.updateGasto(oldest.id, gastoDraft(campaignId, amount = "9,00"))
        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(listOf(400L, 300L, 200L, 900L), controller.listState.rows.map { it.gasto.totalCents })
    }

    @Test
    fun the_general_gastos_list_follows_the_same_date_order() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        listOf("1,00", "2,00").forEach { repository.createGasto(gastoDraft(campaignId, landId = null, amount = it)) }
        val controller = controller(repository)

        controller.openGeneral()

        assertEquals(listOf(200L, 100L), controller.listState.rows.map { it.gasto.totalCents })
    }

    @Test
    fun selectingAnotherCampaignRerendersThatCampaignWithoutWriting() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val currentId = repository.campaignId()
        repository.createCampaign(campaignDraft("2025/2026"))
        val previousId = repository.campaignId("2025/2026")
        repository.createGasto(gastoDraft(currentId))
        repository.createGasto(gastoDraft(previousId, amount = "20,00"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        val previous = requireNotNull(
            controller.listState.campaigns.firstOrNull { it.id == previousId },
        )
        controller.onAction(GastosAction.SelectCampaign(CampaignChoice.Stored(previous)))
        advanceUntilIdle()

        assertEquals(CampaignChoice.Stored(previous), controller.listState.selected)
        assertEquals(2_000L, controller.listState.totalCents)
        assertEquals(1, controller.listState.rows.size)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun aCampaignWithoutGastosShowsNoTotal() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertTrue(controller.listState.rows.isEmpty())
        assertNull(controller.listState.totalCents, "an empty campaign never reads as 0 €")
    }

    @Test
    fun savingADirectAmountStoresOneGastoAndReportsSaved() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        var saved = 0
        val controller = controller(repository) { saved++ }

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.onFormAction(GastoFormAction.DayChanged("2"))
        controller.onFormAction(GastoFormAction.MonthChanged("4"))
        controller.onFormAction(GastoFormAction.YearChanged("2026"))
        controller.onFormAction(
            GastoFormAction.CategorySelected(
                GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            ),
        )
        controller.onFormAction(GastoFormAction.AmountChanged("250,50"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().gastos.single()
        assertEquals(25_050L, stored.amountCents)
        assertEquals(CuadernoDate(2026, 4, 2), stored.date)
        assertEquals(campaignId, stored.campaignId)
        assertEquals("land-1", stored.landId)
        assertEquals(GastosNotice.SAVED, controller.listState.notice)
        assertEquals(1, saved)
        assertNull(controller.formState)
        assertEquals(25_050L, controller.listState.totalCents)
    }

    @Test
    fun aValidSaveCreatesTheCampaignThenTheCategoryThenTheGasto() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(GastosAction.StartAdd)
        val pending = form(controller).selected
        assertNull(pending, "no campaign exists yet, so none is preselected")
        assertNotNull(form(controller).includeNew)
        controller.onFormAction(GastoFormAction.DayChanged("2"))
        controller.onFormAction(GastoFormAction.MonthChanged("4"))
        controller.onFormAction(GastoFormAction.YearChanged("2026"))
        controller.onFormAction(GastoFormAction.CategorySelected(GastoCategoryChoice.New))
        controller.onFormAction(GastoFormAction.NewCategoryNameChanged("Vivero"))
        controller.onFormAction(GastoFormAction.AmountChanged("10,00"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val snapshot = repository.snapshot()
        val campaign = snapshot.campaigns.single()
        val category = snapshot.categories.single()
        val gasto = snapshot.gastos.single()
        assertEquals("2026/2027", campaign.label)
        assertEquals("Vivero", category.name)
        assertEquals(campaign.id, gasto.campaignId)
        assertEquals(category.id, gasto.categoryId)
        assertEquals(3, storage.primaryWrites, "campaign, then category, then gasto")
        assertEquals(GastosNotice.SAVED, controller.listState.notice)
        assertEquals(
            CampaignChoice.Stored(campaign),
            controller.listState.selected,
            "the list follows the campaign that was just created",
        )
    }

    @Test
    fun anInvalidSaveWritesNothingAndKeepsEveryTypedValue() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val before = repository.snapshot()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.onFormAction(
            GastoFormAction.CategorySelected(
                GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            ),
        )
        controller.onFormAction(GastoFormAction.AmountChanged("10,00"))
        controller.onFormAction(GastoFormAction.DayChanged(""))
        controller.onFormAction(GastoFormAction.MonthChanged(""))
        controller.onFormAction(GastoFormAction.YearChanged(""))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertEquals(before, repository.snapshot())
        assertTrue(form(controller).showProblems)
        assertEquals("10,00", form(controller).amount)
        assertNull(controller.listState.notice)
        assertEquals(RecordDateProblem.MISSING, form(controller).validation().dateProblem)
    }

    @Test
    fun aRefusedWriteNeverReadsAsSaved() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val before = repository.snapshot()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.onFormAction(GastoFormAction.DayChanged("2"))
        controller.onFormAction(GastoFormAction.MonthChanged("4"))
        controller.onFormAction(GastoFormAction.YearChanged("2026"))
        controller.onFormAction(
            GastoFormAction.CategorySelected(
                GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            ),
        )
        controller.onFormAction(GastoFormAction.AmountChanged("10,00"))
        storage.refusePrimaryWrite = true
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertNotNull(controller.formState)
        assertTrue(form(controller).storageFailed)
        assertNull(controller.listState.notice)
        assertEquals(before, repository.snapshot())
    }

    @Test
    fun editingKeepsTheSameIdAndMovesTheRowToItsNewDate() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, amount = "10,00"))
        repository.createGasto(
            GastoDraft(campaignId, CuadernoDate(2026, 11, 9), "abonos", "land-1", amount = "20,00"),
        )
        val edited = repository.snapshot().gastos.first()
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartEdit(edited.id))
        assertEquals("2", form(controller).day)
        controller.onFormAction(GastoFormAction.DayChanged("20"))
        controller.onFormAction(GastoFormAction.MonthChanged("12"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().gastos.first { it.id == edited.id }
        assertEquals(CuadernoDate(2026, 12, 20), stored.date)
        assertEquals(GastosNotice.CHANGED, controller.listState.notice)
        assertEquals(edited.id, controller.listState.rows.first().gasto.id)
        assertEquals(3_000L, controller.listState.totalCents)
        assertNull(controller.formState)
    }

    @Test
    fun deletingAsksFirstAndWritesNothingUntilItIsConfirmed() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createGasto(gastoDraft(repository.campaignId()))
        val gastoId = repository.snapshot().gastos.single().id
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.AskDelete(gastoId))
        assertEquals(gastoId, controller.listState.deleteId)
        assertEquals(writes, storage.primaryWrites, "opening the question writes nothing")

        controller.onAction(GastosAction.CancelDelete)
        assertNull(controller.listState.deleteId)
        assertEquals(writes, storage.primaryWrites)

        controller.onAction(GastosAction.AskDelete(gastoId))
        controller.onAction(GastosAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(repository.snapshot().gastos.isEmpty())
        assertEquals(GastosNotice.REMOVED, controller.listState.notice)
        assertTrue(controller.listState.rows.isEmpty())
        assertNull(controller.listState.totalCents)
        assertEquals(writes + 1, storage.primaryWrites)
    }

    @Test
    fun aRefusedDeleteKeepsTheRowAndNamesTheFailure() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createGasto(gastoDraft(repository.campaignId()))
        val gastoId = repository.snapshot().gastos.single().id
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.AskDelete(gastoId))
        storage.refusePrimaryWrite = true
        controller.onAction(GastosAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(controller.listState.deleteFailed)
        assertEquals(gastoId, controller.listState.deleteId)
        assertEquals(1, controller.listState.rows.size)
        assertEquals(gastoId, repository.snapshot().gastos.single().id)
        assertNull(controller.listState.notice)
    }

    @Test
    fun aRecordNoLongerStoredIsRereadWithoutAnError() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createGasto(gastoDraft(repository.campaignId()))
        val gastoId = repository.snapshot().gastos.single().id
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.AskDelete(gastoId))
        repository.deleteGasto(gastoId)
        controller.onAction(GastosAction.ConfirmDelete)
        advanceUntilIdle()

        assertTrue(controller.listState.rows.isEmpty())
        assertNull(controller.listState.deleteId)
        assertEquals(false, controller.listState.deleteFailed)
        assertNull(controller.listState.notice)
    }

    @Test
    fun renamingACustomCategoryKeepsEveryReference() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createCategory(CategoryDraft("Vivero"))
        val categoryId = repository.categoryId("Vivero")
        repository.createGasto(
            gastoDraft(repository.campaignId(), categoryId = categoryId, amount = "10,00"),
        )
        val gastoId = repository.snapshot().gastos.single().id
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartEdit(gastoId))
        controller.onFormAction(GastoFormAction.StartRename)
        controller.onFormAction(GastoFormAction.RenameNameChanged("Plantones"))
        controller.onFormAction(GastoFormAction.SaveCategoryName)
        advanceUntilIdle()

        assertEquals("Plantones", repository.snapshot().categories.single().name)
        assertEquals(categoryId, repository.snapshot().gastos.single().categoryId)
        assertEquals(
            GastoCategoryChoice.Custom(GastoCategory(categoryId, "Plantones")),
            form(controller).category,
        )
        assertTrue(form(controller).categoryRenamed)
        assertEquals("Plantones", controller.listState.rows.single().categoryLabel)
    }

    @Test
    fun aRefusedCategoryRenameNamesItselfAndWritesNothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createCategory(CategoryDraft("Vivero"))
        repository.createGasto(
            gastoDraft(repository.campaignId(), categoryId = repository.categoryId("Vivero")),
        )
        val gastoId = repository.snapshot().gastos.single().id
        val before = storage.primary
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartEdit(gastoId))
        controller.onFormAction(GastoFormAction.StartRename)
        controller.onFormAction(GastoFormAction.RenameNameChanged("abonos"))
        controller.onFormAction(GastoFormAction.SaveCategoryName)
        advanceUntilIdle()

        assertEquals(GastoCategoryProblem.TAKEN, form(controller).renameProblem)
        assertEquals(before, storage.primary)
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun anUnreadableStoreIsNamedAndRetryReadsAgain() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        storage.refuseMarkerReadAfter = 0
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        assertEquals(GastosApiState.UNREADABLE, controller.listState.apiState)
        assertNull(controller.listState.totalCents)

        storage.refuseMarkerReadAfter = null
        controller.onAction(GastosAction.Retry)
        advanceUntilIdle()

        assertEquals(GastosApiState.READY, controller.listState.apiState)
        assertEquals(1, controller.listState.campaigns.size)
    }

    @Test
    fun theListTotalIncludesProductLinesAndJornales() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createGasto(
            GastoDraft(
                campaignId = repository.campaignId(),
                date = CuadernoDate(2026, 4, 2),
                categoryId = "recoleccion",
                landId = "land-1",
                productLines = listOf(
                    ProductLineDraft("Aceite", "2", "l", "8,00"),
                    ProductLineDraft("Filtro", "1", "ud", "12,50"),
                ),
                jornales = JornalesDraft("3,5", "45,00"),
            ),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertEquals(18_600L, controller.listState.totalCents, "16,00 + 12,50 + 157,50")
    }

    @Test
    fun aCampaignThatCannotBeCreatedNamesTheCampaignToChooseInsteadOfRetrying() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(
            CampaignDraft("2025/2026", CuadernoDate(2025, 3, 1), CuadernoDate(2026, 9, 30)),
        )
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        advanceUntilIdle()
        controller.onAction(GastosAction.StartAdd)
        controller.onFormAction(
            GastoFormAction.CampaignSelected(requireNotNull(form(controller).includeNew)),
        )
        controller.onFormAction(GastoFormAction.DayChanged("2"))
        controller.onFormAction(GastoFormAction.MonthChanged("4"))
        controller.onFormAction(GastoFormAction.YearChanged("2026"))
        controller.onFormAction(
            GastoFormAction.CategorySelected(
                GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            ),
        )
        controller.onFormAction(GastoFormAction.AmountChanged("10,00"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertNotNull(controller.formState)
        assertEquals(
            GastoCampaignProblem.Overlaps("2025/2026"),
            form(controller).campaignProblem,
        )
        assertFalse(form(controller).storageFailed, "retrying cannot fix a campaña that does not fit")
        assertTrue(repository.snapshot().gastos.isEmpty())
        assertEquals(1, repository.snapshot().campaigns.size, "nothing else was created")
    }

    @Test
    fun aRetryAfterACreatedCategoryAndAFailedGastoWriteSucceeds() = runTest {
        val storage = RefusingAfterWrites(allowedWrites = 2)
        val repository = testCuadernoRepository(storage)
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.onFormAction(GastoFormAction.DayChanged("2"))
        controller.onFormAction(GastoFormAction.MonthChanged("4"))
        controller.onFormAction(GastoFormAction.YearChanged("2026"))
        controller.onFormAction(GastoFormAction.CategorySelected(GastoCategoryChoice.New))
        controller.onFormAction(GastoFormAction.NewCategoryNameChanged("Vivero"))
        controller.onFormAction(GastoFormAction.AmountChanged("10,00"))
        storage.refuse = true
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertNotNull(controller.formState)
        assertTrue(form(controller).storageFailed)
        assertTrue(repository.snapshot().gastos.isEmpty())
        assertEquals(1, repository.snapshot().categories.size, "the category was written")
        assertEquals(1, repository.snapshot().campaigns.size, "the campaign was written")

        storage.refuse = false
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        assertNull(controller.formState)
        assertEquals(GastosNotice.SAVED, controller.listState.notice)
        assertEquals(1, repository.snapshot().gastos.size)
        assertEquals(1, repository.snapshot().categories.size, "the retry does not create a second")
    }

    @Test
    fun cancellingAFormKeepsTheListAndWritesNothing() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createGasto(gastoDraft(repository.campaignId()))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartAdd)
        controller.onFormAction(GastoFormAction.DescriptionChanged("Aceite"))
        controller.cancelForm()

        assertNull(controller.formState)
        assertEquals(writes, storage.primaryWrites)
        assertEquals(1, controller.listState.rows.size)
    }

    @Test
    fun the_general_list_shows_only_gastos_with_no_land() = runTest {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "10,00"))
        repository.createGasto(gastoDraft(campaignId, landId = null, amount = "30,00"))
        val writes = storage.primaryWrites
        val controller = controller(repository)

        controller.openGeneral()

        assertTrue(controller.listState.general)
        assertNull(controller.listState.landId)
        assertNull(controller.listState.landName)
        assertEquals(listOf(3_000L), controller.listState.rows.map { it.gasto.totalCents })
        assertEquals(3_000L, controller.listState.totalCents)
        assertEquals(writes, storage.primaryWrites, "opening reads only")

        controller.open("land-1", "El Llano")

        assertFalse(controller.listState.general)
        assertEquals(listOf(1_000L), controller.listState.rows.map { it.gasto.totalCents })
    }

    @Test
    fun a_general_gasto_saved_from_the_general_list_keeps_no_land_and_never_reaches_a_land_list() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        var changed = 0
        val controller = controller(repository, onChanged = { changed++ })

        controller.openGeneral()
        controller.onAction(GastosAction.StartAdd)
        assertEquals(null, form(controller).landId)
        assertEquals(null, form(controller).landName)
        controller.onFormAction(GastoFormAction.DayChanged("2"))
        controller.onFormAction(GastoFormAction.MonthChanged("4"))
        controller.onFormAction(GastoFormAction.YearChanged("2026"))
        controller.onFormAction(
            GastoFormAction.CategorySelected(
                GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            ),
        )
        controller.onFormAction(GastoFormAction.AmountChanged("250,50"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().gastos.single()
        assertNull(stored.landId)
        assertEquals(campaignId, stored.campaignId)
        assertEquals(25_050L, stored.amountCents)
        assertEquals(GastosNotice.SAVED, controller.listState.notice)
        assertEquals(listOf(25_050L), controller.listState.rows.map { it.gasto.totalCents })
        assertEquals(1, changed, "every confirmed write refreshes the all-lands overview")

        controller.open("land-1", "El Llano")
        advanceUntilIdle()

        assertTrue(controller.listState.rows.isEmpty(), "a general gasto belongs to no land")
        assertNull(controller.listState.totalCents)
    }

    @Test
    fun a_land_gasto_is_invisible_in_the_general_list_and_neither_list_opens_the_other() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "10,00"))
        repository.createGasto(gastoDraft(campaignId, landId = null, amount = "30,00"))
        val snapshot = repository.snapshot()
        val landGasto = snapshot.gastos.first { it.landId == "land-1" }
        val generalGasto = snapshot.gastos.first { it.landId == null }
        val controller = controller(repository)

        controller.openGeneral()
        controller.onAction(GastosAction.StartEdit(landGasto.id))

        assertNull(controller.formState, "a general list never opens a land's gasto")
        assertEquals(listOf(generalGasto.id), controller.listState.rows.map { it.gasto.id })

        controller.open("land-1", "El Llano")
        controller.onAction(GastosAction.StartEdit(generalGasto.id))

        assertNull(controller.formState, "a land list never opens a general gasto")
        assertEquals(listOf(landGasto.id), controller.listState.rows.map { it.gasto.id })
    }

    @Test
    fun editing_a_general_gasto_keeps_it_general() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        repository.createGasto(gastoDraft(repository.campaignId(), landId = null, amount = "30,00"))
        val edited = repository.snapshot().gastos.single()
        var changed = 0
        val controller = controller(repository, onChanged = { changed++ })

        controller.openGeneral()
        controller.onAction(GastosAction.StartEdit(edited.id))
        assertEquals(null, form(controller).landId)
        controller.onFormAction(GastoFormAction.AmountChanged("45,00"))
        controller.onFormAction(GastoFormAction.Save)
        advanceUntilIdle()

        val stored = repository.snapshot().gastos.single()
        assertEquals(edited.id, stored.id)
        assertNull(stored.landId)
        assertEquals(4_500L, stored.amountCents)
        assertEquals(GastosNotice.CHANGED, controller.listState.notice)
        assertEquals(1, changed)
    }

    @Test
    fun opening_the_general_list_uses_the_campaign_the_caller_was_viewing() = runTest {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(campaignDraft("2026/2027"))
        val current = repository.campaignId()
        repository.createCampaign(campaignDraft("2025/2026"))
        val previous = repository.campaignId("2025/2026")
        repository.createGasto(gastoDraft(current, landId = null, amount = "30,00"))
        repository.createGasto(gastoDraft(previous, landId = null, amount = "10,00"))
        val previousCampaign = repository.snapshot().campaigns.first { it.id == previous }
        val controller = controller(repository)

        controller.openGeneral(CampaignChoice.Stored(previousCampaign))

        assertEquals(CampaignChoice.Stored(previousCampaign), controller.listState.selected)
        assertEquals("2025/2026", controller.listState.campaignLabel)
        assertEquals(listOf(1_000L), controller.listState.rows.map { it.gasto.totalCents })
    }
}

/**
 * A store that lets the first [allowedWrites] primary writes through and then refuses, like a device
 * failing partway through a save. [refuse] switches the refusal on and off so a test can fail exactly
 * one write and then retry.
 */
private class RefusingAfterWrites(private val allowedWrites: Int) :
    CuadernoStorage,
    CuadernoSnapshotStorage {
    private val inner = MemoryCuadernoStorage()
    var refuse: Boolean = false
    private var writes: Int = 0

    override fun read(): String? = inner.read()

    override fun write(value: String) {
        if (refuse && writes >= allowedWrites) error("The device refused the cuaderno write")
        writes++
        inner.write(value)
    }

    override fun readSnapshots(): List<String> = inner.readSnapshots()

    override fun writeSnapshot(value: String) = inner.writeSnapshot(value)

    override fun replaceSnapshots(values: List<String>) = inner.replaceSnapshots(values)

    override fun readPurgeMarker(): String? = inner.readPurgeMarker()

    override fun writePurgeMarker(value: String?) = inner.writePurgeMarker(value)
}
