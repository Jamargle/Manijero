package com.jamarglex.manijero.lands

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/** Exact wording of the one summary line over `Mis terrenos`, every case of the contract. */
@OptIn(ExperimentalTestApi::class)
class LandSummaryLineTest {
    private fun land(id: String, name: String, ha: Double? = null, trees: Int? = null) = Land(
        id = id, name = name, zone = "El Llano", areaHectares = ha, treeCount = trees,
        createdAtEpochMillis = 0, updatedAtEpochMillis = 0,
    )

    private fun androidx.compose.ui.test.ComposeUiTest.show(state: LandListState) = setContent {
        ManijeroTheme(darkTheme = false) {
            LandListScreen(
                state = state,
                onAddLand = {}, onEditLand = {}, onRemoveLand = {}, onRetry = {}, onQueryChange = {},
            )
        }
    }

    private fun check(state: LandListState, expected: String) =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            show(state)
            onNodeWithText(expected).assertExists()
            onAllNodesWithText("Resumen").assertCountEquals(0)
            onAllNodesWithText("Superficie anotada").assertCountEquals(0)
            onAllNodesWithText("0 ha", substring = true).assertCountEquals(0)
        }

    private val three = listOf(
        land("a", "Los Olivos", 1.5, 85),
        land("b", "La Loma", 0.75, null),
        land("c", "El Cerro", null, 1200),
    )

    @Test
    fun mixedKnownValuesCarryTheirDenominators() = check(
        LandListState(lands = three),
        "3 terrenos · 2,25 ha anotadas (en 2 de 3) · 1 285 olivos anotados (en 2 de 3)",
    )

    @Test
    fun allKnownReadsTwoOfTwo() = check(
        LandListState(lands = listOf(land("a", "Los Olivos", 1.5, 85), land("b", "La Loma", 2.0, 10))),
        "2 terrenos · 3,5 ha anotadas (en 2 de 2) · 95 olivos anotados (en 2 de 2)",
    )

    @Test
    fun nothingKnownNeverReadsZero() = check(
        LandListState(lands = listOf(land("a", "A"), land("b", "B"), land("c", "C"))),
        "3 terrenos · superficie sin datos · olivos sin datos",
    )

    @Test
    fun oneHectareAndOneTreeUseTheSingular() = check(
        LandListState(lands = listOf(land("a", "Los Olivos", 1.0, 1))),
        "1 terreno · 1 ha anotada (en 1 de 1) · 1 olivo anotado (en 1 de 1)",
    )

    @Test
    fun oneTreeWithoutSurface() = check(
        LandListState(lands = listOf(land("a", "Los Olivos", null, 1))),
        "1 terreno · superficie sin datos · 1 olivo anotado (en 1 de 1)",
    )

    @Test
    fun surfacesSummingToOneUseTheSingular() = check(
        LandListState(lands = listOf(land("a", "A", 0.5, 3), land("b", "B", 0.5, 4))),
        "2 terrenos · 1 ha anotada (en 2 de 2) · 7 olivos anotados (en 2 de 2)",
    )

    @Test
    fun anActiveQueryReadsXOfYAndCountsOnlyTheMatches() = check(
        LandListState(lands = three, query = "los olivos"),
        "1 de 3 terrenos · 1,5 ha anotadas (en 1 de 1) · 85 olivos anotados (en 1 de 1)",
    )

    @Test
    fun aQueryMatchingTwoOfThree() = check(
        LandListState(
            lands = listOf(land("a", "Olivar Alto", 1.5, 85), land("b", "Olivar Bajo"), land("c", "El Cerro", 3.0, 9)),
            query = "olivar",
        ),
        "2 de 3 terrenos · 1,5 ha anotadas (en 1 de 2) · 85 olivos anotados (en 1 de 2)",
    )

    @Test
    fun aQueryMatchingTheOnlyLand() = check(
        LandListState(lands = listOf(land("a", "Los Olivos")), query = "olivos"),
        "1 de 1 terreno · superficie sin datos · olivos sin datos",
    )

    @Test
    fun punctuationOnlyQueryReadsUnfiltered() = check(
        LandListState(lands = listOf(land("a", "A"), land("b", "B")), query = "!!"),
        "2 terrenos · superficie sin datos · olivos sin datos",
    )

    @Test
    fun noMatchEmptyAndFailedReadShowNoLine() {
        for (state in listOf(
            LandListState(lands = three, query = "zzzz"),
            LandListState(),
            LandListState(loadFailed = true),
        )) {
            runDesktopComposeUiTest(width = 900, height = 1600) {
                show(state)
                onAllNodesWithText(" · ", substring = true).assertCountEquals(0)
                onAllNodesWithText("ha anotad", substring = true).assertCountEquals(0)
                onAllNodesWithText("olivo", substring = true).assertCountEquals(0)
            }
        }
    }

}
