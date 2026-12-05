package com.jamarglex.manijero.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.ChatHomeAction
import com.jamarglex.manijero.ChatHomeState
import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.screenshots.ScreenshotFixtures
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Interaction coverage for the land context bar and its chooser: absence without lands, the bar's
 * merged text and click label, the radio group, closing paths, the two land-screen shortcuts, 48 dp
 * targets, the scope line inside the entry, and that nothing behind the open chooser stays reachable.
 */
@OptIn(ExperimentalTestApi::class)
class LandContextBarInteractionTest {
    private val lands: List<Land> = ScreenshotFixtures.twoLands.lands

    private class Host(initial: ChatHomeState) {
        var state by mutableStateOf(initial)
        val actions = mutableListOf<ChatHomeAction>()
        var added = 0
        var edited = 0
    }

    private fun androidx.compose.ui.test.ComposeUiTest.show(
        host: Host,
        landContext: List<Land>? = lands,
    ) = setContent {
        ManijeroTheme(darkTheme = false) {
            ChatHomeScreen(
                state = host.state,
                onAction = { action ->
                    host.actions += action
                    if (action is ChatHomeAction.LandContextChosen) {
                        host.state = host.state.copy(landChoice = action.landId)
                    }
                },
                landContext = landContext,
                onAddLand = { host.added++ },
                onEditLands = { host.edited++ },
            )
        }
    }

    @Test
    fun noBarWithoutLands() {
        runDesktopComposeUiTest(width = 900, height = 1200) {
            show(Host(ChatHomeState()), landContext = null)
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assertDoesNotExist()
        }
        runDesktopComposeUiTest(width = 900, height = 1200) {
            show(Host(ChatHomeState()), landContext = emptyList())
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assertDoesNotExist()
        }
    }

    @Test
    fun barIsOneMergedButtonWithTheClickLabelAndTouchSize() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            show(Host(ChatHomeState()))
            val bar = onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR)
            bar.assertHeightIsAtLeast(48.dp)
            bar.assert(hasText("Pregunto sobre") and hasText("Todos mis terrenos (2)") and hasText("Cambiar"))
            bar.assert(
                SemanticsMatcher("click label") {
                    it.config[SemanticsActions.OnClick].label == "Elegir sobre qué terrenos preguntas"
                },
            )
            bar.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        }

    @Test
    fun barShowsTheChosenLandName() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            show(Host(ChatHomeState(landChoice = "land-2")))
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assert(hasText("La Loma"))
        }

    @Test
    fun chooserListsRadioChoicesAndChoosingClosesWithoutSending() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val host = Host(ChatHomeState())
            show(host)
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()

            onNodeWithText("¿Sobre qué terrenos preguntas?").assertIsDisplayed()
            onNodeWithText("Añadir terreno").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            onNodeWithText("Editar terrenos").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            onNodeWithText("Cerrar").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            onNodeWithText("Zona: Camino de la Fuente · Municipio: Martos", substring = true).assertIsDisplayed()

            val radios = onAllNodes(isSelectable())
            radios.assertCountEquals(3)
            radios[0].assertIsSelected().assertHeightIsAtLeast(48.dp)
            radios[0].assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).assertCountEquals(1)

            radios[2].performClick()
            waitForIdle()
            assertEquals(listOf<ChatHomeAction>(ChatHomeAction.LandContextChosen("land-2")), host.actions)
            onNodeWithText("¿Sobre qué terrenos preguntas?").assertDoesNotExist()
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assert(hasText("La Loma"))
        }

    @Test
    fun closeScrimAndEscapeCloseUnchanged() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val host = Host(ChatHomeState(landChoice = "land-1"))
            show(host)

            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()
            onNodeWithText("Cerrar").performClick()
            onNodeWithText("¿Sobre qué terrenos preguntas?").assertDoesNotExist()

            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_CHOOSER).assertIsDisplayed()
            onRoot().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithText("¿Sobre qué terrenos preguntas?").assertDoesNotExist()

            assertTrue(host.actions.isEmpty())
            assertEquals("land-1", host.state.landChoice)
        }

    @Test
    fun shortcutsOpenTheLandScreens() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val host = Host(ChatHomeState())
            show(host)
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()
            onNodeWithText("Añadir terreno").performClick()
            assertEquals(1, host.added)
            onNodeWithText("¿Sobre qué terrenos preguntas?").assertDoesNotExist()

            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()
            onNodeWithText("Editar terrenos").performClick()
            assertEquals(1, host.edited)
        }

    @Test
    fun contentBehindTheOpenChooserIsNotReachable() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            show(Host(ChatHomeState()))
            onNodeWithTag(ChatTestTags.QUESTION_FIELD).assertIsDisplayed()
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()
            onNodeWithTag(ChatTestTags.QUESTION_FIELD).assertDoesNotExist()
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assertDoesNotExist()
        }

    @Test
    fun sheetIsUsedBelowTheWideBreakpoint() =
        runDesktopComposeUiTest(width = 360, height = 800) {
            val host = Host(ChatHomeState())
            show(host)
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).performClick()
            onNodeWithText("¿Sobre qué terrenos preguntas?").assertIsDisplayed()
            onNodeWithText("La Loma").performClick()
            waitForIdle()
            assertEquals(listOf<ChatHomeAction>(ChatHomeAction.LandContextChosen("land-2")), host.actions)
        }

    @Test
    fun scopeLineOpensTheEntryInsideItsMergedNode() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            show(Host(ScreenshotFixtures.answeredOneLandChat))
            onNode(hasText("Sobre Los Olivos") and hasText("Asistente")).assertExists()
            onNode(hasText("Tiene en cuenta todos tus terrenos."), useUnmergedTree = true).assertDoesNotExist()
        }
}
