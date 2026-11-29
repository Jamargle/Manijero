package com.jamarglex.manijero.lands

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.cuaderno.ui.CuadernoEntry
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The cuaderno block on the saved-land card: absent without a callback, otherwise one named button
 * per wired entry after `Quitar`, each opening exactly the land it belongs to.
 */
@OptIn(ExperimentalTestApi::class)
class LandCuadernoButtonsTest {
    private val llano = Land(
        id = "land-1",
        name = "El Llano",
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )
    private val loma = Land(
        id = "land-2",
        name = "La Loma",
        zone = "Linde del arroyo",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )

    @Test
    fun theBlockIsAbsentUntilTheAppWiresIt() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(llano)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                    )
                }
            }

            onNodeWithText("Cuaderno de este terreno").assertDoesNotExist()
            onNodeWithContentDescription("Gastos de El Llano").assertDoesNotExist()
            onNodeWithContentDescription("Resumen de El Llano").assertDoesNotExist()
            onNodeWithText("Gastos").assertDoesNotExist()
        }

    @Test
    fun eachLandOffersOneNamedGastosButtonThatOpensThatLand() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val opened = mutableListOf<Land>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(llano, loma)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenGastos = opened::add,
                    )
                }
            }

            onAllNodesWithContentDescription("Gastos de El Llano").assertCountEquals(1)
            onAllNodesWithContentDescription("Gastos de La Loma").assertCountEquals(1)
            onAllNodesWithContentDescription("Aceituna entregada de El Llano").assertCountEquals(0)
            onAllNodesWithText("Cuaderno de este terreno").assertCountEquals(2)

            onNodeWithContentDescription("Gastos de La Loma")
                .assertHeightIsAtLeast(48.dp)
                .performClick()

            assertEquals(listOf(loma), opened)
        }

    @Test
    fun resumenIsTheFirstEntryOfTheLandBlock() {
        assertEquals(
            listOf(
                CuadernoEntry.RESUMEN,
                CuadernoEntry.ENTREGAS,
                CuadernoEntry.INGRESOS,
                CuadernoEntry.GASTOS,
            ),
            CuadernoEntry.entries,
        )
    }

    @Test
    fun eachWiredEntryHasItsOwnNamedButtonThatOpensThatLand() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            val opened = mutableListOf<String>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(llano)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenResumen = { opened += "resumen:" + it.name },
                        onOpenEntregas = { opened += "entregas:" + it.name },
                        onOpenIngresos = { opened += "ingresos:" + it.name },
                        onOpenGastos = { opened += "gastos:" + it.name },
                    )
                }
            }

            onAllNodesWithText("Aceituna entregada").assertCountEquals(1)
            onAllNodesWithText("Dinero recibido").assertCountEquals(1)
            onAllNodesWithText("Gastos").assertCountEquals(1)

            onNodeWithContentDescription("Resumen de El Llano")
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            onNodeWithContentDescription("Aceituna entregada de El Llano")
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            onNodeWithContentDescription("Dinero recibido de El Llano")
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            onNodeWithContentDescription("Gastos de El Llano")
                .assertHeightIsAtLeast(48.dp)
                .performClick()

            assertEquals(
                listOf(
                    "resumen:El Llano",
                    "entregas:El Llano",
                    "ingresos:El Llano",
                    "gastos:El Llano",
                ),
                opened,
            )
        }

    @Test
    fun onlyTheWiredEntriesAppearInTheFixedOrder() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(llano)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenIngresos = {},
                    )
                }
            }

            onNodeWithText("Dinero recibido").assertExists()
            onNodeWithText("Aceituna entregada").assertDoesNotExist()
            onNodeWithText("Gastos").assertDoesNotExist()
        }

    @Test
    fun anEmptyOrUnreadableListShowsNoCuadernoBlock() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            var state by mutableStateOf(LandListState())
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = state,
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenGastos = {},
                    )
                }
            }

            onNodeWithText("Cuaderno de este terreno").assertDoesNotExist()

            state = LandListState(loadFailed = true)
            onNodeWithText("Cuaderno de este terreno").assertDoesNotExist()
        }
}
