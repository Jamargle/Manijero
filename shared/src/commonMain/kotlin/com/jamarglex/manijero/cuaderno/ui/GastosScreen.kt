package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.cuaderno.BUILT_IN_GASTO_CATEGORIES
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.CampaignDateProblem
import com.jamarglex.manijero.cuaderno.CuadernoFieldProblem
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.Gasto
import com.jamarglex.manijero.cuaderno.GastoCategory
import com.jamarglex.manijero.cuaderno.GastoCategoryChoice
import com.jamarglex.manijero.cuaderno.GastoCategoryProblem
import com.jamarglex.manijero.cuaderno.GastoCampaignProblem
import com.jamarglex.manijero.cuaderno.GastoFormAction
import com.jamarglex.manijero.cuaderno.GastoFormState
import com.jamarglex.manijero.cuaderno.GastoFormValidation
import com.jamarglex.manijero.cuaderno.GastoRowState
import com.jamarglex.manijero.cuaderno.GastosAction
import com.jamarglex.manijero.cuaderno.GastosApiState
import com.jamarglex.manijero.cuaderno.GastosListState
import com.jamarglex.manijero.cuaderno.GastosNotice
import com.jamarglex.manijero.cuaderno.Jornales
import com.jamarglex.manijero.cuaderno.LandPickerState
import com.jamarglex.manijero.cuaderno.LandShare
import com.jamarglex.manijero.cuaderno.PickerLand
import com.jamarglex.manijero.cuaderno.SplitMode
import com.jamarglex.manijero.cuaderno.ProductLine
import com.jamarglex.manijero.cuaderno.ProductLineFormState
import com.jamarglex.manijero.cuaderno.ProductLineValidation
import com.jamarglex.manijero.cuaderno.RecordDateProblem
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.campaignCreationChoice
import com.jamarglex.manijero.cuaderno.dayMonthYearText
import com.jamarglex.manijero.cuaderno.formatCents
import com.jamarglex.manijero.cuaderno.formatQuantity
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroDropdownField
import com.jamarglex.manijero.design.ManijeroMeasureField
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.cuaderno_cancel
import manijero.shared.generated.resources.cuaderno_change_action
import manijero.shared.generated.resources.cuaderno_field_date
import manijero.shared.generated.resources.cuaderno_missing_date
import manijero.shared.generated.resources.cuaderno_no_data
import manijero.shared.generated.resources.cuaderno_number_invalid
import manijero.shared.generated.resources.cuaderno_number_too_big
import manijero.shared.generated.resources.cuaderno_remove_action
import manijero.shared.generated.resources.cuaderno_save_failed
import manijero.shared.generated.resources.gasto_add_product
import manijero.shared.generated.resources.gasto_category_blank
import manijero.shared.generated.resources.gasto_category_create
import manijero.shared.generated.resources.gasto_category_failed
import manijero.shared.generated.resources.gasto_category_new_name
import manijero.shared.generated.resources.gasto_category_other
import manijero.shared.generated.resources.gasto_category_rename
import manijero.shared.generated.resources.gasto_category_rename_save
import manijero.shared.generated.resources.gasto_category_renamed
import manijero.shared.generated.resources.gasto_category_taken
import manijero.shared.generated.resources.gasto_category_too_long
import manijero.shared.generated.resources.gasto_campaign_overlap
import manijero.shared.generated.resources.gasto_campaign_taken
import manijero.shared.generated.resources.gasto_description_too_long
import manijero.shared.generated.resources.gasto_field_amount
import manijero.shared.generated.resources.gasto_field_amount_hint
import manijero.shared.generated.resources.gasto_field_category
import manijero.shared.generated.resources.gasto_field_description
import manijero.shared.generated.resources.gasto_field_description_hint
import manijero.shared.generated.resources.gasto_jornales_days
import manijero.shared.generated.resources.gasto_jornales_no_amount
import manijero.shared.generated.resources.gasto_jornales_price
import manijero.shared.generated.resources.gasto_jornales_title
import manijero.shared.generated.resources.gasto_jornales_total
import manijero.shared.generated.resources.gasto_missing_amount
import manijero.shared.generated.resources.gasto_missing_category
import manijero.shared.generated.resources.gasto_missing_jornal_price
import manijero.shared.generated.resources.gasto_missing_jornales
import manijero.shared.generated.resources.gasto_missing_price
import manijero.shared.generated.resources.gasto_missing_product_name
import manijero.shared.generated.resources.gasto_missing_quantity
import manijero.shared.generated.resources.gasto_missing_unit
import manijero.shared.generated.resources.gasto_product_name
import manijero.shared.generated.resources.gasto_product_name_too_long
import manijero.shared.generated.resources.gasto_product_no_amount
import manijero.shared.generated.resources.gasto_product_price
import manijero.shared.generated.resources.gasto_product_quantity
import manijero.shared.generated.resources.gasto_product_remove
import manijero.shared.generated.resources.gasto_product_remove_description
import manijero.shared.generated.resources.gasto_product_total
import manijero.shared.generated.resources.gasto_product_unit
import manijero.shared.generated.resources.gasto_product_unit_too_long
import manijero.shared.generated.resources.gasto_total_line
import manijero.shared.generated.resources.gastos_shared_intro
import manijero.shared.generated.resources.shared_delete_note
import manijero.shared.generated.resources.shared_mark
import manijero.shared.generated.resources.shared_row_total
import manijero.shared.generated.resources.spread_delete_note
import manijero.shared.generated.resources.spread_delete_shared_note
import manijero.shared.generated.resources.spread_first_label
import manijero.shared.generated.resources.spread_includes_remaining
import manijero.shared.generated.resources.spread_row
import manijero.shared.generated.resources.gastos_add_action
import manijero.shared.generated.resources.gastos_changed
import manijero.shared.generated.resources.gastos_count
import manijero.shared.generated.resources.gastos_delete_question
import manijero.shared.generated.resources.gastos_empty
import manijero.shared.generated.resources.gastos_intro
import manijero.shared.generated.resources.gastos_removed
import manijero.shared.generated.resources.gastos_row_change_description
import manijero.shared.generated.resources.gastos_row_jornales
import manijero.shared.generated.resources.gastos_row_products
import manijero.shared.generated.resources.gastos_row_remove_description
import manijero.shared.generated.resources.gastos_saved
import manijero.shared.generated.resources.gastos_total
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The `Gastos` list: the shared cuaderno frame with the land's viewed campaña, its total first, the
 * rows newest first, the honest empty sentence, and the delete confirmation inside the named row.
 * It renders the state and reports every interaction; all reads and writes live in
 * `GastosController`.
 */
@Composable
internal fun GastosListScreen(
    state: GastosListState,
    onAction: (GastosAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notice: (@Composable () -> Unit)? = state.notice?.let { notice ->
        { GastosNoticeCallout(notice) }
    }
    CuadernoListScaffold(
        campaigns = state.campaigns,
        today = state.today,
        selected = state.selected,
        onSelect = { choice -> onAction(GastosAction.SelectCampaign(choice)) },
        notice = notice,
        unreadable = state.apiState == GastosApiState.UNREADABLE,
        onRetry = { onAction(GastosAction.Retry) },
        header = if (state.rows.isEmpty()) {
            null
        } else {
            { GastosTotalCard(state) }
        },
        primaryLabel = stringResource(Res.string.gastos_add_action),
        onPrimary = { onAction(GastosAction.StartAdd) },
        emptyText = stringResource(Res.string.gastos_empty, state.campaignLabel),
        rows = if (state.rows.isEmpty()) {
            null
        } else {
            {
                state.rows.forEach { row ->
                    GastoRow(
                        row = row,
                        deleteOpen = state.deleteId == row.gasto.id,
                        deleteFailed = state.deleteFailed,
                        onEdit = { onAction(GastosAction.StartEdit(row.gasto.id)) },
                        onRemove = { onAction(GastosAction.AskDelete(row.gasto.id)) },
                        onCancelDelete = { onAction(GastosAction.CancelDelete) },
                        onConfirmDelete = { onAction(GastosAction.ConfirmDelete) },
                    )
                }
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun GastosNoticeCallout(notice: GastosNotice) {
    val text = when (notice) {
        GastosNotice.SAVED -> stringResource(Res.string.gastos_saved)
        GastosNotice.CHANGED -> stringResource(Res.string.gastos_changed)
        GastosNotice.REMOVED -> stringResource(Res.string.gastos_removed)
    }
    ManijeroCallout(text = text, tone = ManijeroCalloutTone.Confirmation)
}

@Composable
private fun GastosTotalCard(state: GastosListState) {
    ManijeroCard(tone = ManijeroCardTone.Tonal) {
        Text(
            text = stringResource(
                Res.string.gastos_total,
                state.totalCents?.let(::formatCents) ?: stringResource(Res.string.cuaderno_no_data),
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = countText(state.rows.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * One stored gasto: date and category, its parts, the amount, and its two own actions. The delete
 * question lives inside exactly this row; opening it writes nothing. The parameters are narrow so
 * the same row renders a land's list and the all-lands shared section without either screen owning
 * the other's list state.
 */
@Composable
internal fun GastoRow(
    row: GastoRowState,
    deleteOpen: Boolean,
    deleteFailed: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gasto = row.gasto
    val date = gasto.date.dayMonthYearText()
    val category = row.categoryLabel ?: stringResource(Res.string.cuaderno_no_data)
    val productText = gasto.productLines
        .takeIf { it.isNotEmpty() }
        ?.let { lines -> productCountText(lines.size) }
    val jornalesText = gasto.jornales?.let { jornales ->
        jornalesCountText(jornales.personDaysMilli)
    }
    val parts = listOfNotNull(productText, jornalesText).joinToString(" · ")
    val sharedMark = stringResource(Res.string.shared_mark)
    val sharedTotal = if (gasto.isShared) {
        stringResource(Res.string.shared_row_total, formatCents(gasto.totalCents), gasto.shares.size)
    } else {
        null
    }
    val part = gasto.part
    val spreadLine = part?.let {
        stringResource(
            Res.string.spread_row,
            gasto.description ?: category,
            it.number,
            it.count,
            formatCents(row.amountCents),
            formatCents(it.wholeCents),
        )
    }
    val deleteNote = when {
        part != null && gasto.isShared -> stringResource(Res.string.spread_delete_shared_note)
        part != null -> stringResource(Res.string.spread_delete_note)
        gasto.isShared -> stringResource(Res.string.shared_delete_note)
        else -> null
    }
    val changeDescription = stringResource(Res.string.gastos_row_change_description, date)
    val removeDescription = stringResource(Res.string.gastos_row_remove_description, date)

    ManijeroCard(modifier = modifier, tone = ManijeroCardTone.Outlined) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (gasto.isShared || gasto.isUnassigned) "$sharedMark · $date · $category" else "$date · $category",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = spreadLine ?: formatCents(row.amountCents),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (part?.includesRemaining == true) {
                    Text(
                        text = stringResource(Res.string.spread_includes_remaining),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                sharedTotal?.let { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                gasto.description?.takeIf { part == null }?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (parts.isNotEmpty()) {
                    Text(
                        text = parts,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
        ) {
            TextButton(
                onClick = onEdit,
                modifier = Modifier
                    .heightIn(min = ManijeroLayout.MinTouchTarget)
                    .semantics { contentDescription = changeDescription },
            ) {
                Text(stringResource(Res.string.cuaderno_change_action))
            }
            TextButton(
                onClick = onRemove,
                modifier = Modifier
                    .heightIn(min = ManijeroLayout.MinTouchTarget)
                    .semantics { contentDescription = removeDescription },
            ) {
                Text(stringResource(Res.string.cuaderno_remove_action))
            }
        }
        if (deleteOpen) {
            CuadernoDeleteConfirmation(
                question = stringResource(Res.string.gastos_delete_question),
                failed = deleteFailed,
                onCancel = onCancelDelete,
                onConfirm = onConfirmDelete,
                note = deleteNote,
            )
        }
    }
}

/**
 * One gasto form: the shared frame plus the date, category, description, optional amount,
 * repeatable product lines, and the jornales block. Every field reports its own plain-Spanish
 * problem; the total line is the stored formula over whatever is valid so far.
 *
 * Opened from one land's screen the intro names the land; from the all-lands entry (and when editing
 * a shared gasto) it is the shared intro. The land checklist sits under the date.
 */
@Composable
internal fun GastoFormScreen(
    state: GastoFormState,
    onAction: (GastoFormAction) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val validation = state.validation()
    CuadernoFormScaffold(
        intro = if (state.landName == null) {
            stringResource(Res.string.gastos_shared_intro)
        } else {
            stringResource(Res.string.gastos_intro, state.landName)
        },
        campaigns = state.campaigns,
        today = state.today,
        selected = state.selected,
        includeNew = state.offeredNew,
        selectorLabel = if (state.spreadEnabled) stringResource(Res.string.spread_first_label) else null,
        onSelect = { choice -> onAction(GastoFormAction.CampaignSelected(choice)) },
        hasFieldProblem = state.showProblems && validation.hasFieldProblem,
        storageFailed = state.storageFailed,
        totalLine = { GastoTotalLine(validation) },
        onSave = onSave,
        onCancel = onCancel,
        fields = { GastoFormFields(state, validation, onAction) },
        modifier = modifier,
    )
}

@Composable
private fun GastoTotalLine(validation: GastoFormValidation) {
    Text(
        text = stringResource(
            Res.string.gasto_total_line,
            validation.totalCents?.let(::formatCents) ?: stringResource(Res.string.cuaderno_no_data),
        ),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun GastoFormFields(
    state: GastoFormState,
    validation: GastoFormValidation,
    onAction: (GastoFormAction) -> Unit,
) {
    state.campaignProblem?.let { problem -> GastoCampaignCallout(problem) }
    Text(
        text = stringResource(Res.string.cuaderno_field_date),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    DateFieldsRow(
        day = state.day,
        month = state.month,
        year = state.year,
        problem = if (state.showProblems) validation.dateProblem?.campaignProblem() else null,
        onDay = { onAction(GastoFormAction.DayChanged(it)) },
        onMonth = { onAction(GastoFormAction.MonthChanged(it)) },
        onYear = { onAction(GastoFormAction.YearChanged(it)) },
    )
    if (state.showProblems && validation.dateProblem == RecordDateProblem.MISSING) {
        Text(
            text = stringResource(Res.string.cuaderno_missing_date),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    LandPickerSection(
        picker = state.picker,
        previewCents = validation.previewCents,
        showProblem = state.showProblems,
        onToggle = { onAction(GastoFormAction.LandToggled(it)) },
        onSplit = { onAction(GastoFormAction.SplitChosen(it)) },
    )
    GastoCategoryFields(state, validation, onAction)
    ManijeroMeasureField(
        value = state.description,
        onValueChange = { onAction(GastoFormAction.DescriptionChanged(it)) },
        label = stringResource(Res.string.gasto_field_description),
        supportingText = stringResource(Res.string.gasto_field_description_hint),
        errorText = if (state.showProblems) {
            validation.descriptionProblem?.fieldProblemText(
                tooLong = Res.string.gasto_description_too_long,
            )
        } else {
            null
        },
        keyboardType = KeyboardType.Text,
    )
    ManijeroMeasureField(
        value = state.amount,
        onValueChange = { onAction(GastoFormAction.AmountChanged(it)) },
        label = stringResource(Res.string.gasto_field_amount),
        supportingText = stringResource(Res.string.gasto_field_amount_hint),
        errorText = if (state.showProblems) {
            if (validation.missingAmount) {
                stringResource(Res.string.gasto_missing_amount)
            } else {
                validation.amountProblem?.fieldProblemText()
            }
        } else {
            null
        },
    )
    GastoProductFields(state, validation, onAction)
    GastoJornalesFields(state, validation, onAction)
    SpreadSection(state, validation, onAction)
}

/**
 * The refusal for a campaña this save would create and cannot: retrying cannot fix it, so the text
 * names the campaña to choose in the selector above and never says "try again".
 */
@Composable
private fun GastoCampaignCallout(problem: GastoCampaignProblem) {
    val text = when (problem) {
        GastoCampaignProblem.LabelTaken -> stringResource(Res.string.gasto_campaign_taken)
        is GastoCampaignProblem.Overlaps -> stringResource(
            Res.string.gasto_campaign_overlap,
            problem.label,
        )
    }
    ManijeroCallout(text = text, tone = ManijeroCalloutTone.Caution)
}

@Composable
private fun GastoCategoryFields(
    state: GastoFormState,
    validation: GastoFormValidation,
    onAction: (GastoFormAction) -> Unit,
) {
    val otherLabel = stringResource(Res.string.gasto_category_other)
    val choices: List<Pair<String, GastoCategoryChoice>> =
        BUILT_IN_GASTO_CATEGORIES.map { it.label to GastoCategoryChoice.BuiltIn(it) } +
            state.categories.map { it.name to GastoCategoryChoice.Custom(it) } +
            (otherLabel to GastoCategoryChoice.New)
    val selectedText = when (val choice = state.category) {
        is GastoCategoryChoice.BuiltIn -> choice.category.label
        is GastoCategoryChoice.Custom -> choice.category.name
        GastoCategoryChoice.New -> otherLabel
        null -> null
    }
    val categoryError = if (state.showProblems) {
        when {
            validation.categoryMissing -> stringResource(Res.string.gasto_missing_category)
            validation.categoryProblem != null -> validation.categoryProblem.categoryProblemText()
            else -> null
        }
    } else {
        null
    }
    ManijeroDropdownField(
        label = stringResource(Res.string.gasto_field_category),
        options = choices.map { it.first },
        selected = selectedText,
        onSelect = { text ->
            choices.firstOrNull { it.first == text }?.let { choice ->
                onAction(GastoFormAction.CategorySelected(choice.second))
            }
        },
        isError = categoryError != null,
        supportingText = categoryError,
    )
    if (state.category is GastoCategoryChoice.New) {
        ManijeroMeasureField(
            value = state.newCategoryName,
            onValueChange = { onAction(GastoFormAction.NewCategoryNameChanged(it)) },
            label = stringResource(Res.string.gasto_category_new_name),
            errorText = if (state.showProblems) {
                validation.categoryProblem?.categoryProblemText()
            } else {
                null
            },
            keyboardType = KeyboardType.Text,
        )
        TextButton(
            onClick = { onAction(GastoFormAction.CreateCategory) },
            modifier = Modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
        ) {
            Text(stringResource(Res.string.gasto_category_create))
        }
    }
    if (state.category is GastoCategoryChoice.Custom) {
        if (state.renaming) {
            ManijeroMeasureField(
                value = state.renameName,
                onValueChange = { onAction(GastoFormAction.RenameNameChanged(it)) },
                label = stringResource(Res.string.gasto_category_new_name),
                errorText = state.renameProblem?.categoryProblemText(),
                keyboardType = KeyboardType.Text,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            ) {
                OutlinedButton(
                    onClick = { onAction(GastoFormAction.CancelRename) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ManijeroLayout.MinTouchTarget),
                ) {
                    Text(stringResource(Res.string.cuaderno_cancel))
                }
                Button(
                    onClick = { onAction(GastoFormAction.SaveCategoryName) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ManijeroLayout.MinTouchTarget),
                ) {
                    Text(stringResource(Res.string.gasto_category_rename_save))
                }
            }
        } else {
            TextButton(
                onClick = { onAction(GastoFormAction.StartRename) },
                modifier = Modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
            ) {
                Text(stringResource(Res.string.gasto_category_rename))
            }
        }
    }
    if (state.categoryRenamed) {
        ManijeroCallout(
            text = stringResource(Res.string.gasto_category_renamed),
            tone = ManijeroCalloutTone.Confirmation,
        )
    }
    if (state.categoryFailed) {
        ManijeroCallout(
            text = stringResource(Res.string.gasto_category_failed),
            tone = ManijeroCalloutTone.Danger,
        )
    }
}

@Composable
private fun GastoProductFields(
    state: GastoFormState,
    validation: GastoFormValidation,
    onAction: (GastoFormAction) -> Unit,
) {
    state.productLines.forEachIndexed { index, line ->
        val lineValidation = validation.products.getOrNull(index)
        ManijeroCard(tone = ManijeroCardTone.Tonal) {
            ManijeroMeasureField(
                value = line.name,
                onValueChange = { onAction(GastoFormAction.ProductNameChanged(index, it)) },
                label = stringResource(Res.string.gasto_product_name),
                errorText = if (state.showProblems) {
                    lineValidation?.problems?.name?.fieldProblemText(
                        missing = Res.string.gasto_missing_product_name,
                        tooLong = Res.string.gasto_product_name_too_long,
                    )
                } else {
                    null
                },
                keyboardType = KeyboardType.Text,
            )
            if (usesLargeText()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
                ) {
                    QuantityField(state, line, lineValidation, index, onAction, Modifier.fillMaxWidth())
                    UnitField(state, line, lineValidation, index, onAction, Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
                ) {
                    QuantityField(state, line, lineValidation, index, onAction, Modifier.weight(1f))
                    UnitField(state, line, lineValidation, index, onAction, Modifier.weight(1f))
                }
            }
            ManijeroMeasureField(
                value = line.price,
                onValueChange = { onAction(GastoFormAction.ProductPriceChanged(index, it)) },
                label = stringResource(Res.string.gasto_product_price),
                errorText = if (state.showProblems) {
                    lineValidation?.problems?.price?.fieldProblemText(
                        missing = Res.string.gasto_missing_price,
                        noAmount = Res.string.gasto_product_no_amount,
                    )
                } else {
                    null
                },
            )
            Text(
                text = stringResource(
                    Res.string.gasto_product_total,
                    lineValidation?.line?.totalCents?.let(::formatCents)
                        ?: stringResource(Res.string.cuaderno_no_data),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val removeDescription = stringResource(
                Res.string.gasto_product_remove_description,
                line.name.ifBlank { (index + 1).toString() },
            )
            TextButton(
                onClick = { onAction(GastoFormAction.RemoveProduct(index)) },
                modifier = Modifier
                    .heightIn(min = ManijeroLayout.MinTouchTarget)
                    .semantics { contentDescription = removeDescription },
            ) {
                Text(stringResource(Res.string.gasto_product_remove))
            }
        }
    }
    OutlinedButton(
        onClick = { onAction(GastoFormAction.AddProduct) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.gasto_add_product))
    }
}

@Composable
private fun QuantityField(
    state: GastoFormState,
    line: ProductLineFormState,
    validation: ProductLineValidation?,
    index: Int,
    onAction: (GastoFormAction) -> Unit,
    modifier: Modifier,
) {
    ManijeroMeasureField(
        value = line.quantity,
        onValueChange = { onAction(GastoFormAction.ProductQuantityChanged(index, it)) },
        label = stringResource(Res.string.gasto_product_quantity),
        modifier = modifier,
        errorText = if (state.showProblems) {
            validation?.problems?.quantity?.fieldProblemText(
                missing = Res.string.gasto_missing_quantity,
            )
        } else {
            null
        },
    )
}

@Composable
private fun UnitField(
    state: GastoFormState,
    line: ProductLineFormState,
    validation: ProductLineValidation?,
    index: Int,
    onAction: (GastoFormAction) -> Unit,
    modifier: Modifier,
) {
    ManijeroMeasureField(
        value = line.unit,
        onValueChange = { onAction(GastoFormAction.ProductUnitChanged(index, it)) },
        label = stringResource(Res.string.gasto_product_unit),
        modifier = modifier,
        errorText = if (state.showProblems) {
            validation?.problems?.unit?.fieldProblemText(
                missing = Res.string.gasto_missing_unit,
                tooLong = Res.string.gasto_product_unit_too_long,
            )
        } else {
            null
        },
        keyboardType = KeyboardType.Text,
    )
}

@Composable
private fun GastoJornalesFields(
    state: GastoFormState,
    validation: GastoFormValidation,
    onAction: (GastoFormAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ManijeroLayout.MinTouchTarget)
            .toggleable(
                value = state.jornalesEnabled,
                role = Role.Checkbox,
                onValueChange = { onAction(GastoFormAction.ToggleJornales) },
            )
            .padding(vertical = ManijeroSpacing.Micro),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
    ) {
        Checkbox(checked = state.jornalesEnabled, onCheckedChange = null)
        Text(
            text = stringResource(Res.string.gasto_jornales_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    if (!state.jornalesEnabled) return
    ManijeroMeasureField(
        value = state.jornalesDays,
        onValueChange = { onAction(GastoFormAction.JornalesDaysChanged(it)) },
        label = stringResource(Res.string.gasto_jornales_days),
        errorText = if (state.showProblems) {
            validation.jornalesProblems.days?.fieldProblemText(
                missing = Res.string.gasto_missing_jornales,
            )
        } else {
            null
        },
    )
    ManijeroMeasureField(
        value = state.jornalesPrice,
        onValueChange = { onAction(GastoFormAction.JornalesPriceChanged(it)) },
        label = stringResource(Res.string.gasto_jornales_price),
        errorText = if (state.showProblems) {
            validation.jornalesProblems.price?.fieldProblemText(
                missing = Res.string.gasto_missing_jornal_price,
                noAmount = Res.string.gasto_jornales_no_amount,
            )
        } else {
            null
        },
    )
    Text(
        text = stringResource(
            Res.string.gasto_jornales_total,
            validation.jornales?.totalCents?.let(::formatCents)
                ?: stringResource(Res.string.cuaderno_no_data),
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The plain-Spanish sentence for one field problem. Each caller supplies only the sentences its own
 * field can produce; the numeric sentence is the fallback for a problem the field cannot have.
 */
@Composable
private fun CuadernoFieldProblem.fieldProblemText(
    missing: StringResource? = null,
    tooLong: StringResource? = null,
    noAmount: StringResource? = null,
): String = when (this) {
    CuadernoFieldProblem.MISSING -> missing?.let { stringResource(it) }
        ?: stringResource(Res.string.cuaderno_number_invalid)

    CuadernoFieldProblem.INVALID -> stringResource(Res.string.cuaderno_number_invalid)
    CuadernoFieldProblem.TOO_BIG -> stringResource(Res.string.cuaderno_number_too_big)
    CuadernoFieldProblem.TOO_LONG -> tooLong?.let { stringResource(it) }
        ?: stringResource(Res.string.gasto_category_too_long)

    CuadernoFieldProblem.NO_AMOUNT -> noAmount?.let { stringResource(it) }
        ?: stringResource(Res.string.gasto_missing_amount)
}

@Composable
private fun GastoCategoryProblem.categoryProblemText(): String = when (this) {
    GastoCategoryProblem.BLANK -> stringResource(Res.string.gasto_category_blank)
    GastoCategoryProblem.TAKEN -> stringResource(Res.string.gasto_category_taken)
    GastoCategoryProblem.TOO_LONG -> stringResource(Res.string.gasto_category_too_long)
}

private fun RecordDateProblem.campaignProblem(): CampaignDateProblem? = when (this) {
    RecordDateProblem.MISSING -> null
    RecordDateProblem.INCOMPLETE -> CampaignDateProblem.INCOMPLETE
    RecordDateProblem.IMPOSSIBLE -> CampaignDateProblem.IMPOSSIBLE
    RecordDateProblem.YEAR -> CampaignDateProblem.YEAR
}

@Composable
private fun countText(quantity: Int): String = if (quantity == 1) {
    pluralStringResource(Res.plurals.gastos_count, quantity = 1)
} else {
    pluralStringResource(Res.plurals.gastos_count, quantity = quantity, quantity)
}

@Composable
private fun productCountText(quantity: Int): String = if (quantity == 1) {
    pluralStringResource(Res.plurals.gastos_row_products, quantity = 1)
} else {
    pluralStringResource(Res.plurals.gastos_row_products, quantity = quantity, quantity)
}

@Composable
private fun jornalesCountText(personDaysMilli: Long): String = if (personDaysMilli == 1_000L) {
    pluralStringResource(Res.plurals.gastos_row_jornales, quantity = 1)
} else {
    pluralStringResource(
        Res.plurals.gastos_row_jornales,
        quantity = 2,
        formatQuantity(personDaysMilli),
    )
}

// --- Previews -----------------------------------------------------------------------------------

private val previewToday = CuadernoDate(2026, 11, 29)

private fun previewCampaign(id: String, label: String, end: CuadernoDate): Campaña =
    Campaña(id = id, label = label, start = CuadernoDate(2026, 3, 1), end = end)

private fun previewCategories(): List<GastoCategory> = listOf(GastoCategory("cat-vivero", "Vivero"))

private fun previewGasto(
    id: String,
    date: CuadernoDate,
    categoryId: String = "recoleccion",
    amountCents: Long? = 25050,
    description: String? = null,
    productLines: List<ProductLine> = emptyList(),
    jornales: Jornales? = null,
): Gasto = Gasto(
    id = id,
    campaignId = "c-running",
    landId = "land-1",
    date = date,
    categoryId = categoryId,
    description = description,
    amountCents = amountCents,
    productLines = productLines,
    jornales = jornales,
)

private fun previewListState(
    rows: List<GastoRowState> = listOf(
        GastoRowState(
            previewGasto("g-1", CuadernoDate(2026, 4, 2), description = "Aceite y filtro"),
            "Recolección",
        ),
        GastoRowState(
            previewGasto(
                "g-2",
                CuadernoDate(2026, 11, 9),
                categoryId = "cat-vivero",
                amountCents = null,
                productLines = listOf(ProductLine("Plantones", 20_000, "ud", 450)),
            ),
            "Vivero",
        ),
    ),
): GastosListState = GastosListState(
    landId = "land-1",
    landName = "El Llano",
    today = previewToday,
    campaigns = listOf(previewCampaign("c-running", "2026/2027", CuadernoDate(2027, 2, 28))),
    categories = previewCategories(),
    selected = CampaignChoice.Stored(previewCampaign("c-running", "2026/2027", CuadernoDate(2027, 2, 28))),
    rows = rows,
    totalCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
)

private val previewLands = listOf(
    PickerLand("land-1", "El Llano", 120, CuadernoDate(2020, 1, 1)),
    PickerLand("land-2", "La Loma", null, CuadernoDate(2021, 5, 1)),
)

private fun previewFormState(
    picker: LandPickerState = LandPickerState.forLand(previewLands, "land-1"),
    landName: String? = "El Llano",
): GastoFormState = GastoFormState.newFor(
    picker = picker,
    landName = landName,
    today = previewToday,
    campaigns = listOf(previewCampaign("c-running", "2026/2027", CuadernoDate(2027, 2, 28))),
    categories = previewCategories(),
    selected = CampaignChoice.Stored(
        previewCampaign("c-running", "2026/2027", CuadernoDate(2027, 2, 28)),
    ),
)

@Preview(name = "Gastos — lista clara")
@Composable
private fun GastosListLightPreview() {
    ManijeroTheme(darkTheme = false) {
        GastosListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Gastos — lista con un gasto de varios terrenos", widthDp = 360, fontScale = 2f)
@Composable
private fun GastosListSharedRowPreview() {
    val shared = Gasto(
        id = "g-shared",
        campaignId = "c-running",
        shares = listOf(LandShare("land-1", 33_334), LandShare("land-2", 33_333), LandShare("land-3", 33_333)),
        split = SplitMode.EQUAL,
        date = CuadernoDate(2026, 5, 4),
        categoryId = "seguros",
        description = "Seguro",
        amountCents = 100_000,
        productLines = emptyList(),
        jornales = null,
    )
    ManijeroTheme(darkTheme = false) {
        GastosListScreen(
            state = previewListState(rows = listOf(GastoRowState(shared, "Seguros", 33_334))).copy(deleteId = "g-shared"),
            onAction = {},
        )
    }
}

@Preview(name = "Gastos — formulario de varios terrenos", widthDp = 360, fontScale = 2f)
@Composable
private fun GastoFormSharedPreview() {
    val state = previewFormState(
        picker = LandPickerState(previewLands, setOf("land-1", "land-2")),
        landName = null,
    ).copy(amount = "100,01")
    ManijeroTheme(darkTheme = false) {
        GastoFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Gastos — lista oscura")
@Composable
private fun GastosListDarkPreview() {
    ManijeroTheme(darkTheme = true) {
        GastosListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Gastos — sin gastos")
@Composable
private fun GastosListEmptyPreview() {
    ManijeroTheme(darkTheme = false) {
        GastosListScreen(state = previewListState(rows = emptyList()), onAction = {})
    }
}

@Preview(name = "Gastos — cuaderno ilegible")
@Composable
private fun GastosListUnreadablePreview() {
    ManijeroTheme(darkTheme = false) {
        GastosListScreen(
            state = previewListState().copy(apiState = GastosApiState.UNREADABLE),
            onAction = {},
        )
    }
}

@Preview(name = "Gastos — quitar un gasto")
@Composable
private fun GastosListDeletePreview() {
    ManijeroTheme(darkTheme = false) {
        GastosListScreen(
            state = previewListState().copy(deleteId = "g-1"),
            onAction = {},
        )
    }
}

@Preview(name = "Gastos — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun GastosListLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        GastosListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Gastos — formulario nuevo")
@Composable
private fun GastoFormNewPreview() {
    ManijeroTheme(darkTheme = false) {
        GastoFormScreen(
            state = previewFormState(),
            onAction = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(name = "Gastos — formulario con datos")
@Composable
private fun GastoFormFilledPreview() {
    val state = previewFormState().copy(
        day = "2",
        month = "4",
        year = "2026",
        category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        description = "Aceite para el tractor",
        amount = "250,50",
    )
    ManijeroTheme(darkTheme = false) {
        GastoFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Gastos — formulario rechazado")
@Composable
private fun GastoFormRefusedPreview() {
    val state = previewFormState().copy(
        category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        amount = "abc",
        productLines = listOf(
            ProductLineFormState(name = "Aceite", quantity = "2"),
        ),
        showProblems = true,
    )
    ManijeroTheme(darkTheme = false) {
        GastoFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Gastos — formulario, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun GastoFormLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        GastoFormScreen(
            state = previewFormState(),
            onAction = {},
            onSave = {},
            onCancel = {},
        )
    }
}
