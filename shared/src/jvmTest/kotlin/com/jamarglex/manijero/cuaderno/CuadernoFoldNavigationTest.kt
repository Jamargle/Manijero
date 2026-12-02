package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.App
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import java.nio.file.Files
import kotlin.test.Test

/** The Cuaderno folds live in the app for the session: they survive a record screen and a tab trip. */
@OptIn(ExperimentalTestApi::class)
class CuadernoFoldNavigationTest {
    private val clock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    private fun stateIs(text: String, state: String) =
        hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    @Test
    fun theChosenFoldsSurviveARecordScreenAndATabRoundTrip() =
        runDesktopComposeUiTest(width = 600, height = 1400) {
            val directory = Files.createTempDirectory("manijero-fold-nav")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNode(stateIs("Cuadernos por terreno", "Abierta")).assertExists()
                onNode(stateIs("Cuaderno de todos tus terrenos", "Abierta")).assertExists()
                onNodeWithText("Cuadernos por terreno").performClick()
                onNode(stateIs("Cuadernos por terreno", "Cerrada")).assertExists()
                onNodeWithText("Cuadernos por terreno").performClick()

                onNodeWithContentDescription("Gastos de El Llano").performClick()
                onNodeWithContentDescription("Volver").performClick()
                onNode(stateIs("Cuadernos por terreno", "Abierta")).assertExists()

                onNodeWithText("Cuaderno de todos tus terrenos").performClick()
                onNodeWithText("Ajustes").performClick()
                onNodeWithText("Cuaderno").performClick()
                onNode(stateIs("Cuaderno de todos tus terrenos", "Cerrada")).assertExists()
                onNode(stateIs("Cuadernos por terreno", "Abierta")).assertExists()
            } finally {
                directory.toFile().deleteRecursively()
            }
        }
}
