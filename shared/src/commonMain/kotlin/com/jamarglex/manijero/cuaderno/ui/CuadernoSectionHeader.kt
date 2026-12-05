package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.jamarglex.manijero.design.ManijeroIcon
import com.jamarglex.manijero.theme.ManijeroIconSize
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.design.ManijeroSectionHeader
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.cuaderno_section_closed
import manijero.shared.generated.resources.cuaderno_section_open
import manijero.shared.generated.resources.ic_arrow_down
import manijero.shared.generated.resources.ic_arrow_up
import org.jetbrains.compose.resources.stringResource

/**
 * Header of a Cuaderno section. When [foldable] (phone width) it is one full-width 48 dp button with
 * the title, a decorative arrow and an `Abierta`/`Cerrada` state description; otherwise it is the
 * plain section heading.
 */
@Composable
internal fun CuadernoSectionHeader(
    title: String,
    open: Boolean,
    foldable: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!foldable) {
        ManijeroSectionHeader(title = title, heading = true, modifier = modifier)
        return
    }
    val state = stringResource(
        if (open) Res.string.cuaderno_section_open else Res.string.cuaderno_section_closed,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ManijeroLayout.MinTouchTarget)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics(mergeDescendants = true) {
                heading()
                stateDescription = state
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        ManijeroIcon(
            resource = if (open) Res.drawable.ic_arrow_up else Res.drawable.ic_arrow_down,
            contentDescription = null,
            size = ManijeroIconSize.Inline,
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}
