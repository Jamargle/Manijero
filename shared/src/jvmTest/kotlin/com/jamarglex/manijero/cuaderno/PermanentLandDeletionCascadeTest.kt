package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.App
import com.jamarglex.manijero.lands.FileLandStorage
import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandRepository
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The existing second confirmation on Desktop, with both real file-backed stores: after the person
 * confirms, only the target land's cuaderno records disappear from every read and every retained
 * copy, the general and other-land records survive, and both stores still hold the expected lists
 * after a restart. Synthetic fixtures only.
 */
@OptIn(ExperimentalTestApi::class)
class PermanentLandDeletionCascadeTest {
    private val clock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    @Test
    fun the_confirmed_permanent_deletion_purges_only_the_target_land() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val directory = Files.createTempDirectory("manijero-cuaderno-cascade")
            val landPath = directory.resolve("lands.txt")
            val cuadernoPath = directory.resolve("cuaderno.txt")
            try {
                val lands = LandRepository(FileLandStorage(landPath))
                val target = lands.create(LandDraft("Los Olivos", "El Llano"), now = 1)
                val other = lands.create(LandDraft("La Loma", "La Vega"), now = 2)
                val cuaderno = testCuadernoRepository(FileCuadernoStorage(cuadernoPath))
                cuaderno.createCampaign(marchDraft())
                val campaignId = cuaderno.campaignId()
                cuaderno.createGasto(gastoDraft(campaignId, landId = null, amount = "30,00"))
                cuaderno.createGasto(gastoDraft(campaignId, landId = other.id, amount = "20,00"))
                cuaderno.createGasto(gastoDraft(campaignId, landId = target.id, amount = "10,00"))
                cuaderno.createEntrega(entregaDraft(campaignId, landId = other.id))
                cuaderno.createEntrega(entregaDraft(campaignId, landId = target.id))
                cuaderno.createIngreso(ingresoDraft(campaignId, landId = other.id))
                cuaderno.createIngreso(ingresoDraft(campaignId, landId = target.id))
                lands.moveToRemoved(target.id, now = 3)

                setContent {
                    App(landRepository = lands, cuadernoRepository = cuaderno, cuadernoClock = clock)
                }

                onNodeWithText("Mis terrenos").performClick()
                onNodeWithText("Terrenos eliminados").performClick()
                onNodeWithContentDescription("Borrar para siempre el terreno «Los Olivos»").performClick()
                onNodeWithText("Borrar para siempre el terreno").performClick()
                waitForIdle()
                onNodeWithText("El terreno se ha borrado para siempre.").assertExists()

                val reopenedLands = LandRepository(FileLandStorage(landPath))
                assertEquals(emptyList(), reopenedLands.listRemoved())
                assertEquals(listOf(other), reopenedLands.list())

                val reopened = testCuadernoRepository(FileCuadernoStorage(cuadernoPath))
                val after = reopened.snapshot()
                assertEquals(emptyList(), after.gastos.filter { it.landId == target.id })
                assertEquals(emptyList(), after.entregas.filter { it.landId == target.id })
                assertEquals(emptyList(), after.ingresos.filter { it.landId == target.id })
                assertEquals(listOf(30_00L, 20_00L), after.gastos.map { it.totalCents })
                assertEquals(1, after.entregas.size)
                assertEquals(1, after.ingresos.size)
                assertEquals(listOf(other.id), after.entregas.map { it.landId })
                assertEquals(listOf(other.id), after.ingresos.map { it.landId })
                assertTrue(
                    FileCuadernoStorage(cuadernoPath).readSnapshots().none { it.contains(target.id) },
                    "every retained copy is clean",
                )
                assertTrue(
                    FileCuadernoStorage(cuadernoPath).readPurgeMarker() == null,
                    "a complete purge clears its marker",
                )
                assertTrue(
                    copyFiles(directory).none { Files.readString(it).contains(target.id) },
                    "no file on the device still holds the target land id in a copy",
                )
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    private fun copyFiles(directory: Path): List<Path> =
        directory.toFile().listFiles().orEmpty()
            .filter { it.name.contains(".snapshot-") }
            .map { it.toPath() }
}
