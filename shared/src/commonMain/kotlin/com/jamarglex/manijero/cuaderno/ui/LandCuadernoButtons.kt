package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.cuaderno_entry_description
import manijero.shared.generated.resources.cuaderno_entry_entregas
import manijero.shared.generated.resources.cuaderno_entry_gastos
import manijero.shared.generated.resources.cuaderno_entry_ingresos
import manijero.shared.generated.resources.cuaderno_entry_resumen
import manijero.shared.generated.resources.cuaderno_section_caption
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One cuaderno surface a land card offers. Each value is a plain button that opens its own detail
 * route; the card never hosts tabs or a hub. [RESUMEN] is first because it is the one read-only
 * surface: it summarizes what the other three record.
 */
internal enum class CuadernoEntry(val title: StringResource) {
    RESUMEN(Res.string.cuaderno_entry_resumen),
    ENTREGAS(Res.string.cuaderno_entry_entregas),
    INGRESOS(Res.string.cuaderno_entry_ingresos),
    GASTOS(Res.string.cuaderno_entry_gastos),
}

/**
 * The cuaderno block under a saved land's own actions: the small caption and one plain button per
 * entry, wrapping instead of clipping at 2x text.
 *
 * Every button's accessible name names both the entry and the land (`Gastos de El Llano`) and is at
 * least one 48 dp touch target, while its visible text stays the short entry title.
 */
@Composable
internal fun LandCuadernoButtons(
    landName: String,
    entries: List<CuadernoEntry>,
    onOpen: (CuadernoEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
    ) {
        Text(
            text = stringResource(Res.string.cuaderno_section_caption),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            entries.forEach { entry ->
                val title = stringResource(entry.title)
                val description = stringResource(
                    Res.string.cuaderno_entry_description,
                    title,
                    landName,
                )
                OutlinedButton(
                    onClick = { onOpen(entry) },
                    modifier = Modifier
                        .heightIn(min = ManijeroLayout.MinTouchTarget)
                        .semantics { contentDescription = description },
                ) {
                    Text(title)
                }
            }
        }
    }
}

@Preview(name = "Cuaderno del terreno")
@Composable
private fun LandCuadernoButtonsPreview() {
    ManijeroTheme(darkTheme = false) {
        LandCuadernoButtons(
            landName = "El Llano",
            entries = CuadernoEntry.entries,
            onOpen = {},
        )
    }
}

/** The four entries at 2× text, where the `FlowRow` wraps instead of clipping. */
@Preview(name = "Cuaderno del terreno — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun LandCuadernoButtonsLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        LandCuadernoButtons(
            landName = "El Llano",
            entries = CuadernoEntry.entries,
            onOpen = {},
        )
    }
}
