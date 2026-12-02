package com.jamarglex.manijero.cuaderno

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.ui.AllLandsCard
import com.jamarglex.manijero.cuaderno.ui.AllLandsDetailScreen
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandListScreen
import com.jamarglex.manijero.lands.LandListState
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
 * The all-lands card and detail as a person reads them: the card's figures and its own 48 dp
 * button, the breakdown order with a removed land and an orphan id, the shared sections, `Sin
 * datos` instead of `0 €`, the guarded read failure, and the whole card → detail → shared-gasto →
 * back journey with the figures counting the new apunte everywhere.
 */
@OptIn(ExperimentalTestApi::class)
class AllLandsScreenInteractionTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val clock = CuadernoClock { today }
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )
    private val llano = land("land-1", "El Llano")
    private val loma = land("land-2", "La Loma")
    private val olivar = land("land-removed", "El Olivar")

    private fun card(totals: CuadernoTotals = CuadernoTotals(345_000L, 465_000L)): AllLandsCardState =
        AllLandsCardState(
            campaigns = listOf(campaign),
            today = today,
            selected = CampaignChoice.Stored(campaign),
            totals = totals,
        )

    /** Every row kind once: two active lands, a removed land, an orphan id and a gasto shared by two lands. */
    private fun snapshot(): CuadernoSnapshot = CuadernoSnapshot(
        campaigns = listOf(campaign),
        gastos = listOf(
            gasto("gasto-0", llano.id, 150_000L),
            gasto("gasto-1", loma.id, 45_000L),
            gasto("gasto-2", olivar.id, 60_000L),
            gasto("gasto-3", null, 90_000L), // shared by the two active lands: 45 000 each
        ),
        ingresos = listOf(
            ingreso("ingreso-0", llano.id, 300_000L),
            ingreso("ingreso-1", loma.id, 145_000L),
            ingreso("ingreso-2", "land-gone", 20_000L),
        ),
    )

    private fun detailState(snapshot: CuadernoSnapshot = snapshot()): AllLandsState = AllLandsState(
        today = today,
        campaigns = snapshot.campaigns,
        selected = CampaignChoice.Stored(campaign),
        totals = campaignTotals(snapshot, campaign.id),
        breakdown = campaignBreakdown(snapshot, campaign.id, listOf(llano, loma), listOf(olivar)),
    )

    private fun sharedGastos(
        rows: List<GastoRowState> = listOf(GastoRowState(gasto("gasto-3", null, 90_000L), "Seguros")),
        apiState: GastosApiState = GastosApiState.READY,
    ): GastosListState =
        GastosListState(
            shared = true,
            today = today,
            campaigns = listOf(campaign),
            selected = CampaignChoice.Stored(campaign),
            rows = rows,
            totalCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
            apiState = apiState,
        )

    private fun sharedIngresos(
        rows: List<IngresoRowState> = emptyList(),
        apiState: IngresosApiState = IngresosApiState.READY,
    ): IngresosListState =
        IngresosListState(
            shared = true,
            today = today,
            campaigns = listOf(campaign),
            selected = CampaignChoice.Stored(campaign),
            rows = rows,
            ingresosCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
            apiState = apiState,
        )

    private fun detail(
        state: AllLandsState,
        gastos: GastosListState,
        ingresos: IngresosListState = sharedIngresos(),
    ): @Composable () -> Unit = {
        ManijeroTheme(darkTheme = false) {
            AllLandsDetailScreen(
                state = state,
                sharedGastos = gastos,
                sharedIngresos = ingresos,
                onAction = {},
                onGastosAction = {},
                onIngresosAction = {},
            )
        }
    }

    @Test
    fun the_card_states_the_three_figures_and_only_its_own_button_opens() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            var opened = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsCard(state = card(), onOpen = { opened++ })
                }
            }

            // The heading, selector and scope line are the Cuaderno screen's, not the card's.
            onAllNodesWithText("Cuaderno de todos tus terrenos").assertCountEquals(0)
            onAllNodesWithText("Campaña 2026/2027").assertCountEquals(0)
            onNode(
                hasText("Gastos: 3 450,00 €") and
                    hasText("Ingresos: 4 650,00 €") and
                    hasText("Rentabilidad estimada: 1 200,00 €"),
            ).assertHasNoClickAction()

            onNodeWithText("Ver el desglose por terreno")
                .assertHeightIsAtLeast(48.dp)
                .performClick()

            assertEquals(1, opened)
        }

    @Test
    fun a_card_with_no_stored_campaign_names_no_campaign_and_keeps_its_button() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            var opened = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsCard(
                        state = AllLandsCardState(
                            campaigns = emptyList(),
                            today = today,
                            selected = null,
                            totals = CuadernoTotals(),
                        ),
                        onOpen = { opened++ },
                    )
                }
            }

            onNode(
                hasText("Gastos: Sin datos") and
                    hasText("Ingresos: Sin datos") and
                    hasText("Rentabilidad estimada: Sin datos"),
            ).assertExists()
            // A store with no campaña names none: no `Campaña …` scope and no empty sentence that
            // would promise apuntes in a campaña that does not exist.
            onAllNodesWithText("Campaña", substring = true).assertCountEquals(0)
            onAllNodesWithText("Todavía no hay apuntes", substring = true).assertCountEquals(0)

            onNodeWithText("Ver el desglose por terreno")
                .assertHeightIsAtLeast(48.dp)
                .performClick()

            assertEquals(1, opened)
        }

    @Test
    fun a_campaign_with_no_apunte_reads_sin_datos_never_zero() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsCard(state = card(CuadernoTotals()), onOpen = {})
                }
            }

            onNode(
                hasText("Gastos: Sin datos") and
                    hasText("Ingresos: Sin datos") and
                    hasText("Rentabilidad estimada: Sin datos"),
            ).assertExists()
            onNodeWithText("Todavía no hay apuntes en la campaña 2026/2027.").assertExists()
            onAllNodesWithText("0 €").assertCountEquals(0)
            onAllNodesWithText("0,00 €").assertCountEquals(0)
        }

    @Test
    fun the_detail_lists_every_land_the_removed_land_the_orphan_and_the_shared_sections() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            setContent(detail(detailState(), sharedGastos()))

            onNode(
                hasText("Gastos: 3 450,00 €") and
                    hasText("Ingresos: 4 650,00 €") and
                    hasText("Rentabilidad estimada: 1 200,00 €"),
            ).assertExists()
            onNodeWithText("Por terreno").assertExists()
            onNodeWithText(
                "Lo que es de varios terrenos se reparte entre ellos: las partes de cada terreno suman el total de todos.",
            ).assertExists()

            // The 900,00 € shared gasto gives each active land 450,00 €.
            onNode(hasText("El Llano") and hasText("Gastos: 1 950,00 €") and hasText("Ingresos: 3 000,00 €"))
                .assertExists()
            onNode(hasText("La Loma") and hasText("Gastos: 900,00 €") and hasText("Ingresos: 1 450,00 €"))
                .assertExists()
            onNode(hasText("El Olivar") and hasText("Terreno quitado") and hasText("Gastos: 600,00 €"))
                .assertExists()
            onNode(hasText("Otros terrenos") and hasText("Ingresos: 200,00 €")).assertExists()

            onNodeWithText("Gastos de varios terrenos").assertExists()
            onNodeWithText("Total de gastos de varios terrenos: 900,00 €").assertExists()
            onNodeWithText("Dinero recibido de varios terrenos").assertExists()
            onNodeWithText("Todavía no hay dinero recibido de varios terrenos en la campaña 2026/2027.").assertExists()
            // The add actions live in the top bar, never at the bottom of the detail.
            onAllNodesWithText("Añadir gasto").assertCountEquals(0)
        }

    @Test
    fun the_shared_section_asks_before_it_removes_and_only_the_confirmation_writes() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val repository = testCuadernoRepository(MemoryCuadernoStorage())
            repository.createCampaign(marchDraft("2026/2027"))
            val campaignId = repository.campaignId()
            repository.createGasto(sharedGastoDraft(campaignId, amount = "90,00"))
            val controller = GastosController(
                repository = repository,
                landsProvider = { testLands() },
                clock = clock,
                scope = CoroutineScope(Dispatchers.Unconfined),
            )
            controller.openShared()
            assertEquals(1, controller.listState.rows.size)
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsDetailScreen(
                        state = detailState(),
                        sharedGastos = controller.listState,
                        sharedIngresos = sharedIngresos(),
                        onAction = {},
                        onGastosAction = controller::onAction,
                        onIngresosAction = {},
                    )
                }
            }
            assertEquals(1, repository.snapshot().gastos.size)

            onNodeWithText("Quitar").performScrollTo().performClick()
            onNodeWithText("¿Quitar este gasto?").assertExists()
            assertEquals(1, repository.snapshot().gastos.size, "opening the question writes nothing")

            onNodeWithText("Sí, quitar").performClick()

            onNodeWithText("Gasto quitado.").assertExists()
            assertTrue(repository.snapshot().gastos.isEmpty())
        }

    @Test
    fun an_empty_campaign_names_the_empty_lines() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            val empty = CuadernoSnapshot(campaigns = listOf(campaign))
            setContent(detail(detailState(empty), sharedGastos(rows = emptyList())))

            onAllNodesWithText("Sin apuntes en esta campaña.").assertCountEquals(2)
            onNodeWithText("Todavía no hay gastos de varios terrenos en la campaña 2026/2027.").assertExists()
            onNodeWithText("Todavía no hay dinero recibido de varios terrenos en la campaña 2026/2027.").assertExists()
            onAllNodesWithText("0 €").assertCountEquals(0)
        }

    @Test
    fun an_unreadable_store_shows_only_the_failure_and_its_retry() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            val actions = mutableListOf<AllLandsAction>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsDetailScreen(
                        state = AllLandsState(today = today, apiState = AllLandsApiState.UNREADABLE),
                        sharedGastos = sharedGastos(rows = emptyList()),
                        sharedIngresos = sharedIngresos(),
                        onAction = { actions += it },
                        onGastosAction = {},
                        onIngresosAction = {},
                    )
                }
            }

            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("Campaña").assertDoesNotExist()
            onNodeWithText("Por terreno").assertDoesNotExist()
            onNodeWithText("Gastos de varios terrenos").assertDoesNotExist()
            onAllNodesWithText("Sin datos").assertCountEquals(0)
            onNodeWithText("Gastos e ingresos").assertDoesNotExist()
            onNodeWithText("Gastos por categoría").assertDoesNotExist()
            onNodeWithText("Ingresos por categoría").assertDoesNotExist()

            onNodeWithText("Reintentar").performClick()

            assertEquals(listOf<AllLandsAction>(AllLandsAction.Retry), actions)
        }

    @Test
    fun the_three_charts_sit_between_the_figures_and_the_breakdown() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsDetailScreen(
                        state = AllLandsState(
                            today = today,
                            campaigns = listOf(campaign),
                            selected = CampaignChoice.Stored(campaign),
                            totals = CuadernoTotals(345_000L, 465_000L),
                        ),
                        sharedGastos = sharedGastos(rows = emptyList()),
                        sharedIngresos = sharedIngresos(),
                        onAction = {},
                        onGastosAction = {},
                        onIngresosAction = {},
                    )
                }
            }

            val figures = onNode(hasText("Gastos: 3 450,00 €", substring = true)).fetchSemanticsNode().positionInRoot.y
            val charts = onNodeWithText("Gastos e ingresos").fetchSemanticsNode().positionInRoot.y
            val ingresos = onNodeWithText("Ingresos por categoría").fetchSemanticsNode().positionInRoot.y
            val breakdown = onNodeWithText("Por terreno").fetchSemanticsNode().positionInRoot.y
            assertTrue(figures < charts && charts < ingresos && ingresos < breakdown)
        }

    @Test
    fun the_shared_gastos_section_reports_its_own_failed_read_and_retries() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val generalActions = mutableListOf<GastosAction>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsDetailScreen(
                        state = detailState(),
                        sharedGastos = sharedGastos(
                            rows = emptyList(),
                            apiState = GastosApiState.UNREADABLE,
                        ),
                        sharedIngresos = sharedIngresos(),
                        onAction = {},
                        onGastosAction = { generalActions += it },
                        onIngresosAction = {},
                    )
                }
            }

            // The all-lands picture was read, so it still renders; only the general list failed and
            // claims no empty campaña, no total and no action it could not offer.
            onNodeWithText("Gastos de varios terrenos").assertExists()
            onNodeWithText("Por terreno").assertExists()
            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.")
                .performScrollTo()
                .assertExists()
            onAllNodesWithText("Todavía no hay gastos de varios terrenos", substring = true).assertCountEquals(0)
            onAllNodesWithText("Total de gastos de varios terrenos", substring = true).assertCountEquals(0)

            onNodeWithText("Reintentar").performClick()

            assertEquals(listOf<GastosAction>(GastosAction.Retry), generalActions)
        }

    @Test
    fun the_card_opens_the_detail_and_a_saved_shared_gasto_counts_everywhere() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            val directory = Files.createTempDirectory("manijero-all-lands")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                val first = lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                lands.create(LandDraft("La Loma", "Linde del arroyo"), now = 2)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                cuaderno.createCampaign(marchDraft())
                val campaignId = cuaderno.campaignId()
                cuaderno.createGasto(gastoDraft(campaignId, landId = first.id, amount = "900,00"))
                cuaderno.createGasto(sharedGastoDraft(campaignId, amount = "100,00"))
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Cuaderno de todos tus terrenos").assertExists()
                onNode(
                    hasText("Gastos: 1 000,00 €") and
                        hasText("Ingresos: Sin datos") and
                        hasText("Rentabilidad estimada: Sin datos"),
                ).assertExists()

                onNodeWithText("Ver el desglose por terreno").performScrollTo().performClick()

                onNodeWithText("Por terreno").assertExists()
                onNode(hasText("El Llano") and hasText("Gastos: 900,00 €")).assertExists()
                onNodeWithText("Total de gastos de varios terrenos: 100,00 €").assertExists()

                // The add action is in the top bar's menu, and the form opens with the shared intro.
                onNodeWithContentDescription("Más opciones").performClick()
                onNodeWithText("Añadir gasto").performClick()
                onNodeWithText("Apunta un gasto de uno o de varios de tus terrenos.").assertExists()
                onAllNodesWithText("Día")[0].performScrollTo().performTextReplacement("2")
                onAllNodesWithText("Mes")[0].performTextReplacement("4")
                onAllNodesWithText("Año")[0].performTextReplacement("2026")
                onNodeWithText("Categoría").performScrollTo().performClick()
                onNodeWithText("Recolección").performClick()
                onNodeWithText("Importe (opcional)").performScrollTo().performTextReplacement("50,00")
                onNodeWithText("Guardar").performScrollTo().performClick()

                onNodeWithText("Gasto guardado.").assertExists()
                onNodeWithText("Total de gastos de varios terrenos: 150,00 €").assertExists()
                onNode(
                    hasText("Gastos: 1 050,00 €") and
                        hasText("Ingresos: Sin datos"),
                ).assertExists()

                onNodeWithContentDescription("Volver").performClick()

                onNodeWithText("Cuaderno de todos tus terrenos").assertExists()
                onNode(
                    hasText("Gastos: 1 050,00 €") and
                        hasText("Ingresos: Sin datos"),
                ).assertExists()

                // Both lands were created after the 2/4/2026 date, so none was ticked by date: the
                // person's own ticks decide. Here the form saved with both ticked.
                assertEquals(2, cuaderno.snapshot().gastos.first { it.amountCents == 5_000L }.shares.size)
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun the_chosen_campaign_travels_from_the_card_through_the_detail_to_a_lands_resumen() =
        runDesktopComposeUiTest(width = 900, height = 2600) {
            val directory = Files.createTempDirectory("manijero-all-lands-campaign")
            try {
                val lands = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                val llano = lands.create(LandDraft("El Llano", "Camino de la Fuente"), now = 1)
                lands.create(LandDraft("La Loma", "Linde del arroyo"), now = 2)
                val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
                cuaderno.createCampaign(marchDraft("2026/2027"))
                val current = cuaderno.campaignId("2026/2027")
                cuaderno.createCampaign(marchDraft("2025/2026"))
                val previous = cuaderno.campaignId("2025/2026")
                cuaderno.createGasto(
                    gastoDraft(previous, landId = llano.id, amount = "100,00")
                        .copy(date = CuadernoDate(2025, 5, 2)),
                )
                cuaderno.createIngreso(
                    ingresoDraft(previous, landId = llano.id, amount = "600,00")
                        .copy(date = CuadernoDate(2026, 1, 20)),
                )
                cuaderno.createGasto(
                    sharedGastoDraft(previous, amount = "50,00")
                        .copy(date = CuadernoDate(2025, 5, 2)),
                )
                cuaderno.createGasto(gastoDraft(current, landId = llano.id, amount = "900,00"))
                cuaderno.createIngreso(ingresoDraft(current, landId = llano.id, amount = "1450,00"))
                cuaderno.createGasto(sharedGastoDraft(current, amount = "30,00"))
                val stored = cuaderno.snapshot()
                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                // The card opens on the campaña advised for today, and it can be changed there.
                onNodeWithText("Campaña 2026/2027").assertExists()
                onNodeWithText("2026/2027").performClick()
                onNodeWithText("2025/2026").performClick()
                onNodeWithText("Campaña 2025/2026").assertExists()
                onNode(
                    hasText("Gastos: 150,00 €") and
                        hasText("Ingresos: 600,00 €") and
                        hasText("Rentabilidad estimada: 450,00 €"),
                ).assertExists()

                onNodeWithText("Ver el desglose por terreno").performScrollTo().performClick()

                onNodeWithText("2025/2026").assertExists()
                onNodeWithText("General · 2/5/2025 · Abonos").assertExists()
                onNodeWithText("Total de gastos de varios terrenos: 50,00 €").assertExists()

                // Choosing another campaña here re-reads the breakdown and the general list, and the
                // choice then travels back to the card and on to every land screen.
                onNodeWithText("2025/2026").performClick()
                onNodeWithText("2026/2027").performClick()
                onNodeWithText("General · 2/4/2026 · Abonos").assertExists()
                onAllNodesWithText("General · 2/5/2025 · Abonos").assertCountEquals(0)
                onNodeWithText("Total de gastos de varios terrenos: 30,00 €").assertExists()

                // Return to the older campaña, so the card and the land summary cannot pass by
                // falling back to the one advised for today.
                onNodeWithText("2026/2027").performClick()
                onNodeWithText("2025/2026").performClick()
                onNodeWithText("Total de gastos de varios terrenos: 50,00 €").assertExists()

                onNodeWithContentDescription("Volver").performClick()

                onNodeWithText("Campaña 2025/2026").assertExists()
                onNode(
                    hasText("Gastos: 150,00 €") and
                        hasText("Ingresos: 600,00 €") and
                        hasText("Rentabilidad estimada: 450,00 €"),
                ).assertExists()

                onNodeWithContentDescription("Resumen de El Llano").performScrollTo().performClick()

                onNodeWithText("2025/2026").assertExists()
                onNode(
                    hasText("Gastos: 100,00 €") and
                        hasText("Ingresos: 600,00 €") and
                        hasText("Rentabilidad estimada: 500,00 €"),
                ).assertExists()

                assertEquals(stored, cuaderno.snapshot(), "choosing a campaña writes nothing")
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun the_all_lands_card_is_not_part_of_the_land_list_screen() =
        runDesktopComposeUiTest(width = 900, height = 1000) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(loadFailed = true),
                        onAddLand = {},
                        onEditLand = {},
                        onRemoveLand = {},
                        onRetry = {},
                        onQueryChange = {},
                    )
                }
            }

            onNodeWithText("Cuaderno de todos tus terrenos").assertDoesNotExist()
            onNodeWithText("Ver el desglose por terreno").assertDoesNotExist()
        }

    /** A `null` land is a gasto shared by the two active lands. */
    private fun gasto(id: String, landId: String?, amountCents: Long): Gasto = Gasto(
        id = id,
        campaignId = campaign.id,
        shares = landId?.let { listOf(LandShare(it, amountCents)) } ?: sharedLandShares(amountCents),
        split = SplitMode.EQUAL,
        date = CuadernoDate(2026, 4, 2),
        categoryId = "seguros",
        description = if (landId == null) "Seguro del tractor" else null,
        amountCents = amountCents,
        productLines = emptyList(),
        jornales = null,
    )

    private fun ingreso(id: String, landId: String, amountCents: Long): Ingreso =
        Ingreso(id, campaign.id, landId, CuadernoDate(2027, 1, 20), "venta_aceituna", amountCents)

    private fun land(id: String, name: String): Land = Land(
        id = id,
        name = name,
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )
}
