package com.jamarglex.manijero.cuaderno

/**
 * One category's total in one campaña, in whole céntimos.
 *
 * [label] is the built-in label or the person's current name for the category, and `null` when the
 * id resolves to neither (the store decoder already drops such records, so it should not happen).
 */
data class CategoryTotal(val categoryId: String, val label: String?, val cents: Long)

/**
 * The per-category totals of both sides, each ordered largest first. A side with no record is an
 * empty list, never a zero row.
 *
 * Invariant: each side adds up exactly to the same scope's [CuadernoTotals] side, because the
 * helpers below use the same record filters as [landTotals] and [campaignTotals].
 */
data class CategoryTotals(
    val gastos: List<CategoryTotal> = emptyList(),
    val ingresos: List<CategoryTotal> = emptyList(),
)

/** One land's categories in one campaña: same filter and shares as [landTotals]. */
fun landCategoryTotals(
    snapshot: CuadernoSnapshot,
    campaignId: String,
    landId: String,
): CategoryTotals = categoryTotals(
    snapshot = snapshot,
    gastos = snapshot.gastos.filter { it.campaignId == campaignId && it.includes(landId) },
    ingresos = snapshot.ingresos.filter { it.campaignId == campaignId && it.includes(landId) },
    amountOf = { it.shareOf(landId) },
)

/** The campaña's categories for all lands: same filter as [campaignTotals], each record once in full. */
fun campaignCategoryTotals(snapshot: CuadernoSnapshot, campaignId: String): CategoryTotals =
    categoryTotals(
        snapshot = snapshot,
        gastos = snapshot.gastos.filter { it.campaignId == campaignId },
        ingresos = snapshot.ingresos.filter { it.campaignId == campaignId },
        amountOf = { it.totalCents },
    )

private fun categoryTotals(
    snapshot: CuadernoSnapshot,
    gastos: List<Gasto>,
    ingresos: List<Ingreso>,
    amountOf: (SharedRecord) -> Long,
): CategoryTotals {
    val customNames = snapshot.categories.associate { it.id to it.name }
    val gastoOrder = BUILT_IN_GASTO_CATEGORIES.map { it.id }
    val ingresoOrder = BUILT_IN_INGRESO_CATEGORIES.map { it.id }
    val gastoLabels = BUILT_IN_GASTO_CATEGORIES.associate { it.id to it.label }
    val ingresoLabels = BUILT_IN_INGRESO_CATEGORIES.associate { it.id to it.label }
    return CategoryTotals(
        gastos = gastos
            .groupBy { it.categoryId }
            .map { (id, rows) ->
                CategoryTotal(id, gastoLabels[id] ?: customNames[id], rows.sumOf(amountOf))
            }
            .sortedWith(categoryComparator(gastoOrder)),
        ingresos = ingresos
            .groupBy { it.categoryId }
            .map { (id, rows) ->
                CategoryTotal(id, ingresoLabels[id], rows.sumOf(amountOf))
            }
            .sortedWith(categoryComparator(ingresoOrder)),
    )
}

/**
 * Largest first; ties keep the built-in list order, then custom categories by lowercase name and
 * id, then unresolvable ids last by id.
 */
private fun categoryComparator(builtInOrder: List<String>): Comparator<CategoryTotal> {
    fun rank(total: CategoryTotal): Int {
        val index = builtInOrder.indexOf(total.categoryId)
        return when {
            index >= 0 -> index
            total.label != null -> builtInOrder.size
            else -> builtInOrder.size + 1
        }
    }
    return compareByDescending<CategoryTotal> { it.cents }
        .thenBy { rank(it) }
        .thenBy { it.label?.lowercase().orEmpty() }
        .thenBy { it.categoryId }
}
