package com.jamarglex.manijero.cuaderno

/**
 * Whether the money list could be read, so the screen never shows a silent empty store.
 */
internal enum class IngresosApiState {
    READY,
    UNREADABLE,
}

/** The one message the money list shows after a confirmed write. */
internal enum class IngresosNotice {
    SAVED,
    CHANGED,
    REMOVED,
}

/**
 * Everything a save must name about one amount of money received, computed from the typed values
 * only. The amount is required: an ingreso with no amount is never stored and never inferred from a
 * delivery.
 */
internal data class IngresoFormValidation(
    val date: CuadernoDate?,
    val dateProblem: RecordDateProblem?,
    val amountCents: Long?,
    val amountProblem: CuadernoFieldProblem?,
    val categoryKnown: Boolean = true,
    val landProblem: LandPickerProblem? = null,
) {
    val isValid: Boolean
        get() = date != null && amountCents != null && amountProblem == null && categoryKnown &&
            landProblem == null

    val hasFieldProblem: Boolean get() = !isValid
}

/**
 * Pure state for one money form: the land checklist, the campaña choice, the three date fields, the amount,
 * the refusal flags. Every typed value is kept verbatim; no clock and no store is touched here.
 */
internal data class IngresoFormState(
    val picker: LandPickerState,
    /** The land's name when the form was opened from one land's screen, for the intro sentence. */
    val landName: String?,
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val selected: CampaignChoice? = null,
    val includeNew: CampaignChoice.New? = null,
    val editingId: String? = null,
    val day: String = "",
    val month: String = "",
    val year: String = "",
    val category: String = DEFAULT_INGRESO_CATEGORY_ID,
    val amount: String = "",
    val showProblems: Boolean = false,
    val storageFailed: Boolean = false,
    val campaignProblem: GastoCampaignProblem? = null,
) {
    val isEditing: Boolean get() = editingId != null

    /**
     * Everything a save must name, computed from the typed values only. A typed `0` is read as no
     * money received, so it shows `Falta el importe.` instead of a false "too big" problem.
     */
    fun validation(): IngresoFormValidation {
        val date = parseRecordDate(day, month, year)
        val amountParsed = parseCuadernoNumber(
            raw = amount,
            scale = 2,
            maxValue = MAX_CENTS,
            minValue = 0,
        )
        return IngresoFormValidation(
            date = (date as? ParsedRecordDate.Valid)?.date,
            dateProblem = (date as? ParsedRecordDate.Invalid)?.problem,
            amountCents = (amountParsed as? ParsedCuadernoNumber.Present)?.value?.takeIf { it >= 1 },
            amountProblem = (amountParsed as? ParsedCuadernoNumber.Invalid)?.problem,
            categoryKnown = BUILT_IN_INGRESO_CATEGORIES.any { it.id == category },
            landProblem = picker.problem(),
        )
    }

    /** The draft for a fully validated form, with the campaign the controller resolved. */
    fun toDraft(campaignId: String): IngresoDraft {
        val valid = validation()
        return IngresoDraft(
            campaignId = campaignId,
            lands = picker.targets(),
            split = picker.effectiveSplit,
            date = requireNotNull(valid.date) { "A valid ingreso needs its date" },
            categoryId = category,
            amount = amount.trim(),
        )
    }

    companion object {
        /** A new form with the shared March campaña offered for creation; [picker] holds the entry's ticks. */
        fun newFor(
            picker: LandPickerState,
            landName: String?,
            today: CuadernoDate,
            campaigns: List<Campaña>,
            selected: CampaignChoice?,
        ): IngresoFormState = IngresoFormState(
            picker = picker,
            landName = landName,
            today = today,
            campaigns = campaigns,
            selected = selected,
            includeNew = campaignCreationChoice(today),
            day = today.day.toString(),
            month = today.month.toString(),
            year = today.year.toString(),
        )

        /** Every stored value prefilled exactly, so an edit changes only what the person changes. */
        fun fromIngreso(
            ingreso: Ingreso,
            picker: LandPickerState,
            landName: String?,
            today: CuadernoDate,
            campaigns: List<Campaña>,
        ): IngresoFormState {
            val campaign = campaigns.firstOrNull { it.id == ingreso.campaignId }
            return IngresoFormState(
                picker = picker,
                landName = landName,
                today = today,
                campaigns = campaigns,
                selected = campaign?.let { CampaignChoice.Stored(it) },
                includeNew = campaignCreationChoice(today),
                editingId = ingreso.id,
                day = ingreso.date.day.toString(),
                month = ingreso.date.month.toString(),
                year = ingreso.date.year.toString(),
                category = ingreso.categoryId,
                amount = centsInputText(ingreso.amountCents),
            )
        }
    }
}

/** The pure transitions of one money form; saving needs the store and lives in the controller. */
internal sealed interface IngresoFormAction {
    data class CampaignSelected(val choice: CampaignChoice) : IngresoFormAction
    data class DayChanged(val value: String) : IngresoFormAction
    data class MonthChanged(val value: String) : IngresoFormAction
    data class YearChanged(val value: String) : IngresoFormAction
    data class CategorySelected(val categoryId: String) : IngresoFormAction
    data class AmountChanged(val value: String) : IngresoFormAction
    data class LandToggled(val landId: String) : IngresoFormAction
    data class SplitChosen(val mode: SplitMode) : IngresoFormAction
    data object Save : IngresoFormAction
}

/** The field transitions, all pure; changing a field clears a refusal that no longer applies. */
internal fun IngresoFormState.reduce(action: IngresoFormAction): IngresoFormState = when (action) {
    IngresoFormAction.Save -> this

    is IngresoFormAction.CampaignSelected -> copy(
        selected = action.choice,
        showProblems = false,
        storageFailed = false,
        campaignProblem = null,
    )

    is IngresoFormAction.DayChanged -> copy(
        day = action.value,
        showProblems = false,
        storageFailed = false,
    ).withDateTicks()

    is IngresoFormAction.MonthChanged -> copy(
        month = action.value,
        showProblems = false,
        storageFailed = false,
    ).withDateTicks()

    is IngresoFormAction.YearChanged -> copy(
        year = action.value,
        showProblems = false,
        storageFailed = false,
    ).withDateTicks()

    is IngresoFormAction.LandToggled -> copy(
        picker = picker.toggle(action.landId),
        showProblems = false,
        storageFailed = false,
    )

    is IngresoFormAction.SplitChosen -> copy(
        picker = picker.withSplit(action.mode),
        showProblems = false,
        storageFailed = false,
    )

    is IngresoFormAction.CategorySelected -> copy(
        category = action.categoryId,
        showProblems = false,
        storageFailed = false,
    )

    is IngresoFormAction.AmountChanged -> copy(
        amount = action.value,
        showProblems = false,
        storageFailed = false,
    )
}

/** Re-applies the date ticks for the typed date while no checkbox was touched. */
private fun IngresoFormState.withDateTicks(): IngresoFormState {
    val date = (parseRecordDate(day, month, year) as? ParsedRecordDate.Valid)?.date
    return copy(picker = picker.withDate(date))
}

/**
 * One list row: the stored ingreso and what this list counts for it: the viewed land's share on a
 * land's list, the full amount on the shared list.
 */
internal data class IngresoRowState(val ingreso: Ingreso, val amountCents: Long = ingreso.amountCents)

/**
 * Pure state for the `Dinero recibido` list: the land, the viewed campaña, its amounts newest first,
 * the total (never `0 €` when there is none), the guarded read state, one notice, and the one open
 * delete confirmation. Nothing here reads a delivery: money is recorded on its own.
 */
internal data class IngresosListState(
    val landId: String? = null,
    val landName: String? = null,
    /** `true` for the all-lands list: rows are exactly the ingresos of two or more lands, in full. */
    val shared: Boolean = false,
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val selected: CampaignChoice? = null,
    val rows: List<IngresoRowState> = emptyList(),
    val ingresosCents: Long? = null,
    val apiState: IngresosApiState = IngresosApiState.READY,
    val notice: IngresosNotice? = null,
    val deleteId: String? = null,
    val deleteFailed: Boolean = false,
) {
    /** The label the empty sentence names, including a campaña that only exists on save. */
    val campaignLabel: String
        get() = when (val choice = selected) {
            is CampaignChoice.Stored -> choice.campaign.label
            is CampaignChoice.New -> choice.label
            null -> CampaignLabel.forDate(today).text
        }
}

/** What the person did on the `Dinero recibido` list. */
internal sealed interface IngresosAction {
    data object Retry : IngresosAction
    data class SelectCampaign(val choice: CampaignChoice) : IngresosAction
    data object StartAdd : IngresosAction
    data class StartEdit(val ingresoId: String) : IngresosAction
    data class AskDelete(val ingresoId: String) : IngresosAction
    data object ConfirmDelete : IngresosAction
    data object CancelDelete : IngresosAction
}
