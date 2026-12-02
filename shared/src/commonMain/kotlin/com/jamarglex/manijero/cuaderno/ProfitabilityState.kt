package com.jamarglex.manijero.cuaderno

/** Whether the cuaderno could be read, so the summary never claims a figure it did not read. */
internal enum class ProfitabilityApiState {
    READY,
    UNREADABLE,
}

/**
 * The one nudge a summary shows, derived from the totals and never stored: nothing recorded yet,
 * one of the two sides still missing, or nothing to add.
 */
internal enum class ProfitabilityNudge {
    EMPTY,
    MISSING_INGRESOS,
    MISSING_GASTOS,
    NONE,
}

/**
 * Pure state for one land's `Resumen` of the viewed campaña: the land, the campaña choice, and the
 * totals [landTotals] derived. Nothing here reads the store or a clock.
 *
 * [totals] is never recomputed and never defaulted to zero: an absent side stays `null`, so the
 * screen renders `Sin datos` and the estimate only exists when both sides do. While
 * [apiState] is [ProfitabilityApiState.UNREADABLE] nothing was read, so the screen shows the read
 * failure alone and reads none of [totals].
 */
internal data class ProfitabilityState(
    val landId: String = "",
    val landName: String = "",
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val selected: CampaignChoice? = null,
    val totals: CuadernoTotals = CuadernoTotals(),
    val categories: CategoryTotals = CategoryTotals(),
    val comparisonMode: ComparisonMode? = null,
    val comparison: CampaignComparison? = null,
    val apiState: ProfitabilityApiState = ProfitabilityApiState.READY,
) {
    /** What is still missing, so the screen can name it instead of showing a false zero. */
    val nudge: ProfitabilityNudge
        get() = when {
            totals.gastosCents == null && totals.ingresosCents == null -> ProfitabilityNudge.EMPTY
            totals.ingresosCents == null -> ProfitabilityNudge.MISSING_INGRESOS
            totals.gastosCents == null -> ProfitabilityNudge.MISSING_GASTOS
            else -> ProfitabilityNudge.NONE
        }

    /**
     * The label the empty sentence may name, so a summary neither says `Sin datos` of no campaña nor
     * names one the store does not hold: with no campaña at all the selector reads `Todavía no hay
     * campañas.` and this is `null`, so the sentence drops the label instead of inventing it.
     */
    val campaignLabel: String?
        get() = if (campaigns.isEmpty()) {
            null
        } else {
            when (val choice = selected) {
                is CampaignChoice.Stored -> choice.campaign.label
                is CampaignChoice.New -> choice.label
                null -> CampaignLabel.forDate(today).text
            }
        }
}

/** What the person did on the `Resumen`; nothing here writes to the store. */
internal sealed interface ProfitabilityAction {
    data object Retry : ProfitabilityAction
    data class SelectCampaign(val choice: CampaignChoice) : ProfitabilityAction
    data class SelectComparison(val mode: ComparisonMode) : ProfitabilityAction
}
