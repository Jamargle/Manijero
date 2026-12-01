package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.jamarglex.manijero.cuaderno.CampaignComparison
import com.jamarglex.manijero.cuaderno.CategoryTotal
import com.jamarglex.manijero.cuaderno.CategoryTotals
import com.jamarglex.manijero.cuaderno.ChartLabel
import com.jamarglex.manijero.cuaderno.ChartRow
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.categoryChart
import com.jamarglex.manijero.cuaderno.formatCents
import com.jamarglex.manijero.cuaderno.moneyChart
import com.jamarglex.manijero.design.BarComparison
import com.jamarglex.manijero.design.ManijeroBarRow
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroSectionHeader
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.cuaderno_chart_gastos_title
import manijero.shared.generated.resources.cuaderno_chart_ingresos_title
import manijero.shared.generated.resources.cuaderno_chart_money_title
import manijero.shared.generated.resources.cuaderno_chart_others
import manijero.shared.generated.resources.cuaderno_chart_row_gastos
import manijero.shared.generated.resources.cuaderno_chart_row_ingresos
import manijero.shared.generated.resources.cuaderno_chart_show_all
import manijero.shared.generated.resources.cuaderno_chart_show_less
import manijero.shared.generated.resources.cuaderno_compare_before
import manijero.shared.generated.resources.cuaderno_no_data
import org.jetbrains.compose.resources.stringResource

/**
 * The three bar charts under a figures card: `Gastos e ingresos`, `Gastos por categoría` and
 * `Ingresos por categoría` of the viewed campaña.
 *
 * Everything is derived from [totals] and [categories], which the controllers read in one pass; an
 * absent side or category is never a zero row. The category charts' expand flags are remembered per
 * [resetKey] (the viewed campaña) and never stored, so a campaña change or leaving the screen
 * collapses them.
 */
@Composable
internal fun CuadernoCharts(
    totals: CuadernoTotals,
    categories: CategoryTotals,
    resetKey: Any?,
    modifier: Modifier = Modifier,
    comparison: CampaignComparison? = null,
    currentLabel: String? = null,
) {
    val earlier = comparison.takeIf { it.isActive }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
    ) {
        if (earlier != null && currentLabel != null) {
            ComparisonLegend(currentLabel = currentLabel, earlierLabel = earlier.earlierLabel)
        }
        ChartCard(title = stringResource(Res.string.cuaderno_chart_money_title)) {
            ChartRows(moneyChart(totals, earlier?.totals))
        }
        CategoryChartCard(
            title = stringResource(Res.string.cuaderno_chart_gastos_title),
            totals = categories.gastos,
            earlier = earlier?.categories?.gastos,
            resetKey = resetKey,
        )
        CategoryChartCard(
            title = stringResource(Res.string.cuaderno_chart_ingresos_title),
            totals = categories.ingresos,
            earlier = earlier?.categories?.ingresos,
            resetKey = resetKey,
        )
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        ManijeroSectionHeader(title = title, heading = true)
        content()
    }
}

@Composable
private fun CategoryChartCard(
    title: String,
    totals: List<CategoryTotal>,
    earlier: List<CategoryTotal>?,
    resetKey: Any?,
) {
    var expanded by remember(resetKey) { mutableStateOf(false) }
    val chart = categoryChart(totals, expanded, earlier)
    ChartCard(title = title) {
        ChartRows(chart.rows)
        if (chart.expandable) {
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ManijeroLayout.MinTouchTarget),
            ) {
                Text(
                    stringResource(
                        if (expanded) {
                            Res.string.cuaderno_chart_show_less
                        } else {
                            Res.string.cuaderno_chart_show_all
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun ChartRows(rows: List<ChartRow>) {
    if (rows.isEmpty()) {
        Text(stringResource(Res.string.cuaderno_no_data))
        return
    }
    val noData = stringResource(Res.string.cuaderno_no_data)
    Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small)) {
        rows.forEach { row ->
            ManijeroBarRow(
                label = row.label.text(),
                value = row.cents?.let(::formatCents) ?: noData,
                fraction = row.fraction,
                earlier = row.earlier?.let { before ->
                    BarComparison(
                        value = stringResource(
                            Res.string.cuaderno_compare_before,
                            before.cents?.let(::formatCents) ?: noData,
                        ),
                        fraction = before.fraction,
                    )
                },
            )
        }
    }
}

@Composable
private fun ChartLabel.text(): String = when (this) {
    ChartLabel.Gastos -> stringResource(Res.string.cuaderno_chart_row_gastos)
    ChartLabel.Ingresos -> stringResource(Res.string.cuaderno_chart_row_ingresos)
    is ChartLabel.Category -> label ?: stringResource(Res.string.cuaderno_no_data)
    is ChartLabel.Others -> stringResource(Res.string.cuaderno_chart_others, count)
}
