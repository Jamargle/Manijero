package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Composition-scoped owner of one land's `Resumen`.
 *
 * It reads the cuaderno once per entry, once per retry and once per campaña choice, and writes
 * nothing at all: the summary is read-only. The three figures come from [landTotals] for the viewed
 * campaña, so general gastos, other lands and other campañas can never reach them, and a side with
 * no record stays `null`. The choosing of a campaña is screen state the caller owns and is reported
 * back through [onCampaignChosen]; it is never stored.
 */
internal class ProfitabilityController(
    private val repository: CuadernoRepository,
    private val clock: CuadernoClock,
    private val onCampaignChosen: (CampaignChoice) -> Unit = {},
) {
    var state: ProfitabilityState by mutableStateOf(ProfitabilityState(today = clock.today()))
        private set

    /**
     * Opens one land's summary without writing. [selected] is the campaña the caller was viewing,
     * or `null` for the one advised for today.
     */
    fun open(landId: String, landName: String, selected: CampaignChoice? = null) {
        val today = clock.today()
        state = ProfitabilityState(
            landId = landId,
            landName = landName,
            today = today,
            selected = selected,
        )
        refresh()
    }

    /** The one entry point; a campaña choice re-reads the same campaign of the same land. */
    fun onAction(action: ProfitabilityAction) {
        when (action) {
            ProfitabilityAction.Retry -> refresh()
            is ProfitabilityAction.SelectCampaign -> {
                state = state.copy(selected = action.choice, comparisonMode = null)
                refresh()
                // Reports what was actually resolved, so a choice the store no longer holds can
                // never travel back to the caller as if it were the viewed campaña.
                state.selected?.let(onCampaignChosen)
            }
            is ProfitabilityAction.SelectComparison -> {
                state = state.copy(comparisonMode = action.mode)
                refresh()
            }
        }
    }

    private fun refresh() {
        val snapshot = readSnapshot()
        if (snapshot == null) {
            state = state.copy(
                apiState = ProfitabilityApiState.UNREADABLE,
                campaigns = emptyList(),
                totals = CuadernoTotals(),
                categories = CategoryTotals(),
                comparison = null,
            )
            return
        }
        val resolved = resolveSelected(state.selected, snapshot.campaigns, state.today)
        val viewed = (resolved as? CampaignChoice.Stored)?.campaign
        val campaignId = viewed?.id
        state = state.copy(
            campaigns = snapshot.campaigns,
            selected = resolved,
            totals = campaignId?.let { landTotals(snapshot, it, state.landId) }
                ?: CuadernoTotals(),
            categories = campaignId?.let { landCategoryTotals(snapshot, it, state.landId) }
                ?: CategoryTotals(),
            comparison = viewed?.let {
                landComparison(snapshot, it, state.landId, state.today, state.comparisonMode)
            },
            apiState = ProfitabilityApiState.READY,
        )
    }

    private fun readSnapshot(): CuadernoSnapshot? = try {
        repository.effectiveSnapshot()
    } catch (_: Exception) {
        null
    }

    /**
     * Keeps the campaña the caller named when it is still stored, and otherwise falls back to the
     * one advised for today, exactly like the gasto list. This screen records nothing, so it never
     * offers a campaña to create.
     */
    private fun resolveSelected(
        selected: CampaignChoice?,
        campaigns: List<Campaña>,
        today: CuadernoDate,
    ): CampaignChoice? {
        val named = (selected as? CampaignChoice.Stored)
            ?.let { chosen -> campaigns.firstOrNull { it.id == chosen.campaign.id } }
        return named?.let { CampaignChoice.Stored(it) } ?: selectorChoice(campaigns, today)
    }
}
