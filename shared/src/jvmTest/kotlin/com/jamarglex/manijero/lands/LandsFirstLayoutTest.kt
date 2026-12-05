package com.jamarglex.manijero.lands

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.App
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** Lands come first on `Mis terrenos`, and the floating action never covers the last control. */
@OptIn(ExperimentalTestApi::class)
class LandsFirstLayoutTest {
    private class MemoryLandStorage : LandStorage {
        private var snapshot: String? = null
        override fun read(): String? = snapshot
        override fun write(value: String) { snapshot = value }
    }

    @Test
    fun theFirstLandNameAndZoneAreAboveTheFoldInTheShellAtOneTimesText() =
        runDesktopComposeUiTest(width = 360, height = 800) {
            val repository = LandRepository(MemoryLandStorage()).also {
                it.create(LandDraft("Los Olivos", "El Llano", areaHectares = 1.5, treeCount = 85), now = 1)
                it.create(LandDraft("La Loma", "La Umbría"), now = 2)
            }
            setContent { ManijeroTheme(darkTheme = false) { App(landRepository = repository) } }
            waitForIdle()

            onNodeWithText("2 terrenos · 1,5 ha anotadas (en 1 de 2) · 85 olivos anotados (en 1 de 2)")
                .assertIsDisplayed()
            onNodeWithText("Los Olivos", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("Zona: El Llano", useUnmergedTree = true).assertIsDisplayed()
        }

    private fun lands(count: Int) = (1..count).map {
        Land("land-$it", "Terreno $it", "Zona $it", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
    }

    private fun ComposeUiTest.lastControlClearsTheFloatingAction(count: Int, fontScale: Float) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = lands(count)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {}, onRetry = {}, onQueryChange = {},
                        onOpenCuaderno = {}, onAskAboutLand = {},
                    )
                }
            }
        }
        waitForIdle()
        onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        waitForIdle()
        val last = onNodeWithContentDescription("Cuaderno de Terreno $count").getBoundsInRoot()
        val action = onNodeWithContentDescription("Añadir terreno").getBoundsInRoot()
        assertTrue(
            last.bottom <= action.top,
            "last control bottom ${last.bottom} must be above the floating action top ${action.top}",
        )
    }

    @Test
    fun theLastControlEndsAboveTheFloatingActionAtOneAndTwoTimesText() {
        for (count in listOf(1, 3)) {
            for (scale in listOf(1f, 2f)) {
                runDesktopComposeUiTest(width = 360, height = 800) {
                    lastControlClearsTheFloatingAction(count, scale)
                }
            }
        }
    }

    private fun ComposeUiTest.showList(state: LandListState, fontScale: Float = 1f) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = state,
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {}, onRetry = {}, onQueryChange = {},
                        onOpenRemovedLands = {}, onOpenCuaderno = {}, onAskAboutLand = {},
                    )
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun theRemovedLandsLinkFollowsTheLastCardAndClearsTheFloatingActionAtOneAndTwoTimesText() {
        for (scale in listOf(1f, 2f)) {
            runDesktopComposeUiTest(width = 360, height = 800) {
                showList(LandListState(lands = lands(3)), scale)
                onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
                waitForIdle()
                val last = onNodeWithContentDescription("Cuaderno de Terreno 3").getBoundsInRoot()
                val link = onNodeWithText("Terrenos eliminados").assertHeightIsAtLeast(48.dp).getBoundsInRoot()
                val action = onNodeWithContentDescription("Añadir terreno").getBoundsInRoot()
                assertTrue(last.bottom <= link.top, "link ${link.top} must follow the last card ${last.bottom}")
                assertTrue(link.bottom <= action.top, "link ${link.bottom} must clear the action ${action.top}")
            }
        }
    }

    @Test
    fun theRemovedLandsLinkIsNotFilteredAndSitsAfterTheNoResultsPanelAndTheFailure() =
        runDesktopComposeUiTest(width = 360, height = 800) {
            showList(LandListState(lands = lands(2), query = "zzzz"))
            onNodeWithText("Terrenos eliminados").assertExists()
            val clear = onNodeWithText("Borrar la búsqueda", substring = true).getBoundsInRoot()
            assertTrue(clear.bottom <= onNodeWithText("Terrenos eliminados").getBoundsInRoot().top)
        }

    @Test
    fun theRemovedLandsLinkStaysAfterReintentarWhenTheReadFailed() =
        runDesktopComposeUiTest(width = 360, height = 800) {
            showList(LandListState(loadFailed = true))
            val retry = onNodeWithText("Reintentar").getBoundsInRoot()
            val link = onNodeWithText("Terrenos eliminados").getBoundsInRoot()
            assertTrue(retry.bottom <= link.top)
        }

    @Test
    fun noMisTerrenosHeadingIsDrawnAndTheDescriptionComesFirst() {
        val states = listOf(
            LandListState(lands = lands(2)),
            LandListState(lands = lands(2), query = "zzzz"),
            LandListState(),
            LandListState(loadFailed = true),
        )
        for (state in states) {
            runDesktopComposeUiTest(width = 360, height = 800) {
                showList(state)
                onAllNodesWithText("Mis terrenos").assertCountEquals(0)
                onNodeWithText("Estos son los terrenos guardados en este dispositivo.").assertIsDisplayed()
            }
        }
    }
}
