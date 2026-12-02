package com.jamarglex.manijero.cuaderno

/** Whether the campañas list could be read, so the screen never shows a silent empty store. */
enum class CampaignsApiState {
    READY,
    UNREADABLE,
}

/** The one message the `Campañas` screen shows after a save. */
enum class CampaignsNotice {
    SAVED,
    SAVE_FAILED,
    ADDED,
    ADD_FAILED,
}

/** Why a typed range cannot be saved even though both dates are real. */
sealed interface CampaignRangeError {
    /** The end is not after the start. */
    data object Order : CampaignRangeError

    /** The range shares a day with the campaña named [label]. */
    data class Overlap(val label: String) : CampaignRangeError
}

/**
 * Pure state for the `Campañas` screen.
 *
 * [today] is read once from the injected clock when the screen opens, so every state line and every
 * rule below takes the same day and no composition-time clock read exists. [outsideRecords] counts,
 * per campaña, the stored records whose own date falls outside its range; the number is only shown,
 * never used to move a record. The six text fields keep exactly what the person typed, and
 * [editingId] is the only campaña the editor may save.
 */
data class CampaignsState(
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val outsideRecords: Map<String, Int> = emptyMap(),
    val apiState: CampaignsApiState = CampaignsApiState.READY,
    val editingId: String? = null,
    val startDay: String = "",
    val startMonth: String = "",
    val startYear: String = "",
    val endDay: String = "",
    val endMonth: String = "",
    val endYear: String = "",
    val startProblem: CampaignDateProblem? = null,
    val endProblem: CampaignDateProblem? = null,
    val rangeError: CampaignRangeError? = null,
    val notice: CampaignsNotice? = null,
    val adding: Boolean = false,
    val newYear: String = "",
    val labelProblem: NewCampaignLabelProblem? = null,
) {
    /** The campaña the editor is changing, or `null` when no editor is open. */
    val editingCampaign: Campaña?
        get() = editingId?.let { id -> campaigns.firstOrNull { it.id == id } }
}

/** What the person did on the `Campañas` screen. */
sealed interface CampaignsAction {
    /** Read the store again after it could not be opened. */
    data object Retry : CampaignsAction

    /** Open the inline editor for one stored campaña with its stored dates prefilled. */
    data class StartEdit(val campaignId: String) : CampaignsAction

    /** Close the editor without writing; every record stays where it is. */
    data object CancelEdit : CampaignsAction

    data class StartDayChanged(val value: String) : CampaignsAction
    data class StartMonthChanged(val value: String) : CampaignsAction
    data class StartYearChanged(val value: String) : CampaignsAction
    data class EndDayChanged(val value: String) : CampaignsAction
    data class EndMonthChanged(val value: String) : CampaignsAction
    data class EndYearChanged(val value: String) : CampaignsAction

    /** Open the add form with the suggested first year and its March dates prefilled. */
    data object StartAdd : CampaignsAction

    /** The typed first year of the new campaña changed. */
    data class NewYearChanged(val value: String) : CampaignsAction

    /** Validate the typed range and, when it fits, save exactly the editing campaña's dates. */
    data object Save : CampaignsAction
}

/**
 * The field and editor transitions, all pure. [CampaignsAction.Retry] and [CampaignsAction.Save]
 * need the store, so the controller handles them and this reducer leaves the state untouched.
 * Changing any field clears the errors that no longer describe what is on screen.
 */
fun CampaignsState.reduce(action: CampaignsAction): CampaignsState = when (action) {
    CampaignsAction.Retry,
    CampaignsAction.Save,
    -> this

    CampaignsAction.StartAdd -> {
        val year = if (apiState == CampaignsApiState.READY && editingId == null && !adding) {
            suggestedNewCampaignYear(campaigns, today)
        } else {
            null
        }
        if (year == null) {
            this
        } else {
            withDefaultDates(CampaignLabel(year)).copy(
                adding = true,
                newYear = year.toString(),
                labelProblem = null,
                startProblem = null,
                endProblem = null,
                rangeError = null,
                notice = null,
            )
        }
    }

    is CampaignsAction.NewYearChanged -> if (!adding) {
        this
    } else {
        val parsed = parseNewCampaignYear(action.value, campaigns)
        val base = if (parsed is ParsedNewCampaignYear.Label) withDefaultDates(parsed.label) else this
        base.copy(
            newYear = action.value,
            labelProblem = null,
            startProblem = if (parsed is ParsedNewCampaignYear.Label) null else startProblem,
            endProblem = if (parsed is ParsedNewCampaignYear.Label) null else endProblem,
            rangeError = null,
            notice = null,
        )
    }

    is CampaignsAction.StartEdit -> {
        val campaign = campaigns.firstOrNull { it.id == action.campaignId }
        if (campaign == null || adding) {
            this
        } else {
            copy(
                editingId = campaign.id,
                startDay = campaign.start.day.toString(),
                startMonth = campaign.start.month.toString(),
                startYear = campaign.start.year.toString(),
                endDay = campaign.end.day.toString(),
                endMonth = campaign.end.month.toString(),
                endYear = campaign.end.year.toString(),
                startProblem = null,
                endProblem = null,
                rangeError = null,
                notice = null,
            )
        }
    }

    CampaignsAction.CancelEdit -> copy(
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
        notice = null,
    )

    is CampaignsAction.StartDayChanged -> copy(
        startDay = action.value,
        startProblem = null,
        rangeError = null,
        notice = null,
    )

    is CampaignsAction.StartMonthChanged -> copy(
        startMonth = action.value,
        startProblem = null,
        rangeError = null,
        notice = null,
    )

    is CampaignsAction.StartYearChanged -> copy(
        startYear = action.value,
        startProblem = null,
        rangeError = null,
        notice = null,
    )

    is CampaignsAction.EndDayChanged -> copy(
        endDay = action.value,
        endProblem = null,
        rangeError = null,
        notice = null,
    )

    is CampaignsAction.EndMonthChanged -> copy(
        endMonth = action.value,
        endProblem = null,
        rangeError = null,
        notice = null,
    )

    is CampaignsAction.EndYearChanged -> copy(
        endYear = action.value,
        endProblem = null,
        rangeError = null,
        notice = null,
    )
}

private fun CampaignsState.withDefaultDates(label: CampaignLabel): CampaignsState = copy(
    startDay = label.defaultStart.day.toString(),
    startMonth = label.defaultStart.month.toString(),
    startYear = label.defaultStart.year.toString(),
    endDay = label.defaultEnd.day.toString(),
    endMonth = label.defaultEnd.month.toString(),
    endYear = label.defaultEnd.year.toString(),
)

/**
 * How many stored records of [campaign] carry a date outside its stored range. Counting only reads:
 * no record is moved, re-dated, or hidden by this number.
 */
fun recordsOutsideRange(snapshot: CuadernoSnapshot, campaign: Campaña): Int {
    fun outside(date: CuadernoDate): Boolean = date < campaign.start || date > campaign.end
    // A spread gasto never counts: its date is the purchase day, not a part's day.
    return snapshot.gastos.count { it.spread == null && it.campaignId == campaign.id && outside(it.date) } +
        snapshot.entregas.count { it.campaignId == campaign.id && outside(it.date) } +
        snapshot.ingresos.count { it.campaignId == campaign.id && outside(it.date) }
}
