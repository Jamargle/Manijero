package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.cuaderno.CampaignComparison
import com.jamarglex.manijero.cuaderno.ComparisonMode
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.dayMonthYearText
import com.jamarglex.manijero.cuaderno.estimateDifference
import com.jamarglex.manijero.cuaderno.formatCents
import com.jamarglex.manijero.design.ManijeroDropdownField
import com.jamarglex.manijero.design.ManijeroIcon
import com.jamarglex.manijero.theme.ManijeroIconSize
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.cuaderno_compare_equal_same_date
import manijero.shared.generated.resources.cuaderno_compare_equal_whole
import manijero.shared.generated.resources.cuaderno_compare_label
import manijero.shared.generated.resources.cuaderno_compare_legend_current
import manijero.shared.generated.resources.cuaderno_compare_legend_earlier
import manijero.shared.generated.resources.cuaderno_compare_less_same_date
import manijero.shared.generated.resources.cuaderno_compare_less_whole
import manijero.shared.generated.resources.cuaderno_compare_line
import manijero.shared.generated.resources.cuaderno_compare_more_same_date
import manijero.shared.generated.resources.cuaderno_compare_more_whole
import manijero.shared.generated.resources.cuaderno_compare_off
import manijero.shared.generated.resources.cuaderno_compare_same_date
import manijero.shared.generated.resources.cuaderno_compare_whole
import manijero.shared.generated.resources.cuaderno_compare_until
import manijero.shared.generated.resources.cuaderno_no_data
import manijero.shared.generated.resources.ic_arrow_down
import manijero.shared.generated.resources.ic_arrow_up
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue

/** Whether the comparison draws anything beyond its selector. */
internal val CampaignComparison?.isActive: Boolean
    get() = this != null && mode != ComparisonMode.OFF

/**
 * The `Comparar con <label>` selector. It offers exactly [CampaignComparison.offered] and reports
 * the choice; nothing is stored. `Hasta la misma fecha` carries the cut-off as its supporting line.
 */
@Composable
internal fun ComparisonSelector(
    comparison: CampaignComparison,
    onSelect: (ComparisonMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = comparison.offered.map { it to it.text() }
    ManijeroDropdownField(
        label = stringResource(Res.string.cuaderno_compare_label, comparison.earlierLabel),
        options = texts.map { it.second },
        selected = comparison.mode.text(),
        onSelect = { text -> texts.firstOrNull { it.second == text }?.let { onSelect(it.first) } },
        modifier = modifier,
        supportingText = comparison.cutoff
            ?.takeIf { comparison.mode == ComparisonMode.SAME_DATE }
            ?.let { stringResource(Res.string.cuaderno_compare_until, it.dayMonthYearText()) },
    )
}

@Composable
private fun ComparisonMode.text(): String = stringResource(
    when (this) {
        ComparisonMode.SAME_DATE -> Res.string.cuaderno_compare_same_date
        ComparisonMode.WHOLE -> Res.string.cuaderno_compare_whole
        ComparisonMode.OFF -> Res.string.cuaderno_compare_off
    },
)

/**
 * One legend for the three charts naming both campañas by bar thickness. The swatches are
 * decorative; the two lines are one merged node.
 */
@Composable
internal fun ComparisonLegend(
    currentLabel: String,
    earlierLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
    ) {
        LegendLine(
            text = stringResource(Res.string.cuaderno_compare_legend_current, currentLabel),
            thickness = 12.dp,
            color = MaterialTheme.colorScheme.primary,
        )
        LegendLine(
            text = stringResource(Res.string.cuaderno_compare_legend_earlier, earlierLabel),
            thickness = 6.dp,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun LegendLine(text: String, thickness: Dp, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(thickness)
                .background(color, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .clearAndSetSemantics {},
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** A figure line with the earlier amount appended (`antes Sin datos` when that side is absent). */
@Composable
internal fun comparedFigureLine(line: String, earlierCents: Long?, comparison: CampaignComparison?): String {
    if (!comparison.isActive) return line
    val earlier = earlierCents?.let(::formatCents) ?: stringResource(Res.string.cuaderno_no_data)
    return stringResource(Res.string.cuaderno_compare_line, line, earlier)
}

/**
 * The one plain sentence on how the estimate moved, led by a decorative arrow; absent unless both
 * campañas have an estimate. It never uses a success or danger colour.
 */
@Composable
internal fun EstimateDifferenceLine(
    totals: CuadernoTotals,
    comparison: CampaignComparison?,
    modifier: Modifier = Modifier,
) {
    if (!comparison.isActive || comparison == null) return
    val difference = estimateDifference(totals, comparison.totals) ?: return
    val sameDate = comparison.mode == ComparisonMode.SAME_DATE
    val amount = formatCents(difference.absoluteValue)
    val text = when {
        difference == 0L -> stringResource(
            if (sameDate) {
                Res.string.cuaderno_compare_equal_same_date
            } else {
                Res.string.cuaderno_compare_equal_whole
            },
            comparison.earlierLabel,
        )

        difference > 0L -> stringResource(
            if (sameDate) Res.string.cuaderno_compare_more_same_date else Res.string.cuaderno_compare_more_whole,
            amount,
            comparison.earlierLabel,
        )

        else -> stringResource(
            if (sameDate) Res.string.cuaderno_compare_less_same_date else Res.string.cuaderno_compare_less_whole,
            amount,
            comparison.earlierLabel,
        )
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
    ) {
        if (difference != 0L) {
            ManijeroIcon(
                resource = if (difference > 0L) Res.drawable.ic_arrow_up else Res.drawable.ic_arrow_down,
                contentDescription = null,
                size = ManijeroIconSize.Inline,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
