package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.campaigns_read_failed
import manijero.shared.generated.resources.campaigns_retry
import manijero.shared.generated.resources.cuaderno_cancel
import manijero.shared.generated.resources.cuaderno_check_fields
import manijero.shared.generated.resources.cuaderno_delete_body
import manijero.shared.generated.resources.cuaderno_delete_cancel
import manijero.shared.generated.resources.cuaderno_delete_confirm
import manijero.shared.generated.resources.cuaderno_delete_failed
import manijero.shared.generated.resources.cuaderno_save
import manijero.shared.generated.resources.cuaderno_save_failed
import org.jetbrains.compose.resources.stringResource

/**
 * The shared frame of a cuaderno record list: the campaña selector, an optional notice, one
 * guarded read state, an optional header (the list's own total), the caller's rows or the honest
 * empty callout, and the one primary action.
 *
 * [info] is the list's own standing statement (the money screen's `No se calcula solo` line); it
 * sits under the selector and is shown whether or not the campaña has records.
 *
 * The selector only reports [onSelect]; the choice is screen state and is never written here. When
 * [rows] is `null` the caller has no record to show, so [emptyText] is rendered above the primary
 * action and no header is shown: an absent total never becomes `0 €`. An unreadable store shows its
 * retry action instead of the selector and the rows, because a store that could not be read has no
 * campaña to offer and no record to show.
 *
 * [footer] is an optional block below the primary action, present in both the empty and the
 * populated state. It is below every figure and action the list owns, so it can never sit beside
 * one (`Aceituna entregada` puts the Junta's DAT card there).
 */
@Composable
internal fun CuadernoListScaffold(
    campaigns: List<Campaña>,
    today: CuadernoDate,
    selected: CampaignChoice?,
    onSelect: (CampaignChoice) -> Unit,
    notice: (@Composable () -> Unit)?,
    unreadable: Boolean,
    onRetry: () -> Unit,
    header: (@Composable () -> Unit)?,
    primaryLabel: String,
    onPrimary: () -> Unit,
    emptyText: String,
    rows: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    info: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    ManijeroScreen(modifier = modifier) {
        notice?.invoke()
        if (unreadable) {
            // Nothing was read, so the selector has no stored campaña to offer: showing its "no
            // campaigns yet" line would invent a state and promise a creation this screen refuses.
            ManijeroCallout(
                text = stringResource(Res.string.campaigns_read_failed),
                tone = ManijeroCalloutTone.Danger,
                action = {
                    TextButton(onClick = onRetry) {
                        Text(stringResource(Res.string.campaigns_retry))
                    }
                },
            )
        } else {
            CampaignSelector(
                campaigns = campaigns,
                today = today,
                selected = selected,
                onSelect = onSelect,
            )
            info?.invoke()
            if (rows == null) {
                ManijeroCallout(text = emptyText, tone = ManijeroCalloutTone.Info)
                PrimaryAction(label = primaryLabel, onClick = onPrimary)
            } else {
                header?.invoke()
                rows()
                PrimaryAction(label = primaryLabel, onClick = onPrimary)
            }
            footer?.invoke()
        }
    }
}

/**
 * The shared frame of a cuaderno record form: the plain intro, the campaña selector (with the
 * option to create a campaña on save), the caller's fields, its computed total line, the refusal
 * callouts, and the one `Cancelar`/`Guardar` pair.
 *
 * [hasFieldProblem] is the caller's already-computed verdict over the typed values, so the caution
 * only appears after a save named what needs correcting. [storageFailed] is a refused write, never
 * a save. From 1.5x text the two actions stack full width.
 */
@Composable
internal fun CuadernoFormScaffold(
    intro: String,
    campaigns: List<Campaña>,
    today: CuadernoDate,
    selected: CampaignChoice?,
    includeNew: CampaignChoice.New?,
    onSelect: (CampaignChoice) -> Unit,
    hasFieldProblem: Boolean,
    storageFailed: Boolean,
    totalLine: @Composable () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    fields: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    ManijeroScreen(modifier = modifier) {
        Text(
            text = intro,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CampaignSelector(
            campaigns = campaigns,
            today = today,
            selected = selected,
            onSelect = onSelect,
            includeNew = includeNew,
        )
        fields()
        totalLine()
        if (hasFieldProblem) {
            ManijeroCallout(
                text = stringResource(Res.string.cuaderno_check_fields),
                tone = ManijeroCalloutTone.Caution,
            )
        }
        if (storageFailed) {
            ManijeroCallout(
                text = stringResource(Res.string.cuaderno_save_failed),
                tone = ManijeroCalloutTone.Danger,
            )
        }
        if (usesLargeText()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            ) {
                CancelButton(onClick = onCancel, modifier = Modifier.fillMaxWidth())
                SaveButton(onClick = onSave, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            ) {
                CancelButton(onClick = onCancel, modifier = Modifier.weight(1f))
                SaveButton(onClick = onSave, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PrimaryAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(label)
    }
}

@Composable
private fun CancelButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.cuaderno_cancel))
    }
}

@Composable
private fun SaveButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.cuaderno_save))
    }
}

/**
 * The inline delete question of one record list, inside exactly the row it names.
 *
 * [question] is the list's own sentence (`¿Quitar esta entrega?`); the body and the two actions are
 * the shared ones. Nothing is written until the person chooses `Sí, quitar`, and [failed] adds the
 * fixed failure beside the question without closing it.
 */
@Composable
internal fun CuadernoDeleteConfirmation(
    question: String,
    failed: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    ManijeroCallout(
        title = question,
        text = stringResource(Res.string.cuaderno_delete_body),
        tone = ManijeroCalloutTone.Danger,
        action = {
            if (usesLargeText()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
                ) {
                    DeleteCancelButton(onCancel, Modifier.fillMaxWidth())
                    DeleteConfirmButton(onConfirm, Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
                ) {
                    DeleteCancelButton(onCancel, Modifier.weight(1f))
                    DeleteConfirmButton(onConfirm, Modifier.weight(1f))
                }
            }
        },
    )
    if (failed) {
        ManijeroCallout(
            text = stringResource(Res.string.cuaderno_delete_failed),
            tone = ManijeroCalloutTone.Danger,
        )
    }
}

@Composable
private fun DeleteCancelButton(onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.cuaderno_delete_cancel))
    }
}

@Composable
private fun DeleteConfirmButton(onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.cuaderno_delete_confirm))
    }
}
