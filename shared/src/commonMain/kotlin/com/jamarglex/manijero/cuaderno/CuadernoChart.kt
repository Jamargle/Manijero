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

/** The earlier campaña's amount of one row; both are `null` when that side has no record. */
data class EarlierAmount(val cents: Long?, val fraction: Float?)

/**
 * One bar row: [fraction] is [cents] over the largest amount shown in the chart, in (0, 1].
 * Without a comparison neither is ever `null`; with one, a side with no record is `null`, never zero.
 * [earlier] is `null` unless the chart compares.
 */
data class ChartRow(
    val label: ChartLabel,
    val cents: Long?,
    val fraction: Float?,
    val earlier: EarlierAmount? = null,
)

/** The rows of one category chart; [expandable] is true when more than five rows exist. */
data class CategoryChart(val rows: List<ChartRow>, val expandable: Boolean)

/** One row before scaling: the current and earlier amounts, either of which may be absent. */
private data class Entry(val label: ChartLabel, val current: Long?, val earlier: Long?)

/**
 * `Gastos` and `Ingresos`, largest first (`Gastos` first on a tie); an absent side is omitted.
 * With [earlier], a side present in either campaña is listed, current ones first.
 */
fun moneyChart(totals: CuadernoTotals, earlier: CuadernoTotals? = null): List<ChartRow> {
    val entries = listOf(
        Entry(ChartLabel.Gastos, totals.gastosCents, earlier?.gastosCents),
        Entry(ChartLabel.Ingresos, totals.ingresosCents, earlier?.ingresosCents),
    ).filter { it.current != null || it.earlier != null }
    val withCurrent = entries.filter { it.current != null }.sortedByDescending { it.current }
    val onlyEarlier = entries.filter { it.current == null }.sortedByDescending { it.earlier }
    return scaled(withCurrent + onlyEarlier, compares = earlier != null)
}

/**
 * Top five plus `Otras categorías (N)` when collapsed; every category when [expanded]. With
 * [earlier], rows are the union of both campañas: current ones first, then earlier-only ones, and
 * the folded rest sums each side separately.
 */
fun categoryChart(
    totals: List<CategoryTotal>,
    expanded: Boolean,
    earlier: List<CategoryTotal>? = null,
): CategoryChart {
    val earlierById = earlier.orEmpty().associateBy { it.categoryId }
    val currentIds = totals.map { it.categoryId }.toSet()
    val union: List<Pair<CategoryTotal?, CategoryTotal?>> =
        totals.map { it to earlierById[it.categoryId] } +
            earlier.orEmpty().filter { it.categoryId !in currentIds }.map { null to it }
    val expandable = union.size > TOP_CATEGORY_ROWS
    val shown = if (expandable && !expanded) union.take(TOP_CATEGORY_ROWS) else union
    val entries = shown.map { (now, before) ->
        Entry(ChartLabel.Category((now ?: before)?.label), now?.cents, before?.cents)
    }.toMutableList()
    if (expandable && !expanded) {
        val folded = union.drop(TOP_CATEGORY_ROWS)
        entries += Entry(
            label = ChartLabel.Others(folded.size),
            current = folded.mapNotNull { it.first?.cents }.takeIf { it.isNotEmpty() }?.sum(),
            earlier = folded.mapNotNull { it.second?.cents }.takeIf { it.isNotEmpty() }?.sum(),
        )
    }
    return CategoryChart(rows = scaled(entries, compares = earlier != null), expandable = expandable)
}

/** The one place a bar's share is computed: cents over the largest amount of either series. */
private fun scaled(entries: List<Entry>, compares: Boolean): List<ChartRow> {
    val largest = entries.flatMap { listOf(it.current, it.earlier) }.filterNotNull().maxOrNull()
        ?: return emptyList()
    fun share(cents: Long?): Float? = cents?.let { (it.toDouble() / largest.toDouble()).toFloat() }
    return entries.map { entry ->
        ChartRow(
            label = entry.label,
            cents = entry.current,
            fraction = share(entry.current),
            earlier = if (compares) EarlierAmount(entry.earlier, share(entry.earlier)) else null,
        )
    }
}
