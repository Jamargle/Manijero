package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class LandPickerTest {
    private val old = PickerLand("old", "Vieja", 10, CuadernoDate(2020, 1, 1))
    private val mid = PickerLand("mid", "Media", null, CuadernoDate(2026, 6, 1))
    private val gone = PickerLand("gone", null, 4, null)
    private val options = listOf(old, mid, gone)

    @Test
    fun landScreenTicksThatLand() {
        val state = LandPickerState.forLand(options, "mid")
        assertEquals(setOf("mid"), state.ticked)
        assertEquals(false, state.touched)
    }

    @Test
    fun allLandsEntryTicksLandsCreatedOnOrBeforeTheDateAndNotRemovedOnes() {
        val state = LandPickerState.forAllLands(options, CuadernoDate(2026, 6, 1))
        assertEquals(setOf("old", "mid"), state.ticked)
        assertEquals(emptySet(), LandPickerState.forAllLands(options, CuadernoDate(2010, 1, 1)).ticked)
    }

    @Test
    fun dateChangesReapplyTicksOnlyUntilABoxIsTouched() {
        val state = LandPickerState.forAllLands(options, CuadernoDate(2026, 6, 1))
        assertEquals(setOf("old"), state.withDate(CuadernoDate(2026, 5, 1)).ticked)
        assertSame(state, state.withDate(null))
        val touched = state.toggle("mid")
        assertEquals(setOf("old"), touched.ticked)
        assertSame(touched, touched.withDate(CuadernoDate(2030, 1, 1)))
        val landScreen = LandPickerState.forLand(options, "old")
        assertSame(landScreen, landScreen.withDate(CuadernoDate(2030, 1, 1)))
    }

    @Test
    fun splitIsOfferedOnlyWithTwoLandsAndOneLandIsWhole() {
        val one = LandPickerState.forLand(options, "old").withSplit(SplitMode.TREES)
        assertEquals(false, one.offersSplit)
        assertEquals(SplitMode.EQUAL, one.effectiveSplit)
        assertNull(one.preview(1000))
        val two = one.toggle("mid")
        assertEquals(true, two.offersSplit)
        assertEquals(SplitMode.TREES, two.effectiveSplit)
    }

    @Test
    fun refusalsNameWhatIsMissing() {
        assertEquals(LandPickerProblem.NoLand, LandPickerState(options, emptySet()).problem())
        val trees = LandPickerState(options, setOf("old", "mid"), split = SplitMode.TREES).problem()
        assertEquals(listOf("mid"), assertIs<LandPickerProblem.MissingTrees>(trees).lands.map { it.id })
        assertNull(LandPickerState(options, setOf("old", "mid")).problem())
    }

    @Test
    fun previewHasOneLinePerLandInChecklistOrder() {
        val state = LandPickerState(options, setOf("mid", "old"))
        val lines = state.preview(10_001)!!
        assertEquals(listOf("old", "mid"), lines.map { it.land.id })
        assertEquals(listOf(5001L, 5000L), lines.map { it.cents })
        assertNull(state.preview(null))
        assertNull(LandPickerState(options, setOf("old", "mid"), split = SplitMode.TREES).preview(1000))
    }

    @Test
    fun editedRecordKeepsItsLandsAndListsARemovedLand() {
        val shares = listOf(LandShare("old", 600, 10), LandShare("gone", 400, 4))
        val state = LandPickerState.forRecord(options, shares, SplitMode.TREES)
        assertEquals(setOf("old", "gone"), state.ticked)
        assertEquals(SplitMode.TREES, state.split)
        assertEquals(false, state.byDate)
    }
}
