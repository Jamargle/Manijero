package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals

class CuadernoRecordOrderTest {
    private data class Row(val name: String, val date: CuadernoDate)

    private val d1 = CuadernoDate(2026, 11, 1)
    private val d2 = CuadernoDate(2026, 11, 2)

    @Test
    fun newer_dates_come_first() {
        val stored = listOf(Row("a", d1), Row("b", d2))
        assertEquals(listOf("b", "a"), stored.newestFirst { it.date }.map { it.name })
    }

    @Test
    fun the_same_date_lists_the_reverse_of_the_stored_order() {
        val stored = listOf(Row("first", d1), Row("second", d1), Row("third", d1))
        assertEquals(listOf("third", "second", "first"), stored.newestFirst { it.date }.map { it.name })
    }

    @Test
    fun a_mixed_list_sorts_by_date_then_by_reverse_storage() {
        val stored = listOf(Row("a", d2), Row("b", d1), Row("c", d2), Row("d", d1))
        assertEquals(listOf("c", "a", "d", "b"), stored.newestFirst { it.date }.map { it.name })
    }

    @Test
    fun an_empty_list_stays_empty_and_the_input_is_not_changed() {
        assertEquals(emptyList(), emptyList<Row>().newestFirst { it.date })
        val stored = listOf(Row("a", d1), Row("b", d1))
        stored.newestFirst { it.date }
        assertEquals(listOf("a", "b"), stored.map { it.name })
    }
}
