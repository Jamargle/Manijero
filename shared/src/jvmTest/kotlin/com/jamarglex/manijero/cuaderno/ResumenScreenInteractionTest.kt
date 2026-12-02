package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.ui.ResumenScreen
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.theme.ManijeroTheme
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The read-only `Resumen` as a person reads it: the three lines in one spoken unit with the estimate
 * named, `Sin datos` for an absent side or figure, the one nudge naming what is missing, the
 * standing general-gastos line, no action at all, and the guarded read failure with its retry.
 */
@OptIn(ExperimentalTestApi::class)
class ResumenScreenInteractionTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val clock = CuadernoClock { today }
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )

    private fun state(totals: CuadernoTotals): ProfitabilityState = ProfitabilityState(
        landId = "land-1",
        landName = "El Llano",
        today = today,
        campaigns = listOf(campaign),
        selected = CampaignChoice.Stored(campaign),
        totals = totals,
    )

    @Test
    fun theThreeFiguresAreOneSpokenUnitInOrderWithTheEstimateNamed() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals(gastosCents = 90_000L, ingresosCents = 145_000L)),
                        onAction = {},
                    )
                }
            }

            onNode(
                hasText("Gastos: 900,00 €") and
                    hasText("Ingresos: 1 450,00 €") and
                    hasText("Rentabilidad estimada: 550,00 €"),
            ).assertExists()
            onNodeWithText("Es una estimación: el dinero que has ingresado menos el que has gastado.")
                .assertExists()
            onNodeWithText(
                "Los gastos generales, los que no son de un terreno, no entran aquí: cuentan solo en " +
                    "el resumen de todos tus terrenos.",
            ).assertExists()
            onNodeWithText("Campaña").assertExists()
            onNodeWithText("Aquí ves lo que has gastado y lo que has ingresado en El Llano.")
                .assertExists()
        }

    @Test
    fun aNegativeEstimateKeepsItsSign() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals(gastosCents = 200_000L, ingresosCents = 50_000L)),
                        onAction = {},
                    )
                }
            }

            onNode(hasText("Gastos: 2 000,00 €") and hasText("Rentabilidad estimada: -1 500,00 €"))
                .assertExists()
        }

    @Test
    fun anAbsentSideAndAnAbsentEstimateReadSinDatosNeverZero() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(state = state(CuadernoTotals()), onAction = {})
                }
            }

            onNode(
                hasText("Gastos: Sin datos") and
                    hasText("Ingresos: Sin datos") and
                    hasText("Rentabilidad estimada: Sin datos"),
            ).assertExists()
            onNodeWithText("Para calcularla hacen falta gastos e ingresos de esta campaña.")
                .assertExists()
            onNodeWithText("Todavía no hay apuntes de este terreno en la campaña 2026/2027.")
                .assertExists()
            onAllNodesWithText("0 €").assertCountEquals(0)
            onAllNodesWithText("0,00 €").assertCountEquals(0)
        }

    @Test
    fun onlyGastosNamesTheMissingMoneyAndLeavesTheEstimateAbsent() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(state = state(CuadernoTotals(gastosCents = 90_000L)), onAction = {})
                }
            }

            onNode(
                hasText("Gastos: 900,00 €") and
                    hasText("Ingresos: Sin datos") and
                    hasText("Rentabilidad estimada: Sin datos"),
            ).assertExists()
            onNodeWithText("Todavía no has apuntado dinero recibido de este terreno en esta campaña.")
                .assertExists()
            onNodeWithText("Para calcularla hacen falta gastos e ingresos de esta campaña.")
                .assertExists()
            onAllNodesWithText("0 €").assertCountEquals(0)
        }

    @Test
    fun onlyIngresosNamesTheMissingSpendingAndLeavesTheEstimateAbsent() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals(ingresosCents = 145_000L)),
                        onAction = {},
                    )
                }
            }

            onNode(
                hasText("Gastos: Sin datos") and
                    hasText("Ingresos: 1 450,00 €") and
                    hasText("Rentabilidad estimada: Sin datos"),
            ).assertExists()
            onNodeWithText("Todavía no has apuntado gastos de este terreno en esta campaña.")
                .assertExists()
        }

    @Test
    fun thePopulatedScreenOffersNoActionAtAll() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals(gastosCents = 90_000L, ingresosCents = 145_000L)),
                        onAction = {},
                    )
                }
            }

            onNodeWithText("Reintentar").assertDoesNotExist()
            onNodeWithText("Añadir", substring = true).assertDoesNotExist()
            onNodeWithText("Apuntar", substring = true).assertDoesNotExist()
            onNodeWithText("Cambiar").assertDoesNotExist()
            onNodeWithText("Quitar").assertDoesNotExist()
        }

    @Test
    fun anUnreadableStoreShowsOnlyTheFailureAndItsRetry() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            val actions = mutableListOf<ProfitabilityAction>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals()).copy(
                            apiState = ProfitabilityApiState.UNREADABLE,
                            campaigns = emptyList(),
                            totals = CuadernoTotals(),
                        ),
                        onAction = { actions += it },
                    )
                }
            }

            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("Campaña").assertDoesNotExist()
            onAllNodesWithText("Aquí ves", substring = true).assertCountEquals(0)
            onAllNodesWithText("Sin datos").assertCountEquals(0)
            onAllNodesWithText("Para calcularla", substring = true).assertCountEquals(0)
            onAllNodes(hasText("Gastos:", substring = true)).assertCountEquals(0)
            onNodeWithText("Gastos e ingresos").assertDoesNotExist()
            onNodeWithText("Gastos por categoría").assertDoesNotExist()
            onNodeWithText("Ingresos por categoría").assertDoesNotExist()

            onNodeWithText("Reintentar").performClick()
            assertEquals(listOf<ProfitabilityAction>(ProfitabilityAction.Retry), actions)
        }

    @Test
    fun theThreeChartsComeAfterTheNudgeAndSumToTheFigures() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals(gastosCents = 90_000L)).copy(
                            categories = CategoryTotals(
                                gastos = listOf(CategoryTotal("abonos", "Abonos", 90_000L)),
                            ),
                        ),
                        onAction = {},
                    )
                }
            }

            val nudge = onNodeWithText("Todavía no has apuntado dinero recibido", substring = true).fetchSemanticsNode().positionInRoot.y
            val charts = onNodeWithText("Gastos e ingresos").fetchSemanticsNode().positionInRoot.y
            assertTrue(nudge < charts)
            onNode(hasText("Abonos") and hasText("900,00 €")).assertExists()
            onNodeWithText("Ingresos por categoría").assertExists()
            onAllNodesWithText("Sin datos").assertCountEquals(1)
        }

    @Test
    fun theChosenCampaignTravelsFromOneLandsResumenToAnother() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val directory = Files.createTempDirectory("manijero-resumen-campaign")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                val llano = lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                val loma = lands.create(LandDraft("La Loma", "Camino del Molino"), now = 2)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                cuaderno.createCampaign(marchDraft("2026/2027"))
                val current = cuaderno.campaignId("2026/2027")
                cuaderno.createCampaign(marchDraft("2025/2026"))
                val previous = cuaderno.campaignId("2025/2026")
                cuaderno.createGasto(gastoDraft(current, landId = llano.id, amount = "900,00"))
                cuaderno.createIngreso(ingresoDraft(current, landId = llano.id, amount = "1450,00"))
                cuaderno.createGasto(gastoDraft(current, landId = loma.id, amount = "700,00"))
                cuaderno.createIngreso(ingresoDraft(current, landId = loma.id, amount = "5000,00"))
                cuaderno.createGasto(gastoDraft(previous, landId = llano.id, amount = "100,00"))
                cuaderno.createIngreso(ingresoDraft(previous, landId = llano.id, amount = "600,00"))
                cuaderno.createGasto(gastoDraft(previous, landId = loma.id, amount = "250,00"))
                cuaderno.createIngreso(ingresoDraft(previous, landId = loma.id, amount = "300,00"))
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Cuadernos por terreno").performClick()
                onNodeWithContentDescription("Resumen de El Llano").performScrollTo().performClick()
                onNodeWithText("Aquí ves lo que has gastado y lo que has ingresado en El Llano.")
                    .assertExists()
                // The earlier campaña has data, so each line also carries its `· antes …` amount.
                onNode(
                    hasText("Gastos: 900,00 €", substring = true) and
                        hasText("Ingresos: 1 450,00 €", substring = true) and
                        hasText("Rentabilidad estimada: 550,00 €", substring = true),
                ).assertExists()

                // Choosing the older campaña re-reads this land and keeps the choice in `App`.
                onNodeWithText("2026/2027").performClick()
                onNodeWithText("2025/2026").performClick()
                onNode(
                    hasText("Gastos: 100,00 €") and
                        hasText("Ingresos: 600,00 €") and
                        hasText("Rentabilidad estimada: 500,00 €"),
                ).assertExists()

                onNodeWithContentDescription("Volver").performClick()

                // Another land opens on the campaña the person was reading, never on today's.
                onNodeWithContentDescription("Resumen de La Loma").performScrollTo().performClick()
                onNodeWithText("Aquí ves lo que has gastado y lo que has ingresado en La Loma.")
                    .assertExists()
                onNodeWithText("2025/2026").assertExists()
                onNode(
                    hasText("Gastos: 250,00 €") and
                        hasText("Ingresos: 300,00 €") and
                        hasText("Rentabilidad estimada: 50,00 €"),
                ).assertExists()
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun withNoStoredCampaignTheEmptySentenceNamesNone() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ResumenScreen(
                        state = state(CuadernoTotals()).copy(campaigns = emptyList(), selected = null),
                        onAction = {},
                    )
                }
            }

            onNodeWithText("Todavía no hay campañas.").assertExists()
            onNodeWithText("Todavía no hay apuntes de este terreno.").assertExists()
            onAllNodesWithText("en la campaña", substring = true).assertCountEquals(0)
        }

    @Test
    fun theLandCardOpensItsResumenAndTheUpArrowReturnsToTheLands() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            val directory = Files.createTempDirectory("manijero-resumen-route")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                val land = lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                cuaderno.createCampaign(marchDraft())
                val campaignId = cuaderno.campaignId()
                cuaderno.createGasto(gastoDraft(campaignId, landId = land.id, amount = "900,00"))
                cuaderno.createIngreso(ingresoDraft(campaignId, landId = land.id, amount = "1450,00"))
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Cuadernos por terreno").performClick()
                onNodeWithContentDescription("Resumen de El Llano")
                    .assertHeightIsAtLeast(48.dp)
                    .performClick()

                onNodeWithText("Resumen").assertExists()
                onNode(
                    hasText("Gastos: 900,00 €") and
                        hasText("Ingresos: 1 450,00 €") and
                        hasText("Rentabilidad estimada: 550,00 €"),
                ).assertExists()

                onNodeWithContentDescription("Volver").performClick()

                onNodeWithText("Apunta la aceituna entregada, el dinero recibido y los gastos de cada terreno.")
                    .assertExists()
                onNodeWithContentDescription("Resumen de El Llano").assertExists()
            } finally {
                directory.toFile().deleteRecursively()
            }
        }
}
