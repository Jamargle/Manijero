package com.jamarglex.manijero.cuaderno

/** How many categories a collapsed chart lists before folding the rest into `Otras categorías`. */
const val TOP_CATEGORY_ROWS: Int = 5

/** What a chart row is called; the screen maps it to copy so this model holds no strings. */
sealed interface ChartLabel {
    data object Gastos : ChartLabel
    data object Ingresos : ChartLabel

    /** A category; [label] is `null` when it resolves to no name, shown as `Sin datos`. */
    data class Category(val label: String?) : ChartLabel

    /** The folded rest of a collapsed chart: [count] categories, always at least 1. */
    data class Others(val count: Int) : ChartLabel
}

/** One bar row: [fraction] is [cents] over the largest row shown, in (0, 1]. */
data class ChartRow(val label: ChartLabel, val cents: Long, val fraction: Float)

/** The rows of one category chart; [expandable] is true when more than five categories exist. */
data class CategoryChart(val rows: List<ChartRow>, val expandable: Boolean)

/** `Gastos` and `Ingresos`, largest first (`Gastos` first on a tie); an absent side is omitted. */
fun moneyChart(totals: CuadernoTotals): List<ChartRow> {
    val sides = listOfNotNull(
        totals.gastosCents?.let { ChartLabel.Gastos to it },
        totals.ingresosCents?.let { ChartLabel.Ingresos to it },
    ).sortedByDescending { it.second }
    return scaled(sides)
}

/** Top five plus `Otras categorías (N)` when collapsed; every category when [expanded]. */
fun categoryChart(totals: List<CategoryTotal>, expanded: Boolean): CategoryChart {
    val expandable = totals.size > TOP_CATEGORY_ROWS
    val entries: List<Pair<ChartLabel, Long>> = if (expandable && !expanded) {
        totals.take(TOP_CATEGORY_ROWS).map { ChartLabel.Category(it.label) to it.cents } +
            (ChartLabel.Others(totals.size - TOP_CATEGORY_ROWS) to
                totals.drop(TOP_CATEGORY_ROWS).sumOf { it.cents })
    } else {
        totals.map { ChartLabel.Category(it.label) to it.cents }
    }
    return CategoryChart(rows = scaled(entries), expandable = expandable)
}

/** The one place a bar's share is computed: cents over the largest row shown. */
private fun scaled(entries: List<Pair<ChartLabel, Long>>): List<ChartRow> {
    val largest = entries.maxOfOrNull { it.second } ?: return emptyList()
    return entries.map { (label, cents) ->
        ChartRow(label, cents, (cents.toDouble() / largest.toDouble()).toFloat())
    }
}
