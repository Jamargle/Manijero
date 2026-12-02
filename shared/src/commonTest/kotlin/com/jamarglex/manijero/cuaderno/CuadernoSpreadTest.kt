package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pure arithmetic of spreading a gasto: parts, ending, counts and series. */
class CuadernoSpreadTest {
    @Test
    fun `thirty thousand euros over ten is ten equal parts`() {
        assertEquals(List(10) { 300_000L }, spreadParts(3_000_000, 10))
    }

    @Test
    fun `leftover centimos go one each to the first campanas`() {
        assertEquals(listOf(3_334L, 3_333L, 3_333L), spreadParts(10_000, 3))
    }

    @Test
    fun `parts always sum to the total for any count`() {
        for (count in 2..30) for (total in listOf(count.toLong(), 10_001L, MAX_CENTS)) {
            assertEquals(total, spreadParts(total, count).sum())
        }
    }

    @Test
    fun `terminar folds the remaining parts into the ending one`() {
        assertEquals(listOf(100L, 100, 800), spreadParts(1_000, 10, endedPart = 3))
        assertEquals(listOf(1_000L), spreadParts(1_000, 10, endedPart = 1))
        assertEquals(1_000L, spreadParts(1_000, 10, endedPart = 9).sum())
    }

    @Test
    fun `counts outside 2 to 30 and endings outside the series are refused`() {
        assertFailsWith<IllegalArgumentException> { SpreadPlan(1) }
        assertFailsWith<IllegalArgumentException> { SpreadPlan(31) }
        assertFailsWith<IllegalArgumentException> { SpreadPlan(5, endedCampaign = "2027") }
        val plan = SpreadPlan(5, "2028/2029")
        assertEquals(3, plan.endedPart(CampaignLabel(2026)))
        assertEquals(1, plan.endedPart(CampaignLabel(2028)), "the ending keeps its campaña when the first one moves")
        assertEquals(5, plan.endedPart(CampaignLabel(2024)), "ending in the last campaña is recorded")
        assertNull(plan.endedPart(CampaignLabel(2029)))
        assertNull(plan.endedPart(CampaignLabel(2020)))
    }

    @Test
    fun `a total below the number of centimos is too small`() {
        assertTrue(spreadTooSmall(1, 2))
        assertTrue(!spreadTooSmall(2, 2))
    }

    @Test
    fun `the typed count accepts digits from 2 to 30 only`() {
        assertEquals(2, parseSpreadCount(" 2 "))
        assertEquals(30, parseSpreadCount("30"))
        listOf("", "1", "31", "abc", "3,5", "-3", "100").forEach { assertNull(parseSpreadCount(it)) }
    }

    @Test
    fun `the series follows labels and a date finds its part`() {
        val campaigns = listOf("2026/2027", "2027/2028", "2029/2030").map { l ->
            val label = requireNotNull(CampaignLabel.parse(l))
            Campaña(l, l, label.defaultStart, label.defaultEnd)
        }
        val first = CampaignLabel(2026)
        assertEquals(2, partContaining(CuadernoDate(2027, 5, 1), first, 5, campaigns))
        assertNull(partContaining(CuadernoDate(2028, 5, 1), first, 5, campaigns), "a missing campaña")
        assertEquals(4, partContaining(CuadernoDate(2029, 5, 1), first, 5, campaigns))
        assertNull(CampaignLabel(9998).plusYears(1))
    }
}
