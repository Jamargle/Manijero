package com.jamarglex.manijero.lands

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.CuadernoClock
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.LandRecordCounts
import com.jamarglex.manijero.cuaderno.MemoryCuadernoStorage
import com.jamarglex.manijero.cuaderno.campaignId
import com.jamarglex.manijero.cuaderno.gastoDraft
import com.jamarglex.manijero.cuaderno.marchDraft
import com.jamarglex.manijero.cuaderno.testCuadernoRepository
import com.jamarglex.manijero.theme.ManijeroTheme
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The record counts on the permanent-deletion confirmation: every kind named with its plural, the
 * honest zero and unreadable lines, and the read itself opening no write on either store.
 */
@OptIn(ExperimentalTestApi::class)
class PermanentlyDeleteLandWarningTest {
    private val cuadernoClock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    private fun state(counts: LandRecordCounts?): PermanentlyDeleteLandState =
        PermanentlyDeleteLandState(
            landId = "land-1",
            name = "Los Olivos",
            zone = "Camino de la Fuente",
            municipality = "Martos",
            waterRegime = WaterRegime.DRYLAND,
            productionMethod = ProductionMethod.ORGANIC,
            variety = LandVariety.PICUAL,
            varietyOther = null,
            areaHectares = 1.5,
            treeCount = 85,
            counts = counts,
        )

    @Test
    fun the_confirmation_names_every_apunte_that_leaves_with_the_land() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    PermanentlyDeleteLandScreen(
                        state = state(LandRecordCounts(gastos = 1, entregas = 12, ingresos = 2)),
                        onDelete = {},
                        onCancel = {},
                    )
                }
            }

            onNodeWithText(
                "Se borrarán también los apuntes de este terreno en el cuaderno: " +
                    "1 gasto, 12 entregas y 2 ingresos.",
            ).assertExists()
        }

    @Test
    fun a_land_with_no_apunte_says_so_instead_of_naming_a_zero() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    PermanentlyDeleteLandScreen(
                        state = state(LandRecordCounts()),
                        onDelete = {},
                        onCancel = {},
                    )
                }
            }

            onNodeWithText("Este terreno no tiene apuntes en el cuaderno.").assertExists()
            onNodeWithText("Se borrarán también", substring = true).assertDoesNotExist()
        }

    @Test
    fun an_unreadable_cuaderno_claims_no_count_at_all() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            setContent {
                ManijeroTheme(darkTheme = false) {
                    PermanentlyDeleteLandScreen(
                        state = state(null),
                        onDelete = {},
                        onCancel = {},
                    )
                }
            }

            onNodeWithText("No se han podido contar los apuntes de este terreno en el cuaderno.")
                .assertExists()
            onNodeWithText("Este terreno no tiene apuntes en el cuaderno.").assertDoesNotExist()
            onNodeWithText("Se borrarán también", substring = true).assertDoesNotExist()
        }

    @Test
    fun opening_the_confirmation_reads_the_counts_without_writing_either_store() =
        runDesktopComposeUiTest(width = 900, height = 2000) {
            val directory = Files.createTempDirectory("manijero-delete-counts")
            try {
                val landPath = directory.resolve("lands.txt")
                val lands = LandRepository(FileLandStorage(landPath))
                val target = lands.create(LandDraft("Los Olivos", "El Llano"), now = 1)
                val storage = MemoryCuadernoStorage()
                val cuaderno = testCuadernoRepository(storage)
                cuaderno.createCampaign(marchDraft())
                val campaignId = cuaderno.campaignId()
                cuaderno.createGasto(gastoDraft(campaignId, landId = target.id, amount = "10,00"))
                cuaderno.createGasto(gastoDraft(campaignId, landId = target.id, amount = "20,00"))
                lands.moveToRemoved(target.id, now = 2)
                val landBytes = Files.readString(landPath)
                val cuadernoWrites = storage.primaryWrites
                val cuadernoBytes = storage.primary

                setContent {
                    App(
                        landRepository = lands,
                        cuadernoRepository = cuaderno,
                        cuadernoClock = cuadernoClock,
                    )
                }

                onNodeWithText("Mis terrenos").performClick()
                onNodeWithText("Terrenos eliminados").performClick()
                onNodeWithContentDescription("Borrar para siempre el terreno «Los Olivos»")
                    .performClick()

                onNodeWithText(
                    "Se borrarán también los apuntes de este terreno en el cuaderno: " +
                        "2 gastos, 0 entregas y 0 ingresos.",
                ).assertExists()
                assertEquals(cuadernoWrites, storage.primaryWrites, "counting writes no record")
                assertEquals(cuadernoBytes, storage.primary)
                assertEquals(landBytes, Files.readString(landPath))
            } finally {
                directory.toFile().deleteRecursively()
            }
        }
}
