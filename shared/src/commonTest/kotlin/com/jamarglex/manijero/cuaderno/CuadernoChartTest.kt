package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        assertTrue(chart.rows.all { it.fraction > 0f && it.fraction <= 1f })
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
        assertTrue(chart.rows.all { it.cents > 0 })
    }
}
