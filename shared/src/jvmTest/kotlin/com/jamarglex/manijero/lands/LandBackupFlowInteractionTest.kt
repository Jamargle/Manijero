package com.jamarglex.manijero.lands

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.App
import com.jamarglex.manijero.cuaderno.CategoryDraft
import com.jamarglex.manijero.cuaderno.CuadernoBackup
import com.jamarglex.manijero.cuaderno.CuadernoClock
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoRepository
import com.jamarglex.manijero.cuaderno.CuadernoSnapshotStorage
import com.jamarglex.manijero.cuaderno.CuadernoStorage
import com.jamarglex.manijero.cuaderno.FileCuadernoStorage
import com.jamarglex.manijero.cuaderno.PortableCampaign
import com.jamarglex.manijero.cuaderno.PortableGasto
import com.jamarglex.manijero.cuaderno.PortableShare
import com.jamarglex.manijero.cuaderno.PortableIngreso
import com.jamarglex.manijero.cuaderno.campaignId
import com.jamarglex.manijero.cuaderno.entregaDraft
import com.jamarglex.manijero.cuaderno.gastoDraft
import com.jamarglex.manijero.cuaderno.ingresoDraft
import com.jamarglex.manijero.cuaderno.marchDraft
import com.jamarglex.manijero.cuaderno.testCuadernoRepository
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The whole backup flow in the real composition root on Desktop, with the real file-backed stores and
 * a scripted picker: a `version: 1` file restores lands only and leaves the cuaderno bytes untouched,
 * a `version: 2` file counts and replaces both stores, and a refused cuaderno write names the mixed
 * state instead of claiming success. Synthetic fixtures only.
 */
@OptIn(ExperimentalTestApi::class)
class LandBackupFlowInteractionTest {
    private val cuadernoClock = CuadernoClock { CuadernoDate(2026, 11, 29) }

    @Test
    fun aVersion1FilePreviewsTheNoCuadernoLineAndLeavesTheCuadernoUntouched() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val directory = Files.createTempDirectory("manijero-backup-flow")
            try {
                val repository = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                repository.create(LandDraft("Mi finca actual", "El Llano"), now = 1)
                val cuadernoPath = directory.resolve("cuaderno-v1.txt")
                val cuaderno = seededCuaderno(cuadernoPath)
                val bytesBefore = Files.readString(cuadernoPath)
                val files = ScriptedFiles(LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot())))
                setContent {
                    App(
                        landRepository = repository,
                        landBackupFiles = files,
                        cuadernoRepository = cuaderno,
                        cuadernoClock = cuadernoClock,
                    )
                }

                onNodeWithText("Cuaderno de todos tus terrenos").assertExists()
                onNodeWithText("Cuadernos por terreno").assertExists()
                onNodeWithText("Cuaderno de este terreno").assertExists()
                onNodeWithContentDescription("Resumen de Mi finca actual").assertExists()

                onNodeWithText("Ajustes").performClick()
                onNodeWithText("Copia en un archivo").performScrollTo().performClick()
                onNodeWithText("Elegir un archivo").performScrollTo().performClick()
                waitForIdle()

                onNodeWithText("Esto es lo que contiene el archivo").assertExists()
                onNodeWithText("Terrenos: 1").assertExists()
                onNodeWithText("Terrenos eliminados: 1").assertExists()
                onNodeWithText(
                    "Este archivo no trae el cuaderno: solo tiene terrenos. " +
                        "Los apuntes de este dispositivo no se tocan.",
                ).assertExists()
                onNodeWithText("hay 1 en Mis terrenos y 0 en Terrenos eliminados", substring = true).assertExists()
                onNodeWithText("Sustituir todos mis terrenos").assertExists()
                onNodeWithText("Sustituir mis terrenos y mi cuaderno").assertDoesNotExist()
                assertEquals(bytesBefore, Files.readString(cuadernoPath), "a preview writes nothing")

                onNodeWithText("Sustituir todos mis terrenos").performScrollTo().performClick()
                waitForIdle()

                onNodeWithText(
                    "Tus terrenos se han recuperado desde el archivo. " +
                        "El cuaderno de este dispositivo no se ha tocado.",
                ).assertExists()
                assertEquals(backupSnapshot(), repository.snapshot())
                assertEquals(bytesBefore, Files.readString(cuadernoPath), "the cuaderno's bytes are identical")
                assertTrue(
                    directory.toFile().listFiles().orEmpty().none { it.name.endsWith(".purge") },
                    "no purge marker was written for a lands-only restore",
                )
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun aVersion2FileExportsBothStoresAndAConfirmedRestoreReplacesBoth() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val directory = Files.createTempDirectory("manijero-backup-flow")
            try {
                val repository = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                repository.create(LandDraft("Mi finca actual", "El Llano"), now = 1)
                val cuadernoPath = directory.resolve("cuaderno-v1.txt")
                val cuaderno = seededCuaderno(cuadernoPath)
                val previous = cuaderno.snapshot()
                val files = ScriptedFiles(
                    LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), fileCuaderno())),
                )
                setContent {
                    App(
                        landRepository = repository,
                        landBackupFiles = files,
                        cuadernoRepository = cuaderno,
                        cuadernoClock = cuadernoClock,
                    )
                }

                onNodeWithText("Ajustes").performClick()
                onNodeWithText("Copia en un archivo").performScrollTo().performClick()

                onNodeWithText("Guardar copia en un archivo").performScrollTo().performClick()
                waitForIdle()
                onNodeWithText("Copia guardada", substring = true).assertExists()
                val exported = assertNotNull(files.saved)
                assertEquals(
                    5,
                    Json.parseToJsonElement(exported).jsonObject.getValue("version").jsonPrimitive.int,
                )
                val exportedFile = assertIs<LandBackupDecodeResult.Valid>(LandBackupFormat.decode(exported))
                assertEquals(CuadernoBackup.of(previous), exportedFile.cuaderno)

                onNodeWithText("Elegir un archivo").performScrollTo().performClick()
                waitForIdle()

                onNodeWithText("Campañas: 1").assertExists()
                onNodeWithText("Gastos: 1").assertExists()
                onNodeWithText("Aceituna entregada: 0").assertExists()
                onNodeWithText("Dinero recibido: 1").assertExists()
                onNodeWithText(
                    "hay 1 en Mis terrenos, 0 en Terrenos eliminados, 1 campañas y 3 apuntes",
                    substring = true,
                ).assertExists()
                onNodeWithText(
                    "Este archivo no trae el cuaderno: solo tiene terrenos. " +
                        "Los apuntes de este dispositivo no se tocan.",
                ).assertDoesNotExist()
                onNodeWithText("Sustituir mis terrenos y mi cuaderno").assertExists()
                assertEquals(previous, cuaderno.snapshot(), "a preview writes nothing")

                onNodeWithText("Sustituir mis terrenos y mi cuaderno").performScrollTo().performClick()
                waitForIdle()

                onNodeWithText("Tus terrenos y tu cuaderno se han recuperado desde el archivo.").assertExists()
                assertEquals(backupSnapshot(), repository.snapshot())
                assertEquals(fileCuaderno().toSnapshotOrNull(), cuaderno.snapshot())
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun aRefusedCuadernoWriteNamesTheMixedStateInsteadOfClaimingSuccess() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val directory = Files.createTempDirectory("manijero-backup-flow")
            try {
                val repository = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                repository.create(LandDraft("Mi finca actual", "El Llano"), now = 1)
                val cuadernoPath = directory.resolve("cuaderno-v1.txt")
                val storage = RefusableCuadernoStorage(FileCuadernoStorage(cuadernoPath))
                val cuaderno = seededCuaderno(storage)
                val previous = cuaderno.snapshot()
                val files = ScriptedFiles(
                    LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), fileCuaderno())),
                )
                setContent {
                    App(
                        landRepository = repository,
                        landBackupFiles = files,
                        cuadernoRepository = cuaderno,
                        cuadernoClock = cuadernoClock,
                    )
                }

                onNodeWithText("Ajustes").performClick()
                onNodeWithText("Copia en un archivo").performScrollTo().performClick()
                onNodeWithText("Elegir un archivo").performScrollTo().performClick()
                waitForIdle()
                storage.refusePrimaryWrite = true

                onNodeWithText("Sustituir mis terrenos y mi cuaderno").performScrollTo().performClick()
                waitForIdle()

                onNodeWithText(
                    "Tus terrenos son los del archivo, pero el cuaderno no se ha podido sustituir: " +
                        "sigue el que tenías en este dispositivo. Si eliges el mismo archivo otra vez, " +
                        "se termina la recuperación.",
                ).assertExists()
                assertEquals(backupSnapshot(), repository.snapshot(), "the lands are the file's")
                assertEquals(previous, cuaderno.snapshot(), "the cuaderno is still the device's previous one")
                assertNull(
                    directory.resolve("cuaderno-v1.txt.purge").takeIf { Files.exists(it) },
                    "the failed restore leaves no permanent marker behind",
                )
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun aDamagedFileExplainsTheProblemAndKeepsTheLands() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val directory = Files.createTempDirectory("manijero-backup-flow")
            try {
                val repository = LandRepository(FileLandStorage(directory.resolve("lands.txt")))
                repository.create(LandDraft("Mi finca actual", "El Llano"), now = 1)
                val before = repository.snapshot()
                val damaged = LandBackupFormat.encode(LandSnapshot()).dropLast(10)
                setContent {
                    App(landRepository = repository, landBackupFiles = ScriptedFiles(LandBackupOpenResult.Opened(damaged)))
                }

                onNodeWithText("Ajustes").performClick()
                onNodeWithText("Copia en un archivo").performScrollTo().performClick()
                onNodeWithText("Elegir un archivo").performScrollTo().performClick()
                waitForIdle()

                onNodeWithText("El archivo está incompleto, dañado o modificado. No se ha cambiado nada.").assertExists()
                onNodeWithText("Sustituir todos mis terrenos").assertDoesNotExist()
                assertEquals(before, repository.snapshot())
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    private class ScriptedFiles(private val openResult: LandBackupOpenResult) : LandBackupFiles {
        var saved: String? = null

        override suspend fun save(suggestedFileName: String, contents: String): LandBackupSaveResult {
            saved = contents
            return LandBackupSaveResult.Saved
        }

        override suspend fun open(): LandBackupOpenResult = openResult
    }

    /** A Desktop cuaderno store whose primary write can be refused to simulate a full device. */
    private class RefusableCuadernoStorage(
        private val delegate: FileCuadernoStorage,
    ) : RefusableCuadernoStore {
        var refusePrimaryWrite = false

        override fun read(): String? = delegate.read()

        override fun write(value: String) {
            if (refusePrimaryWrite) error("The device refused the cuaderno write")
            delegate.write(value)
        }

        override fun readSnapshots(): List<String> = delegate.readSnapshots()

        override fun writeSnapshot(value: String) = delegate.writeSnapshot(value)

        override fun replaceSnapshots(values: List<String>) = delegate.replaceSnapshots(values)

        override fun readPurgeMarker(): String? = delegate.readPurgeMarker()

        override fun writePurgeMarker(value: String?) = delegate.writePurgeMarker(value)
    }

    private interface RefusableCuadernoStore : CuadernoStorage, CuadernoSnapshotStorage

    private fun seededCuaderno(cuadernoPath: Path): CuadernoRepository =
        seededCuaderno(RefusableCuadernoStorage(FileCuadernoStorage(cuadernoPath)))

    private fun seededCuaderno(storage: RefusableCuadernoStore): CuadernoRepository {
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        repository.createCategory(CategoryDraft("Vivero"))
        repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "10,00"))
        repository.createEntrega(entregaDraft(campaignId, landId = "land-1"))
        repository.createIngreso(ingresoDraft(campaignId, landId = "land-1"))
        return repository
    }

    private fun fileCuaderno() = CuadernoBackup(
        campaigns = listOf(PortableCampaign("campaign-file", "2025/2026", "2025-03-01", "2026-02-28")),
        gastos = listOf(
            PortableGasto(
                id = "gasto-file",
                campaignId = "campaign-file",
                shares = listOf(PortableShare("b-1", 12_000)),
                split = "EQUAL",
                date = "2025-04-02",
                categoryId = "abonos",
                amountCents = 12_000,
            ),
        ),
        ingresos = listOf(PortableIngreso("ingreso-file", "campaign-file", listOf(PortableShare("b-1", 50_000)), "EQUAL", "2026-01-20", 50_000)),
    )
}

private fun backupSnapshot() = LandSnapshot(
    active = listOf(
        Land("b-1", "Olivar del archivo", "La Vega", notes = "Nota", createdAtEpochMillis = 1, updatedAtEpochMillis = 2),
    ),
    removed = listOf(
        RemovedLand(
            Land("b-2", "Eliminada del archivo", "El Cerro", createdAtEpochMillis = 3, updatedAtEpochMillis = 4),
            5,
        ),
    ),
)
