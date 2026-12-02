package com.jamarglex.manijero.chat

import com.jamarglex.manijero.lands.Land
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LandContextBarStateTest {
    private fun land(id: String, name: String) = Land(
        id = id,
        name = name,
        zone = "El Llano",
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
    )

    private val one = listOf(land("a", "Los Olivos"))
    private val two = listOf(land("a", "Los Olivos"), land("b", "La Loma"))

    @Test
    fun `a general request has no scope`() {
        assertNull(askedScopeFor(generalAskRequest("Hola"), two))
    }

    @Test
    fun `all lands names the count, or the land when there is only one`() {
        assertEquals(AskedScope.AllLands(2), askedScopeFor(askRequestFor("Hola", two), two))
        assertEquals(
            AskedScope.OneLand("Los Olivos", LandContextMode.all_active),
            askedScopeFor(askRequestFor("Hola", one), one),
        )
    }

    @Test
    fun `selected names the land, or the count of a clarification choice`() {
        assertEquals(
            AskedScope.OneLand("La Loma", LandContextMode.selected),
            askedScopeFor(selectedAskRequest("Hola", listOf(two[1])), two),
        )
        assertEquals(AskedScope.SomeLands(2), askedScopeFor(selectedAskRequest("Hola", two), two))
    }

    @Test
    fun `ids that no longer resolve give no scope`() {
        assertNull(askedScopeFor(selectedAskRequest("Hola", two), emptyList()))
        assertEquals(
            AskedScope.OneLand("Los Olivos", LandContextMode.selected),
            askedScopeFor(selectedAskRequest("Hola", two), one),
        )
    }

    @Test
    fun `the scope mode matches the request mode`() {
        assertEquals(LandContextMode.all_active, AskedScope.AllLands(3).mode)
        assertEquals(LandContextMode.selected, AskedScope.SomeLands(3).mode)
    }

    @Test
    fun `the bar shows the chosen land only while it exists`() {
        assertEquals(LandContextBarModel(2, two[1]), landContextBarModel(two, "b"))
        assertEquals(LandContextBarModel(2, null), landContextBarModel(two, null))
        assertEquals(LandContextBarModel(1, null), landContextBarModel(one, "b"))
    }
}
