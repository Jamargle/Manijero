package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoSplitTest {
    private fun targets(vararg ids: String) = ids.map { LandTarget(it) }

    private fun cents(shares: List<LandShare>?) = shares!!.map { it.cents }

    @Test
    fun equalSplitGivesLeftoverCentimosToTheFirstLands() {
        assertEquals(listOf(3334L, 3333L, 3333L), cents(splitCents(10_000, targets("a", "b", "c"), SplitMode.EQUAL)))
        assertEquals(listOf(1L, 0L), cents(splitCents(1, targets("a", "b"), SplitMode.EQUAL)))
    }

    @Test
    fun oneLandGetsTheWholeAmountInEitherMode() {
        assertEquals(listOf(777L), cents(splitCents(777, targets("a"), SplitMode.EQUAL)))
        val byTrees = splitCents(777, listOf(LandTarget("a", 5)), SplitMode.TREES)!!
        assertEquals(listOf(LandShare("a", 777, 5)), byTrees)
        assertNull(splitCents(777, targets("a"), SplitMode.TREES))
    }

    @Test
    fun equalSplitOfTheLargestAmountSumsExactly() {
        val shares = splitCents(MAX_CENTS, targets("a", "b", "c"), SplitMode.EQUAL)!!
        assertEquals(MAX_CENTS, shares.sumOf { it.cents })
    }

    @Test
    fun treesSplitIsProportionalWithLeftoverToLargestRemainders() {
        val shares = splitCents(
            10_000,
            listOf(LandTarget("a", 1), LandTarget("b", 1), LandTarget("c", 1)),
            SplitMode.TREES,
        )!!
        assertEquals(listOf(3334L, 3333L, 3333L), cents(shares)) // equal remainders: earlier land first
        val uneven = splitCents(100, listOf(LandTarget("a", 3), LandTarget("b", 7)), SplitMode.TREES)!!
        assertEquals(listOf(30L, 70L), cents(uneven))
        assertEquals(listOf(3, 7), uneven.map { it.trees })
        // 10 cents over 1:2 trees: 3.33 and 6.67 -> floors 3 and 6, the leftover goes to the larger remainder.
        assertEquals(listOf(3L, 7L), cents(splitCents(10, listOf(LandTarget("a", 1), LandTarget("b", 2)), SplitMode.TREES)))
    }

    @Test
    fun treesSplitRefusesALandWithoutTreesAndSurvivesHugeCounts() {
        assertNull(splitCents(100, listOf(LandTarget("a", 3), LandTarget("b", null)), SplitMode.TREES))
        val shares = splitCents(
            MAX_CENTS,
            listOf(LandTarget("a", Int.MAX_VALUE), LandTarget("b", Int.MAX_VALUE - 1), LandTarget("c", 7)),
            SplitMode.TREES,
        )!!
        assertEquals(MAX_CENTS, shares.sumOf { it.cents })
    }

    @Test
    fun sharesAlwaysSumToTheAmount() {
        for (total in listOf(0L, 1L, 2L, 99L, 100L, 12_345L)) {
            for (count in 1..6) {
                val equal = splitCents(total, (1..count).map { LandTarget("l$it", it) }, SplitMode.EQUAL)!!
                val trees = splitCents(total, (1..count).map { LandTarget("l$it", it * 3) }, SplitMode.TREES)!!
                assertEquals(total, equal.sumOf { it.cents })
                assertEquals(total, trees.sumOf { it.cents })
            }
        }
    }

    @Test
    fun resplitSplitsTheWholeAmountAmongTheRemainingLandsAndIsIdempotent() {
        val equal = splitCents(10_000, targets("a", "b", "c"), SplitMode.EQUAL)!!
        val once = resplitWithout(equal, SplitMode.EQUAL, setOf("b"))!!
        assertEquals(listOf(LandShare("a", 5000), LandShare("c", 5000)), once)
        assertEquals(once, resplitWithout(once, SplitMode.EQUAL, setOf("b")))
        val twice = resplitWithout(once, SplitMode.EQUAL, setOf("c"))!!
        assertEquals(listOf(LandShare("a", 10_000)), twice)
        assertNull(resplitWithout(twice, SplitMode.EQUAL, setOf("a")))
    }

    @Test
    fun resplitByTreesUsesTheStoredTreeCounts() {
        val shares = splitCents(
            1000,
            listOf(LandTarget("a", 1), LandTarget("b", 1), LandTarget("c", 2)),
            SplitMode.TREES,
        )!!
        val left = resplitWithout(shares, SplitMode.TREES, setOf("a"))!!
        assertEquals(listOf(LandShare("b", 333, 1), LandShare("c", 667, 2)), left)
        assertEquals(1000L, left.sumOf { it.cents })
    }

    @Test
    fun landCreatedOnIsTheUtcDayUntilAHostInstallsItsCalendar() {
        assertEquals(CuadernoDate(1970, 1, 1), landCreatedOn(0))
        assertEquals(CuadernoDate(1970, 1, 1), landCreatedOn(86_399_999))
        assertEquals(CuadernoDate(1970, 1, 2), landCreatedOn(86_400_000))
        assertEquals(CuadernoDate(1969, 12, 31), landCreatedOn(-1))
        assertEquals(CuadernoDate(2024, 2, 29), landCreatedOn(1_709_164_800_000))
        assertEquals(CuadernoDate(2026, 12, 2), landCreatedOn(1_796_212_800_000))
    }

    private fun land(id: String, day: CuadernoDate, active: Boolean = true) = ShareLand(id, day, null, active)

    @Test
    fun datedLandsAreTheActiveOnesCreatedOnOrBeforeTheDate() {
        val lands = listOf(
            land("old", CuadernoDate(2020, 1, 1)),
            land("same", CuadernoDate(2026, 4, 2)),
            land("later", CuadernoDate(2026, 4, 3)),
            land("gone", CuadernoDate(2019, 1, 1), active = false),
        )
        assertEquals(listOf("old", "same"), landsCreatedOnOrBefore(CuadernoDate(2026, 4, 2), lands))
        assertTrue(landsCreatedOnOrBefore(CuadernoDate(2010, 1, 1), lands).isEmpty())
    }

    @Test
    fun generalGastoMigrationFollowsTheOwnerRule() {
        val date = CuadernoDate(2026, 4, 2)
        val lands = listOf(
            land("old", CuadernoDate(2020, 1, 1)),
            land("new", CuadernoDate(2027, 1, 1)),
            land("gone", CuadernoDate(2019, 1, 1), active = false),
        )
        assertEquals(listOf(LandShare("old", 1000)), migrateGeneralShares(1000, date, lands))
        // none by date: every active land
        assertEquals(listOf(500L, 500L), cents(migrateGeneralShares(1000, CuadernoDate(2015, 1, 1), lands)))
        // no active land: unassigned, never split among removed lands
        val removedOnly = listOf(land("g1", CuadernoDate(2019, 1, 1), false), land("g2", CuadernoDate(2019, 1, 1), false))
        assertEquals(emptyList(), migrateGeneralShares(1001, date, removedOnly))
        // no land at all: unassigned too, never dropped
        assertEquals(emptyList(), migrateGeneralShares(1000, date, emptyList()))
    }

    @Test
    fun theLandCreationDayFollowsTheInstalledCalendar() {
        val utc = LandCreationDay.calendar
        try {
            // A calendar one hour ahead of UTC: 23:30 UTC on the 1st is already the 2nd there.
            LandCreationDay.calendar = LandCalendar { utcDayOf(it + 3_600_000L) }
            val lateOnTheFirst = 1_796_169_600_000L - 1_800_000L // 2026-12-01T23:30Z
            assertEquals(CuadernoDate(2026, 12, 1), utcDayOf(lateOnTheFirst))
            assertEquals(CuadernoDate(2026, 12, 2), landCreatedOn(lateOnTheFirst))
            assertEquals(
                CuadernoDate(2026, 12, 2),
                pickerOptions(
                    listOf(Land(id = "a", name = "A", zone = "Z", createdAtEpochMillis = lateOnTheFirst, updatedAtEpochMillis = 0)),
                ).single().createdOn,
            )
        } finally {
            LandCreationDay.calendar = utc
        }
    }
}
