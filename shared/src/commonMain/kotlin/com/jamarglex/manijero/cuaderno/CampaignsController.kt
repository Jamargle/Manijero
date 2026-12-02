package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Composition-scoped owner of the `Campañas` screen. It reads the store once per refresh and writes
 * only the dates of the one campaña the editor names.
 *
 * Opening the screen, retrying, and changing a field never write, and a date change never touches a
 * record. A save validates the typed range first and then checks [campaignFit] against the current
 * snapshot, because `CuadernoRepository.updateCampaign` throws on a colliding draft instead of
 * reporting it; only a fitting range reaches the repository. Thrown failures and every non-`Done`
 * result map to one payload-free notice, and nothing here reads the clock after the screen opened or
 * logs a date, an amount, or a land name.
 */
class CampaignsController(
    private val repository: CuadernoRepository,
    private val clock: CuadernoClock,
    private val scope: CoroutineScope,
) {
    var state: CampaignsState by mutableStateOf(CampaignsState(today = clock.today()))
        private set

    /** The single entry point from the screen: pure field transitions plus the two store actions. */
    fun onAction(action: CampaignsAction) {
        when (action) {
            CampaignsAction.Retry -> retry()
            CampaignsAction.Save -> if (state.adding) addCampaign() else saveDates()
            else -> state = state.reduce(action)
        }
    }

    /** Opens the screen with a clean editor and today's state lines, then reads the store once. */
    fun open() {
        state = CampaignsState(today = clock.today())
        read()
    }

    /** Reads the store again after it could not be opened. Nothing is created or written. */
    fun retry() = read()

    /**
     * Validates the typed range, refuses an order or overlap problem without writing, and otherwise
     * saves the editing campaña's dates. A refused write keeps the typed values and the editor open
     * and never reads as saved.
     */
    fun saveDates() {
        val current = state
        val campaign = current.editingCampaign ?: return
        val range = validateCampaignRange(
            startDay = current.startDay,
            startMonth = current.startMonth,
            startYear = current.startYear,
            endDay = current.endDay,
            endMonth = current.endMonth,
            endYear = current.endYear,
        )
        if (range is CampaignRange.Invalid) {
            state = current.copy(
                startProblem = range.startProblem,
                endProblem = range.endProblem,
                rangeError = if (range.order) CampaignRangeError.Order else null,
                notice = null,
            )
            return
        }
        val valid = range as CampaignRange.Valid
        when (val fit = campaignFit(current.campaigns, campaign.label, valid.start, valid.end, excludeId = campaign.id)) {
            CampaignFit.Fits -> Unit
            is CampaignFit.Overlaps -> {
                state = current.copy(
                    startProblem = null,
                    endProblem = null,
                    rangeError = CampaignRangeError.Overlap(fit.label),
                    notice = null,
                )
                return
            }

            // Only a store that already breaks its own uniqueness rule can answer this: the label is
            // fixed when the campaña is created, so this screen cannot change it. Nothing is written.
            CampaignFit.LabelTaken -> {
                state = current.copy(notice = CampaignsNotice.SAVE_FAILED)
                return
            }
        }
        val draft = CampaignDraft(label = campaign.label, start = valid.start, end = valid.end)
        scope.launch {
            val result = try {
                repository.updateCampaign(campaign.id, draft)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                CuadernoWriteResult.StorageFailed
            }
            state = if (result == CuadernoWriteResult.Done) {
                savedState(CampaignsNotice.SAVED)
            } else {
                state.copy(notice = CampaignsNotice.SAVE_FAILED)
            }
        }
    }

    /**
     * Validates the typed first year and dates, refuses without writing, and otherwise creates
     * exactly one campaña. A refused or failed write keeps the form and every typed value.
     */
    fun addCampaign() {
        val current = state
        if (!current.adding) return
        val parsed = parseNewCampaignYear(current.newYear, current.campaigns)
        val range = validateCampaignRange(
            startDay = current.startDay,
            startMonth = current.startMonth,
            startYear = current.startYear,
            endDay = current.endDay,
            endMonth = current.endMonth,
            endYear = current.endYear,
        )
        val labelProblem = (parsed as? ParsedNewCampaignYear.Problem)?.problem
        if (range is CampaignRange.Invalid || labelProblem != null) {
            val invalid = range as? CampaignRange.Invalid
            state = current.copy(
                labelProblem = labelProblem,
                startProblem = invalid?.startProblem,
                endProblem = invalid?.endProblem,
                rangeError = if (invalid?.order == true) CampaignRangeError.Order else null,
                notice = null,
            )
            return
        }
        val label = (parsed as ParsedNewCampaignYear.Label).label
        val valid = range as CampaignRange.Valid
        when (val fit = campaignFit(current.campaigns, label.text, valid.start, valid.end)) {
            CampaignFit.Fits -> Unit
            is CampaignFit.Overlaps -> {
                state = current.copy(
                    labelProblem = null,
                    startProblem = null,
                    endProblem = null,
                    rangeError = CampaignRangeError.Overlap(fit.label),
                    notice = null,
                )
                return
            }

            CampaignFit.LabelTaken -> {
                state = current.copy(
                    labelProblem = NewCampaignLabelProblem.TAKEN,
                    startProblem = null,
                    endProblem = null,
                    rangeError = null,
                    notice = null,
                )
                return
            }
        }
        val draft = CampaignDraft(label = label.text, start = valid.start, end = valid.end)
        scope.launch {
            val result = try {
                repository.createCampaign(draft)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                CuadernoWriteResult.StorageFailed
            }
            state = if (result == CuadernoWriteResult.Done) {
                savedState(CampaignsNotice.ADDED)
            } else {
                state.copy(labelProblem = null, notice = CampaignsNotice.ADD_FAILED)
            }
        }
    }

    private fun read() {
        val snapshot = runCatching { repository.snapshot() }.getOrNull()
        state = if (snapshot == null) {
            state.copy(
                apiState = CampaignsApiState.UNREADABLE,
                campaigns = emptyList(),
                outsideRecords = emptyMap(),
                editingId = null,
                adding = false,
                notice = null,
            )
        } else {
            state.copy(
                apiState = CampaignsApiState.READY,
                campaigns = snapshot.campaigns,
                outsideRecords = outsideCounts(snapshot),
            )
        }
    }

    /** The state after a confirmed write: the editor closes and the list shows the new dates. */
    private fun savedState(notice: CampaignsNotice): CampaignsState {
        val snapshot = runCatching { repository.snapshot() }.getOrNull()
        return if (snapshot == null) {
            state.copy(
                apiState = CampaignsApiState.UNREADABLE,
                campaigns = emptyList(),
                outsideRecords = emptyMap(),
                editingId = null,
                adding = false,
                notice = notice,
            )
        } else {
            state.copy(
                apiState = CampaignsApiState.READY,
                campaigns = snapshot.campaigns,
                outsideRecords = outsideCounts(snapshot),
                editingId = null,
                adding = false,
                newYear = "",
                labelProblem = null,
                startDay = "",
                startMonth = "",
                startYear = "",
                endDay = "",
                endMonth = "",
                endYear = "",
                startProblem = null,
                endProblem = null,
                rangeError = null,
                notice = notice,
            )
        }
    }

    private fun outsideCounts(snapshot: CuadernoSnapshot): Map<String, Int> =
        snapshot.campaigns.associate { campaign ->
            campaign.id to recordsOutsideRange(snapshot, campaign)
        }
}
