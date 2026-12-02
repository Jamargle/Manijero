package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.cuaderno.ui.CuadernoCharts
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The three charts as a person meets them: headings, text-first rows, expand in place, no zero rows. */
@OptIn(ExperimentalTestApi::class)
class CuadernoChartsInteractionTest {
    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private val gastos = listOf(
        CategoryTotal("recoleccion", "Recolección", 30_000),
        CategoryTotal("fitosanitarios", "Fitosanitarios", 20_000),
        CategoryTotal("abonos", "Abonos", 15_000),
        CategoryTotal("riegos", "Riegos", 10_000),
        CategoryTotal("c-gestor", "Gestor del olivar", 8_000),
        CategoryTotal("poda", "Poda", 4_000),
        CategoryTotal("seguros", "Seguros", 3_000),
    )
    private val ingresos = listOf(
        CategoryTotal("venta_aceite", "Venta de aceite", 120_000),
        CategoryTotal("subvenciones_ayudas", "Subvenciones y ayudas", 25_000),
    )

    @Test
    fun threeHeadingsInOrderAndRowsReadLabelThenAmount() = runDesktopComposeUiTest(width = 900, height = 2000) {
        setContent {
            ManijeroTheme(darkTheme = false) {
                ManijeroScreen {
                    CuadernoCharts(
                        totals = CuadernoTotals(gastosCents = 90_000, ingresosCents = 145_000),
                        categories = CategoryTotals(gastos, ingresos),
                        resetKey = "c1",
                    )
                }
            }
        }

        val headings = onAllNodes(heading).fetchSemanticsNodes().map {
            it.config.getOrNull(SemanticsProperties.Text)?.joinToString { text -> text.text }
        }
        assertEquals(listOf("Gastos e ingresos", "Gastos por categoría", "Ingresos por categoría"), headings)
        onNode(hasText("Recolección") and hasText("300,00 €")).assertExists()
        onNode(hasText("Ingresos") and hasText("1 450,00 €")).assertExists()
        onNode(hasText("Gastos") and hasText("900,00 €")).assertExists()
    }

    @Test
    fun moreThanFiveFoldsIntoOthersAndExpandsAndCollapsesInPlace() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ManijeroScreen {
                        CuadernoCharts(
                            totals = CuadernoTotals(gastosCents = 90_000, ingresosCents = 145_000),
                            categories = CategoryTotals(gastos, ingresos),
                            resetKey = "c1",
                        )
                    }
                }
            }

            onNodeWithText("Otras categorías (2)").assertExists()
            onNode(hasText("Otras categorías (2)") and hasText("70,00 €")).assertExists()
            onAllNodesWithText("Seguros").assertCountEquals(0)
            onNodeWithText("Ver todas las categorías").performScrollTo().performClick()

            onNodeWithText("Seguros").assertExists()
            onAllNodesWithText("Otras categorías (2)", substring = true).assertCountEquals(0)
            onNodeWithText("Ver menos categorías").performScrollTo().performClick()
            onNodeWithText("Otras categorías (2)").assertExists()
            onNodeWithText("Ver todas las categorías").assertExists()
        }

    @Test
    fun aCampaignChangeCollapsesAnExpandedList() = runDesktopComposeUiTest(width = 900, height = 2000) {
        var key by mutableStateOf("c1")
        setContent {
            ManijeroTheme(darkTheme = false) {
                ManijeroScreen {
                    CuadernoCharts(
                        totals = CuadernoTotals(gastosCents = 90_000),
                        categories = CategoryTotals(gastos),
                        resetKey = key,
                    )
                }
            }
        }
        onNodeWithText("Ver todas las categorías").performScrollTo().performClick()
        onNodeWithText("Ver menos categorías").assertExists()

        key = "c2"
        waitForIdle()

        onNodeWithText("Ver todas las categorías").assertExists()
        onNodeWithText("Otras categorías (2)").assertExists()
    }

    @Test
    fun anAbsentSideAndAnEmptyCampaignReadSinDatosAndNeverZero() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            var onlyGastos by mutableStateOf(true)
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ManijeroScreen {
                        if (onlyGastos) {
                            CuadernoCharts(
                                totals = CuadernoTotals(gastosCents = 15_000),
                                categories = CategoryTotals(gastos = listOf(gastos[2])),
                                resetKey = "c1",
                            )
                        } else {
                            CuadernoCharts(CuadernoTotals(), CategoryTotals(), resetKey = null)
                        }
                    }
                }
            }

            onAllNodesWithText("Sin datos").assertCountEquals(1)
            onNodeWithText("Abonos", substring = true).assertExists()
            onAllNodesWithText("0,00 €", useUnmergedTree = true).assertCountEquals(0)
            onAllNodesWithText("Ingresos", substring = true).assertCountEquals(1)

            onlyGastos = false
            waitForIdle()

            onAllNodesWithText("Sin datos").assertCountEquals(3)
            onAllNodesWithText("0 €", useUnmergedTree = true).assertCountEquals(0)
            onAllNodesWithText("0,00 €", useUnmergedTree = true).assertCountEquals(0)
        }

    @Test
    fun withLargeTextTheAmountIsNeverEllipsizedAndTheButtonKeeps48dp() =
        runDesktopComposeUiTest(width = 360, height = 4800) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                    ManijeroTheme(darkTheme = false) {
                        ManijeroScreen {
                            CuadernoCharts(
                                totals = CuadernoTotals(gastosCents = 90_000, ingresosCents = 145_000),
                                categories = CategoryTotals(gastos, ingresos),
                                resetKey = "c1",
                            )
                        }
                    }
                }
            }

            var checked = 0
            val withLayout = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
            for (node in onAllNodes(withLayout, useUnmergedTree = true).fetchSemanticsNodes()) {
                val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()
                if (text.matches(Regex("""[\d ]+,\d\d €"""))) {
                    checked++
                    assertTrue(
                        results.first().getLineRight(0) <= results.first().size.width + 0.5f,
                        "amount $text is clipped",
                    )
                    assertFalse(results.first().lineCount > 1, "amount $text wraps")
                }
            }
            assertTrue(checked > 0, "no amount was inspected")
            onNodeWithText("Ver todas las categorías").performScrollTo().assertHeightIsAtLeast(48.dp)
        }
}
