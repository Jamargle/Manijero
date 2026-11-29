package com.jamarglex.manijero.lands

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class LandCuadernoButtonsTest {
    private fun land(id: String, name: String) = Land(
        id = id,
        name = name,
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )

    @Test
    fun theCuadernoLinkIsAbsentWithoutItsCallback() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(land("one", "El Llano"))),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                    )
                }
            }
            onNodeWithText("Cuaderno").assertDoesNotExist()
        }

    @Test
    fun eachLandHasOneNamedLinkThatOpensTheSelectedLand() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val llano = land("one", "El Llano")
            val loma = land("two", "La Loma")
            val opened = mutableListOf<Land>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(llano, loma)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenCuaderno = opened::add,
                    )
                }
            }

            onAllNodesWithContentDescription("Cuaderno de El Llano").assertCountEquals(1)
            onNodeWithContentDescription("Cuaderno de La Loma")
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            assertEquals(listOf(loma), opened)
        }
}
