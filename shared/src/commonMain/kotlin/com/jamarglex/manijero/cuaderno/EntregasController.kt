package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Composition-scoped owner of the `Aceituna entregada` list and its one form.
 *
 * It reads the store once per refresh, filters only the named land's deliveries of the viewed
 * campaña, and writes only on an explicit save or delete. Every new campaign is created before the
 * delivery that needs it. `Done` is the only result presented as saved; every refusal keeps the
 * typed values and writes nothing else. Nothing here logs, reads a clock after the screen opened, or
 * derives money from a delivery.
 *
 * [onSaved] is the navigation hook: the composition root returns to the list only after the
 * controller has reread the store and set its notice.
 */
internal class EntregasController(
    private val repository: CuadernoRepository,
    private val clock: CuadernoClock,
    private val scope: CoroutineScope,
    private val onSaved: () -> Unit = {},
) {
    var listState: EntregasListState by mutableStateOf(EntregasListState(today = clock.today()))
        private set

    /** The open form, or `null` when the list is showing. */
    var formState: EntregaFormState? by mutableStateOf(null)
        private set

    /** Opens one land's list: clears any draft and reads the store without writing. */
    fun open(landId: String, landName: String) {
        formState = null
        val today = clock.today()
        listState = EntregasListState(landId = landId, landName = landName, today = today)
        refresh(selected = null, notice = null)
    }

    /** The single entry point from the list. */
    fun onAction(action: EntregasAction) {
        when (action) {
            EntregasAction.Retry -> refresh(selected = listState.selected, notice = null)
            is EntregasAction.SelectCampaign -> selectCampaign(action.choice)
            EntregasAction.StartAdd -> startAdd()
            is EntregasAction.StartEdit -> startEdit(action.entregaId)
            EntregasAction.StartOldestPending -> listState.oldestPendingId?.let(::startEdit)
            is EntregasAction.AskDelete -> askDelete(action.entregaId)
            EntregasAction.ConfirmDelete -> confirmDelete()
            EntregasAction.CancelDelete ->
                listState = listState.copy(deleteId = null, deleteFailed = false)
        }
    }

    /** The single entry point from the form; only `Save` reaches the store. */
    fun onFormAction(action: EntregaFormAction) {
        if (action == EntregaFormAction.Save) save() else formState = formState?.reduce(action)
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
        if (listState.apiState != EntregasApiState.READY) return
        listState = listState.copy(notice = null, deleteId = null, deleteFailed = false)
        formState = EntregaFormState.newFor(
            landId = listState.landId,
            landName = listState.landName,
            today = listState.today,
            campaigns = listState.campaigns,
            selected = listState.selected,
        )
    }

    private fun startEdit(entregaId: String) {
        val snapshot = readSnapshot() ?: run {
            refresh(selected = listState.selected, notice = null)
            return
        }
        val entrega = snapshot.entregas.firstOrNull { it.id == entregaId } ?: run {
            listState = buildListState(snapshot, listState.selected, listState.notice)
            return
        }
        if (entrega.landId != listState.landId) return
        listState = listState.copy(campaigns = snapshot.campaigns)
        formState = EntregaFormState.fromEntrega(
            entrega = entrega,
            landName = listState.landName,
            today = listState.today,
            campaigns = snapshot.campaigns,
        )
        listState = listState.copy(notice = null, deleteId = null, deleteFailed = false)
    }

    private fun askDelete(entregaId: String) {
        listState = listState.copy(deleteId = entregaId, deleteFailed = false, notice = null)
    }

    private fun confirmDelete() {
        val entregaId = listState.deleteId ?: return
        scope.launch {
            val result = caught { repository.deleteEntrega(entregaId) }
            when (result) {
                CuadernoWriteResult.Done -> refresh(
                    selected = listState.selected,
                    notice = EntregasNotice.REMOVED,
                )

                CuadernoWriteResult.Missing -> refresh(
                    selected = listState.selected,
                    notice = listState.notice,
                )

                else -> listState = listState.copy(deleteFailed = true)
            }
        }
    }

    /**
     * Validates the typed values, creates a missing campaign first, and writes exactly one delivery.
     * A refused or thrown write keeps every value and shows the fixed failure. A campaign created by
     * this save becomes the form's own choice, so a retry continues from there.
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
                    repository.updateEntrega(working.editingId, draft)
                } else {
                    repository.createEntrega(draft)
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
                    EntregasNotice.SAVED
                } else {
                    EntregasNotice.CHANGED
                },
            )
            formState = null
            onSaved()
        }
    }

    private fun readSnapshot(): CuadernoSnapshot? = try {
        repository.snapshot()
    } catch (_: Exception) {
        null
    }

    private fun refresh(selected: CampaignChoice?, notice: EntregasNotice?) {
        val snapshot = readSnapshot()
        listState = if (snapshot == null) {
            listState.copy(
                apiState = EntregasApiState.UNREADABLE,
                campaigns = emptyList(),
                selected = selected,
                rows = emptyList(),
                kgTotalGrams = null,
                litresTenthsOfKnown = null,
                pendingPruebas = 0,
                oldestPendingId = null,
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
        notice: EntregasNotice?,
    ): EntregasListState {
        val resolved = resolveSelected(selected, snapshot.campaigns, listState.today)
        val campaignId = (resolved as? CampaignChoice.Stored)?.campaign?.id
        val matching = if (campaignId == null) {
            emptyList()
        } else {
            snapshot.entregas.filter {
                it.campaignId == campaignId && it.landId == listState.landId
            }
        }
        val pending = matching.filter { it.rendimientoTenths == null }
        return EntregasListState(
            landId = listState.landId,
            landName = listState.landName,
            today = listState.today,
            campaigns = snapshot.campaigns,
            selected = resolved,
            rows = matching.sortedByDescending { it.date },
            kgTotalGrams = matching.takeIf { it.isNotEmpty() }?.sumOf { it.weightGrams },
            litresTenthsOfKnown = matching
                .mapNotNull { it.litresTenths }
                .takeIf { it.isNotEmpty() }
                ?.sum(),
            pendingPruebas = pending.size,
            oldestPendingId = pending.minByOrNull { it.date }?.id,
            apiState = EntregasApiState.READY,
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
