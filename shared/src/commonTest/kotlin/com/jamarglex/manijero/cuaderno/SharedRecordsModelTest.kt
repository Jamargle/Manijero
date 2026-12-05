package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The shared-record invariants: every record names its lands, once each, and its shares add up. */
class SharedRecordsModelTest {
    private fun gasto(shares: List<LandShare>, split: SplitMode = SplitMode.EQUAL, amount: Long = 1_000) = Gasto(
        id = "g", campaignId = "c", shares = shares, split = split, date = CuadernoDate(2026, 4, 2),
        categoryId = "abonos", description = null, amountCents = amount, productLines = emptyList(), jornales = null,
    )

    @Test
    fun an_ingreso_with_no_land_is_refused_and_a_gasto_with_none_is_an_unassigned_old_general_one() {
        assertFailsWith<IllegalArgumentException> {
            Ingreso("i", "c", emptyList(), SplitMode.EQUAL, CuadernoDate(2027, 1, 1), "venta_aceituna", 100)
        }
        val unassigned = gasto(emptyList())
        assertTrue(unassigned.isUnassigned && !unassigned.isShared)
        assertEquals(0L, unassigned.shareOf("land-1"))
        assertFailsWith<IllegalArgumentException> { gasto(emptyList(), SplitMode.TREES) }
    }

    @Test
    fun a_draft_with_no_ticked_land_is_still_refused() {
        assertFailsWith<IllegalArgumentException> { sharedGastoDraft("c", landIds = emptyList()).toGasto("g") }
    }

    @Test
    fun a_land_named_twice_is_refused() {
        assertFailsWith<IllegalArgumentException> { gasto(listOf(LandShare("a", 500), LandShare("a", 500))) }
    }

    @Test
    fun shares_that_do_not_add_up_to_the_amount_are_refused() {
        assertFailsWith<IllegalArgumentException> { gasto(listOf(LandShare("a", 500), LandShare("b", 400))) }
    }

    @Test
    fun a_trees_split_must_keep_every_tree_count() {
        assertFailsWith<IllegalArgumentException> {
            gasto(listOf(LandShare("a", 500, 1), LandShare("b", 500)), SplitMode.TREES)
        }
    }

    @Test
    fun a_one_land_record_is_not_shared_and_two_lands_are() {
        val one = gasto(listOf(LandShare("a", 1_000)))
        val two = gasto(sharedLandShares(1_000))
        assertFalse(one.isShared)
        assertTrue(two.isShared)
        assertEquals(500, two.shareOf("land-2"))
        assertEquals(0, two.shareOf("land-9"))
        assertTrue(two.includes("land-1") && !two.includes("land-9"))
        assertEquals(listOf("land-1", "land-2"), two.landIds)
    }

    @Test
    fun an_ingreso_obeys_the_same_invariants() {
        val ingreso = Ingreso(
            "i", "c", sharedLandShares(1_001), SplitMode.EQUAL, CuadernoDate(2027, 1, 1), "venta_aceituna", 1_001,
        )
        assertEquals(listOf(501L, 500L), ingreso.shares.map { it.cents })
        assertFailsWith<IllegalArgumentException> {
            Ingreso("i", "c", listOf(LandShare("a", 1)), SplitMode.EQUAL, CuadernoDate(2027, 1, 1), "venta_aceituna", 2)
        }
    }

    @Test
    fun a_draft_computes_its_shares_from_the_ticked_lands_in_order() {
        val draft = sharedGastoDraft("c", landIds = listOf("land-2", "land-1"), amount = "100,01")
        val gasto = draft.toGasto("g")
        assertEquals(listOf("land-2" to 5_001L, "land-1" to 5_000L), gasto.shares.map { it.landId to it.cents })
    }
}
