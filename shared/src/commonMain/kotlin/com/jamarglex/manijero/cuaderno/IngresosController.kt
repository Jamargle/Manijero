package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jamarglex.manijero.lands.Land
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Composition-scoped owner of the `Dinero recibido` list and its one form.
 *
 * It reads the store once per refresh, shows only the named land's amounts of the viewed campaña,
 * and writes only on an explicit save or delete. The total comes from [landTotals]; nothing here
 * reads a delivery or computes money from one. `Done` is the only result presented as saved.
 *
 * [onSaved] is the navigation hook, exactly like the delivery screen's.
 */
internal class IngresosController(
    private val repository: CuadernoRepository,
    private val clock: CuadernoClock,
    private val scope: CoroutineScope,
    private val landsProvider: () -> List<Land>? = { emptyList() },
    private val onSaved: () -> Unit = {},
    private val onChanged: () -> Unit = {},
) {
    var listState: IngresosListState by mutableStateOf(IngresosListState(today = clock.today()))
        private set

    /** The open form, or `null` when the list is showing. */
    var formState: IngresoFormState? by mutableStateOf(null)
        private set

    /** Opens one land's list: clears any draft and reads the store without writing. */
    fun open(landId: String, landName: String) {
        formState = null
        val today = clock.today()
        listState = IngresosListState(landId = landId, landName = landName, today = today)
        refresh(selected = null, notice = null)
    }

    /**
     * Opens the all-lands list: the same `Dinero recibido` surface filtered to the ingresos of two
     * or more lands, read for [selected] (the campaña the caller was viewing).
     */
    fun openShared(selected: CampaignChoice? = null) {
        formState = null
        val today = clock.today()
        listState = IngresosListState(today = today, shared = true)
        refresh(selected = selected, notice = null)
    }

    /** Opens the all-lands list and its add form at once: the entry of the Cuaderno section. */
    fun startSharedAdd(selected: CampaignChoice? = null) {
        openShared(selected)
        startAdd()
    }

    /** The single entry point from the list. */
    fun onAction(action: IngresosAction) {
        when (action) {
            IngresosAction.Retry -> refresh(selected = listState.selected, notice = null)
            is IngresosAction.SelectCampaign -> selectCampaign(action.choice)
            IngresosAction.StartAdd -> startAdd()
            is IngresosAction.StartEdit -> startEdit(action.ingresoId)
            is IngresosAction.AskDelete -> askDelete(action.ingresoId)
            IngresosAction.ConfirmDelete -> confirmDelete()
            IngresosAction.CancelDelete ->
                listState = listState.copy(deleteId = null, deleteFailed = false)
        }
    }

    /** The single entry point from the form; only `Save` reaches the store. */
    fun onFormAction(action: IngresoFormAction) {
        if (action == IngresoFormAction.Save) save() else formState = formState?.reduce(action)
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
        if (listState.apiState != IngresosApiState.READY) return
        val lands = landsProvider() ?: run {
            refresh(selected = listState.selected, notice = null)
            return
        }
        // Adding needs an active land to tick; the screen explains why, so no form opens without one.
        if (lands.isEmpty()) return
        listState = listState.copy(notice = null, deleteId = null, deleteFailed = false)
        val options = pickerOptions(lands)
        val landId = listState.landId
        formState = IngresoFormState.newFor(
            // One land's screen ticks that land; the all-lands entry ticks by the record's date.
            picker = if (landId != null) {
                LandPickerState.forLand(options, landId)
            } else {
                LandPickerState.forAllLands(options, listState.today)
            },
            landName = listState.landName,
            today = listState.today,
            campaigns = listState.campaigns,
            selected = listState.selected,
        )
    }

    private fun startEdit(ingresoId: String) {
        val snapshot = readSnapshot() ?: run {
            refresh(selected = listState.selected, notice = null)
            return
        }
        val ingreso = snapshot.ingresos.firstOrNull { it.id == ingresoId } ?: run {
            listState = buildListState(snapshot, listState.selected, listState.notice)
            return
        }
        if (!ingreso.belongsTo(listState)) {
            listState = buildListState(snapshot, listState.selected, listState.notice)
            return
        }
        val lands = landsProvider() ?: run {
            refresh(selected = listState.selected, notice = null)
            return
        }
        listState = listState.copy(campaigns = snapshot.campaigns)
        formState = IngresoFormState.fromIngreso(
            ingreso = ingreso,
            picker = LandPickerState.forRecord(pickerOptions(lands, ingreso.shares), ingreso.shares, ingreso.split),
            landName = listState.landName,
            today = listState.today,
            campaigns = snapshot.campaigns,
        )
        listState = listState.copy(notice = null, deleteId = null, deleteFailed = false)
    }

    private fun askDelete(ingresoId: String) {
        listState = listState.copy(deleteId = ingresoId, deleteFailed = false, notice = null)
    }

    private fun confirmDelete() {
        val ingresoId = listState.deleteId ?: return
        scope.launch {
            val result = caught { repository.deleteIngreso(ingresoId) }
            when (result) {
                CuadernoWriteResult.Done -> {
                    refresh(
                        selected = listState.selected,
                        notice = IngresosNotice.REMOVED,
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
     * Validates the typed values, creates a missing campaign first, and writes exactly one amount. A
     * refused or thrown write keeps every value and shows the fixed failure.
     */
    private fun save() {
        val current = formState ?: return
        val snapshot = readSnapshot()
        if (snapshot == null) {
            formState = current.copy(showProblems = true, storageFailed = true, campaignProblem = null)
            return
        }
        val prepared = current.copy(campaigns = snapshot.campaigns)
        val validation = prepared.validation()
        if (!validation.isValid) {
            formState = prepared.copy(
                showProblems = true,
                storageFailed = false,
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
                    selected = CampaignChoice.Stored(storedCampaign),
                )
                storedCampaign.id
            }
            val draft = working.toDraft(campaignId)
            val result = caught {
                if (working.editingId != null) {
                    repository.updateIngreso(working.editingId, draft)
                } else {
                    repository.createIngreso(draft)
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
                notice = if (working.editingId == null) {
                    IngresosNotice.SAVED
                } else {
                    IngresosNotice.CHANGED
                },
            )
            formState = null
            onChanged()
            onSaved()
        }
    }

    private fun readSnapshot(): CuadernoSnapshot? = try {
        repository.snapshot()
    } catch (_: Exception) {
        null
    }

    private fun refresh(selected: CampaignChoice?, notice: IngresosNotice?) {
        val snapshot = readSnapshot()
        listState = if (snapshot == null || landsProvider() == null) {
            listState.copy(
                apiState = IngresosApiState.UNREADABLE,
                campaigns = emptyList(),
                selected = selected,
                rows = emptyList(),
                ingresosCents = null,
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
        notice: IngresosNotice?,
    ): IngresosListState {
        val resolved = resolveSelected(selected, snapshot.campaigns, listState.today)
        val campaignId = (resolved as? CampaignChoice.Stored)?.campaign?.id
        val matching = if (campaignId == null) {
            emptyList()
        } else {
            snapshot.ingresos.filter { it.campaignId == campaignId && it.belongsTo(listState) }
        }
        val rows = matching.newestFirst { it.date }.map { ingreso ->
            IngresoRowState(ingreso, listState.landId?.let(ingreso::shareOf) ?: ingreso.totalCents)
        }
        return IngresosListState(
            landId = listState.landId,
            landName = listState.landName,
            shared = listState.shared,
            today = listState.today,
            campaigns = snapshot.campaigns,
            selected = resolved,
            rows = rows,
            ingresosCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
            apiState = IngresosApiState.READY,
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
        if (selected is CampaignChoice.New && campaigns.none { it.label == selected.label }) {
            return selected
        }
        return selectorChoice(campaigns, today)
    }

    private fun <T> caught(block: () -> T): T? = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }
}

/** Whether this ingreso belongs on the list [state] shows: it includes the land, or is shared. */
private fun Ingreso.belongsTo(state: IngresosListState): Boolean =
    if (state.shared) isShared else state.landId?.let(::includes) == true
