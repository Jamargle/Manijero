package com.jamarglex.manijero.dat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.coverage.CoverageScreen
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.CuadernoClock
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.MemoryCuadernoStorage
import com.jamarglex.manijero.cuaderno.testCuadernoRepository
import com.jamarglex.manijero.cuaderno.ui.EntregasListScreen
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.lands.LandStorage
import com.jamarglex.manijero.screenshots.EntregasScreenshotFixtures
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The Junta's DAT card on both surfaces it is offered from. A fake [UriHandler] is the only thing
 * the card can reach: the tests prove the exact address it opens, that a refusing platform shows the
 * manual way in instead of crashing, that a later successful open clears that line, and that the
 * card's heading, one-sentence-paragraph, described 48 dp button, and first/last placement hold.
 *
 * Nothing here proves device behavior or screen-reader output; those stay owner checks.
 */
@OptIn(ExperimentalTestApi::class)
class DatLinkInteractionTest {

    private val heading = "El DAT de la aceituna"
    private val what = "El DAT es el documento que acompaña a la aceituna cuando se lleva al molino o a la cooperativa."
    private val responsibility = "La Junta de Andalucía tiene una herramienta oficial para rellenarlo. " +
        "Manijero no lo rellena, no lo firma y no lo envía: eso lo haces tú en el navegador."
    private val open = "Abrir la herramienta de la Junta"
    private val openDescription = "Abrir en el navegador la herramienta oficial del DAT de la Junta de Andalucía"
    private val failure = "No se ha podido abrir el navegador. Abre tu navegador y busca «DAT Junta de Andalucía»."

    /** Records every address it is asked to open, or throws while [refusing] is on. */
    private class FakeUriHandler : UriHandler {
        val opened = mutableListOf<String>()
        var refusing = false

        override fun openUri(uri: String) {
            if (refusing) error("no browser on this host")
            opened += uri
        }
    }

    private class MemoryLandStorage : LandStorage {
        private var snapshot: String? = null
        override fun read(): String? = snapshot
        override fun write(value: String) { snapshot = value }
    }

    private fun entregasHarness(rows: Boolean = true): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            EntregasListScreen(
                state = if (rows) {
                    EntregasScreenshotFixtures.list
                } else {
                    EntregasScreenshotFixtures.list.copy(
                        rows = emptyList(),
                        kgTotalGrams = null,
                        litresTenthsOfKnown = null,
                        pendingPruebas = 0,
                        oldestPendingId = null,
                    )
                },
                onAction = {},
            )
        }
    }

    private fun appHarness(
        handler: UriHandler,
        landsAvailable: Boolean = true,
        cuadernoAvailable: Boolean = true,
    ): @Composable () -> Unit {
        val lands = if (landsAvailable) {
            LandRepository(MemoryLandStorage()).also { repository ->
                repository.create(LandDraft("Los Olivos", "El Llano"), now = 1)
            }
        } else {
            null
        }
        val cuaderno = if (cuadernoAvailable) testCuadernoRepository(MemoryCuadernoStorage()) else null
        val clock = if (cuadernoAvailable) CuadernoClock { CuadernoDate(2026, 11, 29) } else null
        return {
            ManijeroTheme(darkTheme = false) {
                CompositionLocalProvider(LocalUriHandler provides handler) {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }
            }
        }
    }

    private fun ayudaHarness(handler: UriHandler): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                CoverageScreen(onPrivacyClick = {}, onShowWelcome = {})
            }
        }
    }

    /** The card alone, with the caller's failure flag as the screens hold it. */
    private fun cardHarness(handler: UriHandler): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                var failed by remember { mutableStateOf(false) }
                DatLinkCard(
                    failure = failed,
                    onOpen = { failed = runCatching { handler.openUri(DAT_TOOL_URL) }.isFailure },
                )
            }
        }
    }

    private fun ComposeUiTest.openDatTool() {
        onNodeWithContentDescription(openDescription).performClick()
    }

    @Test
    fun theReviewedAddressIsTheJuntasTelematicApplication() {
        // Pinned literal: a moved Junta address must fail here before it reaches a person.
        assertEquals(
            "https://ws142.juntadeandalucia.es/agriculturaypesca/dat/bienvenido.xhtml",
            DAT_TOOL_URL,
        )
    }

    @Test
    fun theCuadernoTabBadgeGivesThePlatformHandlerExactlyTheReviewedAddressOnce() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            val handler = FakeUriHandler()
            setContent(appHarness(handler))

            openDatTool()

            assertEquals(listOf(DAT_TOOL_URL), handler.opened)
        }

    @Test
    fun theBadgeIsPresentOnBothTabsAndAbsentOnADetailRoute() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            setContent(appHarness(FakeUriHandler()))

            onAllNodesWithContentDescription(openDescription).assertCountEquals(1)
            onNodeWithText("Mis terrenos").performClick()
            onAllNodesWithContentDescription(openDescription).assertCountEquals(1)

            onNodeWithContentDescription("Editar el terreno «Los Olivos»").performClick()
            onNodeWithText("DAT").assertDoesNotExist()
            onNodeWithContentDescription(openDescription).assertDoesNotExist()
        }

    @Test
    fun aRefusedOpenSaysHowToOpenItByHandAndKeepsTheButton() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            val handler = FakeUriHandler().apply { refusing = true }
            setContent(appHarness(handler))

            openDatTool()

            onNodeWithText(failure).assertIsDisplayed()
            onNodeWithText(failure).assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
            )
            onNodeWithContentDescription(openDescription).assertIsDisplayed()
            assertTrue(handler.opened.isEmpty(), "a thrown open reaches no platform")
        }

    @Test
    fun aLaterSuccessfulOpenClearsTheFailureLine() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            val handler = FakeUriHandler().apply { refusing = true }
            setContent(appHarness(handler))

            openDatTool()
            onNodeWithText(failure).assertExists()

            handler.refusing = false
            openDatTool()

            onNodeWithText(failure).assertDoesNotExist()
            assertEquals(listOf(DAT_TOOL_URL), handler.opened)
        }

    @Test
    fun theCardReadsWhatTheDatIsAndWhoFillsItAsOneParagraph() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            setContent(cardHarness(FakeUriHandler()))

            onNodeWithText(heading).assert(isHeading())
            val whatNode = onNodeWithText(what).fetchSemanticsNode()
            val responsibilityNode = onNodeWithText(responsibility).fetchSemanticsNode()
            assertEquals(whatNode.id, responsibilityNode.id, "both sentences are one merged paragraph")
            assertEquals(
                2,
                whatNode.config[SemanticsProperties.Text].size,
                "the one node carries both sentences",
            )

            onNodeWithContentDescription(openDescription).assertHeightIsAtLeast(48.dp)
            onNodeWithText(open).assertExists()
            onNodeWithText(failure).assertDoesNotExist()
        }

    @Test
    fun entregasEndsWithItsOwnPrimaryActionAndHasNoDatBlock() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            setContent(entregasHarness())

            val addBottom = onNodeWithText("Apuntar una entrega").fetchSemanticsNode().boundsInRoot.bottom
            val totalBottom = onNodeWithText("Has entregado", substring = true).fetchSemanticsNode().boundsInRoot.bottom

            assertTrue(addBottom > totalBottom, "the primary action follows the totals")
            onNodeWithText(heading).assertDoesNotExist()
            onNodeWithText(open).assertDoesNotExist()
            onNodeWithContentDescription(openDescription).assertDoesNotExist()
        }

    @Test
    fun emptyEntregasHasNoDatBlock() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            setContent(entregasHarness(rows = false))

            onNodeWithText("Todavía no hay entregas", substring = true).assertExists()
            onNodeWithText(heading).assertDoesNotExist()
            onNodeWithContentDescription(openDescription).assertDoesNotExist()
        }

    @Test
    fun ayudaOffersTheCardAfterTheHelpCardAndBeforeTheWelcomeLink() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            setContent(ayudaHarness(FakeUriHandler()))

            val helpBottom = onNodeWithText("Dónde pedir ayuda").fetchSemanticsNode().boundsInRoot.bottom
            val cardTop = onNodeWithText(heading).fetchSemanticsNode().boundsInRoot.top
            val cardBottom = onNodeWithContentDescription(openDescription).fetchSemanticsNode().boundsInRoot.bottom
            val welcomeTop = onNodeWithText("Ver bienvenida").fetchSemanticsNode().boundsInRoot.top

            assertTrue(cardTop > helpBottom, "the card follows the help card")
            assertTrue(cardBottom < welcomeTop, "the card precedes the welcome link")
        }

    @Test
    fun ayudaOpensTheSameReviewedAddressOnce() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            val handler = FakeUriHandler()
            setContent(ayudaHarness(handler))

            openDatTool()

            assertEquals(listOf(DAT_TOOL_URL), handler.opened)
        }

    @Test
    fun ayudaShowsTheManualWayWhenTheBrowserRefusesAndClearsItOnALaterOpen() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            val handler = FakeUriHandler().apply { refusing = true }
            setContent(ayudaHarness(handler))

            openDatTool()

            onNodeWithText(failure).assertIsDisplayed()
            onNodeWithText(failure).assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
            )
            onNodeWithContentDescription(openDescription).assertIsDisplayed()
            assertTrue(handler.opened.isEmpty(), "a thrown open reaches no platform")

            handler.refusing = false
            openDatTool()

            onNodeWithText(failure).assertDoesNotExist()
            assertEquals(listOf(DAT_TOOL_URL), handler.opened)
        }
}
