package com.jamarglex.manijero.cuaderno

/** Whether the cuaderno could be read, so neither the card nor the detail invents a figure. */
internal enum class AllLandsApiState {
    READY,
    UNREADABLE,
}

/**
 * The read-only all-lands card on `Mis terrenos`: the campaña choice and the figures of every land
 * together. It is a plain projection of [AllLandsState], so the lands screen depends on nothing but
 * what it renders.
 *
 * [campaignLabel] is `null` when the store holds no campaña, so the card never names one it cannot
 * read; [totals] keeps an absent side `null` (`Sin datos`), never zero.
 */
data class AllLandsCardState(
    val campaigns: List<Campaña> = emptyList(),
    val today: CuadernoDate,
    val selected: CampaignChoice? = null,
    val totals: CuadernoTotals = CuadernoTotals(),
) {
    /** The stored campaña label the card may name, or `null` when there is no campaña at all. */
    val campaignLabel: String?
        get() = (selected as? CampaignChoice.Stored)?.campaign?.label

    /** Whether the campaña has no apunte at all, so the card may say so instead of three figures. */
    val isEmpty: Boolean
        get() = totals.gastosCents == null && totals.ingresosCents == null
}

/**
 * Pure state for the all-lands `Cuaderno` detail: the campaña choice, the all-lands totals
 * [campaignTotals] derives, the per-land breakdown [campaignBreakdown] derives, and the general
 * gastos share [generalGastosCents] derives. Nothing here reads the store or a clock.
 *
 * While [apiState] is [AllLandsApiState.UNREADABLE] nothing was read, so [cardState] is `null` and
 * the screen shows the read failure and its retry alone, with no figure and no `Sin datos`.
 */
internal data class AllLandsState(
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val selected: CampaignChoice? = null,
    val totals: CuadernoTotals = CuadernoTotals(),
    val breakdown: List<BreakdownRow> = emptyList(),
    val categories: CategoryTotals = CategoryTotals(),
    val generalCents: Long? = null,
    val comparisonMode: ComparisonMode? = null,
    val comparison: CampaignComparison? = null,
    val apiState: AllLandsApiState = AllLandsApiState.READY,
) {
    /** The label of the stored campaña being read, or `null` when there is none. */
    val campaignLabel: String?
        get() = (selected as? CampaignChoice.Stored)?.campaign?.label

    /** The lands-screen card, absent while the store could not be read. */
    val cardState: AllLandsCardState?
        get() = if (apiState == AllLandsApiState.UNREADABLE) {
            null
        } else {
            AllLandsCardState(
                campaigns = campaigns,
                today = today,
                selected = selected,
                totals = totals,
            )
        }
}

/** What the person did on the all-lands detail; nothing here writes to the store. */
internal sealed interface AllLandsAction {
    data object Retry : AllLandsAction
    data class SelectCampaign(val choice: CampaignChoice) : AllLandsAction
    data class SelectComparison(val mode: ComparisonMode) : AllLandsAction
}
