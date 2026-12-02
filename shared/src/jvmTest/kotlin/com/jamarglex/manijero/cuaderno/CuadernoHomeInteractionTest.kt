package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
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
                            folds = CuadernoFolds(perLandOpen = false),
                        ),
                        entries = entries,
                        onAllLandsAction = {}, onOpenAllLands = {},
                        onOpenEntry = { _, _, _ -> }, onFocusHandled = { handled++ },
                        onRetryLands = {},
                    )
                }
            }
            // An unknown id opens nothing: a closed per-land section stays closed.
            onNodeWithText("Cuadernos por terreno").assertExists()
            onNodeWithText("El Llano").assertDoesNotExist()
            assertEquals(1, handled)
        }

    private val today = CuadernoDate(2026, 11, 29)
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )
    private val card = AllLandsCardState(
        campaigns = listOf(campaign),
        today = today,
        selected = CampaignChoice.Stored(campaign),
        totals = CuadernoTotals(gastosCents = 12_500, ingresosCents = 35_000),
    )
    private val llano = CuadernoHomeLand("land-1", "El Llano")

    private fun stateIs(text: String, state: String) =
        hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    @Composable
    private fun Home(state: CuadernoHomeState, onToggle: (CuadernoSection) -> Unit = {}) {
        ManijeroTheme(darkTheme = false) {
            CuadernoHomeScreen(
                state = state,
                entries = entries,
                onAllLandsAction = {}, onOpenAllLands = {},
                onOpenEntry = { _, _, _ -> }, onFocusHandled = {}, onRetryLands = {},
                onToggleSection = onToggle,
            )
        }
    }

    @Test
    fun aPhoneReadsInOneOrderWithoutTheOldHeadingAndStartsWithBothSectionsOpen() =
        runDesktopComposeUiTest(width = 400, height = 1400) {
            setContent { Home(CuadernoHomeState(lands = listOf(llano), allLands = card)) }

            onAllNodesWithText("Cuaderno de campaña").assertCountEquals(0)
            val tops = listOf(
                "Apunta la aceituna entregada, el dinero recibido y los gastos de cada terreno.",
                "Campaña 2026/2027",
                "Cuaderno de todos tus terrenos",
                "Ver el desglose por terreno",
                "Cuadernos por terreno",
            ).map { onNodeWithText(it).getBoundsInRoot().top }
            assertEquals(tops.sorted(), tops)
            onNode(stateIs("Cuaderno de todos tus terrenos", "Abierta")).assertHeightIsAtLeast(48.dp)
            onNode(stateIs("Cuadernos por terreno", "Abierta")).assertHeightIsAtLeast(48.dp)
            onNodeWithText("El Llano").assertExists()
        }

    @Test
    fun tappingAHeaderTogglesOnlyThatSectionAndTheStateIsAnnounced() =
        runDesktopComposeUiTest(width = 400, height = 1400) {
            var folds by androidx.compose.runtime.mutableStateOf(CuadernoFolds())
            setContent {
                Home(
                    CuadernoHomeState(lands = listOf(llano), allLands = card, folds = folds),
                    onToggle = { folds = folds.toggled(it) },
                )
            }

            onNode(stateIs("Cuadernos por terreno", "Abierta")).assertExists()
            onNode(stateIs("Cuaderno de todos tus terrenos", "Abierta")).assertExists()
            onNodeWithText("El Llano").assertExists()

            onNodeWithText("Cuadernos por terreno").performClick()
            onNode(stateIs("Cuadernos por terreno", "Cerrada")).assertExists()
            onNode(stateIs("Cuaderno de todos tus terrenos", "Abierta")).assertExists()
            onNodeWithText("El Llano").assertDoesNotExist()

            onNodeWithText("Cuaderno de todos tus terrenos").performClick()
            onNode(stateIs("Cuaderno de todos tus terrenos", "Cerrada")).assertExists()
            onNodeWithText("Ver el desglose por terreno").assertDoesNotExist()
            // The selector and scope line stay visible while the section is folded.
            onNodeWithText("Campaña 2026/2027").assertExists()
        }

    @Test
    fun aWideWindowNeverFoldsAndDrawsPlainHeadings() =
        runDesktopComposeUiTest(width = 1000, height = 1400) {
            setContent {
                Home(
                    CuadernoHomeState(
                        lands = listOf(llano),
                        allLands = card,
                        folds = CuadernoFolds(allLandsOpen = false, perLandOpen = false),
                    ),
                )
            }

            onNodeWithText("Ver el desglose por terreno").assertExists()
            onNodeWithText("El Llano").assertExists()
            onNodeWithText("Cuadernos por terreno").assertHasNoClickAction()
            onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription))
                .assertDoesNotExist()
        }

    @Test
    fun aKnownLandFocusOpensTheClosedPerLandSectionOnTheFirstFrame() =
        runDesktopComposeUiTest(width = 400, height = 1400) {
            setContent {
                Home(
                    CuadernoHomeState(
                        lands = listOf(llano),
                        allLands = card,
                        focusLandId = "land-1",
                        folds = CuadernoFolds(perLandOpen = false),
                    ),
                )
            }
            onNodeWithText("El Llano").assertExists()
        }

    @Test
    fun anUnreadableCuadernoHidesTheSelectorAndKeepsThePerLandSectionReachable() =
        runDesktopComposeUiTest(width = 400, height = 1400) {
            setContent { Home(CuadernoHomeState(lands = listOf(llano), cuadernoUnreadable = true)) }

            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("Reintentar").assertExists()
            onAllNodesWithText("Campaña", substring = true).assertCountEquals(0)
            onAllNodesWithText("Sin datos", substring = true).assertCountEquals(0)
            onNodeWithText("Cuaderno de todos tus terrenos").assertDoesNotExist()
            onNodeWithText("Cuadernos por terreno").assertExists()
        }

    @Test
    fun aFailedLandReadShowsItsFailureInsideTheOpenedPerLandSection() =
        runDesktopComposeUiTest(width = 1000, height = 1400) {
            setContent { Home(CuadernoHomeState(landsFailed = true, allLands = null)) }

            onNodeWithText("Cuaderno de todos tus terrenos").assertDoesNotExist()
            onAllNodesWithText("Reintentar").assertCountEquals(1)
        }
}
