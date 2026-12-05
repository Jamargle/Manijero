package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The spread gasto invariants: the plan, the derived part and the too-small refusal. */
class SpreadModelTest {
    private fun gasto(cents: Long = 3_000, spread: SpreadPlan? = SpreadPlan(3), part: SpreadPart? = null) = Gasto(
        id = "g", campaignId = "c", shares = listOf(LandShare("l", cents)), split = SplitMode.EQUAL,
        date = CuadernoDate(2026, 4, 1), categoryId = "abonos", description = null, amountCents = cents,
        productLines = emptyList(), jornales = null, spread = spread, part = part,
    )

    @Test
    fun `a gasto is ordinary by default`() {
        assertEquals(null, Gasto("g", "c", "l", CuadernoDate(2026, 4, 1), "abonos", null, 100, emptyList(), null).spread)
    }

    @Test
    fun `a gasto too small for its count is refused`() {
        assertFailsWith<IllegalArgumentException> { gasto(cents = 2, spread = SpreadPlan(3)) }
    }

    @Test
    fun `a derived part replaces the total and needs its spread`() {
        val part = SpreadPart(2, 3, 3_000, 1_000, includesRemaining = false)
        val derived = Gasto(
            "g", "c2", listOf(LandShare("l", 1_000)), SplitMode.EQUAL, CuadernoDate(2027, 3, 1), "abonos", null,
            3_000, emptyList(), null, SpreadPlan(3), part,
        )
        assertEquals(1_000, derived.totalCents)
        assertFailsWith<IllegalArgumentException> { gasto(spread = null, part = part) }
        assertFailsWith<IllegalArgumentException> { SpreadPart(4, 3, 10, 1, false) }
    }
}
