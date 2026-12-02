package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.LandPickerProblem
import com.jamarglex.manijero.cuaderno.LandPickerState
import com.jamarglex.manijero.cuaderno.PickerLand
import com.jamarglex.manijero.cuaderno.SplitMode
import com.jamarglex.manijero.cuaderno.formatCents
import com.jamarglex.manijero.design.ManijeroChoiceCard
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.all_lands_land_removed
import manijero.shared.generated.resources.shared_error_no_land
import manijero.shared.generated.resources.shared_error_trees
import manijero.shared.generated.resources.shared_lands_question
import manijero.shared.generated.resources.shared_share_line
import manijero.shared.generated.resources.shared_split_equal
import manijero.shared.generated.resources.shared_split_title
import manijero.shared.generated.resources.shared_split_trees
import org.jetbrains.compose.resources.stringResource

/**
 * The land checklist both the gasto and the dinero recibido forms show: one checkbox per land with
 * the land's name as the whole row's label, then (with two or more ticked) the split choice and one
 * preview line per land once [previewCents] is a valid amount.
 *
 * [showProblem] is true after a refused save, so the `no land` refusal sits right under the choice it
 * is about and keeps every typed value. The missing-tree-count refusal needs no save: it shows as soon
 * as the by-trees split is chosen with a land that has no tree count ticked.
 */
@Composable
internal fun LandPickerSection(
    picker: LandPickerState,
    previewCents: Long?,
    showProblem: Boolean,
    onToggle: (String) -> Unit,
    onSplit: (SplitMode) -> Unit,
) {
    val removed = stringResource(Res.string.all_lands_land_removed)
    Text(
        text = stringResource(Res.string.shared_lands_question),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    picker.options.forEach { land ->
        LandCheckRow(
            name = land.name ?: removed,
            checked = picker.isTicked(land.id),
            onToggle = { onToggle(land.id) },
        )
    }
    val problem = picker.problem()
    if (showProblem && problem == LandPickerProblem.NoLand) {
        ProblemText(stringResource(Res.string.shared_error_no_land))
    }
    if (!picker.offersSplit) return
    Text(
        text = stringResource(Res.string.shared_split_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Column(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
    ) {
        ManijeroChoiceCard(
            label = stringResource(Res.string.shared_split_equal),
            selected = picker.split == SplitMode.EQUAL,
            onSelect = { onSplit(SplitMode.EQUAL) },
        )
        ManijeroChoiceCard(
            label = stringResource(Res.string.shared_split_trees),
            selected = picker.split == SplitMode.TREES,
            onSelect = { onSplit(SplitMode.TREES) },
            isError = problem is LandPickerProblem.MissingTrees,
        )
    }
    if (problem is LandPickerProblem.MissingTrees) {
        ProblemText(
            stringResource(Res.string.shared_error_trees, problem.lands.joinToString(", ") { it.name ?: removed }),
        )
    }
    picker.preview(previewCents)?.let { lines ->
        Column(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            lines.forEach { line ->
                Text(
                    text = stringResource(
                        Res.string.shared_share_line,
                        line.land.name ?: removed,
                        formatCents(line.cents),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun LandCheckRow(name: String, checked: Boolean, onToggle: () -> Unit) {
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
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ProblemText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

private val previewOptions = listOf(
    PickerLand("a", "Los Olivos", 120, CuadernoDate(2020, 1, 1)),
    PickerLand("b", "La Loma con un nombre bastante largo", null, CuadernoDate(2021, 1, 1)),
    PickerLand("c", null, 40, null),
)

@Preview(name = "Terrenos — una casilla", widthDp = 360)
@Composable
private fun LandPickerOnePreview() {
    ManijeroTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small)) {
            LandPickerSection(LandPickerState.forLand(previewOptions, "a"), 10_000, false, {}, {})
        }
    }
}

@Preview(name = "Terrenos — reparto con vista previa", widthDp = 360, fontScale = 2f)
@Composable
private fun LandPickerSplitPreview() {
    ManijeroTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small)) {
            LandPickerSection(LandPickerState(previewOptions, setOf("a", "c")), 10_001, false, {}, {})
        }
    }
}

@Preview(name = "Terrenos — faltan olivos", widthDp = 360)
@Composable
private fun LandPickerTreesProblemPreview() {
    ManijeroTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small)) {
            LandPickerSection(
                LandPickerState(previewOptions, setOf("a", "b"), split = SplitMode.TREES),
                10_001,
                true,
                {},
                {},
            )
        }
    }
}

@Preview(name = "Terrenos — ninguno", widthDp = 360)
@Composable
private fun LandPickerNonePreview() {
    ManijeroTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small)) {
            LandPickerSection(LandPickerState(previewOptions, emptySet()), null, true, {}, {})
        }
    }
}
