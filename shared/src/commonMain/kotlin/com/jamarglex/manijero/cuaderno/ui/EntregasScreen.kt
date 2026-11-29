package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.GastoCampaignProblem
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoFieldProblem
import com.jamarglex.manijero.cuaderno.Entrega
import com.jamarglex.manijero.cuaderno.EntregaFormAction
import com.jamarglex.manijero.cuaderno.EntregaFormState
import com.jamarglex.manijero.cuaderno.EntregaFormValidation
import com.jamarglex.manijero.cuaderno.EntregaOrigin
import com.jamarglex.manijero.cuaderno.EntregasAction
import com.jamarglex.manijero.cuaderno.EntregasApiState
import com.jamarglex.manijero.cuaderno.EntregasListState
import com.jamarglex.manijero.cuaderno.EntregasNotice
import com.jamarglex.manijero.cuaderno.RecordDateProblem
import com.jamarglex.manijero.cuaderno.dayMonthYearText
import com.jamarglex.manijero.cuaderno.formatKilos
import com.jamarglex.manijero.cuaderno.formatLitres
import com.jamarglex.manijero.cuaderno.formatPercent
import com.jamarglex.manijero.dat.DAT_TOOL_URL
import com.jamarglex.manijero.dat.DatLinkCard
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroChoiceCard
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
import manijero.shared.generated.resources.entregas_add_action
import manijero.shared.generated.resources.entregas_changed
import manijero.shared.generated.resources.entregas_count
import manijero.shared.generated.resources.entregas_delete_question
import manijero.shared.generated.resources.entregas_empty
import manijero.shared.generated.resources.entregas_intro
import manijero.shared.generated.resources.entregas_kg_total
import manijero.shared.generated.resources.entregas_litres_line
import manijero.shared.generated.resources.entregas_litres_partial_many
import manijero.shared.generated.resources.entregas_litres_partial_one
import manijero.shared.generated.resources.entregas_litres_total
import manijero.shared.generated.resources.entregas_missing_origin
import manijero.shared.generated.resources.entregas_missing_weight
import manijero.shared.generated.resources.entregas_origin
import manijero.shared.generated.resources.entregas_origin_suelo
import manijero.shared.generated.resources.entregas_origin_suelo_detail
import manijero.shared.generated.resources.entregas_origin_vuelo
import manijero.shared.generated.resources.entregas_origin_vuelo_detail
import manijero.shared.generated.resources.entregas_pending_action
import manijero.shared.generated.resources.entregas_pending_action_description
import manijero.shared.generated.resources.entregas_prueba
import manijero.shared.generated.resources.entregas_prueba_hint
import manijero.shared.generated.resources.entregas_prueba_pending
import manijero.shared.generated.resources.entregas_prueba_range
import manijero.shared.generated.resources.entregas_prueba_value
import manijero.shared.generated.resources.entregas_removed
import manijero.shared.generated.resources.entregas_row_change_description
import manijero.shared.generated.resources.entregas_row_remove_description
import manijero.shared.generated.resources.entregas_saved
import manijero.shared.generated.resources.entregas_set_prueba
import manijero.shared.generated.resources.entregas_set_prueba_description
import manijero.shared.generated.resources.entregas_weight
import manijero.shared.generated.resources.gasto_campaign_overlap
import manijero.shared.generated.resources.gasto_campaign_taken
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The `Aceituna entregada` list: the shared cuaderno frame with the land's viewed campaña, the kilos
 * first, the honest litres line with its missing-prueba clause, the rows newest first, and the delete
 * confirmation inside the named row. It renders the state and reports every interaction; all reads
 * and writes live in `EntregasController`.
 *
 * The Junta's DAT card is the last block, below the totals card, the rows and `Apuntar una entrega`,
 * so it never sits beside a figure the app computed. This screen owns the card's failure line and the
 * one best-effort open; nothing about a DAT is created, stored, or validated here.
 */
@Composable
internal fun EntregasListScreen(
    state: EntregasListState,
    onAction: (EntregasAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notice: (@Composable () -> Unit)? = state.notice?.let { notice ->
        { EntregasNoticeCallout(notice) }
    }
    val uriHandler = LocalUriHandler.current
    var datOpenFailed by remember { mutableStateOf(false) }
    CuadernoListScaffold(
        campaigns = state.campaigns,
        today = state.today,
        selected = state.selected,
        onSelect = { choice -> onAction(EntregasAction.SelectCampaign(choice)) },
        notice = notice,
        unreadable = state.apiState == EntregasApiState.UNREADABLE,
        onRetry = { onAction(EntregasAction.Retry) },
        header = if (state.rows.isEmpty()) {
            null
        } else {
            { EntregasTotalCard(state, onAction) }
        },
        primaryLabel = stringResource(Res.string.entregas_add_action),
        onPrimary = { onAction(EntregasAction.StartAdd) },
        emptyText = stringResource(Res.string.entregas_empty, state.campaignLabel),
        rows = if (state.rows.isEmpty()) {
            null
        } else {
            { state.rows.forEach { row -> EntregaRow(row, state, onAction) } }
        },
        footer = {
            DatLinkCard(
                failure = datOpenFailed,
                onOpen = {
                    datOpenFailed = runCatching { uriHandler.openUri(DAT_TOOL_URL) }.isFailure
                },
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun EntregasNoticeCallout(notice: EntregasNotice) {
    val text = when (notice) {
        EntregasNotice.SAVED -> stringResource(Res.string.entregas_saved)
        EntregasNotice.CHANGED -> stringResource(Res.string.entregas_changed)
        EntregasNotice.REMOVED -> stringResource(Res.string.entregas_removed)
    }
    ManijeroCallout(text = text, tone = ManijeroCalloutTone.Confirmation)
}

/**
 * The kilos the person can always check, the count, and the litres that only the known pruebas can
 * state. A missing prueba is named beside the figure, never internalized into a bare partial total,
 * and when no prueba is known the litres line is absent altogether.
 */
@Composable
private fun EntregasTotalCard(
    state: EntregasListState,
    onAction: (EntregasAction) -> Unit,
) {
    ManijeroCard(tone = ManijeroCardTone.Tonal) {
        Text(
            text = stringResource(
                Res.string.entregas_kg_total,
                state.kgTotalGrams?.let(::formatKilos) ?: stringResource(Res.string.cuaderno_no_data),
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = entregaCountText(state.rows.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.litresTenthsOfKnown?.let { litres ->
            Text(
                text = litresText(litres, state.pendingPruebas),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        state.oldestPending?.let { oldest ->
            val description = stringResource(
                Res.string.entregas_pending_action_description,
                oldest.date.dayMonthYearText(),
            )
            OutlinedButton(
                onClick = { onAction(EntregasAction.StartOldestPending) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ManijeroLayout.MinTouchTarget)
                    .semantics { contentDescription = description },
            ) {
                Text(stringResource(Res.string.entregas_pending_action))
            }
        }
    }
}

@Composable
private fun litresText(litresTenths: Long, pendingPruebas: Int): String = when {
    pendingPruebas <= 0 -> stringResource(
        Res.string.entregas_litres_total,
        formatLitres(litresTenths),
    )

    pendingPruebas == 1 -> stringResource(
        Res.string.entregas_litres_partial_one,
        formatLitres(litresTenths),
    )

    else -> stringResource(
        Res.string.entregas_litres_partial_many,
        formatLitres(litresTenths),
        pendingPruebas.toString(),
    )
}

/** One stored entrega: date, origin and kilos, its prueba or the pending mark, and its actions. */
@Composable
private fun EntregaRow(
    entrega: Entrega,
    state: EntregasListState,
    onAction: (EntregasAction) -> Unit,
) {
    val date = entrega.date.dayMonthYearText()
    val prueba = entrega.rendimientoTenths
    val title = buildList {
        add(date)
        add(originLabel(entrega.origin))
        add(formatKilos(entrega.weightGrams))
        add(
            prueba?.let { stringResource(Res.string.entregas_prueba_value, formatPercent(it)) }
                ?: stringResource(Res.string.entregas_prueba_pending),
        )
    }.joinToString(" · ")
    val litres = entrega.litresTenths?.let(::formatLitres)
        ?: stringResource(Res.string.cuaderno_no_data)
    val changeDescription = stringResource(Res.string.entregas_row_change_description, date)
    val removeDescription = stringResource(Res.string.entregas_row_remove_description, date)

    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = litres,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            if (prueba == null) {
                val setDescription = stringResource(
                    Res.string.entregas_set_prueba_description,
                    date,
                )
                TextButton(
                    onClick = { onAction(EntregasAction.StartEdit(entrega.id)) },
                    modifier = Modifier
                        .heightIn(min = ManijeroLayout.MinTouchTarget)
                        .semantics { contentDescription = setDescription },
                ) {
                    Text(stringResource(Res.string.entregas_set_prueba))
                }
            }
            TextButton(
                onClick = { onAction(EntregasAction.StartEdit(entrega.id)) },
                modifier = Modifier
                    .heightIn(min = ManijeroLayout.MinTouchTarget)
                    .semantics { contentDescription = changeDescription },
            ) {
                Text(stringResource(Res.string.cuaderno_change_action))
            }
            TextButton(
                onClick = { onAction(EntregasAction.AskDelete(entrega.id)) },
                modifier = Modifier
                    .heightIn(min = ManijeroLayout.MinTouchTarget)
                    .semantics { contentDescription = removeDescription },
            ) {
                Text(stringResource(Res.string.cuaderno_remove_action))
            }
        }
        if (state.deleteId == entrega.id) {
            CuadernoDeleteConfirmation(
                question = stringResource(Res.string.entregas_delete_question),
                failed = state.deleteFailed,
                onCancel = { onAction(EntregasAction.CancelDelete) },
                onConfirm = { onAction(EntregasAction.ConfirmDelete) },
            )
        }
    }
}

/**
 * One entrega form: the shared frame plus the date, the two origin choices, the kilos, the optional
 * prueba, and the litres line the stored formula would produce. A blank prueba is the pending state,
 * not an error, and its line reads `Sin datos`.
 */
@Composable
internal fun EntregaFormScreen(
    state: EntregaFormState,
    onAction: (EntregaFormAction) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val validation = state.validation()
    CuadernoFormScaffold(
        intro = stringResource(Res.string.entregas_intro, state.landName),
        campaigns = state.campaigns,
        today = state.today,
        selected = state.selected,
        includeNew = state.includeNew,
        onSelect = { choice -> onAction(EntregaFormAction.CampaignSelected(choice)) },
        hasFieldProblem = state.showProblems && validation.hasFieldProblem,
        storageFailed = state.storageFailed,
        totalLine = { EntregaLitresLine(validation) },
        onSave = onSave,
        onCancel = onCancel,
        fields = { EntregaFormFields(state, validation, onAction) },
        modifier = modifier,
    )
}

@Composable
private fun EntregaLitresLine(validation: EntregaFormValidation) {
    Text(
        text = stringResource(
            Res.string.entregas_litres_line,
            validation.litresTenths?.let(::formatLitres)
                ?: stringResource(Res.string.cuaderno_no_data),
        ),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun EntregaFormFields(
    state: EntregaFormState,
    validation: EntregaFormValidation,
    onAction: (EntregaFormAction) -> Unit,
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
        onDay = { onAction(EntregaFormAction.DayChanged(it)) },
        onMonth = { onAction(EntregaFormAction.MonthChanged(it)) },
        onYear = { onAction(EntregaFormAction.YearChanged(it)) },
    )
    if (state.showProblems && validation.dateProblem == RecordDateProblem.MISSING) {
        Text(
            text = stringResource(Res.string.cuaderno_missing_date),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    EntregaOriginFields(state, validation, onAction)
    ManijeroMeasureField(
        value = state.weight,
        onValueChange = { onAction(EntregaFormAction.WeightChanged(it)) },
        label = stringResource(Res.string.entregas_weight),
        errorText = if (state.showProblems) {
            when (val problem = validation.weightProblem) {
                null -> validation.weightGrams?.let { null }
                    ?: stringResource(Res.string.entregas_missing_weight)

                CuadernoFieldProblem.TOO_BIG -> stringResource(Res.string.cuaderno_number_too_big)
                else -> stringResource(Res.string.cuaderno_number_invalid)
            }
        } else {
            null
        },
    )
    ManijeroMeasureField(
        value = state.prueba,
        onValueChange = { onAction(EntregaFormAction.PruebaChanged(it)) },
        label = stringResource(Res.string.entregas_prueba),
        supportingText = stringResource(Res.string.entregas_prueba_hint),
        errorText = if (state.showProblems) {
            when (validation.pruebaProblem) {
                CuadernoFieldProblem.TOO_BIG -> stringResource(Res.string.entregas_prueba_range)
                null -> null
                else -> stringResource(Res.string.cuaderno_number_invalid)
            }
        } else {
            null
        },
    )
}

/** The two origin choices, never preselected, as one radio group of two large cards. */
@Composable
private fun EntregaOriginFields(
    state: EntregaFormState,
    validation: EntregaFormValidation,
    onAction: (EntregaFormAction) -> Unit,
) {
    Text(
        text = stringResource(Res.string.entregas_origin),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    val showError = state.showProblems && validation.originMissing
    val options: List<@Composable (Modifier) -> Unit> = listOf(
        { optionModifier ->
            OriginChoice(
                origin = EntregaOrigin.VUELO,
                selected = state.origin == EntregaOrigin.VUELO,
                isError = showError,
                onAction = onAction,
                modifier = optionModifier,
            )
        },
        { optionModifier ->
            OriginChoice(
                origin = EntregaOrigin.SUELO,
                selected = state.origin == EntregaOrigin.SUELO,
                isError = showError,
                onAction = onAction,
                modifier = optionModifier,
            )
        },
    )
    val groupModifier = Modifier
        .fillMaxWidth()
        .selectableGroup()
    if (usesLargeText()) {
        Column(
            modifier = groupModifier,
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
        ) {
            options.forEach { option -> option(Modifier.fillMaxWidth()) }
        }
    } else {
        Row(
            modifier = groupModifier,
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            verticalAlignment = Alignment.Top,
        ) {
            options.forEach { option -> option(Modifier.weight(1f)) }
        }
    }
    if (showError) {
        Text(
            text = stringResource(Res.string.entregas_missing_origin),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun OriginChoice(
    origin: EntregaOrigin,
    selected: Boolean,
    isError: Boolean,
    onAction: (EntregaFormAction) -> Unit,
    modifier: Modifier,
) {
    val label = originLabel(origin)
    val detail = when (origin) {
        EntregaOrigin.VUELO -> stringResource(Res.string.entregas_origin_vuelo_detail)
        EntregaOrigin.SUELO -> stringResource(Res.string.entregas_origin_suelo_detail)
    }
    ManijeroChoiceCard(
        label = label,
        selected = selected,
        onSelect = { onAction(EntregaFormAction.OriginSelected(origin)) },
        modifier = modifier,
        optionDescription = "$label · $detail",
        isError = isError,
    )
}

@Composable
private fun originLabel(origin: EntregaOrigin): String = when (origin) {
    EntregaOrigin.VUELO -> stringResource(Res.string.entregas_origin_vuelo)
    EntregaOrigin.SUELO -> stringResource(Res.string.entregas_origin_suelo)
}

/**
 * The refusal for a campaña this save would create and cannot: it names the campaña to choose above
 * instead of inviting a retry that cannot help. The two money and delivery forms share it.
 */
@Composable
internal fun CampaignCreationCallout(problem: GastoCampaignProblem) {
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
private fun entregaCountText(quantity: Int): String = if (quantity == 1) {
    pluralStringResource(Res.plurals.entregas_count, quantity = 1)
} else {
    pluralStringResource(Res.plurals.entregas_count, quantity = quantity, quantity)
}

// --- Previews -----------------------------------------------------------------------------------

private val previewToday = CuadernoDate(2026, 11, 29)

private fun previewCampaign(): Campaña = Campaña(
    id = "c-running",
    label = "2026/2027",
    start = CuadernoDate(2026, 3, 1),
    end = CuadernoDate(2027, 2, 28),
)

private fun previewEntrega(
    id: String,
    date: CuadernoDate,
    weightGrams: Long,
    pruebaTenths: Long?,
    origin: EntregaOrigin = EntregaOrigin.VUELO,
): Entrega = Entrega(
    id = id,
    campaignId = "c-running",
    landId = "land-1",
    date = date,
    weightGrams = weightGrams,
    rendimientoTenths = pruebaTenths,
    origin = origin,
)

private fun previewListState(
    rows: List<Entrega> = listOf(
        previewEntrega("e-2", CuadernoDate(2026, 12, 3), 2_000_000, null, EntregaOrigin.SUELO),
        previewEntrega("e-1", CuadernoDate(2026, 11, 20), 1_000_000, 215),
    ),
): EntregasListState {
    val pending = rows.filter { it.rendimientoTenths == null }
    return EntregasListState(
        landId = "land-1",
        landName = "El Llano",
        today = previewToday,
        campaigns = listOf(previewCampaign()),
        selected = CampaignChoice.Stored(previewCampaign()),
        rows = rows,
        kgTotalGrams = rows.takeIf { it.isNotEmpty() }?.sumOf { it.weightGrams },
        litresTenthsOfKnown = rows.mapNotNull { it.litresTenths }
            .takeIf { it.isNotEmpty() }
            ?.sum(),
        pendingPruebas = pending.size,
        oldestPendingId = pending.minByOrNull { it.date }?.id,
    )
}

private fun previewFormState(): EntregaFormState = EntregaFormState.newFor(
    landId = "land-1",
    landName = "El Llano",
    today = previewToday,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
)

@Preview(name = "Entregas — lista clara")
@Composable
private fun EntregasListLightPreview() {
    ManijeroTheme(darkTheme = false) {
        EntregasListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Entregas — lista oscura")
@Composable
private fun EntregasListDarkPreview() {
    ManijeroTheme(darkTheme = true) {
        EntregasListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Entregas — sin entregas")
@Composable
private fun EntregasListEmptyPreview() {
    ManijeroTheme(darkTheme = false) {
        EntregasListScreen(state = previewListState(rows = emptyList()), onAction = {})
    }
}

@Preview(name = "Entregas — todas con prueba")
@Composable
private fun EntregasListCompletePreview() {
    val rows = listOf(
        previewEntrega("e-2", CuadernoDate(2026, 12, 3), 2_000_000, 215, EntregaOrigin.SUELO),
        previewEntrega("e-1", CuadernoDate(2026, 11, 20), 1_000_000, 215),
    )
    ManijeroTheme(darkTheme = false) {
        EntregasListScreen(state = previewListState(rows = rows), onAction = {})
    }
}

@Preview(name = "Entregas — cuaderno ilegible")
@Composable
private fun EntregasListUnreadablePreview() {
    ManijeroTheme(darkTheme = false) {
        EntregasListScreen(
            state = previewListState().copy(apiState = EntregasApiState.UNREADABLE),
            onAction = {},
        )
    }
}

@Preview(name = "Entregas — quitar una entrega")
@Composable
private fun EntregasListDeletePreview() {
    ManijeroTheme(darkTheme = false) {
        EntregasListScreen(
            state = previewListState().copy(deleteId = "e-1"),
            onAction = {},
        )
    }
}

@Preview(name = "Entregas — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun EntregasListLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        EntregasListScreen(state = previewListState(), onAction = {})
    }
}

@Preview(name = "Entregas — formulario nuevo")
@Composable
private fun EntregaFormNewPreview() {
    ManijeroTheme(darkTheme = false) {
        EntregaFormScreen(
            state = previewFormState(),
            onAction = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(name = "Entregas — formulario con prueba")
@Composable
private fun EntregaFormFilledPreview() {
    val state = previewFormState().copy(
        day = "3",
        month = "12",
        year = "2026",
        origin = EntregaOrigin.VUELO,
        weight = "1234,5",
        prueba = "21,5",
    )
    ManijeroTheme(darkTheme = false) {
        EntregaFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Entregas — formulario con la prueba pendiente")
@Composable
private fun EntregaFormPendingPruebaPreview() {
    val state = previewFormState().copy(
        day = "3",
        month = "12",
        year = "2026",
        origin = EntregaOrigin.SUELO,
        weight = "1234,5",
    )
    ManijeroTheme(darkTheme = false) {
        EntregaFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Entregas — formulario rechazado")
@Composable
private fun EntregaFormRefusedPreview() {
    val state = previewFormState().copy(
        weight = "abc",
        prueba = "120",
        showProblems = true,
    )
    ManijeroTheme(darkTheme = false) {
        EntregaFormScreen(state = state, onAction = {}, onSave = {}, onCancel = {})
    }
}

@Preview(name = "Entregas — formulario, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun EntregaFormLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        EntregaFormScreen(
            state = previewFormState(),
            onAction = {},
            onSave = {},
            onCancel = {},
        )
    }
}
