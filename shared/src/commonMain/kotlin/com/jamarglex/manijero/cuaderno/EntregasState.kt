package com.jamarglex.manijero.cuaderno

/**
 * Whether the `Aceituna entregada` list could be read, so the screen never shows a silent empty
 * store.
 */
internal enum class EntregasApiState {
    READY,
    UNREADABLE,
}

/** The one message the delivery list shows after a confirmed write. */
internal enum class EntregasNotice {
    SAVED,
    CHANGED,
    REMOVED,
}

/**
 * Litres of oil in tenths for typed values, using the stored [Entrega]'s own formula so the form's
 * preview can never disagree with what a save stores. `null` when the weight or the prueba is absent
 * or outside its stored range: a pending prueba never previews as `0`.
 */
internal fun entregaLitresTenths(weightGrams: Long?, pruebaTenths: Long?): Long? {
    if (weightGrams == null || pruebaTenths == null) return null
    if (weightGrams !in 1..MAX_THOUSANDTHS) return null
    if (pruebaTenths !in 0..MAX_RENDIMIENTO_TENTHS) return null
    return Entrega(
        id = "vista-previa",
        campaignId = "vista-previa",
        landId = "vista-previa",
        date = CuadernoDate(2000, 1, 1),
        weightGrams = weightGrams,
        rendimientoTenths = pruebaTenths,
        origin = EntregaOrigin.VUELO,
    ).litresTenths
}

/**
 * Everything a save must name about one delivery, computed from the typed values only.
 *
 * [isValid] means a draft can be handed to the repository. A blank prueba is not a problem: it is
 * the pending state, and [litresTenths] stays `null` instead of becoming `0`.
 */
internal data class EntregaFormValidation(
    val date: CuadernoDate?,
    val dateProblem: RecordDateProblem?,
    val originMissing: Boolean,
    val weightGrams: Long?,
    val weightProblem: CuadernoFieldProblem?,
    val pruebaTenths: Long?,
    val pruebaProblem: CuadernoFieldProblem?,
) {
    /** The litres line the form shows before saving, or `null` while a figure is not known. */
    val litresTenths: Long?
        get() = entregaLitresTenths(weightGrams, pruebaTenths)

    val isValid: Boolean
        get() = date != null &&
            !originMissing &&
            weightGrams != null &&
            weightProblem == null &&
            pruebaProblem == null

    val hasFieldProblem: Boolean get() = !isValid
}

/**
 * Pure state for one delivery form.
 *
 * Every typed value is kept verbatim, so a refused save never loses what the person wrote. [today]
 * is the injected day and [campaigns] is the store's current list; no clock is read and no store is
 * touched here. A new form opens on today and on `Vuelo`; an edit shows exactly the stored values,
 * and [origin] stays `null` only when the person has not chosen one.
 */
internal data class EntregaFormState(
    val landId: String,
    val landName: String,
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val selected: CampaignChoice? = null,
    val includeNew: CampaignChoice.New? = null,
    val editingId: String? = null,
    val day: String = "",
    val month: String = "",
    val year: String = "",
    val origin: EntregaOrigin? = null,
    val weight: String = "",
    val prueba: String = "",
    val showProblems: Boolean = false,
    val storageFailed: Boolean = false,
    val campaignProblem: GastoCampaignProblem? = null,
) {
    val isEditing: Boolean get() = editingId != null

    /** The stored campaign the form is saving into, if it is not a new one. */
    val storedChoice: CampaignChoice.Stored?
        get() = selected as? CampaignChoice.Stored

    /** Everything a save must name, computed from the typed values only. */
    fun validation(): EntregaFormValidation {
        val date = parseRecordDate(day, month, year)
        val weightParsed = parseCuadernoNumber(weight, scale = 3, maxValue = MAX_THOUSANDTHS)
        val pruebaParsed = parseCuadernoNumber(
            raw = prueba,
            scale = 1,
            maxValue = MAX_RENDIMIENTO_TENTHS,
            minValue = 0,
        )
        return EntregaFormValidation(
            date = (date as? ParsedRecordDate.Valid)?.date,
            dateProblem = (date as? ParsedRecordDate.Invalid)?.problem,
            originMissing = origin == null,
            weightGrams = (weightParsed as? ParsedCuadernoNumber.Present)?.value,
            weightProblem = (weightParsed as? ParsedCuadernoNumber.Invalid)?.problem,
            pruebaTenths = (pruebaParsed as? ParsedCuadernoNumber.Present)?.value,
            pruebaProblem = (pruebaParsed as? ParsedCuadernoNumber.Invalid)?.problem,
        )
    }

    /**
     * The draft for a fully validated form, with the campaign the controller resolved (creating it
     * first when needed). A blank prueba field is stored as no prueba, which returns a stored
     * delivery to pending; that is the only way to correct a cooperative figure entered wrongly.
     */
    fun toDraft(campaignId: String): EntregaDraft {
        val valid = validation()
        return EntregaDraft(
            campaignId = campaignId,
            landId = landId,
            date = requireNotNull(valid.date) { "A valid delivery needs its date" },
            weightKilos = weight.trim(),
            origin = requireNotNull(origin) { "A valid delivery needs its origin" },
            rendimiento = prueba.trim().ifEmpty { null },
        )
    }

    companion object {
        /** A new form for [landId], with the shared March campaña offered for creation. */
        fun newFor(
            landId: String,
            landName: String,
            today: CuadernoDate,
            campaigns: List<Campaña>,
            selected: CampaignChoice?,
        ): EntregaFormState = EntregaFormState(
            landId = landId,
            landName = landName,
            today = today,
            campaigns = campaigns,
            selected = selected,
            includeNew = campaignCreationChoice(today),
            day = today.day.toString(),
            month = today.month.toString(),
            year = today.year.toString(),
            origin = EntregaOrigin.VUELO,
        )

        /** Every stored value prefilled exactly, so an edit changes only what the person changes. */
        fun fromEntrega(
            entrega: Entrega,
            landName: String,
            today: CuadernoDate,
            campaigns: List<Campaña>,
        ): EntregaFormState {
            val campaign = campaigns.firstOrNull { it.id == entrega.campaignId }
            return EntregaFormState(
                landId = entrega.landId,
                landName = landName,
                today = today,
                campaigns = campaigns,
                selected = campaign?.let { CampaignChoice.Stored(it) },
                includeNew = campaignCreationChoice(today),
                editingId = entrega.id,
                day = entrega.date.day.toString(),
                month = entrega.date.month.toString(),
                year = entrega.date.year.toString(),
                origin = entrega.origin,
                weight = quantityInputText(entrega.weightGrams),
                prueba = entrega.rendimientoTenths?.let(::percentInputText).orEmpty(),
            )
        }
    }
}

/** The pure transitions of one delivery form; saving needs the store and lives in the controller. */
internal sealed interface EntregaFormAction {
    data class CampaignSelected(val choice: CampaignChoice) : EntregaFormAction
    data class DayChanged(val value: String) : EntregaFormAction
    data class MonthChanged(val value: String) : EntregaFormAction
    data class YearChanged(val value: String) : EntregaFormAction
    data class OriginSelected(val origin: EntregaOrigin) : EntregaFormAction
    data class WeightChanged(val value: String) : EntregaFormAction
    data class PruebaChanged(val value: String) : EntregaFormAction
    data object Save : EntregaFormAction
}

/**
 * The field transitions, all pure. Changing any field clears the refusal that no longer describes
 * the screen, so the caution never survives a corrected value.
 */
internal fun EntregaFormState.reduce(action: EntregaFormAction): EntregaFormState = when (action) {
    EntregaFormAction.Save -> this

    is EntregaFormAction.CampaignSelected -> copy(
        selected = action.choice,
        showProblems = false,
        storageFailed = false,
        campaignProblem = null,
    )

    is EntregaFormAction.DayChanged -> copy(
        day = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is EntregaFormAction.MonthChanged -> copy(
        month = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is EntregaFormAction.YearChanged -> copy(
        year = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is EntregaFormAction.OriginSelected -> copy(
        origin = action.origin,
        showProblems = false,
        storageFailed = false,
    )

    is EntregaFormAction.WeightChanged -> copy(
        weight = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is EntregaFormAction.PruebaChanged -> copy(
        prueba = action.value,
        showProblems = false,
        storageFailed = false,
    )
}

/**
 * Pure state for the `Aceituna entregada` list: the land, the viewed campaña, its deliveries newest
 * first, the kilos always, the litres of the known pruebas with their pending count, the oldest
 * pending delivery the header action targets, the guarded read state, one notice, and the one open
 * delete confirmation. Nothing here writes or reads a clock.
 */
internal data class EntregasListState(
    val landId: String = "",
    val landName: String = "",
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val selected: CampaignChoice? = null,
    val rows: List<Entrega> = emptyList(),
    val kgTotalGrams: Long? = null,
    val litresTenthsOfKnown: Long? = null,
    val pendingPruebas: Int = 0,
    val oldestPendingId: String? = null,
    val apiState: EntregasApiState = EntregasApiState.READY,
    val notice: EntregasNotice? = null,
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

    /** The delivery the header's single `Completar la prueba` action opens. */
    val oldestPending: Entrega?
        get() = oldestPendingId?.let { id -> rows.firstOrNull { it.id == id } }
}

/** What the person did on the `Aceituna entregada` list. */
internal sealed interface EntregasAction {
    data object Retry : EntregasAction
    data class SelectCampaign(val choice: CampaignChoice) : EntregasAction
    data object StartAdd : EntregasAction
    data class StartEdit(val entregaId: String) : EntregasAction

    /** Opens the oldest pending delivery to fill its prueba. */
    data object StartOldestPending : EntregasAction
    data class AskDelete(val entregaId: String) : EntregasAction
    data object ConfirmDelete : EntregasAction
    data object CancelDelete : EntregasAction
}
