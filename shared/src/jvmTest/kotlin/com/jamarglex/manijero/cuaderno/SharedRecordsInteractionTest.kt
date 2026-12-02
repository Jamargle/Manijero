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
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.ui.AllLandsDetailScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import com.jamarglex.manijero.cuaderno.ui.LandPickerSection
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The whole shared-record journey on `App` with a fixed clock: the Cuaderno section buttons, the
 * checklist ticked by the record's date, the save returning where the form was opened, the `General`
 * row on both lands' lists and the detail sections. Nothing leaves the temporary folder.
 */
@OptIn(ExperimentalTestApi::class)
class SharedRecordsInteractionTest {
    private val clock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    private inline fun withApp(
        lands: Int = 2,
        crossinline body: androidx.compose.ui.test.ComposeUiTest.(CuadernoRepository) -> Unit,
    ) = runDesktopComposeUiTest(width = 900, height = 2400) {
        val directory = Files.createTempDirectory("manijero-shared-records")
        try {
            val landRepository = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
            repeat(lands) { landRepository.create(LandDraft(if (it == 0) "El Llano" else "La Loma", "Camino"), now = 1L + it) }
            val cuaderno = testCuadernoRepository(MemoryCuadernoStorage())
            cuaderno.createCampaign(marchDraft())
            setContent { App(landRepository = landRepository, cuadernoRepository = cuaderno, cuadernoClock = clock) }
            body(cuaderno)
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun the_section_buttons_are_48_dp_and_explain_instead_of_opening_a_form_without_lands() {
        withApp { _ ->
            onNodeWithText("Añadir gasto").assertHeightIsAtLeast(48.dp)
            onNodeWithText("Añadir ingreso").assertHeightIsAtLeast(48.dp)
        }
        withApp(lands = 0) { _ ->
            onNodeWithText("Añadir gasto").performScrollTo().performClick()
            onNodeWithText("Para añadir esto, primero añade un terreno en Mis terrenos o recupera uno en Terrenos eliminados.")
                .assertExists()
            onAllNodesWithText("¿A qué terrenos corresponde?").assertCountEquals(0)
            onNodeWithText("Entendido").performClick()
            onNodeWithText("Añadir ingreso").performScrollTo().performClick()
            onNodeWithText("Para añadir esto, primero añade un terreno en Mis terrenos o recupera uno en Terrenos eliminados.")
                .assertExists()
            onAllNodesWithText("¿A qué terrenos corresponde?").assertCountEquals(0)
        }
    }

    @Test
    fun the_detail_menu_explains_instead_of_opening_a_form_without_lands() {
        withApp(lands = 0) { _ ->
            onNodeWithText("Ver el desglose por terreno").performScrollTo().performClick()
            onNodeWithContentDescription("Más opciones").performClick()
            onNodeWithText("Añadir gasto").performClick()
            onNodeWithText("Para añadir esto, primero añade un terreno en Mis terrenos o recupera uno en Terrenos eliminados.")
                .assertExists()
            onAllNodesWithText("¿A qué terrenos corresponde?").assertCountEquals(0)
        }
    }

    @Test
    fun a_gasto_from_the_section_ticks_both_lands_saves_and_returns_to_the_cuaderno() {
        withApp { repository ->
            onNodeWithText("Añadir gasto").performScrollTo().performClick()

            onNodeWithText("¿A qué terrenos corresponde?").assertExists()
            onNodeWithText("¿Cómo se reparte?").assertExists()
            onNodeWithText("Apunta un gasto de uno o de varios de tus terrenos.").assertExists()
            onAllNodesWithText("Día")[0].performScrollTo().performTextReplacement("2")
            onAllNodesWithText("Mes")[0].performTextReplacement("4")
            onAllNodesWithText("Año")[0].performTextReplacement("2026")
            onNodeWithText("Categoría").performScrollTo().performClick()
            onNodeWithText("Recolección").performClick()
            onNodeWithText("Importe (opcional)").performScrollTo().performTextReplacement("100,01")
            onNodeWithText("El Llano: 50,01 €").assertExists()
            onNodeWithText("La Loma: 50,00 €").assertExists()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Cuaderno de todos tus terrenos").assertExists()
            assertEquals(listOf(5_001L, 5_000L), repository.snapshot().gastos.single().shares.map { it.cents })
        }
    }

    @Test
    fun the_detail_offers_both_adds_in_the_top_bar_menu_and_lists_the_shared_records() {
        withApp { repository ->
            val campaignId = repository.campaignId()
            repository.createGasto(
                sharedGastoDraft(campaignId, landIds = listOf("x", "y"), amount = "10,00"),
            )
            onNodeWithText("Ver el desglose por terreno").performScrollTo().performClick()

            onNodeWithText("Gastos de varios terrenos").assertExists()
            onNodeWithText("Dinero recibido de varios terrenos").assertExists()
            onNodeWithContentDescription("Más opciones").performClick()
            onNodeWithText("Añadir gasto").assertExists()
            onNodeWithText("Añadir ingreso").assertExists()
        }
    }

    @Test
    fun the_missing_tree_count_shows_as_soon_as_the_trees_split_is_chosen_without_saving() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val options = listOf(PickerLand("a", "El Llano", 100, null), PickerLand("b", "La Loma", null, null))
            setContent {
                var picker by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(LandPickerState.forLand(options, "a").toggle("b"))
                }
                ManijeroTheme(darkTheme = false) {
                    androidx.compose.foundation.layout.Column {
                        LandPickerSection(
                            picker = picker,
                            previewCents = null,
                            showProblem = false,
                            onToggle = { picker = picker.toggle(it) },
                            onSplit = { picker = picker.withSplit(it) },
                        )
                    }
                }
            }
            val message = "Para repartir según los olivos, añade primero el número de olivos de: La Loma."
            onAllNodesWithText(message).assertCountEquals(0)

            onNodeWithText("Según el número de olivos").performClick()

            onNodeWithText(message).assertExists()
        }

    @Test
    fun unassigned_gastos_have_their_own_section_only_while_they_exist() =
        runDesktopComposeUiTest(width = 900, height = 3000) {
            val campaign = Campaña("c", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
            val unassigned = Gasto("g", "c", emptyList(), SplitMode.EQUAL, CuadernoDate(2026, 4, 2), "seguros", null, 10_001, emptyList(), null)
            val shared = Gasto("s", "c", sharedLandShares(2_000), SplitMode.EQUAL, CuadernoDate(2026, 4, 3), "abonos", null, 2_000, emptyList(), null)
            fun list(vararg gastos: Gasto) = GastosListState(
                shared = true,
                today = CuadernoDate(2026, 11, 29),
                campaigns = listOf(campaign),
                selected = CampaignChoice.Stored(campaign),
                rows = gastos.map { GastoRowState(it, "Seguros") },
                totalCents = gastos.sumOf { it.totalCents },
            )
            var state by androidx.compose.runtime.mutableStateOf(list(unassigned, shared))
            setContent {
                ManijeroTheme(darkTheme = false) {
                    AllLandsDetailScreen(
                        state = AllLandsState(
                            today = CuadernoDate(2026, 11, 29),
                            campaigns = listOf(campaign),
                            selected = CampaignChoice.Stored(campaign),
                        ),
                        sharedGastos = state,
                        sharedIngresos = IngresosListState(shared = true, today = CuadernoDate(2026, 11, 29)),
                        onAction = {}, onGastosAction = {}, onIngresosAction = {},
                    )
                }
            }
            onNodeWithText("Gastos sin terreno").assertExists()
            onNodeWithText("Total de gastos sin terreno: 100,01 €").assertExists()
            onNodeWithText("Total de gastos de varios terrenos: 20,00 €").assertExists()

            state = list(shared)
            onAllNodesWithText("Gastos sin terreno").assertCountEquals(0)
            onNodeWithText("Total de gastos de varios terrenos: 20,00 €").assertExists()
        }
}
