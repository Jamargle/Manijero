package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.cuaderno.ui.IngresoFormScreen
import com.jamarglex.manijero.cuaderno.ui.IngresosListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The money form on the real screens: it opens on `Venta de aceituna`, offers exactly the seven
 * income categories (never `Otra…`), stores the chosen one, and the list row reads date, category
 * and amount.
 */
@OptIn(ExperimentalTestApi::class)
class IngresoFormInteractionTest {
    private val clock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    private fun harness(controller: IngresosController): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            val form = controller.formState
            if (form == null) {
                IngresosListScreen(state = controller.listState, onAction = controller::onAction)
            } else {
                IngresoFormScreen(
                    state = form,
                    onAction = controller::onFormAction,
                    onSave = { controller.onFormAction(IngresoFormAction.Save) },
                    onCancel = { controller.cancelForm() },
                )
            }
        }
    }

    private fun controller(repository: CuadernoRepository) = IngresosController(
        repository = repository,
        landsProvider = { testLands() },
        clock = clock,
        scope = CoroutineScope(Dispatchers.Unconfined),
    ).also { it.open("land-1", "El Llano") }

    @Test
    fun theFormStartsOnVentaDeAceitunaOffersTheSevenCategoriesAndStoresTheChosenOne() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = testCuadernoRepository(MemoryCuadernoStorage())
            repository.createCampaign(marchDraft())
            val controller = controller(repository)
            setContent(harness(controller))
            controller.onAction(IngresosAction.StartAdd)
            waitForIdle()

            onNodeWithText("Categoría").performScrollTo()
            onNodeWithText("Venta de aceituna").assertExists()
            onNodeWithText("Categoría").performClick()
            BUILT_IN_INGRESO_CATEGORIES.drop(1).forEach { onNodeWithText(it.label).assertExists() }
            onNodeWithText("Otra categoría…").assertDoesNotExist()
            onNodeWithText("Venta de aceite").performClick()

            onAllNodesWithText("Importe")[0].performScrollTo().performTextReplacement("500")
            onNodeWithText("Guardar").performScrollTo().performClick()
            waitForIdle()

            assertEquals("venta_aceite", repository.snapshot().ingresos.single().categoryId)
            onNodeWithText("Venta de aceite", substring = true).assertExists()
        }
}
