package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.App
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/** The spread option on `App` with a fixed clock: off by default, a refusal keeps values, a save spreads. */
@OptIn(ExperimentalTestApi::class)
class SpreadInteractionTest {
    private val clock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    @Test
    fun the_option_is_off_by_default_refuses_a_bad_count_and_saves_one_spread_gasto() = runDesktopComposeUiTest(width = 900, height = 3200) {
        val directory = Files.createTempDirectory("manijero-spread")
        try {
            val landRepository = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
            landRepository.create(LandDraft("El Llano", "Camino"), now = 1L)
            val cuaderno = CuadernoRepository(
                MemoryCuadernoStorage(), idGenerator = CuadernoIds()::next, landsForMigration = { landRepository.snapshot() },
            )
            cuaderno.createCampaign(marchDraft())
            setContent { App(landRepository = landRepository, cuadernoRepository = cuaderno, cuadernoClock = clock) }

            onNodeWithText("Añadir gasto").performScrollTo().performClick()
            onAllNodesWithText("¿En cuántas campañas?").assertCountEquals(0)
            onNodeWithText("Repartir en varias campañas").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            onNodeWithText("Categoría").performScrollTo().performClick()
            onNodeWithText("Recolección").performClick()
            onNodeWithText("Importe (opcional)").performScrollTo().performTextReplacement("300,00")
            onNodeWithText("¿En cuántas campañas?").performScrollTo().performTextReplacement("1")
            onNodeWithText("Guardar").performScrollTo().performClick()
            onNodeWithText("Escribe un número de 2 a 30.").assertExists()
            assertEquals(0, cuaderno.snapshot().gastos.size)

            onNodeWithText("¿En cuántas campañas?").performTextReplacement("3")
            onNodeWithText("Guardar").performScrollTo().performClick()
            waitForIdle()
            assertEquals(SpreadPlan(3), cuaderno.snapshot().gastos.single().spread)
            assertEquals(30_000L, cuaderno.snapshot().gastos.single().totalCents)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun quitar_el_final_is_a_48_dp_button_that_clears_the_ending_on_guardar() = runDesktopComposeUiTest(width = 900, height = 3200) {
        val repository = CuadernoRepository(
            MemoryCuadernoStorage(), idGenerator = CuadernoIds()::next,
            landsForMigration = { com.jamarglex.manijero.lands.LandSnapshot(active = testLands()) },
        )
        repository.createCampaign(marchDraft())
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "300,00").copy(spread = SpreadPlan(3, "2027/2028")))
        val controller = GastosController(
            repository = repository, landsProvider = { testLands() }, clock = clock,
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        )
        controller.open("land-1", "El Llano")
        setContent(
            {
                com.jamarglex.manijero.theme.ManijeroTheme(darkTheme = false) {
                    val form = controller.formState
                    if (form == null) {
                        com.jamarglex.manijero.cuaderno.ui.GastosListScreen(controller.listState, controller::onAction)
                    } else {
                        com.jamarglex.manijero.cuaderno.ui.GastoFormScreen(
                            form, controller::onFormAction, { controller.onFormAction(GastoFormAction.Save) }, { controller.cancelForm() },
                        )
                    }
                }
            },
        )
        onNodeWithText("Cambiar", useUnmergedTree = false).performClick()
        onNodeWithText("Terminado en la campaña 2027/2028.").performScrollTo().assertExists()
        onNodeWithText("Quitar el final").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
        onAllNodesWithText("Terminado en la campaña 2027/2028.").assertCountEquals(0)
        onNodeWithText("Guardar").performScrollTo().performClick()
        waitForIdle()
        assertEquals(SpreadPlan(3), repository.snapshot().gastos.single().spread)
    }
}
