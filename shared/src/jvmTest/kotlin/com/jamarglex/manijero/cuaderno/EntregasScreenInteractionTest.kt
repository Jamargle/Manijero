package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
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
import com.jamarglex.manijero.cuaderno.ui.EntregaFormScreen
import com.jamarglex.manijero.cuaderno.ui.EntregasListScreen
import com.jamarglex.manijero.cuaderno.ui.IngresoFormScreen
import com.jamarglex.manijero.cuaderno.ui.IngresosListScreen
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The entrega and money journeys on the real screens: the land card opens each list, a pending
 * prueba is stored and completed in one tap, a refused origin or weight is named, money is its own
 * record, and removing asks inside the named row first.
 */
@OptIn(ExperimentalTestApi::class)
class EntregasScreenInteractionTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val clock = CuadernoClock { today }

    private fun entregasHarness(controller: EntregasController): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            val form = controller.formState
            if (form == null) {
                EntregasListScreen(state = controller.listState, onAction = controller::onAction)
            } else {
                EntregaFormScreen(
                    state = form,
                    onAction = controller::onFormAction,
                    onSave = { controller.onFormAction(EntregaFormAction.Save) },
                    onCancel = { controller.cancelForm() },
                )
            }
        }
    }

    private fun ingresosHarness(controller: IngresosController): @Composable () -> Unit = {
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

    private fun entregasController(repository: CuadernoRepository): EntregasController =
        EntregasController(
            repository = repository,
            clock = clock,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

    private fun ingresosController(repository: CuadernoRepository): IngresosController =
        IngresosController(
            repository = repository,
            clock = clock,
            scope = CoroutineScope(Dispatchers.Unconfined),
        )

    private fun seededRepository(): CuadernoRepository {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft())
        return repository
    }

    private fun ComposeUiTest.fillRecordDate() {
        onAllNodesWithText("Día")[0].performScrollTo().performTextReplacement("3")
        onAllNodesWithText("Mes")[0].performTextReplacement("12")
        onAllNodesWithText("Año")[0].performTextReplacement("2026")
    }

    @Test
    fun theLandCardOpensTheDeliveryListAndTheUpArrowReturnsToTheLands() =
        runDesktopComposeUiTest(width = 900, height = 1500) {
            val directory = Files.createTempDirectory("manijero-entregas-route")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Cuadernos por terreno").performClick()
                onNodeWithContentDescription("Aceituna entregada de El Llano")
                    .assertHeightIsAtLeast(48.dp)
                    .performClick()

                onNodeWithText("Todavía no hay entregas en la campaña 2026/2027.").assertExists()
                onNodeWithText("Has entregado", substring = true).assertDoesNotExist()
                onNodeWithText("Apuntar una entrega").assertExists()

                onNodeWithContentDescription("Volver").performClick()

                onNodeWithContentDescription("Dinero recibido de El Llano")
                    .assertHeightIsAtLeast(48.dp)
                    .performClick()

                onNodeWithText("No se calcula solo: apunta lo que te hayan pagado.").assertExists()
                onNodeWithText("Todavía no hay dinero apuntado en la campaña 2026/2027.")
                    .assertExists()
                onNodeWithContentDescription("Volver").performClick()
                onNodeWithContentDescription("Aceituna entregada de El Llano").assertExists()
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun aPendingPruebaIsStoredAsPendingAndItsLitresReadSinDatos() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val repository = seededRepository()
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Apuntar una entrega").performClick()
            fillRecordDate()
            onNodeWithContentDescription("Vuelo · Cogida del árbol").performScrollTo().performClick()
            onNodeWithText("Kilos").performScrollTo().performTextReplacement("1234,5")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Entrega guardada.").assertExists()
            onNodeWithText("3/12/2026 · Vuelo · 1 234,5 kg · Prueba pendiente").assertExists()
            onNodeWithText("Sin datos").assertExists()
            onNodeWithText("Has entregado 1 234,5 kg.").assertExists()
            onNodeWithText("De aceite", substring = true).assertDoesNotExist()
            onNodeWithText("Completar la prueba").assertExists()
            assertNull(repository.snapshot().entregas.single().rendimientoTenths)
        }

    @Test
    fun aNewDeliveryOpensOnTodayAndVueloSoOnlyTheKilosAreTyped() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val repository = seededRepository()
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Apuntar una entrega").performClick()
            val form = checkNotNull(controller.formState)
            assertEquals(Triple("29", "11", "2026"), Triple(form.day, form.month, form.year))
            assertEquals(EntregaOrigin.VUELO, form.origin)
            onNodeWithText("Kilos").performScrollTo().performTextReplacement("500")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Entrega guardada.").assertExists()
            val saved = repository.snapshot().entregas.single()
            assertEquals(CuadernoDate(2026, 11, 29), saved.date)
            assertEquals(EntregaOrigin.VUELO, saved.origin)
        }

    @Test
    fun aKnownPruebaPreviewsItsLitresBeforeSavingAndKeepsThem() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val repository = seededRepository()
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Apuntar una entrega").performClick()
            fillRecordDate()
            onNodeWithContentDescription("Vuelo · Cogida del árbol").performScrollTo().performClick()
            onNodeWithText("Kilos").performScrollTo().performTextReplacement("1234,5")
            onNodeWithText("Prueba (de 0 a 100)").performScrollTo().performTextReplacement("21,5")

            onNodeWithText("Litros de aceite: 265,4 l").assertExists()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("3/12/2026 · Vuelo · 1 234,5 kg · Prueba 21,5 %").assertExists()
            onNodeWithText("265,4 l").assertExists()
            onNodeWithText("De aceite: 265,4 l.").assertExists()
            onNodeWithText("Completar la prueba").assertDoesNotExist()
        }

    @Test
    fun aMissingWeightIsNamedAndNothingIsWrittenWhileTheOriginStaysOnVuelo() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val repository = seededRepository()
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Apuntar una entrega").performClick()
            fillRecordDate()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("Elige si es del vuelo o del suelo.").assertDoesNotExist()
            onNodeWithText("Falta el peso en kilos.").assertExists()
            assertEquals(EntregaOrigin.VUELO, controller.formState?.origin)
            assertEquals("3", controller.formState?.day)
            assertTrue(repository.snapshot().entregas.isEmpty(), "a refused save writes nothing")
        }

    @Test
    fun aPruebaOfZeroIsAcceptedAndReadsZeroLitres() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val repository = seededRepository()
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Apuntar una entrega").performClick()
            fillRecordDate()
            onNodeWithContentDescription("Suelo · Cogida del suelo").performScrollTo().performClick()
            onNodeWithText("Kilos").performScrollTo().performTextReplacement("100")
            onNodeWithText("Prueba (de 0 a 100)").performScrollTo().performTextReplacement("0")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("3/12/2026 · Suelo · 100 kg · Prueba 0,0 %").assertExists()
            onNodeWithText("0,0 l").assertExists()
        }

    @Test
    fun theCardCompletesTheOldestPendingPruebaInOneTap() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            val repository = seededRepository()
            val campaignId = repository.campaignId()
            repository.createEntrega(
                EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 9), "2000", EntregaOrigin.SUELO),
            )
            repository.createEntrega(
                EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 3), "1000", EntregaOrigin.VUELO),
            )
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("De aceite", substring = true).assertDoesNotExist()
            onNodeWithText("Completar la prueba").performClick()
            onNodeWithText("Prueba (de 0 a 100)").performScrollTo().performTextReplacement("20")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Entrega cambiada.").assertExists()
            onNodeWithText("De aceite: 200,0 l. Falta 1 prueba.").assertExists()
            onNodeWithText("Completar la prueba").assertExists()

            onNodeWithText("Poner la prueba").performClick()
            onNodeWithText("Prueba (de 0 a 100)").performScrollTo().performTextReplacement("21,5")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("De aceite: 630,0 l.").assertExists()
            onNodeWithText("Completar la prueba").assertDoesNotExist()
        }

    @Test
    fun theCardActionOpensThePendingEntregaFormFromTheRealApp() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val directory = Files.createTempDirectory("manijero-entregas-pending-route")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                val land = lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                cuaderno.createCampaign(marchDraft("2026/2027"))
                cuaderno.createEntrega(
                    EntregaDraft(
                        campaignId = cuaderno.campaignId(),
                        landId = land.id,
                        date = CuadernoDate(2026, 12, 3),
                        weightKilos = "1000",
                        origin = EntregaOrigin.VUELO,
                    ),
                )
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Cuadernos por terreno").performClick()
                onNodeWithContentDescription("Aceituna entregada de El Llano")
                    .assertHeightIsAtLeast(48.dp)
                    .performClick()
                onNodeWithText("Completar la prueba").assertExists()
                onNodeWithText("Completar la prueba").performClick()

                // The card action must leave the list route like the row's `Poner la prueba` does.
                onNodeWithText("Cambiar la entrega").assertExists()
                onNodeWithText("Prueba (de 0 a 100)").assertExists()
                onNodeWithText("1000").assertExists()
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun theTotalNamesTwoMissingPruebasAndThenOne() =
        runDesktopComposeUiTest(width = 900, height = 1900) {
            val repository = seededRepository()
            val campaignId = repository.campaignId()
            repository.createEntrega(
                EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 9), "2000", EntregaOrigin.SUELO),
            )
            repository.createEntrega(
                EntregaDraft(campaignId, "land-1", CuadernoDate(2026, 12, 5), "500", EntregaOrigin.SUELO),
            )
            repository.createEntrega(
                EntregaDraft(
                    campaignId, "land-1", CuadernoDate(2026, 12, 3), "1000", EntregaOrigin.VUELO,
                    rendimiento = "21,5",
                ),
            )
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("De aceite: 215,0 l. Faltan 2 pruebas.").assertExists()
            onNodeWithText("De aceite: 215,0 l.").assertDoesNotExist()
            onNodeWithText("Falta 1 prueba", substring = true).assertDoesNotExist()

            onNodeWithText("Completar la prueba").performClick()
            onNodeWithText("Prueba (de 0 a 100)").performScrollTo().performTextReplacement("20")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("De aceite: 315,0 l. Falta 1 prueba.").assertExists()
            onNodeWithText("De aceite: 315,0 l.").assertDoesNotExist()
            onNodeWithText("Faltan 2 pruebas", substring = true).assertDoesNotExist()
        }

    @Test
    fun aLandWithDeliveriesAndNoMoneyReadsSinDatosAndNeverADerivedFigure() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            repository.createEntrega(
                entregaDraft(repository.campaignId(), weightKilos = "1000", rendimiento = "21,5"),
            )
            val controller = ingresosController(repository)
            controller.open("land-1", "El Llano")
            setContent(ingresosHarness(controller))

            // The money side has no record of its own, so its total stays `Sin datos` (`null`) and is
            // never filled in from the delivery's kilos or litres.
            assertNull(controller.listState.ingresosCents, "a delivery never fills the money total")
            assertNull(
                landTotals(repository.snapshot(), repository.campaignId(), "land-1").ingresosCents,
                "the land's money total stays Sin datos beside a known delivery",
            )
            onNodeWithText("Todavía no hay dinero apuntado en la campaña 2026/2027.").assertExists()
            onAllNodesWithText("€", substring = true).assertCountEquals(0)
            onNodeWithText("215,0", substring = true).assertDoesNotExist()
        }

    @Test
    fun removingAnEntregaAsksInsideItsRowAndOnlyTheConfirmationWrites() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val repository = seededRepository()
            repository.createEntrega(entregaDraft(repository.campaignId(), weightKilos = "1000"))
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Quitar").performClick()
            onNodeWithText("¿Quitar esta entrega?").assertExists()
            onNodeWithText("Se borrará de este móvil y no se puede deshacer.").assertExists()
            onNodeWithText("No, dejarlo").performClick()
            assertEquals(1, repository.snapshot().entregas.size)

            onNodeWithText("Quitar").performClick()
            onNodeWithText("Sí, quitar").performClick()

            onNodeWithText("Entrega quitada.").assertExists()
            onNodeWithText("Prueba pendiente").assertDoesNotExist()
            assertTrue(repository.snapshot().entregas.isEmpty())
        }

    @Test
    fun aRefusedDeleteNamesTheFailureInsideTheConfirmation() =
        runDesktopComposeUiTest(width = 900, height = 1700) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft("2026/2027"))
            repository.createEntrega(entregaDraft(repository.campaignId()))
            val controller = entregasController(repository)
            controller.open("land-1", "El Llano")
            setContent(entregasHarness(controller))

            onNodeWithText("Quitar").performClick()
            onNodeWithText("¿Quitar esta entrega?").assertExists()
            storage.refusePrimaryWrite = true
            onNodeWithText("Sí, quitar").performClick()

            onNodeWithText("No se ha podido quitar. Inténtalo otra vez.").assertExists()
            onNodeWithText("¿Quitar esta entrega?").assertExists()
            onNodeWithText("3/12/2026 · Vuelo · 1 234,5 kg · Prueba pendiente").assertExists()
            assertEquals(1, repository.snapshot().entregas.size)
        }

    @Test
    fun moneyReadsItsTotalAndStaysSeparateFromDeliveries() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            val campaignId = repository.campaignId()
            repository.createIngreso(ingresoDraft(campaignId, amount = "500,00"))
            repository.createIngreso(
                IngresoDraft(campaignId, "land-1", CuadernoDate(2027, 2, 3), "venta_aceituna", "1200,00"),
            )
            repository.createEntrega(entregaDraft(campaignId, rendimiento = "21,5"))
            val entregasBefore = repository.snapshot().entregas
            val controller = ingresosController(repository)
            controller.open("land-1", "El Llano")
            setContent(ingresosHarness(controller))

            onNodeWithText("Dinero recibido: 1 700,00 €").assertExists()
            onNodeWithText("2 apuntes").assertExists()
            onNodeWithText("No se calcula solo: apunta lo que te hayan pagado.").assertExists()

            onNodeWithText("Apuntar dinero recibido").performClick()
            fillRecordDate()
            onNodeWithText("Importe").performScrollTo().performTextReplacement("300")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Dinero apuntado.").assertExists()
            onNodeWithText("Dinero recibido: 2 000,00 €").assertExists()
            assertEquals(3, repository.snapshot().ingresos.size)
            assertEquals(entregasBefore, repository.snapshot().entregas, "money never changes a delivery")
        }

    @Test
    fun aBlankAmountIsNamedAndNothingIsWritten() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            val controller = ingresosController(repository)
            controller.open("land-1", "El Llano")
            setContent(ingresosHarness(controller))

            onNodeWithText("Apuntar dinero recibido").performClick()
            fillRecordDate()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Revisa los datos marcados.").assertExists()
            onNodeWithText("Falta el importe.").assertExists()
            assertTrue(repository.snapshot().ingresos.isEmpty(), "a refused save writes nothing")
        }

    @Test
    fun removingMoneyAsksWithItsOwnQuestion() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = seededRepository()
            repository.createIngreso(ingresoDraft(repository.campaignId(), amount = "500,00"))
            val controller = ingresosController(repository)
            controller.open("land-1", "El Llano")
            setContent(ingresosHarness(controller))

            onNodeWithText("Quitar").performClick()
            onNodeWithText("¿Quitar este dinero recibido?").assertExists()
            onNodeWithText("Sí, quitar").performClick()

            onNodeWithText("Dinero quitado.").assertExists()
            assertTrue(repository.snapshot().ingresos.isEmpty())
        }

    @Test
    fun anUnreadableStoreSaysItCannotOpenTheMoneyList() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            storage.refuseMarkerReadAfter = 0
            val controller = ingresosController(repository)
            controller.open("land-1", "El Llano")
            setContent(ingresosHarness(controller))

            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("Reintentar").assertExists()
            onNodeWithText("Dinero recibido", substring = true).assertDoesNotExist()

            storage.refuseMarkerReadAfter = null
            onNodeWithText("Reintentar").performClick()

            onNodeWithText("Todavía no hay dinero apuntado en la campaña 2026/2027.").assertExists()
        }
}
