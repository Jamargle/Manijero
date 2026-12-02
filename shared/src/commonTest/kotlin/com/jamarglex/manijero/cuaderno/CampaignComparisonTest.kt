package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignComparisonTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val current = Campaña("c-now", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
    private val earlier = Campaña("c-before", "2025/2026", CuadernoDate(2025, 3, 1), CuadernoDate(2026, 2, 28))

    private fun gasto(
        id: String,
        campaignId: String,
        landId: String?,
        date: CuadernoDate,
        cents: Long,
        categoryId: String = "abonos",
    ) = Gasto(
        id, campaignId, landId?.let { listOf(LandShare(it, cents)) } ?: sharedLandShares(cents), SplitMode.EQUAL,
        date, categoryId, null, cents, emptyList(), null,
    )

    private fun ingreso(
        id: String,
        campaignId: String,
        landId: String,
        date: CuadernoDate,
        cents: Long,
        categoryId: String = "venta_aceituna",
    ) = Ingreso(id, campaignId, landId, date, categoryId, cents)

    private fun snapshot(
        gastos: List<Gasto> = emptyList(),
        ingresos: List<Ingreso> = emptyList(),
        entregas: List<Entrega> = emptyList(),
        campaigns: List<Campaña> = listOf(current, earlier),
    ) = CuadernoSnapshot(campaigns = campaigns, gastos = gastos, ingresos = ingresos, entregas = entregas)

    private val d = { y: Int, m: Int, day: Int -> CuadernoDate(y, m, day) }

    @Test
    fun the_previous_campaign_is_the_one_labelled_a_year_earlier_whatever_its_dates() {
        val moved = earlier.copy(start = d(2024, 6, 1), end = d(2025, 5, 31))
        assertEquals(moved, previousCampaign(listOf(current, moved), current))
        assertNull(previousCampaign(listOf(current), current))
        val gap = Campaña("c-old", "2024/2025", d(2024, 3, 1), d(2025, 2, 28))
        assertNull(previousCampaign(listOf(current, gap), current))
    }

    @Test
    fun modes_and_default_follow_the_campaign_state() {
        assertEquals(
            listOf(ComparisonMode.SAME_DATE, ComparisonMode.WHOLE, ComparisonMode.OFF),
            offeredModes(current, today),
        )
        assertEquals(ComparisonMode.SAME_DATE, defaultMode(current, today))
        assertEquals(listOf(ComparisonMode.WHOLE, ComparisonMode.OFF), offeredModes(earlier, today))
        assertEquals(ComparisonMode.WHOLE, defaultMode(earlier, today))
        val future = current.copy(start = d(2027, 3, 1), end = d(2028, 2, 29))
        assertEquals(ComparisonMode.WHOLE, defaultMode(future, today))
    }

    @Test
    fun the_cutoff_is_one_year_back_and_29_february_maps_to_28() {
        val wide = earlier.copy(end = d(2026, 12, 31))
        assertEquals(d(2025, 11, 29), sameDateCutoff(wide, today))
        assertEquals(d(2027, 2, 28), sameDateCutoff(wide.copy(end = d(2027, 12, 31)), d(2028, 2, 29)))
    }

    @Test
    fun the_cutoff_never_passes_the_earlier_campaign_end() {
        assertEquals(d(2025, 11, 29), sameDateCutoff(earlier, today))
        assertEquals(d(2026, 2, 28), sameDateCutoff(earlier, d(2027, 6, 15)))
        val edited = earlier.copy(end = d(2025, 9, 30))
        assertEquals(d(2025, 9, 30), sameDateCutoff(edited, today))
    }

    @Test
    fun nothing_is_derived_without_an_earlier_campaign_or_earlier_records() {
        val now = gasto("g1", "c-now", "land-1", d(2026, 5, 1), 900)
        assertNull(landComparison(snapshot(listOf(now), campaigns = listOf(current)), current, "land-1", today, null))
        assertNull(campaignComparison(snapshot(listOf(now)), current, today, null))
    }

    @Test
    fun entregas_do_not_count_as_earlier_data() {
        val entrega = Entrega("e1", "c-before", "land-1", d(2025, 12, 1), 5_000_000, null, EntregaOrigin.VUELO)
        assertNull(campaignComparison(snapshot(entregas = listOf(entrega)), current, today, null))
    }

    @Test
    fun a_land_without_earlier_records_has_none_but_all_lands_does() {
        val general = gasto("g1", "c-before", "land-3", d(2025, 5, 1), 500)
        val other = gasto("g2", "c-before", "land-2", d(2025, 5, 1), 700)
        val snap = snapshot(listOf(general, other))

        assertNull(landComparison(snap, current, "land-1", today, null))
        assertNotNull(campaignComparison(snap, current, today, null))
        assertEquals(1_200L, campaignComparison(snap, current, today, ComparisonMode.WHOLE)?.totals?.gastosCents)
    }

    @Test
    fun same_date_counts_only_records_up_to_the_cutoff_and_matches_the_totals_of_the_cut() {
        val before = gasto("g1", "c-before", "land-1", d(2025, 11, 29), 700, "abonos")
        val after = gasto("g2", "c-before", "land-1", d(2025, 11, 30), 9_000, "poda")
        val income = ingreso("i1", "c-before", "land-1", d(2025, 12, 1), 3_000)
        val early = ingreso("i2", "c-before", "land-1", d(2025, 10, 1), 400)
        val snap = snapshot(listOf(before, after), listOf(income, early))

        val result = landComparison(snap, current, "land-1", today, null)!!

        assertEquals(ComparisonMode.SAME_DATE, result.mode)
        assertEquals(d(2025, 11, 29), result.cutoff)
        assertEquals("2025/2026", result.earlierLabel)
        assertEquals(CuadernoTotals(gastosCents = 700, ingresosCents = 400), result.totals)
        assertEquals(result.totals.gastosCents, result.categories.gastos.sumOf { it.cents })
        assertEquals(result.totals.ingresosCents, result.categories.ingresos.sumOf { it.cents })
    }

    @Test
    fun a_cut_that_leaves_nothing_still_shows_the_comparison_with_absent_sides() {
        val late = gasto("g1", "c-before", "land-1", d(2026, 1, 10), 700)
        val result = landComparison(snapshot(listOf(late)), current, "land-1", today, null)!!

        assertEquals(CuadernoTotals(), result.totals)
        assertTrue(result.categories.gastos.isEmpty())
    }

    @Test
    fun a_record_dated_before_the_earlier_start_still_counts_because_the_campaign_owns_it() {
        val odd = gasto("g1", "c-before", "land-1", d(2024, 12, 1), 300)
        val result = landComparison(snapshot(listOf(odd)), current, "land-1", today, null)!!
        assertEquals(300L, result.totals.gastosCents)
    }

    @Test
    fun whole_counts_every_record_and_off_is_empty() {
        val a = gasto("g1", "c-before", "land-1", d(2025, 5, 1), 100)
        val b = gasto("g2", "c-before", "land-1", d(2026, 2, 1), 200)
        val snap = snapshot(listOf(a, b))

        val whole = landComparison(snap, current, "land-1", today, ComparisonMode.WHOLE)!!
        assertEquals(300L, whole.totals.gastosCents)
        assertNull(whole.cutoff)

        val off = landComparison(snap, current, "land-1", today, ComparisonMode.OFF)!!
        assertEquals(CuadernoTotals(), off.totals)
        assertEquals(CategoryTotals(), off.categories)
    }

    @Test
    fun a_mode_that_is_not_offered_falls_back_to_the_default() {
        val a = gasto("g1", "c-before", "land-1", d(2025, 5, 1), 100)
        val ended = current.copy(start = d(2026, 3, 1), end = d(2026, 6, 30))

        val result = landComparison(snapshot(listOf(a)), ended, "land-1", today, ComparisonMode.SAME_DATE)!!

        assertEquals(ComparisonMode.WHOLE, result.mode)
        assertEquals(listOf(ComparisonMode.WHOLE, ComparisonMode.OFF), result.offered)
    }

    @Test
    fun the_current_campaigns_own_figures_are_not_cut() {
        val a = gasto("g1", "c-now", "land-1", d(2026, 12, 20), 100)
        val b = gasto("g2", "c-before", "land-1", d(2025, 5, 1), 100)
        assertEquals(100L, landTotals(snapshot(listOf(a, b)), "c-now", "land-1").gastosCents)
    }

    @Test
    fun the_estimate_difference_needs_both_estimates() {
        val now = CuadernoTotals(gastosCents = 900, ingresosCents = 1_450)
        assertEquals(350L, estimateDifference(now, CuadernoTotals(gastosCents = 200, ingresosCents = 400)))
        assertEquals(-250L, estimateDifference(now, CuadernoTotals(gastosCents = 100, ingresosCents = 900)))
        assertEquals(0L, estimateDifference(now, now))
        assertEquals(
            100L,
            estimateDifference(CuadernoTotals(100, 50), CuadernoTotals(gastosCents = 200, ingresosCents = 50)),
        )
        assertNull(estimateDifference(now, CuadernoTotals(gastosCents = 200)))
        assertNull(estimateDifference(CuadernoTotals(ingresosCents = 5), now))
    }
}
