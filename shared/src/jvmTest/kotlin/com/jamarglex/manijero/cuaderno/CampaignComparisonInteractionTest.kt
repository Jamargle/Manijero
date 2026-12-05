package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.cuaderno.ui.ResumenScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The comparison as a person meets it on a land's `Resumen`: selector, figures, rows and sentence. */
@OptIn(ExperimentalTestApi::class)
class CampaignComparisonInteractionTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val current = Campaña("c-now", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
    private val earlier = Campaña("c-before", "2025/2026", CuadernoDate(2025, 3, 1), CuadernoDate(2026, 2, 28))

    private val currentCategories = CategoryTotals(
        gastos = listOf(CategoryTotal("recoleccion", "Recolección", 90_000)),
        ingresos = listOf(CategoryTotal("venta_aceite", "Venta de aceite", 145_000)),
    )

    private fun comparison(
        mode: ComparisonMode = ComparisonMode.SAME_DATE,
        totals: CuadernoTotals = CuadernoTotals(gastosCents = 70_000, ingresosCents = 100_000),
        categories: CategoryTotals = CategoryTotals(
            gastos = listOf(
                CategoryTotal("recoleccion", "Recolección", 50_000),
                CategoryTotal("combustible", "Combustible", 20_000),
            ),
            ingresos = listOf(CategoryTotal("venta_aceite", "Venta de aceite", 100_000)),
        ),
    ) = CampaignComparison(
        earlierLabel = "2025/2026",
        mode = mode,
        offered = listOf(ComparisonMode.SAME_DATE, ComparisonMode.WHOLE, ComparisonMode.OFF),
        cutoff = CuadernoDate(2025, 11, 29).takeIf { mode == ComparisonMode.SAME_DATE },
        totals = if (mode == ComparisonMode.OFF) CuadernoTotals() else totals,
        categories = if (mode == ComparisonMode.OFF) CategoryTotals() else categories,
    )

    private fun state(comparison: CampaignComparison?, campaign: Campaña = current) = ProfitabilityState(
        landId = "land-1",
        landName = "El Llano",
        today = today,
        campaigns = listOf(campaign, earlier),
        selected = CampaignChoice.Stored(campaign),
        totals = CuadernoTotals(gastosCents = 90_000, ingresosCents = 145_000),
        categories = currentCategories,
        comparison = comparison,
    )

    private fun androidx.compose.ui.test.ComposeUiTest.show(
        state: ProfitabilityState,
        onAction: (ProfitabilityAction) -> Unit = {},
    ) = setContent { ManijeroTheme(darkTheme = false) { ResumenScreen(state, onAction) } }

    private fun androidx.compose.ui.test.ComposeUiTest.allTexts(): List<String> =
        onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
            .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } }

    @Test
    fun withoutAnEarlierCampaignNothingOfTheComparisonAppears() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            show(state(null))

            val texts = allTexts()
            assertTrue(texts.none { it.contains("antes") || it.startsWith("Comparar") })
            assertTrue(texts.none { it.contains("barra") })
            onNodeWithText("Gastos: 900,00 €").assertExists()
        }

    @Test
    fun sameDateShowsTheSelectorTheCutoffLineAndTheEarlierAmounts() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            show(state(comparison()))

            onNodeWithText("Comparar con 2025/2026").assertExists()
            onNodeWithText("Hasta la misma fecha").assertExists()
            onNodeWithText("Cuenta los apuntes hasta el 29/11/2025.").assertExists()
            onNodeWithText("Gastos: 900,00 € · antes 700,00 €").assertExists()
            onNodeWithText("Ingresos: 1 450,00 € · antes 1 000,00 €").assertExists()
            onNodeWithText("Rentabilidad estimada: 550,00 € · antes 300,00 €").assertExists()
            onNodeWithText("2026/2027 (barra gruesa)").assertExists()
            onNodeWithText("2025/2026 (barra fina)").assertExists()
            onNodeWithText("250,00 € más que en 2025/2026 a estas alturas").assertExists()
        }

    @Test
    fun aRowReadsLabelAmountAndEarlierAsOneNodeAndAbsentSidesSaySinDatos() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            show(state(comparison()))

            onNode(hasText("Recolección") and hasText("900,00 €") and hasText("antes 500,00 €"))
                .assertExists()
            onNode(hasText("Combustible") and hasText("Sin datos") and hasText("antes 200,00 €"))
                .assertExists()
            onNode(hasText("Venta de aceite") and hasText("1 450,00 €") and hasText("antes 1 000,00 €"))
                .assertExists()
            assertTrue(allTexts().none { it.contains("0 €") && !it.contains(",00 €") })
        }

    @Test
    fun wholeHasNoCutoffLineAndItsOwnSentence() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            show(state(comparison(mode = ComparisonMode.WHOLE)))

            assertTrue(allTexts().none { it.startsWith("Cuenta los apuntes") })
            onNodeWithText("250,00 € más que en toda la campaña 2025/2026").assertExists()
        }

    @Test
    fun offKeepsOnlyTheSelector() = runDesktopComposeUiTest(width = 900, height = 3000) {
        show(state(comparison(mode = ComparisonMode.OFF)))

        onNodeWithText("Comparar con 2025/2026").assertExists()
        onNodeWithText("No comparar").assertExists()
        val texts = allTexts()
        assertTrue(texts.none { it.contains("antes") || it.contains("barra") || it.contains("más que") })
        onNodeWithText("Gastos: 900,00 €").assertExists()
    }

    @Test
    fun theSentenceNamesLessAndEqualAndDropsTheArrowWhenEqual() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            show(state(comparison(totals = CuadernoTotals(gastosCents = 10_000, ingresosCents = 110_000))))
            onNodeWithText("450,00 € menos que en 2025/2026 a estas alturas").assertExists()
        }

    @Test
    fun anEqualEstimateSaysLoMismo() = runDesktopComposeUiTest(width = 900, height = 3000) {
        show(state(comparison(totals = CuadernoTotals(gastosCents = 20_000, ingresosCents = 75_000))))
        onNodeWithText("Lo mismo que en 2025/2026 a estas alturas").assertExists()
    }

    @Test
    fun noSentenceWhenEitherEstimateIsMissing() = runDesktopComposeUiTest(width = 900, height = 3000) {
        show(state(comparison(totals = CuadernoTotals(gastosCents = 70_000))))

        assertTrue(allTexts().none { it.contains("más que") || it.contains("menos que") || it.startsWith("Lo mismo") })
        onNodeWithText("Ingresos: 1 450,00 € · antes Sin datos").assertExists()
    }

    @Test
    fun anEndedCampaignOffersOnlyWholeAndOffAndChoosingReportsTheAction() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            val actions = mutableListOf<ProfitabilityAction>()
            val ended = current.copy(end = CuadernoDate(2026, 6, 30))
            val whole = comparison(mode = ComparisonMode.WHOLE)
                .copy(offered = listOf(ComparisonMode.WHOLE, ComparisonMode.OFF))
            show(state(whole, campaign = ended)) { actions += it }

            onNodeWithText("Campaña entera").performClick()
            assertTrue(onAllNodesWithText("Hasta la misma fecha").fetchSemanticsNodes().isEmpty())
            onNodeWithText("No comparar").performClick()

            assertEquals(listOf<ProfitabilityAction>(ProfitabilityAction.SelectComparison(ComparisonMode.OFF)), actions)
            assertFalse(actions.any { it is ProfitabilityAction.SelectCampaign })
        }

    @Test
    fun theLegendIsDecorativeSwatchesPlusText() = runDesktopComposeUiTest(width = 900, height = 3000) {
        show(state(comparison()))

        onNode(hasText("2026/2027 (barra gruesa)") and hasText("2025/2026 (barra fina)")).assertExists()
        onNodeWithText("2026/2027 (barra gruesa)").assertHasNoClickAction()
    }
}
