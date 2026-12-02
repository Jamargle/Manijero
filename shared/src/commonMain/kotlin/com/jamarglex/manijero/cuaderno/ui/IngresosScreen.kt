package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.cuaderno.BUILT_IN_INGRESO_CATEGORIES
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.DEFAULT_INGRESO_CATEGORY_ID
import com.jamarglex.manijero.cuaderno.CuadernoFieldProblem
import com.jamarglex.manijero.cuaderno.Ingreso
import com.jamarglex.manijero.cuaderno.IngresoRowState
import com.jamarglex.manijero.cuaderno.LandPickerState
import com.jamarglex.manijero.cuaderno.LandShare
import com.jamarglex.manijero.cuaderno.PickerLand
import com.jamarglex.manijero.cuaderno.SplitMode
import com.jamarglex.manijero.cuaderno.IngresoFormAction
import com.jamarglex.manijero.cuaderno.IngresoFormState
import com.jamarglex.manijero.cuaderno.IngresoFormValidation
import com.jamarglex.manijero.cuaderno.IngresosAction
import com.jamarglex.manijero.cuaderno.IngresosApiState
import com.jamarglex.manijero.cuaderno.IngresosListState
import com.jamarglex.manijero.cuaderno.IngresosNotice
import com.jamarglex.manijero.cuaderno.RecordDateProblem
import com.jamarglex.manijero.cuaderno.dayMonthYearText
import com.jamarglex.manijero.cuaderno.formatCents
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
import manijero.shared.generated.resources.cuaderno_change_action
import manijero.shared.generated.resources.cuaderno_field_date
import manijero.shared.generated.resources.cuaderno_missing_date
import manijero.shared.generated.resources.cuaderno_no_data
import manijero.shared.generated.resources.cuaderno_number_invalid
import manijero.shared.generated.resources.cuaderno_number_too_big
import manijero.shared.generated.resources.cuaderno_remove_action
import manijero.shared.generated.resources.ingresos_add_action
import manijero.shared.generated.resources.ingresos_changed
import manijero.shared.generated.resources.ingresos_count
import manijero.shared.generated.resources.ingresos_delete_question
import manijero.shared.generated.resources.ingresos_empty
import manijero.shared.generated.resources.ingresos_field_amount
import manijero.shared.generated.resources.ingresos_field_category
import manijero.shared.generated.resources.ingresos_missing_category
import manijero.shared.generated.resources.ingresos_row_title
import manijero.shared.generated.resources.ingresos_intro
import manijero.shared.generated.resources.ingresos_missing_amount
import manijero.shared.generated.resources.ingresos_note
import manijero.shared.generated.resources.ingresos_removed
import manijero.shared.generated.resources.ingresos_row_change_description
import manijero.shared.generated.resources.ingresos_row_remove_description
import manijero.shared.generated.resources.ingresos_saved
import manijero.shared.generated.resources.ingresos_shared_intro
import manijero.shared.generated.resources.shared_delete_note
import manijero.shared.generated.resources.shared_mark
import manijero.shared.generated.resources.shared_row_total
import manijero.shared.generated.resources.ingresos_total
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The `Dinero recibido` list: the shared cuaderno frame with the land's viewed campaña, the standing
 * `No se calcula solo` line, the total, the rows newest first, and the delete confirmation inside
 * the named row. It records money and never reads a delivery; [IngresosAction] is its whole input.
 */
@Composable
internal fun IngresosListScreen(
    state: IngresosListState,
    onAction: (IngresosAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notice: (@Composable () -> Unit)? = state.notice?.let { notice ->
        { IngresosNoticeCallout(notice) }
    }
    CuadernoListScaffold(
        campaigns = state.campaigns,
        today = state.today,
        selected = state.selected,
        onSelect = { choice -> onAction(IngresosAction.SelectCampaign(choice)) },
        notice = notice,
        unreadable = state.apiState == IngresosApiState.UNREADABLE,
        onRetry = { onAction(IngresosAction.Retry) },
        header = if (state.rows.isEmpty()) {
            null
        } else {
            { IngresosTotalCard(state) }
        },
        primaryLabel = stringResource(Res.string.ingresos_add_action),
        onPrimary = { onAction(IngresosAction.StartAdd) },
        emptyText = stringResource(Res.string.ingresos_empty, state.campaignLabel),
        rows = if (state.rows.isEmpty()) {
            null
        } else {
            {
                state.rows.forEach { row ->
                    IngresoRow(
                        row = row,
                        deleteOpen = state.deleteId == row.ingreso.id,
                        deleteFailed = state.deleteFailed,
                        onEdit = { onAction(IngresosAction.StartEdit(row.ingreso.id)) },
                        onRemove = { onAction(IngresosAction.AskDelete(row.ingreso.id)) },
                        onCancelDelete = { onAction(IngresosAction.CancelDelete) },
                        onConfirmDelete = { onAction(IngresosAction.ConfirmDelete) },
                    )
                }
            }
        },
        modifier = modifier,
        info = { IngresosNote() },
    )
}

@Composable
internal fun IngresosNoticeCallout(notice: IngresosNotice) {
    val text = when (notice) {
        IngresosNotice.SAVED -> stringResource(Res.string.ingresos_saved)
        IngresosNotice.CHANGED -> stringResource(Res.string.ingresos_changed)
        IngresosNotice.REMOVED -> stringResource(Res.string.ingresos_removed)
    }
    ManijeroCallout(text = text, tone = ManijeroCalloutTone.Confirmation)
}

/** The rule the screen states before anyone reads a figure: the money is typed, not derived. */
@Composable
private fun IngresosNote() {
    Text(
        text = stringResource(Res.string.ingresos_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ManijeroSpacing.Micro),
    )
}

@Composable
private fun IngresosTotalCard(state: IngresosListState) {
    ManijeroCard(tone = ManijeroCardTone.Tonal) {
        Text(
            text = stringResource(
                Res.string.ingresos_total,
                state.ingresosCents?.let(::formatCents) ?: stringResource(Res.string.cuaderno_no_data),
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = ingresoCountText(state.rows.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * One stored amount: its date and the money (the viewed land's share, or the full amount on the
 * all-lands list), a `General` mark with the total and land count when several lands share it, then
 * its two own actions. The parameters are narrow so a land's list and the all-lands shared section
 * render the same row.
 */
@Composable
internal fun IngresoRow(
    row: IngresoRowState,
    deleteOpen: Boolean,
    deleteFailed: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ingreso = row.ingreso
    val date = ingreso.date.dayMonthYearText()
    val categoryLabel = BUILT_IN_INGRESO_CATEGORIES.firstOrNull { it.id == ingreso.categoryId }?.label.orEmpty()
    val changeDescription = stringResource(Res.string.ingresos_row_change_description, date)
    val removeDescription = stringResource(Res.string.ingresos_row_remove_description, date)

    val title = stringResource(Res.string.ingresos_row_title, date, categoryLabel)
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
                    text = if (ingreso.isShared) "${stringResource(Res.string.shared_mark)} · $title" else title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = formatCents(row.amountCents),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (ingreso.isShared) {
                    Text(
                        text = stringResource(
                            Res.string.shared_row_total,
                            formatCents(ingreso.totalCents),
                            ingreso.shares.size,
                        ),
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
                question = stringResource(Res.string.ingresos_delete_question),
                failed = deleteFailed,
                onCancel = onCancelDelete,
                onConfirm = onConfirmDelete,
                note = if (ingreso.isShared) stringResource(Res.string.shared_delete_note) else null,
            )
        }
    }
}

/**
 * One money form: the shared frame plus the date and the required amount. The total line shows the
 * figure a save would store, so a refused amount never reads as money received.
 */
@Composable
internal fun IngresoFormScreen(
    state: IngresoFormState,
    onAction: (IngresoFormAction) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val validation = state.validation()
    CuadernoFormScaffold(
        intro = if (state.landName == null) {
            stringResource(Res.string.ingresos_shared_intro)
        } else {
            stringResource(Res.string.ingresos_intro, state.landName)
        },
        campaigns = state.campaigns,
        today = state.today,
        selected = state.selected,
        includeNew = state.includeNew,
        onSelect = { choice -> onAction(IngresoFormAction.CampaignSelected(choice)) },
        hasFieldProblem = state.showProblems && validation.hasFieldProblem,
        storageFailed = state.storageFailed,
        totalLine = { IngresoTotalLine(validation) },
        onSave = onSave,
        onCancel = onCancel,
        fields = { IngresoFormFields(state, validation, onAction) },
        modifier = modifier,
    )
}

@Composable
private fun IngresoTotalLine(validation: IngresoFormValidation) {
    Text(
        text = stringResource(
            Res.string.ingresos_total,
            validation.amountCents?.let(::formatCents) ?: stringResource(Res.string.cuaderno_no_data),
        ),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun IngresoFormFields(
    state: IngresoFormState,
    validation: IngresoFormValidation,
    onAction: (IngresoFormAction) -> Unit,
) {
    state.campaignProblem?.let { problem -> CampaignCreationCallout(problem) }
    Text(
        text = stringResource(Res.string.cuaderno_field_date),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    DateFieldsRow(
        day = state.day,
        month = state.month,
        year = state.year,
        problem = if (state.showProblems) validation.dateProblem?.dateFieldsProblem() else null,
        onDay = { onAction(IngresoFormAction.DayChanged(it)) },
        onMonth = { onAction(IngresoFormAction.MonthChanged(it)) },
        onYear = { onAction(IngresoFormAction.YearChanged(it)) },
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
        previewCents = validation.amountCents,
        showProblem = state.showProblems,
        onToggle = { onAction(IngresoFormAction.LandToggled(it)) },
        onSplit = { onAction(IngresoFormAction.SplitChosen(it)) },
    )
    val selectedCategory = BUILT_IN_INGRESO_CATEGORIES.firstOrNull { it.id == state.category }
    ManijeroDropdownField(
        label = stringResource(Res.string.ingresos_field_category),
        options = BUILT_IN_INGRESO_CATEGORIES.map { it.label },
        selected = selectedCategory?.label,
        onSelect = { text ->
            BUILT_IN_INGRESO_CATEGORIES.firstOrNull { it.label == text }?.let {
                onAction(IngresoFormAction.CategorySelected(it.id))
            }
        },
        isError = state.showProblems && !validation.categoryKnown,
        supportingText = if (state.showProblems && !validation.categoryKnown) {
            stringResource(Res.string.ingresos_missing_category)
        } else {
            null
        },
    )
    ManijeroMeasureField(
        value = state.amount,
        onValueChange = { onAction(IngresoFormAction.AmountChanged(it)) },
        label = stringResource(Res.string.ingresos_field_amount),
        errorText = if (state.showProblems) {
            when (val problem = validation.amountProblem) {
                null -> validation.amountCents?.let { null }
                    ?: stringResource(Res.string.ingresos_missing_amount)

                CuadernoFieldProblem.TOO_BIG -> stringResource(Res.string.cuaderno_number_too_big)
                else -> stringResource(Res.string.cuaderno_number_invalid)
            }
        } else {
            null
        },
    )
}

@Composable
private fun ingresoCountText(quantity: Int): String = if (quantity == 1) {
    pluralStringResource(Res.plurals.ingresos_count, quantity = 1)
} else {
    pluralStringResource(Res.plurals.ingresos_count, quantity = quantity, quantity)
}

// --- Previews -----------------------------------------------------------------------------------

private val previewToday = CuadernoDate(2026, 11, 29)

private fun previewCampaign(): Campaña = Campaña(
    id = "c-running",
    label = "2026/2027",
    start = CuadernoDate(2026, 3, 1),
    end = CuadernoDate(2027, 2, 28),
)

private fun previewIngreso(id: String, date: CuadernoDate, amountCents: Long): Ingreso = Ingreso(
    id = id,
    campaignId = "c-running",
    landId = "land-1",
    date = date,
    categoryId = DEFAULT_INGRESO_CATEGORY_ID,
    amountCents = amountCents,
)

private fun previewListState(
    rows: List<IngresoRowState> = listOf(
        IngresoRowState(previewIngreso("i-2", CuadernoDate(2026, 12, 3), 120_000)),
        IngresoRowState(previewIngreso("i-1", CuadernoDate(2026, 11, 20), 50_000)),
    ),
): IngresosListState = IngresosListState(
    landId = "land-1",
    landName = "El Llano",
    today = previewToday,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
    rows = rows,
    ingresosCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
)

private val previewLands = listOf(
    PickerLand("land-1", "El Llano", 120, CuadernoDate(2020, 1, 1)),
    PickerLand("land-2", "La Loma", null, CuadernoDate(2021, 5, 1)),
)

private fun previewFormState(
    picker: LandPickerState = LandPickerState.forLand(previewLands, "land-1"),
    landName: String? = "El Llano",
): IngresoFormState = IngresoFormState.newFor(
    picker = picker,
    landName = landName,
    today = previewToday,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
)

@Preview(name = "Dinero recibido — lista clara")
@Composable
private fun IngresosListLightPreview() {
    ManijeroTheme(darkTheme = false) {
        IngresosListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Dinero recibido — dinero de varios terrenos", widthDp = 360, fontScale = 2f)
@Composable
private fun IngresosListSharedRowPreview() {
    val shared = Ingreso(
        id = "i-shared",
        campaignId = "c-running",
        shares = listOf(LandShare("land-1", 60_001), LandShare("land-2", 60_000)),
        split = SplitMode.EQUAL,
        date = CuadernoDate(2026, 12, 3),
        categoryId = DEFAULT_INGRESO_CATEGORY_ID,
        amountCents = 120_001,
    )
    ManijeroTheme(darkTheme = false) {
        IngresosListScreen(
            state = previewListState(rows = listOf(IngresoRowState(shared, 60_001))),
            onAction = {},
        )
    }
}

@Preview(name = "Dinero recibido — formulario de varios terrenos", widthDp = 360, fontScale = 2f)
@Composable
private fun IngresoFormSharedPreview() {
    val state = previewFormState(
        picker = LandPickerState(previewLands, setOf("land-1", "land-2")),
        landName = null,
    ).copy(amount = "1200,01")
    ManijeroTheme(darkTheme = false) {
        IngresoFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Dinero recibido — lista oscura")
@Composable
private fun IngresosListDarkPreview() {
    ManijeroTheme(darkTheme = true) {
        IngresosListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Dinero recibido — sin apuntes")
@Composable
private fun IngresosListEmptyPreview() {
    ManijeroTheme(darkTheme = false) {
        IngresosListScreen(state = previewListState(rows = emptyList()), onAction = {})
    }
}

@Preview(name = "Dinero recibido — cuaderno ilegible")
@Composable
private fun IngresosListUnreadablePreview() {
    ManijeroTheme(darkTheme = false) {
        IngresosListScreen(
            state = previewListState().copy(apiState = IngresosApiState.UNREADABLE),
            onAction = {},
        )
    }
}

@Preview(name = "Dinero recibido — quitar un apunte")
@Composable
private fun IngresosListDeletePreview() {
    ManijeroTheme(darkTheme = false) {
        IngresosListScreen(
            state = previewListState().copy(deleteId = "i-1"),
            onAction = {},
        )
    }
}

@Preview(name = "Dinero recibido — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun IngresosListLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        IngresosListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Dinero recibido — formulario nuevo")
@Composable
private fun IngresoFormNewPreview() {
    ManijeroTheme(darkTheme = false) {
        IngresoFormScreen(
            state = previewFormState(),
            onAction = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(name = "Dinero recibido — formulario con importe")
@Composable
private fun IngresoFormFilledPreview() {
    val state = previewFormState().copy(
        day = "3",
        month = "12",
        year = "2026",
        amount = "500",
    )
    ManijeroTheme(darkTheme = false) {
        IngresoFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Dinero recibido — formulario rechazado")
@Composable
private fun IngresoFormRefusedPreview() {
    val state = previewFormState().copy(
        day = "3",
        month = "12",
        year = "2026",
        amount = "abc",
        showProblems = true,
    )
    ManijeroTheme(darkTheme = false) {
        IngresoFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Dinero recibido — formulario, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun IngresoFormLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        IngresoFormScreen(
            state = previewFormState(),
            onAction = {},
            onSave = {},
            onCancel = {},
        )
    }
}
