package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CuadernoFoldsTest {
    @Test
    fun a_phone_starts_with_both_sections_open() {
        val folds = CuadernoFolds()
        assertTrue(folds.isOpen(CuadernoSection.ALL_LANDS, wide = false))
        assertTrue(folds.isOpen(CuadernoSection.PER_LAND, wide = false))
    }

    @Test
    fun toggling_one_section_leaves_the_other_untouched() {
        val toggled = CuadernoFolds().toggled(CuadernoSection.PER_LAND)
        assertFalse(toggled.perLandOpen)
        assertTrue(toggled.allLandsOpen)
        val again = toggled.toggled(CuadernoSection.ALL_LANDS)
        assertFalse(again.allLandsOpen)
        assertFalse(again.perLandOpen)
        assertEquals(CuadernoFolds(allLandsOpen = true, perLandOpen = false), again.toggled(CuadernoSection.ALL_LANDS))
    }

    @Test
    fun opened_never_closes() {
        val folds = CuadernoFolds(allLandsOpen = false, perLandOpen = true)
        assertTrue(folds.opened(CuadernoSection.PER_LAND).perLandOpen)
        assertTrue(folds.opened(CuadernoSection.ALL_LANDS).allLandsOpen)
    }

    @Test
    fun wide_windows_are_always_open_and_keep_the_stored_state() {
        val closed = CuadernoFolds(allLandsOpen = false, perLandOpen = false)
        assertTrue(closed.isOpen(CuadernoSection.ALL_LANDS, wide = true))
        assertTrue(closed.isOpen(CuadernoSection.PER_LAND, wide = true))
        assertFalse(closed.isOpen(CuadernoSection.ALL_LANDS, wide = false))
    }
}
