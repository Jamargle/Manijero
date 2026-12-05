package com.jamarglex.manijero.cuaderno

/**
 * Whether the `Gastos` list could be read, so the screen never shows a silent empty store.
 */
internal enum class GastosApiState {
    READY,
    UNREADABLE,
}

/** The one message the list shows after a confirmed write. */
internal enum class GastosNotice {
    SAVED,
    CHANGED,
    REMOVED,
}

/** Why the three typed date fields cannot become a record date. */
internal enum class RecordDateProblem {
    /** All three fields are blank. */
    MISSING,

    /** Only some of the three fields are filled. */
    INCOMPLETE,

    /** A non-numeric value, a month outside 1–12, or a day the month does not have. */
    IMPOSSIBLE,

    /** The year is not four digits or is outside 1000–9999. */
    YEAR,
}

/** The result of reading a record's three date fields. */
internal sealed interface ParsedRecordDate {
    data class Valid(val date: CuadernoDate) : ParsedRecordDate

    data class Invalid(val problem: RecordDateProblem) : ParsedRecordDate
}

/**
 * Reads a record's `day`, `month` and `year` with the accepted [parseCampaignDate] rules, adding the
 * one record-specific outcome: all three blank is [RecordDateProblem.MISSING], while a partly blank
 * date is the selector's own `Escribe el día, el mes y el año.` error.
 */
internal fun parseRecordDate(day: String, month: String, year: String): ParsedRecordDate {
    if (day.isBlank() && month.isBlank() && year.isBlank()) {
        return ParsedRecordDate.Invalid(RecordDateProblem.MISSING)
    }
    return when (val parsed = parseCampaignDate(day, month, year)) {
        is ParsedCampaignDate.Parsed -> ParsedRecordDate.Valid(parsed.date)
        ParsedCampaignDate.Incomplete -> ParsedRecordDate.Invalid(RecordDateProblem.INCOMPLETE)
        ParsedCampaignDate.Impossible -> ParsedRecordDate.Invalid(RecordDateProblem.IMPOSSIBLE)
        ParsedCampaignDate.YearOutOfRange -> ParsedRecordDate.Invalid(RecordDateProblem.YEAR)
    }
}

/** Why one typed field cannot be stored, before the repository is called. */
internal enum class CuadernoFieldProblem {
    /** A required field is blank. */
    MISSING,

    /** The text is not a plain unsigned decimal with at most one comma or dot. */
    INVALID,

    /** The value is outside the stored range, including zero where the store needs a positive value. */
    TOO_BIG,

    /** A text value is longer than its stored limit. */
    TOO_LONG,

    /**
     * A product line or the jornales add up to no whole céntimo, so the store would have nothing to
     * keep. Neither field alone is wrong, so the refusal is reported on the price field.
     */
    NO_AMOUNT,
}

/** The result of reading one numeric form field. */
internal sealed interface ParsedCuadernoNumber {
    data class Present(val value: Long) : ParsedCuadernoNumber

    data object Absent : ParsedCuadernoNumber

    data class Invalid(val problem: CuadernoFieldProblem) : ParsedCuadernoNumber
}

/**
 * Reads [raw] exactly as [CuadernoNumbers.parseScaled] does, but returns the refusal instead of
 * throwing so a field can name its own problem. A blank value is [ParsedCuadernoNumber.Absent]; a
 * value outside [minValue]..[maxValue] is [CuadernoFieldProblem.TOO_BIG], since the copy table has
 * no separate "too small" sentence. [minValue] is `1` for a required positive value and `0` for a
 * field where zero is real, such as the prueba.
 */
internal fun parseCuadernoNumber(
    raw: String,
    scale: Int,
    maxValue: Long,
    minValue: Long = 1,
): ParsedCuadernoNumber {
    val text = raw.trim()
    if (text.isEmpty()) return ParsedCuadernoNumber.Absent
    val separators = text.count { it == ',' || it == '.' }
    val invalid = separators > 1 ||
        text.any { it !in '0'..'9' && it != ',' && it != '.' } ||
        text.none { it in '0'..'9' }
    if (invalid) return ParsedCuadernoNumber.Invalid(CuadernoFieldProblem.INVALID)
    return try {
        val value = CuadernoNumbers.parseScaled(text, scale, minValue, maxValue)
        if (value == null) {
            ParsedCuadernoNumber.Invalid(CuadernoFieldProblem.INVALID)
        } else {
            ParsedCuadernoNumber.Present(value)
        }
    } catch (_: IllegalArgumentException) {
        ParsedCuadernoNumber.Invalid(CuadernoFieldProblem.TOO_BIG)
    }
}

/** The category a form is pointing at: a built-in, a stored custom one, or one to create on save. */
internal sealed interface GastoCategoryChoice {
    data class BuiltIn(val category: BuiltInGastoCategory) : GastoCategoryChoice

    data class Custom(val category: GastoCategory) : GastoCategoryChoice

    /** `Otra categoría…`: the name is written only together with a valid gasto's save. */
    data object New : GastoCategoryChoice
}

/** Why a category name cannot be stored. */
internal enum class GastoCategoryProblem {
    BLANK,
    TAKEN,
    TOO_LONG,
}

/**
 * Why the campaña a save would create cannot be created. It mirrors the accepted [CampaignFit]: a
 * stored campaña already carries the label, or its dates and the new range share a day. Retrying the
 * same save cannot fix either, so the form names the campaña to choose instead.
 */
internal sealed interface GastoCampaignProblem {
    data object LabelTaken : GastoCampaignProblem

    data class Overlaps(val label: String) : GastoCampaignProblem
}

/**
 * Whether [name] can become a category: trimmed, no longer than the stored limit, and different in
 * any case from a built-in label or another stored category. [excludeId] is the category being
 * renamed, so keeping its own name is allowed.
 */
internal fun categoryNameProblem(
    name: String,
    categories: List<GastoCategory>,
    excludeId: String? = null,
): GastoCategoryProblem? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> GastoCategoryProblem.BLANK
        trimmed.length > MAX_CATEGORY_NAME_LENGTH -> GastoCategoryProblem.TOO_LONG
        BUILT_IN_GASTO_CATEGORIES.any { it.label.equals(trimmed, ignoreCase = true) } ->
            GastoCategoryProblem.TAKEN
        categories.any { it.id != excludeId && it.name.equals(trimmed, ignoreCase = true) } ->
            GastoCategoryProblem.TAKEN
        else -> null
    }
}

/** One product row exactly as typed; a row whose four fields are blank is dropped on save. */
internal data class ProductLineFormState(
    val name: String = "",
    val quantity: String = "",
    val unit: String = "",
    val price: String = "",
) {
    val isBlank: Boolean
        get() = name.isBlank() && quantity.isBlank() && unit.isBlank() && price.isBlank()
}

internal data class ProductLineProblems(
    val name: CuadernoFieldProblem? = null,
    val quantity: CuadernoFieldProblem? = null,
    val unit: CuadernoFieldProblem? = null,
    val price: CuadernoFieldProblem? = null,
) {
    val hasAny: Boolean
        get() = name != null || quantity != null || unit != null || price != null
}

/** One product row's parsed value and the problems a save must name. */
internal data class ProductLineValidation(
    val raw: ProductLineFormState,
    val isBlank: Boolean,
    val problems: ProductLineProblems,
    val line: ProductLine?,
)

internal data class JornalesProblems(
    val days: CuadernoFieldProblem? = null,
    val price: CuadernoFieldProblem? = null,
) {
    val hasAny: Boolean get() = days != null || price != null
}

/**
 * Everything one save needs to know about the form, computed from the typed text only.
 *
 * [isValid] means a draft can be handed to the repository; [hasFieldProblem] is its negation and is
 * what shows the shared caution. A blank optional row is not a problem and is not part of the draft.
 */
internal data class GastoFormValidation(
    val date: CuadernoDate?,
    val dateProblem: RecordDateProblem?,
    val categoryMissing: Boolean,
    val categoryProblem: GastoCategoryProblem?,
    val descriptionProblem: CuadernoFieldProblem?,
    val amountCents: Long?,
    val amountProblem: CuadernoFieldProblem?,
    val products: List<ProductLineValidation>,
    val jornales: Jornales?,
    val jornalesProblems: JornalesProblems,
    val jornalesRequired: Boolean,
    val missingAmount: Boolean,
    val totalCents: Long?,
    val landProblem: LandPickerProblem? = null,
    /** The total the land split previews: set only while every amount field is valid. */
    val previewCents: Long? = null,
    /** The valid spread the form hands over, or `null` when the option is off or refused. */
    val spreadPlan: SpreadPlan? = null,
    val spreadCountProblem: SpreadCountProblem? = null,
    /** `true` when the typed end date is not inside a stored campaña of the gasto's series. */
    val spreadEndProblem: Boolean = false,
    /** `true` when the ending kept from before no longer falls inside the gasto's campañas. */
    val spreadEndOutside: Boolean = false,
) {
    val isValid: Boolean
        get() = date != null &&
            spreadCountProblem == null &&
            !spreadEndProblem &&
            !spreadEndOutside &&
            landProblem == null &&
            !categoryMissing &&
            categoryProblem == null &&
            descriptionProblem == null &&
            amountProblem == null &&
            products.all { it.isBlank || (it.line != null && !it.problems.hasAny) } &&
            (!jornalesRequired || (jornales != null && !jornalesProblems.hasAny)) &&
            !missingAmount

    val hasFieldProblem: Boolean get() = !isValid
}

/**
 * Pure state for one gasto form.
 *
 * Every typed value is kept verbatim, so a refused save never loses what the person wrote. [today]
 * is the injected day, [campaigns] and [categories] are the store's current lists, and [includeNew]
 * is the March campaña a valid save may create. No clock is read and no store is touched here.
 */
internal data class GastoFormState(
    val picker: LandPickerState,
    /** The land's name when the form was opened from one land's screen, for the intro sentence. */
    val landName: String?,
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val categories: List<GastoCategory> = emptyList(),
    val selected: CampaignChoice? = null,
    val includeNew: CampaignChoice.New? = null,
    val editingId: String? = null,
    val day: String = "",
    val month: String = "",
    val year: String = "",
    val category: GastoCategoryChoice? = null,
    val newCategoryName: String = "",
    val renaming: Boolean = false,
    val renameName: String = "",
    val renameProblem: GastoCategoryProblem? = null,
    val categoryRenamed: Boolean = false,
    val categoryFailed: Boolean = false,
    val description: String = "",
    val amount: String = "",
    val productLines: List<ProductLineFormState> = listOf(ProductLineFormState()),
    val jornalesEnabled: Boolean = false,
    val jornalesDays: String = "",
    val jornalesPrice: String = "",
    val showProblems: Boolean = false,
    val storageFailed: Boolean = false,
    val campaignProblem: GastoCampaignProblem? = null,
    /** `Repartir en varias campañas`: off by default. */
    val spreadEnabled: Boolean = false,
    val spreadCount: String = "",
    val spreadEndDay: String = "",
    val spreadEndMonth: String = "",
    val spreadEndYear: String = "",
    /** The plan the gasto being changed was stored with; `Terminar` is offered only when it exists. */
    val spreadOriginal: SpreadPlan? = null,
    /** `Quitar el final` was chosen: the stored ending is dropped when the form is saved. */
    val spreadEndCleared: Boolean = false,
) {
    /** The ending the form still holds: the stored one until `Quitar el final` is chosen. */
    val heldEnding: String? get() = if (spreadEndCleared) null else spreadOriginal?.endedCampaign

    val isEditing: Boolean get() = editingId != null

    /**
     * The campaña the selector may offer to create: the one the typed date falls in while spreading
     * (the first campaña may be the date's own), a campaña already chosen to create, or today's.
     */
    val offeredNew: CampaignChoice.New?
        get() {
            val chosen = selected as? CampaignChoice.New
            if (chosen != null) return chosen
            val date = (parseRecordDate(day, month, year) as? ParsedRecordDate.Valid)?.date
            return if (spreadEnabled && date != null) campaignCreationChoice(date) else includeNew
        }

    /** The campaña the series starts at: the stored one chosen, or the one a save would create. */
    private val firstLabel: CampaignLabel?
        get() = when (val choice = selected) {
            is CampaignChoice.Stored -> CampaignLabel.parse(choice.campaign.label)
            is CampaignChoice.New -> CampaignLabel.parse(choice.label)
            null -> null
        }

    /** The stored campaign the form is saving into, if it is not a new one. */
    val storedChoice: CampaignChoice.Stored?
        get() = selected as? CampaignChoice.Stored

    /** Everything a save must name, computed from the typed values only. */
    fun validation(): GastoFormValidation {
        val date = parseRecordDate(day, month, year)
        val amountParsed = parseCuadernoNumber(amount, scale = 2, maxValue = MAX_CENTS)
        val amountCents = (amountParsed as? ParsedCuadernoNumber.Present)?.value
        val amountProblem = (amountParsed as? ParsedCuadernoNumber.Invalid)?.problem
        val products = productLines.map { it.validation() }
        val jornalesValidation = if (jornalesEnabled) {
            validateJornales(jornalesDays, jornalesPrice)
        } else {
            null
        }
        val categoryProblem = when (val choice = category) {
            null -> null
            is GastoCategoryChoice.BuiltIn -> null
            is GastoCategoryChoice.Custom -> null
            GastoCategoryChoice.New -> categoryNameProblem(newCategoryName, categories)
        }
        val typedProduct = products.any { !it.isBlank }
        val missingAmount = amountCents == null &&
            amountProblem == null &&
            !typedProduct &&
            !jornalesEnabled
        val trimmedDescription = description.trim()
        val descriptionProblem = if (trimmedDescription.length > MAX_DESCRIPTION_LENGTH) {
            CuadernoFieldProblem.TOO_LONG
        } else {
            null
        }
        val amountsValid = amountProblem == null &&
            products.all { it.isBlank || (it.line != null && !it.problems.hasAny) } &&
            (jornalesValidation == null ||
                (jornalesValidation.jornales != null && !jornalesValidation.problems.hasAny))
        val componentTotals = buildList {
            amountCents?.let(::add)
            products.mapNotNullTo(this) { it.line?.totalCents }
            jornalesValidation?.jornales?.let { add(it.totalCents) }
        }
        val previewTotal = componentTotals.takeIf { amountsValid && it.isNotEmpty() }?.sum()
        val spreadCount = parseSpreadCount(spreadCount)
        val spreadCountProblem = when {
            !spreadEnabled -> null
            spreadCount == null -> SpreadCountProblem.INVALID
            previewTotal != null && spreadTooSmall(previewTotal, spreadCount) -> SpreadCountProblem.TOO_SMALL
            else -> null
        }
        val endTyped = spreadOriginal != null &&
            (spreadEndDay.isNotBlank() || spreadEndMonth.isNotBlank() || spreadEndYear.isNotBlank())
        var spreadEndProblem = false
        // The ending is tied to its campaña: it survives a new count or first campaña, and is
        // refused while that campaña would fall outside the gasto's own campañas.
        var endedCampaign: String? = heldEnding
        val first = firstLabel
        if (spreadEnabled && endTyped && spreadCount != null) {
            val endDate = (parseRecordDate(spreadEndDay, spreadEndMonth, spreadEndYear) as? ParsedRecordDate.Valid)?.date
            val number = if (endDate != null && first != null) partContaining(endDate, first, spreadCount, campaigns) else null
            if (number == null) spreadEndProblem = true else endedCampaign = first?.plusYears(number - 1)?.text
        }
        val spreadEndOutside = spreadEnabled && spreadCount != null && !spreadEndProblem &&
            endedCampaign != null && first != null &&
            SpreadPlan(spreadCount, endedCampaign).endedPart(first) == null
        val spreadPlan = if (spreadEnabled && spreadCount != null && spreadCountProblem != SpreadCountProblem.TOO_SMALL) {
            SpreadPlan(spreadCount, endedCampaign)
        } else {
            null
        }
        return GastoFormValidation(
            date = (date as? ParsedRecordDate.Valid)?.date,
            dateProblem = (date as? ParsedRecordDate.Invalid)?.problem,
            categoryMissing = category == null,
            categoryProblem = categoryProblem,
            descriptionProblem = descriptionProblem,
            amountCents = amountCents,
            amountProblem = amountProblem,
            products = products,
            jornales = jornalesValidation?.jornales,
            jornalesProblems = jornalesValidation?.problems ?: JornalesProblems(),
            jornalesRequired = jornalesEnabled,
            missingAmount = missingAmount,
            totalCents = componentTotals.takeIf { it.isNotEmpty() }?.sum(),
            landProblem = picker.problem(),
            previewCents = previewTotal,
            spreadPlan = spreadPlan,
            spreadCountProblem = spreadCountProblem,
            spreadEndProblem = spreadEndProblem,
            spreadEndOutside = spreadEndOutside,
        )
    }

    /**
     * The draft for a fully validated form, with the campaign and category the controller resolved
     * (creating them first when needed). Call only when [validation] is valid.
     */
    fun toDraft(campaignId: String, categoryId: String): GastoDraft {
        val valid = validation()
        return GastoDraft(
            campaignId = campaignId,
            date = requireNotNull(valid.date) { "A valid gasto needs its date" },
            categoryId = categoryId,
            lands = picker.targets(),
            split = picker.effectiveSplit,
            description = description.trim().ifEmpty { null },
            amount = amount.trim().ifEmpty { null },
            productLines = valid.products.filterNot { it.isBlank }.map { product ->
                ProductLineDraft(
                    name = product.raw.name.trim(),
                    quantity = product.raw.quantity.trim(),
                    unit = product.raw.unit.trim(),
                    pricePerUnit = product.raw.price.trim(),
                )
            },
            jornales = if (jornalesEnabled) {
                JornalesDraft(jornalesDays.trim(), jornalesPrice.trim())
            } else {
                null
            },
            spread = valid.spreadPlan,
        )
    }

    companion object {
        /**
         * A new form with the shared March campaña offered for creation. [picker] carries the
         * entry's ticks; [landName] names the land when the form was opened from one land's screen.
         */
        fun newFor(
            picker: LandPickerState,
            landName: String?,
            today: CuadernoDate,
            campaigns: List<Campaña>,
            categories: List<GastoCategory>,
            selected: CampaignChoice?,
        ): GastoFormState = GastoFormState(
            picker = picker,
            landName = landName,
            today = today,
            campaigns = campaigns,
            categories = categories,
            selected = selected,
            includeNew = campaignCreationChoice(today),
            day = today.day.toString(),
            month = today.month.toString(),
            year = today.year.toString(),
            productLines = listOf(ProductLineFormState()),
        )

        /**
         * Every stored value prefilled exactly, so an edit changes only what the person changes: all
         * its lands ticked (one that is no longer active included) and its split chosen.
         */
        fun fromGasto(
            gasto: Gasto,
            picker: LandPickerState,
            landName: String?,
            today: CuadernoDate,
            campaigns: List<Campaña>,
            categories: List<GastoCategory>,
        ): GastoFormState {
            val campaign = campaigns.firstOrNull { it.id == gasto.campaignId }
            return GastoFormState(
                picker = picker,
                landName = landName,
                today = today,
                campaigns = campaigns,
                categories = categories,
                selected = campaign?.let { CampaignChoice.Stored(it) },
                includeNew = campaignCreationChoice(today),
                editingId = gasto.id,
                day = gasto.date.day.toString(),
                month = gasto.date.month.toString(),
                year = gasto.date.year.toString(),
                category = gasto.categoryChoice(categories),
                amount = centsInputText(gasto.amountCents),
                description = gasto.description.orEmpty(),
                productLines = gasto.productLines
                    .map { line ->
                        ProductLineFormState(
                            name = line.name,
                            quantity = quantityInputText(line.quantityMilli),
                            unit = line.unit,
                            price = priceInputText(line.pricePerUnitCents),
                        )
                    }
                    .ifEmpty { listOf(ProductLineFormState()) },
                jornalesEnabled = gasto.jornales != null,
                jornalesDays = gasto.jornales?.let { quantityInputText(it.personDaysMilli) }.orEmpty(),
                jornalesPrice = gasto.jornales?.let { priceInputText(it.pricePerJornalCents) }.orEmpty(),
                spreadEnabled = gasto.spread != null,
                spreadCount = gasto.spread?.count?.toString().orEmpty(),
                spreadOriginal = gasto.spread,
            )
        }
    }
}

/** The pure transitions of one gasto form; saving and renaming need the store and live in the controller. */
internal sealed interface GastoFormAction {
    data class CampaignSelected(val choice: CampaignChoice) : GastoFormAction
    data class DayChanged(val value: String) : GastoFormAction
    data class MonthChanged(val value: String) : GastoFormAction
    data class YearChanged(val value: String) : GastoFormAction
    data class CategorySelected(val choice: GastoCategoryChoice) : GastoFormAction
    data class NewCategoryNameChanged(val value: String) : GastoFormAction
    data object CreateCategory : GastoFormAction
    data object StartRename : GastoFormAction
    data class RenameNameChanged(val value: String) : GastoFormAction
    data object CancelRename : GastoFormAction
    data class DescriptionChanged(val value: String) : GastoFormAction
    data class AmountChanged(val value: String) : GastoFormAction
    data class ProductNameChanged(val index: Int, val value: String) : GastoFormAction
    data class ProductQuantityChanged(val index: Int, val value: String) : GastoFormAction
    data class ProductUnitChanged(val index: Int, val value: String) : GastoFormAction
    data class ProductPriceChanged(val index: Int, val value: String) : GastoFormAction
    data object AddProduct : GastoFormAction
    data class RemoveProduct(val index: Int) : GastoFormAction
    data object ToggleJornales : GastoFormAction
    data class JornalesDaysChanged(val value: String) : GastoFormAction
    data class JornalesPriceChanged(val value: String) : GastoFormAction
    data class LandToggled(val landId: String) : GastoFormAction
    data class SplitChosen(val mode: SplitMode) : GastoFormAction
    data object SpreadToggled : GastoFormAction
    data object SpreadEndCleared : GastoFormAction
    data class SpreadCountChanged(val value: String) : GastoFormAction
    data class SpreadEndDayChanged(val value: String) : GastoFormAction
    data class SpreadEndMonthChanged(val value: String) : GastoFormAction
    data class SpreadEndYearChanged(val value: String) : GastoFormAction
    data object Save : GastoFormAction
    data object SaveCategoryName : GastoFormAction
}

/**
 * The field transitions, all pure. Changing any field clears the refusal notices that no longer
 * describe the screen; the ordered product rows keep the index the person is editing.
 */
internal fun GastoFormState.reduce(action: GastoFormAction): GastoFormState = when (action) {
    GastoFormAction.Save,
    GastoFormAction.SaveCategoryName,
    -> this

    is GastoFormAction.CampaignSelected -> copy(
        selected = action.choice,
        showProblems = false,
        storageFailed = false,
        campaignProblem = null,
    )

    is GastoFormAction.DayChanged -> copy(
        day = action.value,
        showProblems = false,
        storageFailed = false,
    ).withDateTicks()


    is GastoFormAction.MonthChanged -> copy(
        month = action.value,
        showProblems = false,
        storageFailed = false,
    ).withDateTicks()


    is GastoFormAction.YearChanged -> copy(
        year = action.value,
        showProblems = false,
        storageFailed = false,
    ).withDateTicks()


    is GastoFormAction.LandToggled -> copy(
        picker = picker.toggle(action.landId),
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.SplitChosen -> copy(
        picker = picker.withSplit(action.mode),
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.CategorySelected -> copy(
        category = action.choice,
        newCategoryName = if (action.choice is GastoCategoryChoice.New) newCategoryName else "",
        renaming = false,
        renameName = "",
        renameProblem = null,
        categoryRenamed = false,
        categoryFailed = false,
        showProblems = false,
    )

    is GastoFormAction.NewCategoryNameChanged -> copy(
        category = GastoCategoryChoice.New,
        newCategoryName = action.value,
        categoryRenamed = false,
        categoryFailed = false,
        showProblems = false,
    )

    GastoFormAction.CreateCategory -> copy(
        category = GastoCategoryChoice.New,
        categoryRenamed = false,
        categoryFailed = false,
    )

    GastoFormAction.StartRename -> {
        val custom = (category as? GastoCategoryChoice.Custom)?.category
        if (custom == null) {
            this
        } else {
            copy(
                renaming = true,
                renameName = custom.name,
                renameProblem = null,
                categoryRenamed = false,
                categoryFailed = false,
            )
        }
    }

    is GastoFormAction.RenameNameChanged -> copy(
        renameName = action.value,
        renameProblem = null,
        categoryRenamed = false,
        categoryFailed = false,
    )

    GastoFormAction.CancelRename -> copy(
        renaming = false,
        renameName = "",
        renameProblem = null,
    )

    is GastoFormAction.DescriptionChanged -> copy(
        description = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.AmountChanged -> copy(
        amount = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.ProductNameChanged -> productChanged(action.index) {
        it.copy(name = action.value)
    }

    is GastoFormAction.ProductQuantityChanged -> productChanged(action.index) {
        it.copy(quantity = action.value)
    }

    is GastoFormAction.ProductUnitChanged -> productChanged(action.index) {
        it.copy(unit = action.value)
    }

    is GastoFormAction.ProductPriceChanged -> productChanged(action.index) {
        it.copy(price = action.value)
    }

    GastoFormAction.AddProduct -> copy(
        productLines = productLines + ProductLineFormState(),
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.RemoveProduct -> {
        val remaining = productLines.filterIndexed { index, _ -> index != action.index }
        copy(
            productLines = remaining.ifEmpty { listOf(ProductLineFormState()) },
            showProblems = false,
            storageFailed = false,
        )
    }

    GastoFormAction.ToggleJornales -> if (jornalesEnabled) {
        copy(
            jornalesEnabled = false,
            jornalesDays = "",
            jornalesPrice = "",
            showProblems = false,
            storageFailed = false,
        )
    } else {
        copy(
            jornalesEnabled = true,
            showProblems = false,
            storageFailed = false,
        )
    }

    is GastoFormAction.JornalesDaysChanged -> copy(
        jornalesDays = action.value,
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.JornalesPriceChanged -> copy(
        jornalesPrice = action.value,
        showProblems = false,
        storageFailed = false,
    )

    GastoFormAction.SpreadToggled -> if (spreadEnabled) {
        // Turning it off keeps the selected campaña; the ending only means something while spread.
        copy(spreadEnabled = false, spreadEndDay = "", spreadEndMonth = "", spreadEndYear = "", showProblems = false, storageFailed = false)
    } else {
        copy(spreadEnabled = true, showProblems = false, storageFailed = false).withDateCampaign()
    }

    GastoFormAction.SpreadEndCleared -> copy(
        spreadEndCleared = true,
        spreadEndDay = "",
        spreadEndMonth = "",
        spreadEndYear = "",
        showProblems = false,
        storageFailed = false,
    )

    is GastoFormAction.SpreadCountChanged -> copy(spreadCount = action.value, showProblems = false, storageFailed = false)
    is GastoFormAction.SpreadEndDayChanged -> copy(spreadEndDay = action.value, showProblems = false, storageFailed = false)
    is GastoFormAction.SpreadEndMonthChanged -> copy(spreadEndMonth = action.value, showProblems = false, storageFailed = false)
    is GastoFormAction.SpreadEndYearChanged -> copy(spreadEndYear = action.value, showProblems = false, storageFailed = false)
}

/**
 * While a new gasto is turned into a spread one, the first campaña starts on the campaña its date
 * falls in: a stored one by its dates, else the stored one with the date's March label, else that
 * label offered for creation. A form being changed keeps the campaña it has; a bad date changes nothing.
 */
private fun GastoFormState.withDateCampaign(): GastoFormState {
    if (isEditing) return this
    val date = (parseRecordDate(day, month, year) as? ParsedRecordDate.Valid)?.date ?: return this
    val label = CampaignLabel.forDate(date)
    val stored = campaigns.firstOrNull { date >= it.start && date <= it.end }
        ?: campaigns.firstOrNull { it.label == label.text }
    val choice = stored?.let { CampaignChoice.Stored(it) }
        ?: CampaignChoice.New(label.text, label.defaultStart, label.defaultEnd)
    return copy(selected = choice, campaignProblem = null)
}

/** Re-applies the date ticks for the typed date while no checkbox was touched. */
private fun GastoFormState.withDateTicks(): GastoFormState {
    val date = (parseRecordDate(day, month, year) as? ParsedRecordDate.Valid)?.date
    return copy(picker = picker.withDate(date))
}

private fun GastoFormState.productChanged(
    index: Int,
    transform: (ProductLineFormState) -> ProductLineFormState,
): GastoFormState {
    if (index !in productLines.indices) return this
    return copy(
        productLines = productLines.mapIndexed { current, line ->
            if (current == index) transform(line) else line
        },
        showProblems = false,
        storageFailed = false,
    )
}

private fun ProductLineFormState.validation(): ProductLineValidation {
    if (isBlank) {
        return ProductLineValidation(this, isBlank = true, problems = ProductLineProblems(), line = null)
    }
    val nameProblem = when {
        name.isBlank() -> CuadernoFieldProblem.MISSING
        name.trim().length > MAX_PRODUCT_NAME_LENGTH -> CuadernoFieldProblem.TOO_LONG
        else -> null
    }
    val quantity = parseCuadernoNumber(quantity, scale = 3, maxValue = MAX_THOUSANDTHS)
    val unitProblem = when {
        unit.isBlank() -> CuadernoFieldProblem.MISSING
        unit.trim().length > MAX_UNIT_LENGTH -> CuadernoFieldProblem.TOO_LONG
        else -> null
    }
    val price = parseCuadernoNumber(price, scale = 2, maxValue = MAX_UNIT_PRICE_CENTS)
    val typed = ProductLineProblems(
        name = nameProblem,
        quantity = quantity.problem(),
        unit = unitProblem,
        price = price.problem(),
    )
    // A line whose values are all in range can still be refused by `ProductLine` itself, because a
    // quantity and price that multiply below one céntimo leave nothing to store. That refusal is
    // reported on the price field so the row is never silently incomplete.
    val line = if (typed.hasAny) {
        null
    } else {
        runCatching {
            ProductLine(
                name = name.trim(),
                quantityMilli = (quantity as ParsedCuadernoNumber.Present).value,
                unit = unit.trim(),
                pricePerUnitCents = (price as ParsedCuadernoNumber.Present).value,
            )
        }.getOrNull()
    }
    val problems = if (!typed.hasAny && line == null) {
        typed.copy(price = CuadernoFieldProblem.NO_AMOUNT)
    } else {
        typed
    }
    return ProductLineValidation(this, isBlank = false, problems = problems, line = line)
}

private data class JornalesValidation(val jornales: Jornales?, val problems: JornalesProblems)

private fun validateJornales(days: String, price: String): JornalesValidation {
    val parsedDays = parseCuadernoNumber(days, scale = 3, maxValue = MAX_THOUSANDTHS)
    val parsedPrice = parseCuadernoNumber(price, scale = 2, maxValue = MAX_UNIT_PRICE_CENTS)
    val daysProblem = when (parsedDays) {
        ParsedCuadernoNumber.Absent -> CuadernoFieldProblem.MISSING
        is ParsedCuadernoNumber.Invalid -> parsedDays.problem
        is ParsedCuadernoNumber.Present -> null
    }
    val priceProblem = when (parsedPrice) {
        ParsedCuadernoNumber.Absent -> CuadernoFieldProblem.MISSING
        is ParsedCuadernoNumber.Invalid -> parsedPrice.problem
        is ParsedCuadernoNumber.Present -> null
    }
    val problems = JornalesProblems(days = daysProblem, price = priceProblem)
    val jornales = if (problems.hasAny) {
        null
    } else {
        runCatching {
            Jornales(
                personDaysMilli = (parsedDays as ParsedCuadernoNumber.Present).value,
                pricePerJornalCents = (parsedPrice as ParsedCuadernoNumber.Present).value,
            )
        }.getOrNull()
    }
    // Same shape as a product line: days and price in range that multiply below one céntimo are
    // refused by `Jornales`, and that refusal is named on the price field.
    val refusedProblems = if (!problems.hasAny && jornales == null) {
        problems.copy(price = CuadernoFieldProblem.NO_AMOUNT)
    } else {
        problems
    }
    return JornalesValidation(jornales, refusedProblems)
}

private fun ParsedCuadernoNumber.problem(): CuadernoFieldProblem? = when (this) {
    ParsedCuadernoNumber.Absent -> CuadernoFieldProblem.MISSING
    is ParsedCuadernoNumber.Invalid -> problem
    is ParsedCuadernoNumber.Present -> null
}

private fun Gasto.categoryChoice(categories: List<GastoCategory>): GastoCategoryChoice? =
    BUILT_IN_GASTO_CATEGORIES.firstOrNull { it.id == categoryId }
        ?.let(GastoCategoryChoice::BuiltIn)
        ?: categories.firstOrNull { it.id == categoryId }?.let(GastoCategoryChoice::Custom)

/** The March campaña a save may create for [today]; nothing is written by this value. */
internal fun campaignCreationChoice(today: CuadernoDate): CampaignChoice.New {
    val label = CampaignLabel.forDate(today)
    return CampaignChoice.New(
        label = label.text,
        start = label.defaultStart,
        end = label.defaultEnd,
    )
}

/**
 * One list row: the stored gasto and the category name the person reads, or `null` if unknown.
 * [amountCents] is what this list counts for the row: the viewed land's share on a land's list, the
 * full amount on the shared list.
 */
internal data class GastoRowState(val gasto: Gasto, val categoryLabel: String?, val amountCents: Long = gasto.totalCents)

/**
 * Pure state for the `Gastos` list: the land, the viewed campaña, its rows newest first, the
 * campaign total (never `0` when there is nothing), the guarded read state, one notice, and the one
 * open delete confirmation. Nothing here writes or reads a clock.
 */
internal data class GastosListState(
    val landId: String? = null,
    val landName: String? = null,
    /** `true` for the all-lands list: rows are exactly the gastos of two or more lands, in full. */
    val shared: Boolean = false,
    val today: CuadernoDate,
    val campaigns: List<Campaña> = emptyList(),
    val categories: List<GastoCategory> = emptyList(),
    val selected: CampaignChoice? = null,
    val rows: List<GastoRowState> = emptyList(),
    val totalCents: Long? = null,
    val apiState: GastosApiState = GastosApiState.READY,
    val notice: GastosNotice? = null,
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

/** What the person did on the `Gastos` list. */
internal sealed interface GastosAction {
    data object Retry : GastosAction
    data class SelectCampaign(val choice: CampaignChoice) : GastosAction
    data object StartAdd : GastosAction
    data class StartEdit(val gastoId: String) : GastosAction
    data class AskDelete(val gastoId: String) : GastosAction
    data object ConfirmDelete : GastosAction
    data object CancelDelete : GastosAction
}
