package com.jamarglex.manijero.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme

private val BarHeight = 12.dp
private val BarMinWidth = 4.dp
private val EarlierBarHeight = 6.dp
private val BarDataEnd = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)

/**
 * The earlier campaña's amount of a [ManijeroBarRow]: its already-formatted [value] line and its
 * [fraction] of the row (`null` draws no bar). Pure presentation: no copy and no domain type.
 */
internal data class BarComparison(val value: String, val fraction: Float?)

/**
 * One chart row that reads as text first: the caller's [label] and already-formatted [value], then
 * one decorative bar whose width is [fraction] of the row (from the leading edge, at least 4 dp;
 * `null` draws none). With [earlier], a thinner `outline` bar sits directly under it, then the
 * earlier value on one line, never ellipsized, inside the same merged node.
 *
 * The text merges into one semantics node (label, then value); the bar has no semantics, so meaning
 * is never carried by length or colour alone. The value stays on one line and is never ellipsized:
 * when it does not fit beside the label it moves under it. The component owns no copy and no
 * domain type.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ManijeroBarRow(
    label: String,
    value: String,
    fraction: Float?,
    modifier: Modifier = Modifier,
    earlier: BarComparison? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = ManijeroSpacing.Compact),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
        fraction?.let { share ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(share.coerceIn(0f, 1f))
                    .widthIn(min = BarMinWidth)
                    .height(BarHeight)
                    .background(MaterialTheme.colorScheme.primary, BarDataEnd)
                    .clearAndSetSemantics {},
            )
        }
        earlier?.let { before ->
            before.fraction?.let { share ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(share.coerceIn(0f, 1f))
                        .widthIn(min = BarMinWidth)
                        .height(EarlierBarHeight)
                        .background(MaterialTheme.colorScheme.outline, BarDataEnd)
                        .clearAndSetSemantics {},
                )
            }
            Text(
                text = before.value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ManijeroBarRowPreviewContent() {
    ManijeroBarRow(label = "Recolección", value = "1 200,00 €", fraction = 1f)
    ManijeroBarRow(label = "Fitosanitarios", value = "300,00 €", fraction = 0.25f)
    ManijeroBarRow(label = "Cuotas (cooperativa, almazara, asociación)", value = "12,00 €", fraction = 0.01f)
    ManijeroBarRow(
        label = "Recolección",
        value = "900,00 €",
        fraction = 1f,
        earlier = BarComparison(value = "antes 700,00 €", fraction = 0.78f),
    )
    ManijeroBarRow(
        label = "Poda",
        value = "Sin datos",
        fraction = null,
        earlier = BarComparison(value = "antes 300,00 €", fraction = 0.33f),
    )
}

@Composable
private fun ManijeroBarRowPreviewFrame(dark: Boolean) {
    ManijeroTheme(darkTheme = dark) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ManijeroSpacing.Medium),
                verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Medium),
            ) { ManijeroBarRowPreviewContent() }
        }
    }
}

@Preview(name = "ManijeroBarRow — claro", widthDp = 380)
@Composable
private fun ManijeroBarRowLightPreview() = ManijeroBarRowPreviewFrame(dark = false)

@Preview(name = "ManijeroBarRow — oscuro", widthDp = 380)
@Composable
private fun ManijeroBarRowDarkPreview() = ManijeroBarRowPreviewFrame(dark = true)

@Preview(name = "ManijeroBarRow — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun ManijeroBarRowLargeTextPreview() = ManijeroBarRowPreviewFrame(dark = false)
