package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CuadernoHomeStateTest {
    private val lands = listOf(CuadernoHomeLand("a", "El Llano"), CuadernoHomeLand("b", "La Loma"))

    @Test
    fun `focus index matches the requested land`() {
        assertEquals(1, cuadernoFocusIndex(lands, "b"))
    }

    @Test
    fun `focus index is absent for unknown or missing id`() {
        assertNull(cuadernoFocusIndex(lands, "removed"))
        assertNull(cuadernoFocusIndex(lands, null))
    }

    @Test
    fun `state preserves independent read failures`() {
        val state = CuadernoHomeState(landsFailed = true, cuadernoUnreadable = true)
        assertEquals(true, state.landsFailed)
        assertEquals(true, state.cuadernoUnreadable)
        assertNull(state.allLands)
    }
}
