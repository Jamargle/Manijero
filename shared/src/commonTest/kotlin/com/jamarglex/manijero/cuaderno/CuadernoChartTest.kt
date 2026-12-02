package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoChartTest {
    private fun totals(count: Int): List<CategoryTotal> =
        (1..count).map { CategoryTotal("c$it", "Cat $it", (count - it + 1) * 100L) }

    @Test
    fun the_money_chart_runs_largest_first_and_gastos_first_on_a_tie() {
        assertEquals(
            listOf(ChartLabel.Ingresos, ChartLabel.Gastos),
            moneyChart(CuadernoTotals(gastosCents = 900, ingresosCents = 1_450)).map { it.label },
        )
        assertEquals(
            listOf(ChartLabel.Gastos, ChartLabel.Ingresos),
            moneyChart(CuadernoTotals(gastosCents = 500, ingresosCents = 500)).map { it.label },
        )
    }

    @Test
    fun the_money_chart_omits_an_absent_side_and_is_empty_with_none() {
        val onlyGastos = moneyChart(CuadernoTotals(gastosCents = 900))
        assertEquals(listOf(ChartRow(ChartLabel.Gastos, 900, 1f)), onlyGastos)
        assertEquals(emptyList(), moneyChart(CuadernoTotals()))
    }

    @Test
    fun fractions_scale_to_the_largest_row_shown() {
        val rows = moneyChart(CuadernoTotals(gastosCents = 250, ingresosCents = 1_000)).map { it.fraction }
        assertEquals(listOf(1f, 0.25f), rows)
    }

    @Test
    fun five_or_fewer_categories_show_no_others_row_and_are_not_expandable() {
        for (count in 0..5) {
            val chart = categoryChart(totals(count), expanded = false)
            assertEquals(count, chart.rows.size)
            assertFalse(chart.expandable)
            assertTrue(chart.rows.none { it.label is ChartLabel.Others })
        }
    }

    @Test
    fun six_categories_fold_one_into_others() {
        val chart = categoryChart(totals(6), expanded = false)

        assertTrue(chart.expandable)
        assertEquals(6, chart.rows.size)
        assertEquals(ChartLabel.Others(1), chart.rows.last().label)
        assertEquals(100L, chart.rows.last().cents)
    }

    @Test
    fun eight_categories_fold_three_and_their_sum_scales_to_the_largest_row() {
        val chart = categoryChart(totals(8), expanded = false)

        assertEquals(ChartLabel.Others(3), chart.rows.last().label)
        assertEquals(600L, chart.rows.last().cents)
        assertEquals(0.75f, chart.rows.last().fraction)
        assertEquals(1f, chart.rows.first().fraction)
        assertTrue(chart.rows.all { it.fraction!! > 0f && it.fraction!! <= 1f })
    }

    @Test
    fun an_others_row_larger_than_the_top_row_becomes_the_scale() {
        val even = (1..8).map { CategoryTotal("c$it", "Cat $it", 100L) }

        val chart = categoryChart(even, expanded = false)

        assertEquals(300L, chart.rows.last().cents)
        assertEquals(1f, chart.rows.last().fraction)
        assertEquals(1f / 3f, chart.rows.first().fraction)
    }

    @Test
    fun expanding_lists_every_category_and_rescales() {
        val chart = categoryChart(totals(8), expanded = true)

        assertTrue(chart.expandable)
        assertEquals(8, chart.rows.size)
        assertTrue(chart.rows.none { it.label is ChartLabel.Others })
        assertEquals(1f, chart.rows.first().fraction)
        assertEquals(100f / 800f, chart.rows.last().fraction)
    }

    @Test
    fun no_row_carries_zero_cents() {
        val chart = categoryChart(totals(7), expanded = false)
        assertTrue(chart.rows.all { it.cents!! > 0 })
    }

    private fun cat(id: String, cents: Long) = CategoryTotal(id, "Cat $id", cents)

    @Test
    fun without_an_earlier_series_no_row_carries_an_earlier_amount() {
        assertTrue(moneyChart(CuadernoTotals(900, 1_450)).all { it.earlier == null })
        assertTrue(categoryChart(totals(7), expanded = false).rows.all { it.earlier == null })
    }

    @Test
    fun money_rows_list_a_side_present_in_either_campaign_with_earlier_only_last() {
        val rows = moneyChart(CuadernoTotals(gastosCents = 900), CuadernoTotals(700, 400))

        assertEquals(listOf(ChartLabel.Gastos, ChartLabel.Ingresos), rows.map { it.label })
        assertEquals(900L, rows[0].cents)
        assertEquals(700L, rows[0].earlier?.cents)
        assertNull(rows[1].cents)
        assertNull(rows[1].fraction)
        assertEquals(400L, rows[1].earlier?.cents)
        assertEquals(400f / 900f, rows[1].earlier?.fraction)
    }

    @Test
    fun both_series_share_the_largest_amount_as_scale() {
        val rows = moneyChart(CuadernoTotals(gastosCents = 250), CuadernoTotals(gastosCents = 1_000))

        assertEquals(0.25f, rows.single().fraction)
        assertEquals(1f, rows.single().earlier?.fraction)
    }

    @Test
    fun an_absent_earlier_side_keeps_a_null_amount_and_no_bar() {
        val rows = moneyChart(CuadernoTotals(gastosCents = 250), CuadernoTotals())

        assertEquals(EarlierAmount(null, null), rows.single().earlier)
    }

    @Test
    fun category_rows_union_both_campaigns_with_earlier_only_rows_last() {
        val chart = categoryChart(
            totals = listOf(cat("a", 500), cat("b", 300)),
            expanded = false,
            earlier = listOf(cat("z", 900), cat("b", 200), cat("y", 100)),
        )

        assertEquals(listOf("Cat a", "Cat b", "Cat z", "Cat y"), chart.rows.map { (it.label as ChartLabel.Category).label })
        assertNull(chart.rows[0].earlier?.cents)
        assertEquals(200L, chart.rows[1].earlier?.cents)
        assertNull(chart.rows[2].cents)
        assertEquals(1f, chart.rows[2].earlier?.fraction)
        assertEquals(500f / 900f, chart.rows[0].fraction)
    }

    @Test
    fun the_top_five_counts_union_rows_and_others_sums_each_side() {
        val current = (1..5).map { cat("c$it", 1_000L - it) }
        val earlier = listOf(cat("c5", 40), cat("e1", 30), cat("e2", 20), cat("c1", 10))
        val chart = categoryChart(current, expanded = false, earlier = earlier)

        assertTrue(chart.expandable)
        assertEquals(6, chart.rows.size)
        val others = chart.rows.last()
        assertEquals(ChartLabel.Others(2), others.label)
        assertNull(others.cents)
        assertEquals(50L, others.earlier?.cents)
    }

    @Test
    fun others_has_a_current_sum_and_no_earlier_when_only_current_rows_fold() {
        val current = (1..7).map { cat("c$it", 100L) }
        val chart = categoryChart(current, expanded = false, earlier = listOf(cat("c1", 10)))

        val others = chart.rows.last()
        assertEquals(ChartLabel.Others(2), others.label)
        assertEquals(200L, others.cents)
        assertNull(others.earlier?.cents)
        assertNull(others.earlier?.fraction)
    }

    @Test
    fun expanded_comparison_lists_every_union_row() {
        val current = (1..6).map { cat("c$it", 100L) }
        val chart = categoryChart(current, expanded = true, earlier = listOf(cat("e1", 5)))

        assertEquals(7, chart.rows.size)
        assertTrue(chart.rows.none { it.label is ChartLabel.Others })
    }
}
