package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import com.jamarglex.manijero.cuaderno.GastoFormAction
import com.jamarglex.manijero.cuaderno.GastoFormState
import com.jamarglex.manijero.cuaderno.GastoFormValidation
import com.jamarglex.manijero.cuaderno.SpreadCountProblem
import com.jamarglex.manijero.design.ManijeroMeasureField
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.spread_clear_end
import manijero.shared.generated.resources.spread_count_error
import manijero.shared.generated.resources.spread_count_label
import manijero.shared.generated.resources.spread_end_date_error
import manijero.shared.generated.resources.spread_end_outside_error
import manijero.shared.generated.resources.spread_ended_note
import manijero.shared.generated.resources.spread_option
import manijero.shared.generated.resources.spread_terminate
import manijero.shared.generated.resources.spread_too_small_error
import org.jetbrains.compose.resources.stringResource

/**
 * The spread part of the gasto form: the `Repartir en varias campañas` option (off by default), the
 * number of campañas, and, on a gasto that is already spread, `Terminar` with its end date. The
 * first campaña is the form's own campaña selector, relabelled while the option is on.
 *
 * Every refusal sits beside its own field and keeps what was typed.
 */
@Composable
internal fun SpreadSection(
    state: GastoFormState,
    validation: GastoFormValidation,
    onAction: (GastoFormAction) -> Unit,
) {
    SpreadOptionRow(
        label = stringResource(Res.string.spread_option),
        checked = state.spreadEnabled,
        onToggle = { onAction(GastoFormAction.SpreadToggled) },
    )
    if (!state.spreadEnabled) return
    ManijeroMeasureField(
        value = state.spreadCount,
        onValueChange = { onAction(GastoFormAction.SpreadCountChanged(it)) },
        label = stringResource(Res.string.spread_count_label),
        errorText = if (state.showProblems) {
            when (validation.spreadCountProblem) {
                SpreadCountProblem.INVALID -> stringResource(Res.string.spread_count_error)
                SpreadCountProblem.TOO_SMALL -> stringResource(Res.string.spread_too_small_error)
                null -> null
            }
        } else {
            null
        },
        keyboardType = KeyboardType.Number,
    )
    if (state.showProblems && validation.spreadEndOutside) {
        Text(
            text = stringResource(Res.string.spread_end_outside_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (state.spreadOriginal == null) return
    Text(
        text = stringResource(Res.string.spread_terminate),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    state.heldEnding?.let { label ->
        Text(
            text = stringResource(Res.string.spread_ended_note, label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = { onAction(GastoFormAction.SpreadEndCleared) },
            modifier = Modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
        ) {
            Text(stringResource(Res.string.spread_clear_end))
        }
    }
    DateFieldsRow(
        day = state.spreadEndDay,
        month = state.spreadEndMonth,
        year = state.spreadEndYear,
        problem = null,
        onDay = { onAction(GastoFormAction.SpreadEndDayChanged(it)) },
        onMonth = { onAction(GastoFormAction.SpreadEndMonthChanged(it)) },
        onYear = { onAction(GastoFormAction.SpreadEndYearChanged(it)) },
    )
    if (state.showProblems && validation.spreadEndProblem) {
        Text(
            text = stringResource(Res.string.spread_end_date_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/** One checkbox whose whole row is the 48 dp target and carries the label for a screen reader. */
@Composable
private fun SpreadOptionRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ManijeroLayout.MinTouchTarget)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(vertical = ManijeroSpacing.Micro),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
