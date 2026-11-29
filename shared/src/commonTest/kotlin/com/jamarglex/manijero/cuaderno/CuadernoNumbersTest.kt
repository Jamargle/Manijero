package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CuadernoNumbersTest {
    private fun cents(raw: String): Long? =
        CuadernoNumbers.parseScaled(raw, scale = 2, minValue = 1, maxValue = MAX_CENTS)

    private fun grams(raw: String): Long? =
        CuadernoNumbers.parseScaled(raw, scale = 3, minValue = 1, maxValue = MAX_THOUSANDTHS)

    @Test
    fun a_comma_and_a_dot_mean_the_same_decimal() {
        assertEquals(235, cents("2,345"))
        assertEquals(235, cents("2.345"))
        assertEquals(1_000, cents("10"))
        assertEquals(1_050, cents("10,5"))
        assertEquals(1_050, cents("10.50"))
        assertEquals(50, cents(",5"))
    }

    @Test
    fun a_longer_entry_rounds_half_away_from_zero_once() {
        // The three published examples, at the precision each field is stored in.
        assertEquals(235, cents("2,345"))
        assertEquals(1_235, grams("1,2345"))
        assertEquals(216, CuadernoNumbers.parseScaled("21,55", scale = 1, minValue = 0, maxValue = 1_000))
        // Half exactly rounds up; just below half rounds down.
        assertEquals(101, cents("1,005"))
        assertEquals(100, cents("1,0049"))
        assertEquals(1, grams("0,0005"))
        assertEquals(0, CuadernoNumbers.parseScaled("0,04", scale = 1, minValue = 0, maxValue = 1_000))
        assertEquals(1, CuadernoNumbers.parseScaled("0,05", scale = 1, minValue = 0, maxValue = 1_000))
    }

    @Test
    fun a_blank_optional_value_is_absent_and_a_blank_required_value_is_refused() {
        assertNull(cents(""))
        assertNull(cents("   "))
        assertNull(CuadernoNumbers.parseScaled(null, scale = 1, minValue = 0, maxValue = 1_000))
        assertFailsWith<IllegalArgumentException> {
            CuadernoNumbers.requireScaled(" ", scale = 2, minValue = 1, maxValue = MAX_CENTS)
        }
    }

    @Test
    fun letters_signs_and_two_separators_are_refused() {
        for (value in listOf("2e3", "-2", "+2", "2,3,4", "2.3.4", "2 300", "dos", "2€", "٣")) {
            assertFailsWith<IllegalArgumentException>("accepted \"$value\"") { cents(value) }
        }
    }

    @Test
    fun a_value_outside_the_stored_range_is_refused() {
        assertFailsWith<IllegalArgumentException> { cents("0") }
        assertFailsWith<IllegalArgumentException> { cents("0,004") }
        assertFailsWith<IllegalArgumentException> { cents("100000000,00") }
        assertFailsWith<IllegalArgumentException> { cents("99999999,999") }
        assertEquals(MAX_CENTS, cents("99999999,99"))
        assertFailsWith<IllegalArgumentException> {
            CuadernoNumbers.parseScaled("1,1", scale = 1, minValue = 0, maxValue = 10)
        }
        assertEquals(100, CuadernoNumbers.parseScaled("10", scale = 1, minValue = 0, maxValue = 100))
        assertFailsWith<IllegalArgumentException> {
            CuadernoNumbers.parseScaled("1234567890123", scale = 2, minValue = 1, maxValue = MAX_CENTS)
        }
    }
}
