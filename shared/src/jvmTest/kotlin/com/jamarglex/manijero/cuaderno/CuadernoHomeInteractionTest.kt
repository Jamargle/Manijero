package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.jamarglex.manijero.cuaderno.ui.CuadernoEntry
import com.jamarglex.manijero.cuaderno.ui.CuadernoHomeScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CuadernoHomeInteractionTest {
    private val entries = CuadernoEntry.entries

    @Test
    fun activeLandCardsOfferNamedEntriesAndOpenTheSelectedLand() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val opened = mutableListOf<Triple<String, String, CuadernoEntry>>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    CuadernoHomeScreen(
                        state = CuadernoHomeState(
                            lands = listOf(CuadernoHomeLand("land-1", "El Llano")),
                            allLands = AllLandsCardState(today = CuadernoDate(2026, 11, 29)),
                        ),
                        entries = entries,
                        onAllLandsAction = {}, onOpenAllLands = {},
                        onOpenEntry = { id, name, entry -> opened += Triple(id, name, entry) },
                        onFocusHandled = {}, onRetryLands = {},
                    )
                }
            }

            onNodeWithText("Cuadernos por terreno").assertExists()
            onNodeWithContentDescription("Resumen de El Llano").performClick()
            assertEquals(listOf(Triple("land-1", "El Llano", CuadernoEntry.RESUMEN)), opened)
        }

    @Test
    fun emptyAndUnreadableStatesStayHonestAndIndependent() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            var state by androidx.compose.runtime.mutableStateOf(CuadernoHomeState())
            setContent {
                ManijeroTheme(darkTheme = false) {
                    CuadernoHomeScreen(
                        state = state,
                        entries = entries,
                        onAllLandsAction = {}, onOpenAllLands = {},
                        onOpenEntry = { _, _, _ -> }, onFocusHandled = {}, onRetryLands = {},
                    )
                }
            }
            onNodeWithText(
                "Todavía no hay terrenos. Cuando añadas uno en Mis terrenos, aparecerá aquí con su cuaderno.",
            ).assertExists()
            onNodeWithText("Cuadernos por terreno").assertExists()

            state = CuadernoHomeState(lands = listOf(CuadernoHomeLand("1", "El Llano")), cuadernoUnreadable = true)
            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("El Llano").assertExists()
        }

    @Test
    fun requestedLandIsBroughtIntoViewAndUnknownLandIsHandled() =
        runDesktopComposeUiTest(width = 400, height = 700) {
            val lands = (1..24).map { CuadernoHomeLand("land-$it", "Terreno $it") }
            var handled = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    CuadernoHomeScreen(
                        state = CuadernoHomeState(lands = lands, focusLandId = "land-24"),
                        entries = entries,
                        onAllLandsAction = {}, onOpenAllLands = {},
                        onOpenEntry = { _, _, _ -> },
                        onFocusHandled = { handled++ },
                        onRetryLands = {},
                    )
                }
            }
            onNodeWithText("Terreno 24").assertIsDisplayed()
            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertDoesNotExist()
            assertEquals(1, handled)
        }

    @Test
    fun unknownFocusIdIsHandledWithoutOpeningOrHighlightingALand() =
        runDesktopComposeUiTest(width = 400, height = 700) {
            var handled = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    CuadernoHomeScreen(
                        state = CuadernoHomeState(
                            lands = listOf(CuadernoHomeLand("land-1", "El Llano")),
                            focusLandId = "removed-land",
                        ),
                        entries = entries,
                        onAllLandsAction = {}, onOpenAllLands = {},
                        onOpenEntry = { _, _, _ -> }, onFocusHandled = { handled++ },
                        onRetryLands = {},
                    )
                }
            }
            onNodeWithText("El Llano").assertExists()
            assertEquals(1, handled)
        }
}
