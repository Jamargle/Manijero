package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Composition-scoped owner of the `Gastos` list and its one form.
 *
 * It reads the store once per refresh, filters only the named land's records of the viewed campaña,
 * and writes only on an explicit save, delete, category create, or rename. Every new campaign is
 * created before the record that needs it, and a new category only together with an otherwise valid
 * gasto. `Done` is the only result presented as saved; every refusal keeps the typed values and
 * writes nothing else. Nothing here logs or reads a clock after the screen opened.
 *
 * [onSaved] is the navigation hook: the composition root returns to the list only after the
 * controller has reread the store and set its notice.
 *
 * [onChanged] is the freshness hook: every `Done` write re-reads the all-lands overview through the
 * composition root, so a general gasto is counted there the moment it is saved or removed.
 */
internal class GastosController(
    private val repository: CuadernoRepository,
    private val clock: CuadernoClock,
    private val scope: CoroutineScope,
    private val onSaved: () -> Unit = {},
    private val onChanged: () -> Unit = {},
) {
    var listState: GastosListState by mutableStateOf(GastosListState(today = clock.today()))
        private set

    /** The open form, or `null` when the list is showing. */
    var formState: GastoFormState? by mutableStateOf(null)
        private set

    /** Opens one land's list: clears any draft and reads the store without writing. */
    fun open(landId: String, landName: String) {
        formState = null
        val today = clock.today()
        listState = GastosListState(landId = landId, landName = landName, today = today)
        refresh(selected = null, notice = null)
    }

    /**
     * Opens the general list: the same `Gastos` surface filtered to the records that belong to no
     * land (`landId == null`). [selected] is the campaña the caller was viewing, so the detail, the
     * card and this list all read the same campaña until one of them chooses another.
     */
    fun openGeneral(selected: CampaignChoice? = null) {
        formState = null
        val today = clock.today()
        listState = GastosListState(today = today, general = true)
        refresh(selected = selected, notice = null)
    }

    /** The single entry point from the list. */
    fun onAction(action: GastosAction) {
        when (action) {
            GastosAction.Retry -> refresh(selected = listState.selected, notice = null)
            is GastosAction.SelectCampaign -> selectCampaign(action.choice)
            GastosAction.StartAdd -> startAdd()
            is GastosAction.StartEdit -> startEdit(action.gastoId)
            is GastosAction.AskDelete -> askDelete(action.gastoId)
            GastosAction.ConfirmDelete -> confirmDelete()
            GastosAction.CancelDelete -> listState = listState.copy(deleteId = null, deleteFailed = false)
        }
    }

    /** The single entry point from the form; saving and renaming are the two store actions. */
    fun onFormAction(action: GastoFormAction) {
        when (action) {
            GastoFormAction.Save -> save()
            GastoFormAction.SaveCategoryName -> renameCategory()
            else -> formState = formState?.reduce(action)
        }
    }

    /** Abandons the draft without writing; the list keeps its last confirmed state. */
    fun cancelForm() {
        formState = null
    }

    private fun selectCampaign(choice: CampaignChoice) {
        listState = listState.copy(
            selected = choice,
            notice = null,
            deleteId = null,
            deleteFailed = false,
        )
        refresh(selected = choice, notice = null)
    }

    private fun startAdd() {
        if (listState.apiState != GastosApiState.READY) return
        listState = listState.copy(notice = null, deleteId = null, deleteFailed = false)
        formState = GastoFormState.newFor(
            landId = listState.landId,
            landName = listState.landName,
            today = listState.today,
            campaigns = listState.campaigns,
            categories = listState.categories,
            selected = listState.selected,
        )
    }

    private fun startEdit(gastoId: String) {
        val snapshot = readSnapshot() ?: run {
            refresh(selected = listState.selected, notice = null)
            return
        }
        val gasto = snapshot.gastos.firstOrNull { it.id == gastoId } ?: run {
            listState = buildListState(snapshot, listState.selected, listState.notice)
            return
        }
        // The row must belong to the list being shown: the same land, or no land for the general
        // list. A stale row can therefore never open a form for another land or for a land at all.
        val belongs = if (listState.general) {
            gasto.landId == null
        } else {
            gasto.landId == listState.landId
        }
        if (!belongs) {
            listState = buildListState(snapshot, listState.selected, listState.notice)
            return
        }
        listState = listState.copy(campaigns = snapshot.campaigns, categories = snapshot.categories)
        formState = GastoFormState.fromGasto(
            gasto = gasto,
            landName = listState.landName,
            today = listState.today,
            campaigns = snapshot.campaigns,
            categories = snapshot.categories,
        )
        listState = listState.copy(landId = gasto.landId, notice = null, deleteId = null, deleteFailed = false)
    }

    private fun askDelete(gastoId: String) {
        listState = listState.copy(deleteId = gastoId, deleteFailed = false, notice = null)
    }

    private fun confirmDelete() {
        val gastoId = listState.deleteId ?: return
        scope.launch {
            val result = caught { repository.deleteGasto(gastoId) }
            when (result) {
                CuadernoWriteResult.Done -> {
                    refresh(
                        selected = listState.selected,
                        notice = GastosNotice.REMOVED,
                    )
                    onChanged()
                }

                CuadernoWriteResult.Missing -> refresh(
                    selected = listState.selected,
                    notice = listState.notice,
                )

                else -> listState = listState.copy(deleteFailed = true)
            }
        }
    }

    /**
     * Validates the typed values, creates a missing campaign and category in that order, and writes
     * exactly one gasto. A refused or thrown write keeps every value and shows the fixed failure.
     * Anything a save has already created becomes the form's own choice, so a retry continues from
     * there instead of asking to create it a second time.
     */
    private fun save() {
        val current = formState ?: return
        val snapshot = readSnapshot()
        if (snapshot == null) {
            formState = current.copy(showProblems = true, storageFailed = true, campaignProblem = null)
            return
        }
        val prepared = current.copy(
            campaigns = snapshot.campaigns,
            categories = snapshot.categories,
        )
        val validation = prepared.validation()
        if (!validation.isValid) {
            formState = prepared.copy(
                showProblems = true,
                storageFailed = false,
                categoryFailed = false,
                campaignProblem = null,
            )
            return
        }
        val choice = prepared.selected
            ?: selectorChoice(prepared.campaigns, prepared.today, prepared.includeNew)
        if (choice == null) {
            formState = prepared.copy(showProblems = true, storageFailed = true, campaignProblem = null)
            return
        }
        val newCampaign = choice as? CampaignChoice.New
        if (newCampaign != null) {
            val fit = campaignFit(
                campaigns = prepared.campaigns,
                label = newCampaign.label,
                start = newCampaign.start,
                end = newCampaign.end,
            )
            if (fit != CampaignFit.Fits) {
                formState = prepared.copy(
                    showProblems = true,
                    storageFailed = false,
                    campaignProblem = when (fit) {
                        CampaignFit.LabelTaken -> GastoCampaignProblem.LabelTaken
                        is CampaignFit.Overlaps -> GastoCampaignProblem.Overlaps(fit.label)
                        CampaignFit.Fits -> null
                    },
                )
                return
            }
        }
        val category = prepared.category ?: return
        val newCategoryName = prepared.newCategoryName.trim()
        scope.launch {
            var working = prepared.copy(campaignProblem = null)
            val campaignId = if (newCampaign == null) {
                (choice as CampaignChoice.Stored).campaign.id
            } else {
                val created = caught {
                    repository.createCampaign(
                        CampaignDraft(newCampaign.label, newCampaign.start, newCampaign.end),
                    )
                }
                if (created != CuadernoWriteResult.Done) {
                    formState = working.copy(showProblems = true, storageFailed = true)
                    return@launch
                }
                val fresh = readSnapshot()
                if (fresh == null) {
                    formState = working.copy(showProblems = true, storageFailed = true)
                    return@launch
                }
                val storedCampaign = fresh.campaigns.firstOrNull { it.label == newCampaign.label }
                if (storedCampaign == null) {
                    formState = working.copy(showProblems = true, storageFailed = true)
                    return@launch
                }
                working = working.copy(
                    campaigns = fresh.campaigns,
                    categories = fresh.categories,
                    selected = CampaignChoice.Stored(storedCampaign),
                )
                storedCampaign.id
            }
            val categoryId = when (category) {
                is GastoCategoryChoice.BuiltIn -> category.category.id
                is GastoCategoryChoice.Custom -> category.category.id
                GastoCategoryChoice.New -> {
                    val created = caught { repository.createCategory(CategoryDraft(newCategoryName)) }
                    if (created != CuadernoWriteResult.Done) {
                        formState = working.copy(showProblems = true, categoryFailed = true)
                        return@launch
                    }
                    val fresh = readSnapshot()
                    if (fresh == null) {
                        formState = working.copy(showProblems = true, storageFailed = true)
                        return@launch
                    }
                    val storedCategory = fresh.categories.firstOrNull { it.name == newCategoryName }
                    if (storedCategory == null) {
                        formState = working.copy(showProblems = true, storageFailed = true)
                        return@launch
                    }
                    working = working.copy(
                        campaigns = fresh.campaigns,
                        categories = fresh.categories,
                        category = GastoCategoryChoice.Custom(storedCategory),
                        newCategoryName = "",
                    )
                    storedCategory.id
                }
            }
            // Built from the validated values only: the resolved campaign and category ids are
            // passed in, so a category just created does not re-judge its own new name as taken.
            val draft = working.toDraft(campaignId, categoryId)
            val result = caught {
                if (working.editingId != null) {
                    repository.updateGasto(working.editingId, draft)
                } else {
                    repository.createGasto(draft)
                }
            }
            if (result != CuadernoWriteResult.Done) {
                formState = working.copy(showProblems = true, storageFailed = true)
                return@launch
            }
            val fresh = readSnapshot()
            if (fresh == null) {
                formState = working.copy(showProblems = true, storageFailed = true)
                return@launch
            }
            val savedCampaign = fresh.campaigns.firstOrNull { it.id == campaignId }
            listState = buildListState(
                snapshot = fresh,
                selected = savedCampaign?.let { CampaignChoice.Stored(it) },
                notice = if (working.editingId == null) GastosNotice.SAVED else GastosNotice.CHANGED,
            )
            formState = null
            onChanged()
            onSaved()
        }
    }

    /** Renames exactly the selected custom category; every stored gasto keeps pointing at its id. */
    private fun renameCategory() {
        val current = formState ?: return
        val custom = (current.category as? GastoCategoryChoice.Custom)?.category ?: return
        val snapshot = readSnapshot()
        if (snapshot == null) {
            formState = current.copy(categoryFailed = true)
            return
        }
        val problem = categoryNameProblem(
            name = current.renameName,
            categories = snapshot.categories,
            excludeId = custom.id,
        )
        if (problem != null) {
            formState = current.copy(renameProblem = problem, categoryFailed = false)
            return
        }
        val trimmed = current.renameName.trim()
        scope.launch {
            val result = caught { repository.renameCategory(custom.id, trimmed) }
            if (result != CuadernoWriteResult.Done) {
                formState = current.copy(categoryFailed = true, renameProblem = null)
                return@launch
            }
            val fresh = readSnapshot()
            val renamed = GastoCategory(id = custom.id, name = trimmed)
            formState = current.copy(
                campaigns = fresh?.campaigns ?: current.campaigns,
                categories = fresh?.categories ?: current.categories,
                category = GastoCategoryChoice.Custom(renamed),
                renaming = false,
                renameName = "",
                renameProblem = null,
                categoryRenamed = true,
                categoryFailed = false,
                showProblems = false,
            )
            if (fresh != null) {
                // Rows were resolved against the old names, so the list is rebuilt from the rename.
                listState = buildListState(fresh, listState.selected, listState.notice)
            }
        }
    }

    private fun readSnapshot(): CuadernoSnapshot? = try {
        repository.snapshot()
    } catch (_: Exception) {
        null
    }

    private fun refresh(selected: CampaignChoice?, notice: GastosNotice?) {
        val snapshot = readSnapshot()
        listState = if (snapshot == null) {
            listState.copy(
                apiState = GastosApiState.UNREADABLE,
                campaigns = emptyList(),
                categories = emptyList(),
                selected = selected,
                rows = emptyList(),
                totalCents = null,
                notice = null,
                deleteId = null,
                deleteFailed = false,
            )
        } else {
            buildListState(snapshot, selected, notice)
        }
    }

    private fun buildListState(
        snapshot: CuadernoSnapshot,
        selected: CampaignChoice?,
        notice: GastosNotice?,
    ): GastosListState {
        val resolved = resolveSelected(selected, snapshot.campaigns, listState.today)
        val campaignId = (resolved as? CampaignChoice.Stored)?.campaign?.id
        val rows = if (campaignId == null) {
            emptyList()
        } else {
            snapshot.gastos
                .filter { gasto ->
                    gasto.campaignId == campaignId &&
                        if (listState.general) gasto.landId == null else gasto.landId == listState.landId
                }
                .sortedByDescending { it.date }
                .map { gasto ->
                    GastoRowState(gasto, categoryLabel(gasto.categoryId, snapshot.categories))
                }
        }
        return GastosListState(
            landId = listState.landId,
            landName = listState.landName,
            general = listState.general,
            today = listState.today,
            campaigns = snapshot.campaigns,
            categories = snapshot.categories,
            selected = resolved,
            rows = rows,
            totalCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.gasto.totalCents },
            apiState = GastosApiState.READY,
            notice = notice,
            deleteId = null,
            deleteFailed = false,
        )
    }

    private fun resolveSelected(
        selected: CampaignChoice?,
        campaigns: List<Campaña>,
        today: CuadernoDate,
    ): CampaignChoice? {
        if (selected is CampaignChoice.Stored) {
            return campaigns.firstOrNull { it.id == selected.campaign.id }
                ?.let { CampaignChoice.Stored(it) }
        }
        if (selected is CampaignChoice.New &&
            campaigns.none { it.label == selected.label }
        ) {
            return selected
        }
        return selectorChoice(campaigns, today)
    }

    private fun categoryLabel(categoryId: String, categories: List<GastoCategory>): String? =
        BUILT_IN_GASTO_CATEGORIES.firstOrNull { it.id == categoryId }?.label
            ?: categories.firstOrNull { it.id == categoryId }?.name

    private fun <T> caught(block: () -> T): T? = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }
}
