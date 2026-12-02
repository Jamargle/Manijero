package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The gasto journeys on the real screens: the land card opens one land's list, the form stores a
 * direct amount, a partly typed product row is explained without losing anything, a blank row does
 * not stop the save, jornales show their own total, and removing a row asks inside that row first.
 */
@OptIn(ExperimentalTestApi::class)
class GastosScreenInteractionTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val clock = CuadernoClock { today }

    private fun harness(controller: GastosController): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            val form = controller.formState
            if (form == null) {
                GastosListScreen(state = controller.listState, onAction = controller::onAction)
            } else {
                GastoFormScreen(
                    state = form,
                    onAction = controller::onFormAction,
                    onSave = { controller.onFormAction(GastoFormAction.Save) },
                    onCancel = { controller.cancelForm() },
                )
            }
        }
    }

    private fun controller(repository: CuadernoRepository): GastosController = GastosController(
        repository = repository,
        clock = clock,
        scope = CoroutineScope(Dispatchers.Unconfined),
    )

    private fun seededRepository(): CuadernoRepository {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft())
        return repository
    }

    private fun ComposeUiTest.fillRecordDateAndCategory() {
        onAllNodesWithText("Día")[0].performScrollTo().performTextReplacement("2")
        onAllNodesWithText("Mes")[0].performTextReplacement("4")
        onAllNodesWithText("Año")[0].performTextReplacement("2026")
        onNodeWithText("Categoría").performScrollTo().performClick()
        onNodeWithText("Recolección").performClick()
    }

    @Test
    fun theLandCardOpensItsGastosListAndTheUpArrowReturnsToTheLands() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            val directory = Files.createTempDirectory("manijero-gastos-route")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Cuadernos por terreno").performClick()
                onNodeWithContentDescription("Gastos de El Llano")
                    .assertHeightIsAtLeast(48.dp)
                    .performClick()

                onNodeWithText("Todavía no hay gastos en la campaña 2026/2027.").assertExists()
                onNodeWithText("Total de gastos", substring = true).assertDoesNotExist()
                onNodeWithText("Añadir un gasto").assertExists()

                onNodeWithContentDescription("Volver").performClick()

                onNodeWithText("Apunta la aceituna entregada, el dinero recibido y los gastos de cada terreno.")
                    .assertExists()
                onNodeWithContentDescription("Gastos de El Llano").assertExists()
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun anAmountOnlyGastoIsSavedFromTheFormAndShownInTheList() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Importe (opcional)").performScrollTo().performTextReplacement("250,50")
            onNodeWithText("Importe total: 250,50 €").assertExists()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Gasto guardado.").assertExists()
            onNodeWithText("2/4/2026 · Recolección").assertExists()
            onNodeWithText("250,50 €").assertExists()
            onNodeWithText("Total de gastos: 250,50 €").assertExists()
            onNodeWithText("1 apunte").assertExists()
            assertEquals(25_050L, repository.snapshot().gastos.single().amountCents)
        }

    @Test
    fun aPartlyTypedProductRowIsExplainedAndKeepsEveryTypedValue() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Producto").performScrollTo().performTextReplacement("Aceite")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("Falta la cantidad.").assertExists()
            onNodeWithText("Falta la unidad.").assertExists()
            onNodeWithText("Falta el precio.").assertExists()
            onNodeWithText("Aceite").assertExists()
            assertTrue(repository.snapshot().gastos.isEmpty(), "a refused save writes nothing")
        }

    @Test
    fun aFormWithNoAmountNoProductAndNoJornalesIsToldWhatIsMissing() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("Apunta un importe, un producto o los jornales.").assertExists()
            assertTrue(repository.snapshot().gastos.isEmpty(), "a refused save writes nothing")
        }

    @Test
    fun aBlankSecondProductRowDoesNotStopTheSave() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Importe (opcional)").performScrollTo().performTextReplacement("8,00")
            onNodeWithText("Añadir producto").performScrollTo().performClick()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Gasto guardado.").assertExists()
            val stored = repository.snapshot().gastos.single()
            assertEquals(800L, stored.amountCents)
            assertTrue(stored.productLines.isEmpty(), "the blank row is dropped")
        }

    @Test
    fun jornalesAddTheirOwnFieldsAndTotalToTheImporte() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Jornales").performScrollTo().performClick()
            onNodeWithText("Jornales (días)").performScrollTo().performTextReplacement("3,5")
            onNodeWithText("Precio del jornal").performScrollTo().performTextReplacement("45,00")

            onNodeWithText("Total de jornales: 157,50 €").assertExists()
            onNodeWithText("Importe total: 157,50 €").assertExists()
        }

    @Test
    fun aDescriptionOfOneHundredTwentyCharactersSavesAndOneMoreIsRefusedWithTheFieldMarked() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Importe (opcional)").performScrollTo().performTextReplacement("10,00")
            onNodeWithText("Máximo 120 caracteres.").assertExists()

            val tooLong = "a".repeat(MAX_DESCRIPTION_LENGTH + 1)
            onNodeWithText("Para qué fue (opcional)")
                .performScrollTo()
                .performTextReplacement(tooLong)
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("La descripción es demasiado larga. El máximo son 120 caracteres.")
                .assertExists()
            onNodeWithText("Para qué fue (opcional)")
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
            onNodeWithText(tooLong).assertExists()
            onNodeWithText("No se ha podido guardar. Inténtalo otra vez.").assertDoesNotExist()
            assertTrue(repository.snapshot().gastos.isEmpty(), "a refused save writes nothing")

            val atLimit = "a".repeat(MAX_DESCRIPTION_LENGTH)
            onNodeWithText("Para qué fue (opcional)")
                .performScrollTo()
                .performTextReplacement(atLimit)
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Gasto guardado.").assertExists()
            assertEquals(MAX_DESCRIPTION_LENGTH, repository.snapshot().gastos.single().description?.length)
        }

    @Test
    fun anOverLongProductNameIsMarkedInsteadOfOnlyTheCaution() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Producto")
                .performScrollTo()
                .performTextReplacement("a".repeat(MAX_PRODUCT_NAME_LENGTH + 1))
            onNodeWithText("Cantidad").performScrollTo().performTextReplacement("2")
            onNodeWithText("Unidad").performScrollTo().performTextReplacement("l")
            onNodeWithText("Precio por unidad").performScrollTo().performTextReplacement("8,00")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("El nombre del producto es demasiado largo. El máximo son 60 caracteres.")
                .assertExists()
            assertTrue(repository.snapshot().gastos.isEmpty(), "a refused save writes nothing")
        }

    @Test
    fun aComponentThatRoundsToNoCentimoNamesItsPriceInsteadOfOnlyTheCaution() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Producto").performScrollTo().performTextReplacement("Aceite")
            onNodeWithText("Cantidad").performScrollTo().performTextReplacement("0,001")
            onNodeWithText("Unidad").performScrollTo().performTextReplacement("l")
            onNodeWithText("Precio por unidad").performScrollTo().performTextReplacement("0,01")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("El producto no llega a un céntimo. Sube la cantidad o el precio.")
                .assertExists()
            assertTrue(repository.snapshot().gastos.isEmpty(), "a refused save writes nothing")
        }

    @Test
    fun productsAndJornalesShowTheirExactTotalInTheList() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = seededRepository()
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Añadir un gasto").performClick()
            fillRecordDateAndCategory()
            onNodeWithText("Producto").performScrollTo().performTextReplacement("Aceite")
            onNodeWithText("Cantidad").performScrollTo().performTextReplacement("2")
            onNodeWithText("Unidad").performScrollTo().performTextReplacement("l")
            onNodeWithText("Precio por unidad").performScrollTo().performTextReplacement("8,00")

            onNodeWithText("Añadir producto").performScrollTo().performClick()
            onAllNodesWithText("Producto")[1].performScrollTo().performTextReplacement("Filtro")
            onAllNodesWithText("Cantidad")[1].performScrollTo().performTextReplacement("1")
            onAllNodesWithText("Unidad")[1].performScrollTo().performTextReplacement("ud")
            onAllNodesWithText("Precio por unidad")[1].performScrollTo().performTextReplacement("12,50")

            onNodeWithText("Jornales").performScrollTo().performClick()
            onNodeWithText("Jornales (días)").performScrollTo().performTextReplacement("3,5")
            onNodeWithText("Precio del jornal").performScrollTo().performTextReplacement("45,00")

            onNodeWithText("Importe total: 186,00 €").assertExists()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Total de gastos: 186,00 €").assertExists()
            onNodeWithText("1 apunte").assertExists()
            assertEquals(18_600L, controller.listState.totalCents)
            assertEquals(18_600L, repository.snapshot().gastos.single().totalCents)
        }

    @Test
    fun anUnreadableStoreSaysItCannotOpenInsteadOfClaimingThereAreNoCampaigns() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            storage.refuseMarkerReadAfter = 0
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("Reintentar").assertExists()
            onNodeWithText("Todavía no hay campañas.").assertDoesNotExist()
            onNodeWithText("Todavía no hay gastos", substring = true).assertDoesNotExist()

            storage.refuseMarkerReadAfter = null
            onNodeWithText("Reintentar").performClick()

            onNodeWithText("Todavía no hay gastos en la campaña 2026/2027.").assertExists()
            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertDoesNotExist()
        }

    @Test
    fun removingAsksInsideTheRowAndOnlyTheConfirmationWrites() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            repository.createGasto(gastoDraft(repository.campaignId(), amount = "25,00"))
            val controller = controller(repository)
            controller.open("land-1", "El Llano")
            setContent(harness(controller))

            onNodeWithText("Quitar").performClick()

            onNodeWithText("¿Quitar este gasto?").assertExists()
            onNodeWithText("Se borrará de este móvil y no se puede deshacer.").assertExists()
            onNodeWithText("No, dejarlo").performClick()

            onNodeWithText("¿Quitar este gasto?").assertDoesNotExist()
            assertEquals(1, repository.snapshot().gastos.size)

            onNodeWithText("Quitar").performClick()
            onNodeWithText("Sí, quitar").performClick()

            onNodeWithText("Gasto quitado.").assertExists()
            onNodeWithText("25,00 €").assertDoesNotExist()
            assertTrue(repository.snapshot().gastos.isEmpty())
        }
}
