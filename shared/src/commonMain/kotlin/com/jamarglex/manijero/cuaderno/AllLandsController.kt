package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jamarglex.manijero.lands.Land

/**
 * Composition-scoped owner of the all-lands `Cuaderno`.
 *
 * It reads the cuaderno once per entry, once per retry, once per campaña choice and once per
 * explicit [refresh], and writes nothing at all: the whole picture is read-only. The figures come
 * from [campaignTotals], the rows from [campaignBreakdown] and the general share from
 * [generalGastosCents], so no screen sums a record itself.
 *
 * [activeLands] and [removedLands] are the land store's two lists, supplied by the caller when the
 * card or the detail opens; the breakdown always lists every active land and a removed land only
 * while it still has a record. The choosing of a campaña is screen state the caller owns and is
 * reported back through [onCampaignChosen]; it is never stored.
 */
internal class AllLandsController(
    private val repository: CuadernoRepository,
    private val clock: CuadernoClock,
    private val onCampaignChosen: (CampaignChoice) -> Unit = {},
) {
    // Unreadable until the first read lands, so the card never flashes three empty figures while the
    // store is still being read.
    var state: AllLandsState by mutableStateOf(
        AllLandsState(today = clock.today(), apiState = AllLandsApiState.UNREADABLE),
    )
        private set

    private var activeLands: List<Land> = emptyList()
    private var removedLands: List<Land> = emptyList()

    /**
     * Opens the all-lands picture without writing. [selected] is the campaña the caller was viewing,
     * or `null` for the one advised for today.
     */
    fun open(activeLands: List<Land>, removedLands: List<Land>, selected: CampaignChoice? = null) {
        this.activeLands = activeLands
        this.removedLands = removedLands
        state = state.copy(today = clock.today(), selected = selected, comparisonMode = null)
        read()
    }

    /** The one entry point for the campaign choice and the retry; both re-read the store. */
    fun onAction(action: AllLandsAction) {
        when (action) {
            AllLandsAction.Retry -> read()
            is AllLandsAction.SelectCampaign -> {
                state = state.copy(selected = action.choice, comparisonMode = null)
                read()
                // Reports what was actually resolved, so a choice the store no longer holds can
                // never travel back to the caller as if it were the viewed campaña.
                (state.selected as? CampaignChoice.Stored)?.let(onCampaignChosen)
            }
            is AllLandsAction.SelectComparison -> {
                state = state.copy(comparisonMode = action.mode)
                read()
            }
        }
    }

    /**
     * Re-reads the store with the last land lists and campaña choice, so a general-gasto write made
     * elsewhere is reflected without the caller having to know which lands were loaded.
     */
    fun refresh() {
        state = state.copy(today = clock.today())
        read()
    }

    private fun read() {
        val snapshot = readSnapshot()
        if (snapshot == null) {
            state = state.copy(
                apiState = AllLandsApiState.UNREADABLE,
                campaigns = emptyList(),
                totals = CuadernoTotals(),
                breakdown = emptyList(),
                categories = CategoryTotals(),
                generalCents = null,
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
            totals = campaignId?.let { campaignTotals(snapshot, it) } ?: CuadernoTotals(),
            breakdown = campaignId
                ?.let { campaignBreakdown(snapshot, it, activeLands, removedLands) }
                ?: emptyList(),
            categories = campaignId?.let { campaignCategoryTotals(snapshot, it) }
                ?: CategoryTotals(),
            generalCents = campaignId?.let { generalGastosCents(snapshot, it) },
            comparison = viewed?.let {
                campaignComparison(snapshot, it, state.today, state.comparisonMode)
            },
            apiState = AllLandsApiState.READY,
        )
    }

    private fun readSnapshot(): CuadernoSnapshot? = try {
        repository.snapshot()
    } catch (_: Exception) {
        null
    }

    /**
     * Keeps the campaña the caller named when it is still stored, and otherwise falls back to the
     * one advised for today, exactly like the gasto list and the land summary. This screen records
     * only general gastos, which the general form creates, so it never offers a campaña to create.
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
