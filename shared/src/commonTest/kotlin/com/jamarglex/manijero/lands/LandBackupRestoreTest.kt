package com.jamarglex.manijero.lands

import com.jamarglex.manijero.cuaderno.CategoryDraft
import com.jamarglex.manijero.cuaderno.CuadernoBackup
import com.jamarglex.manijero.cuaderno.CuadernoBackupCounts
import com.jamarglex.manijero.cuaderno.CuadernoPurgeMarkerFormat
import com.jamarglex.manijero.cuaderno.CuadernoRepository
import com.jamarglex.manijero.cuaderno.CuadernoStoreFormat
import com.jamarglex.manijero.cuaderno.PortableCampaign
import com.jamarglex.manijero.cuaderno.PortableCategory
import com.jamarglex.manijero.cuaderno.PortableGasto
import com.jamarglex.manijero.cuaderno.PortableShare
import com.jamarglex.manijero.cuaderno.PortableIngreso
import com.jamarglex.manijero.cuaderno.campaignId
import com.jamarglex.manijero.cuaderno.entregaDraft
import com.jamarglex.manijero.cuaderno.gastoDraft
import com.jamarglex.manijero.cuaderno.ingresoDraft
import com.jamarglex.manijero.cuaderno.marchDraft
import com.jamarglex.manijero.cuaderno.testCuadernoRepository
import com.jamarglex.manijero.cuaderno.MemoryCuadernoStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Export, preview, and replace-all restore through [LandBackupController] and
 * [LandRepository.replaceAll]: a valid file is previewed before anything is written, only the
 * explicit confirmation replaces both lists (after a pre-restore same-device copy), and an invalid
 * file or a refused write leaves the store and its copies untouched.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LandBackupRestoreTest {
    @Test
    fun `export hands the whole aggregate to the picker and writes nothing locally`() = runTest {
        val storage = RecordingStore()
        val repository = LandRepository(storage, idGenerator = ids())
        val kept = repository.create(LandDraft("Los Olivos", "El Llano", notes = "Mi nota"), 1)
        val removed = repository.create(LandDraft("La Loma", "La Vega"), 2)
        repository.moveToRemoved(removed.id, now = 3)
        val writesBefore = storage.writes.toList()
        val files = FakeFiles()
        val controller = LandBackupController(repository, files, this)

        controller.export()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.EXPORTED, controller.state.notice)
        assertEquals(LAND_BACKUP_SUGGESTED_FILE_NAME, files.savedName)
        assertEquals(
            LandBackupDecodeResult.Valid(
                LandSnapshot(active = listOf(kept), removed = listOf(RemovedLand(removed, 3))),
            ),
            LandBackupFormat.decode(assertNotNull(files.saved)),
        )
        assertEquals(writesBefore, storage.writes, "an export never writes the local store")
    }

    @Test
    fun `a cancelled or refused save is reported honestly`() = runTest {
        val repository = LandRepository(RecordingStore(), idGenerator = ids())
        val files = FakeFiles(saveResult = LandBackupSaveResult.Cancelled)
        val controller = LandBackupController(repository, files, this)

        controller.export()
        advanceUntilIdle()
        assertNull(controller.state.notice)
        assertFalse(controller.state.working)

        files.saveResult = LandBackupSaveResult.Failed
        controller.export()
        advanceUntilIdle()
        assertEquals(LandBackupNotice.EXPORT_FAILED, controller.state.notice)
    }

    @Test
    fun `an export with a cuaderno writes version 4 with both stores`() = runTest {
        val repository = LandRepository(RecordingStore(), idGenerator = ids())
        repository.create(LandDraft("Los Olivos", "El Llano"), 1)
        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = seededCuaderno(cuadernoStorage)
        val files = FakeFiles()
        val controller = LandBackupController(
            repository,
            files,
            this,
            cuadernoRepository = cuaderno,
        )

        controller.export()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.EXPORTED, controller.state.notice)
        assertEquals("manijero-copia.json", files.savedName)
        val text = assertNotNull(files.saved)
        assertEquals(4, Json.parseToJsonElement(text).jsonObject.getValue("version").jsonPrimitive.int)
        val valid = assertIs<LandBackupDecodeResult.Valid>(LandBackupFormat.decode(text))
        assertEquals(repository.snapshot(), valid.snapshot)
        assertEquals(CuadernoBackup.of(cuaderno.snapshot()), valid.cuaderno)
    }

    @Test
    fun `an unreadable cuaderno refuses the export instead of writing an empty section`() = runTest {
        val repository = LandRepository(RecordingStore(), idGenerator = ids())
        repository.create(LandDraft("Los Olivos", "El Llano"), 1)
        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = seededCuaderno(cuadernoStorage)
        cuadernoStorage.primary = "esto no es un cuaderno"
        cuadernoStorage.copies.clear()
        val files = FakeFiles()
        val controller = LandBackupController(repository, files, this, cuadernoRepository = cuaderno)

        controller.export()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.CUADERNO_UNREADABLE, controller.state.notice)
        assertEquals(0, files.saveCalls)
        assertNull(files.saved)
    }

    @Test
    fun `a readable store the reader would refuse is not exported as a copy`() = runTest {
        val repository = LandRepository(RecordingStore(), idGenerator = ids())
        repository.create(LandDraft("Los Olivos", "El Llano"), 1)
        val cuadernoStorage = MemoryCuadernoStorage()
        val seeded = seededCuaderno(cuadernoStorage)
        // A hand-damaged primary can hold a gasto and an ingreso sharing one id: the store still
        // reads, but the portable reader refuses the whole cuaderno. Saving it would tell the person
        // the copy is safe when restore would reject it.
        cuadernoStorage.primary = CuadernoStoreFormat.encode(
            seeded.snapshot().let { snapshot ->
                snapshot.copy(ingresos = snapshot.ingresos.map { it.copy(id = snapshot.gastos.first().id) })
            },
        )
        val cuaderno = testCuadernoRepository(cuadernoStorage)
        assertEquals(1, cuaderno.snapshot().ingresos.size, "the device store is still readable")
        val files = FakeFiles()
        val controller = LandBackupController(repository, files, this, cuadernoRepository = cuaderno)

        controller.export()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.EXPORT_FAILED, controller.state.notice)
        assertEquals(0, files.saveCalls)
        assertNull(files.saved)
    }

    @Test
    fun `a version 2 file previews both counts and replaces both stores when confirmed`() = runTest {
        val lands = LandRepository(RecordingStore(), idGenerator = ids())
        lands.create(LandDraft("Actual", "El Llano"), 1)
        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = seededCuaderno(cuadernoStorage)
        val deviceCuaderno = cuaderno.snapshot()
        val deviceBytes = cuadernoStorage.primary
        val file = fileCuaderno()
        val files = FakeFiles(
            openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), file)),
        )
        var restored = 0
        val controller = LandBackupController(
            lands,
            files,
            this,
            cuadernoRepository = cuaderno,
            onRestored = { restored++ },
        )

        controller.chooseFile()
        advanceUntilIdle()

        val preview = assertNotNull(controller.state.preview)
        assertEquals(backupSnapshot(), preview.backup)
        assertEquals(file, preview.cuaderno)
        assertEquals(CuadernoBackupCounts.of(deviceCuaderno), preview.currentCuaderno)
        assertTrue(preview.replacesCuaderno)
        assertEquals(deviceBytes, cuadernoStorage.primary, "a preview writes nothing")

        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.RESTORED, controller.state.notice)
        assertNull(controller.state.preview)
        assertEquals(1, restored)
        assertEquals(backupSnapshot(), lands.snapshot())
        assertEquals(file.toSnapshotOrNull(), cuaderno.snapshot())
    }

    @Test
    fun `a version 1 file restores lands only and leaves the cuaderno and its marker untouched`() = runTest {
        val lands = LandRepository(RecordingStore(), idGenerator = ids())
        val current = lands.create(LandDraft("Actual", "El Llano"), 1)
        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = seededCuaderno(cuadernoStorage)
        cuadernoStorage.purgeMarker = CuadernoPurgeMarkerFormat.encode(setOf("land-1"))
        val primary = cuadernoStorage.primary
        val copies = cuadernoStorage.copies.toList()
        val marker = cuadernoStorage.purgeMarker
        val files = FakeFiles(
            openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot())),
        )
        val controller = LandBackupController(lands, files, this, cuadernoRepository = cuaderno)

        controller.chooseFile()
        advanceUntilIdle()

        val preview = assertNotNull(controller.state.preview)
        assertNull(preview.cuaderno)
        assertNull(preview.currentCuaderno)
        assertFalse(preview.replacesCuaderno)
        assertNotNull(current)

        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.RESTORED_LANDS_ONLY, controller.state.notice)
        assertEquals(backupSnapshot(), lands.snapshot())
        assertEquals(primary, cuadernoStorage.primary, "the cuaderno's bytes are untouched")
        assertEquals(copies, cuadernoStorage.copies)
        assertEquals(marker, cuadernoStorage.purgeMarker, "its purge marker is untouched too")
    }

    @Test
    fun `a version 2 file without a cuaderno repository is refused instead of keeping the device store`() = runTest {
        val lands = LandRepository(RecordingStore(), idGenerator = ids())
        val current = lands.create(LandDraft("Actual", "El Llano"), 1)
        val files = FakeFiles(
            openResult = LandBackupOpenResult.Opened(
                LandBackupFormat.encode(backupSnapshot(), fileCuaderno()),
            ),
        )
        val controller = LandBackupController(lands, files, this)

        controller.chooseFile()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.CUADERNO_UNREADABLE, controller.state.notice)
        assertNull(controller.state.preview)
        assertEquals(listOf(current), lands.list())
    }

    @Test
    fun `an unreadable device cuaderno refuses a version 2 file on choose and on confirm`() = runTest {
        val chooseLands = LandRepository(RecordingStore(), idGenerator = ids())
        chooseLands.create(LandDraft("Actual", "El Llano"), 1)
        val chooseStorage = MemoryCuadernoStorage()
        val chooseCuaderno = seededCuaderno(chooseStorage)
        chooseStorage.primary = "esto no es un cuaderno"
        chooseStorage.copies.clear()
        val chooseController = LandBackupController(
            chooseLands,
            FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), fileCuaderno()))),
            this,
            cuadernoRepository = chooseCuaderno,
        )

        chooseController.chooseFile()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.CUADERNO_UNREADABLE, chooseController.state.notice)
        assertNull(chooseController.state.preview)

        val confirmStorage = RecordingStore()
        val confirmLands = LandRepository(confirmStorage, idGenerator = ids())
        confirmLands.create(LandDraft("Actual", "El Llano"), 1)
        val confirmCuadernoStorage = MemoryCuadernoStorage()
        val confirmCuaderno = seededCuaderno(confirmCuadernoStorage)
        val confirmController = LandBackupController(
            confirmLands,
            FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), fileCuaderno()))),
            this,
            cuadernoRepository = confirmCuaderno,
        )
        confirmController.chooseFile()
        advanceUntilIdle()
        assertNotNull(confirmController.state.preview)
        confirmCuadernoStorage.primary = "esto no es un cuaderno"
        confirmCuadernoStorage.copies.clear()
        val writes = confirmStorage.writes.toList()

        confirmController.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.CUADERNO_UNREADABLE, confirmController.state.notice)
        assertNotNull(confirmController.state.preview, "the preview stays so the same file can be retried")
        assertEquals(writes, confirmStorage.writes, "not even the lands are written")
    }

    @Test
    fun `a refused cuaderno write names the real state and a second confirm completes the restore`() = runTest {
        val lands = LandRepository(RecordingStore(), idGenerator = ids())
        lands.create(LandDraft("Actual", "El Llano"), 1)
        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = seededCuaderno(cuadernoStorage)
        val previous = cuaderno.snapshot()
        val file = fileCuaderno()
        val controller = LandBackupController(
            lands,
            FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), file))),
            this,
            cuadernoRepository = cuaderno,
        )
        controller.chooseFile()
        advanceUntilIdle()
        cuadernoStorage.refusePrimaryWrite = true

        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.CUADERNO_RESTORE_FAILED, controller.state.notice)
        assertNotNull(controller.state.preview)
        assertEquals(backupSnapshot(), lands.snapshot(), "the lands are the file's")
        assertEquals(previous, cuaderno.snapshot(), "the cuaderno is still the device's previous one")

        cuadernoStorage.refusePrimaryWrite = false
        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.RESTORED, controller.state.notice)
        assertNull(controller.state.preview)
        assertEquals(backupSnapshot(), lands.snapshot())
        assertEquals(file.toSnapshotOrNull(), cuaderno.snapshot())
    }

    @Test
    fun `a cuaderno that mentions a permanently deleted land brings its record back as Otros terrenos`() = runTest {
        val landStorage = RecordingStore()
        val lands = LandRepository(landStorage, idGenerator = ids())
        val deleted = lands.create(LandDraft("Vieja", "El Llano"), 1)
        lands.moveToRemoved(deleted.id, now = 2)
        landStorage.refuseSnapshotRewrites = true
        lands.permanentlyDelete(deleted.id)
        assertNotNull(landStorage.purgeMarker, "the land copies could not be sanitized, so the marker is pending")
        landStorage.refuseSnapshotRewrites = false

        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = testCuadernoRepository(cuadernoStorage)
        cuadernoStorage.purgeMarker = CuadernoPurgeMarkerFormat.encode(setOf(deleted.id))
        val file = fileCuaderno(landId = deleted.id)
        val controller = LandBackupController(
            lands,
            FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot(), file))),
            this,
            cuadernoRepository = cuaderno,
        )

        controller.chooseFile()
        advanceUntilIdle()
        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.RESTORED, controller.state.notice)
        assertTrue(cuaderno.snapshot().ingresos.any { it.landIds == listOf(deleted.id) }, "the file's record is visible")
        assertTrue(lands.list().none { it.id == deleted.id }, "the land itself stays purged in the land store")
        assertNull(cuadernoStorage.purgeMarker, "the restored id is no longer hidden")
    }

    @Test
    fun `a valid file is previewed and nothing is written until the person confirms`() = runTest {
        val storage = RecordingStore()
        val repository = LandRepository(storage, idGenerator = ids())
        val current = repository.create(LandDraft("Actual", "El Llano"), 1)
        val backup = backupSnapshot()
        val files = FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backup)))
        var restoredCallbacks = 0
        val controller = LandBackupController(repository, files, this, onRestored = { restoredCallbacks++ })
        val writesBefore = storage.writes.toList()

        controller.chooseFile()
        advanceUntilIdle()

        val preview = assertNotNull(controller.state.preview)
        assertEquals(backup, preview.backup)
        assertEquals(1, preview.currentActiveCount)
        assertEquals(0, preview.currentRemovedCount)
        assertNull(preview.cuaderno, "a version 1 file carries no cuaderno")
        assertNull(preview.currentCuaderno)
        assertFalse(preview.replacesCuaderno)
        assertEquals(writesBefore, storage.writes, "a preview writes nothing")
        assertEquals(listOf(current), repository.list())

        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupNotice.RESTORED_LANDS_ONLY, controller.state.notice)
        assertNull(controller.state.preview)
        assertEquals(1, restoredCallbacks)
        assertEquals(backup, repository.snapshot(), "both lists are replaced exactly, nothing merged")
    }

    @Test
    fun `cancelling the preview keeps the current lands`() = runTest {
        val storage = RecordingStore()
        val repository = LandRepository(storage, idGenerator = ids())
        val current = repository.create(LandDraft("Actual", "El Llano"), 1)
        val files = FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot())))
        val controller = LandBackupController(repository, files, this)
        val writesBefore = storage.writes.toList()

        controller.chooseFile()
        advanceUntilIdle()
        controller.dismissPreview()
        controller.confirmRestore()
        advanceUntilIdle()

        assertEquals(LandBackupState(), controller.state)
        assertEquals(writesBefore, storage.writes)
        assertEquals(listOf(current), repository.list())
    }

    @Test
    fun `an invalid file changes neither the store nor its automatic copies`() = runTest {
        val valid = LandBackupFormat.encode(backupSnapshot())
        mapOf(
            LandBackupOpenResult.Opened("no es una copia") to LandBackupNotice.NOT_A_BACKUP,
            LandBackupOpenResult.Opened(valid.take(valid.length - 20)) to LandBackupNotice.DAMAGED,
            LandBackupOpenResult.Opened(
                LandBackupFormat.encodeFile(LandBackupFormat.portable(backupSnapshot()), version = 9),
            ) to LandBackupNotice.UNSUPPORTED_VERSION,
            LandBackupOpenResult.Opened(
                LandBackupFormat.encode(backupSnapshot(), fileCuaderno())
                    .replace("\"cuadernoChecksum\": \"fnv1a64:", "\"cuadernoChecksum\": \"fnv1a64:0"),
            ) to LandBackupNotice.DAMAGED,
            LandBackupOpenResult.Opened(
                LandBackupFormat.encodeFile(
                    LandBackupFormat.portable(
                        LandSnapshot(active = listOf(backupLand("x", "Uno"), backupLand("x", "Dos"))),
                    ),
                ),
            ) to LandBackupNotice.INVALID_CONTENT,
            LandBackupOpenResult.TooLarge to LandBackupNotice.FILE_TOO_LARGE,
            LandBackupOpenResult.Failed to LandBackupNotice.OPEN_FAILED,
        ).forEach { (opened, expected) ->
            val storage = RecordingStore()
            val repository = LandRepository(storage, idGenerator = ids())
            repository.create(LandDraft("Actual", "El Llano"), 1)
            val primary = storage.value
            val copies = storage.snapshots.toList()
            val writes = storage.writes.toList()
            val controller = LandBackupController(repository, FakeFiles(openResult = opened), this)

            controller.chooseFile()
            advanceUntilIdle()

            assertEquals(expected, controller.state.notice, "$opened")
            assertNull(controller.state.preview)
            assertEquals(primary, storage.value)
            assertEquals(copies, storage.snapshots)
            assertEquals(writes, storage.writes, "no write of any kind after $expected")
        }
    }

    @Test
    fun `restore keeps a copy of the current lands before replacing them`() {
        val storage = RecordingStore()
        val repository = LandRepository(storage, idGenerator = ids())
        repository.create(LandDraft("Actual", "El Llano"), 1)
        val before = repository.snapshot()
        storage.writes.clear()

        assertEquals(LandReplaceResult.Replaced, repository.replaceAll(backupSnapshot()))

        assertEquals(listOf("snapshot", "primary", "snapshot"), storage.writes)
        assertEquals(backupSnapshot(), LandSnapshotFormat.unwrap(storage.snapshots[0]))
        assertEquals(before, LandSnapshotFormat.unwrap(storage.snapshots[1]), "the pre-restore state stays recoverable")
    }

    @Test
    fun `a refused pre-restore copy or primary write leaves the lands unchanged`() {
        listOf(
            RecordingStore().apply { refuseSnapshotWritesAfterSetup = true },
            RecordingStore().apply { refusePrimaryWritesAfterSetup = true },
        ).forEach { storage ->
            val repository = LandRepository(storage, idGenerator = ids())
            repository.create(LandDraft("Actual", "El Llano"), 1)
            val before = repository.snapshot()
            val primary = storage.value
            storage.armRefusals()

            assertEquals(LandReplaceResult.StorageFailed, repository.replaceAll(backupSnapshot()))

            assertEquals(primary, storage.value)
            assertEquals(before, repository.snapshot())
        }
    }

    @Test
    fun `an unreadable current store is never overwritten by a restore`() = runTest {
        val storage = RecordingStore()
        storage.value = "land-store-v2\nroto"
        val repository = LandRepository(storage, idGenerator = ids())
        val writes = storage.writes.toList()

        assertEquals(LandReplaceResult.CurrentUnreadable, repository.replaceAll(backupSnapshot()))
        assertEquals("land-store-v2\nroto", storage.value)
        assertEquals(writes, storage.writes)

        val controller = LandBackupController(
            repository,
            FakeFiles(openResult = LandBackupOpenResult.Opened(LandBackupFormat.encode(backupSnapshot()))),
            this,
        )
        controller.chooseFile()
        advanceUntilIdle()
        assertEquals(LandBackupNotice.STORE_UNREADABLE, controller.state.notice)
        assertNull(controller.state.preview)
    }

    @Test
    fun `an old file can bring back a land deleted for good, even with a pending purge marker`() {
        val storage = RecordingStore()
        val repository = LandRepository(storage, idGenerator = ids())
        val land = repository.create(LandDraft("Vieja", "El Llano"), 1)
        val oldFile = LandBackupFormat.encode(repository.snapshot())
        repository.moveToRemoved(land.id, now = 2)
        storage.refuseSnapshotRewrites = true
        repository.permanentlyDelete(land.id)
        assertNotNull(storage.purgeMarker, "the copies could not be sanitized, so the marker is pending")
        storage.refuseSnapshotRewrites = false

        val backup = (LandBackupFormat.decode(oldFile) as LandBackupDecodeResult.Valid).snapshot
        assertEquals(LandReplaceResult.Replaced, repository.replaceAll(backup))

        assertEquals(listOf(land), repository.list())
        assertNull(storage.purgeMarker)
    }

    @Test
    fun `a second tap while a picker is open is ignored`() = runTest {
        val repository = LandRepository(RecordingStore(), idGenerator = ids())
        val files = FakeFiles()
        val controller = LandBackupController(repository, files, this)

        controller.export()
        controller.export()
        controller.chooseFile()
        assertTrue(controller.state.working)
        advanceUntilIdle()

        assertEquals(1, files.saveCalls)
        assertEquals(0, files.openCalls)
    }

    private fun ids(): () -> String {
        var next = 0
        return { "local-${next++}" }
    }
}

private fun seededCuaderno(storage: MemoryCuadernoStorage): CuadernoRepository {
    val repository = testCuadernoRepository(storage)
    repository.createCampaign(marchDraft())
    val campaignId = repository.campaignId()
    repository.createCategory(CategoryDraft("Vivero"))
    repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "10,00"))
    repository.createEntrega(entregaDraft(campaignId, landId = "land-1"))
    repository.createIngreso(ingresoDraft(campaignId, landId = "land-1"))
    return repository
}

private fun fileCuaderno(landId: String = "b-1") = CuadernoBackup(
    campaigns = listOf(PortableCampaign("campaign-file", "2025/2026", "2025-03-01", "2026-02-28")),
    categories = listOf(PortableCategory("cat-file", "Riego")),
    gastos = listOf(
        PortableGasto(
            id = "gasto-file",
            campaignId = "campaign-file",
            shares = listOf(PortableShare(landId, 12_000)),
            split = "EQUAL",
            date = "2025-04-02",
            categoryId = "cat-file",
            amountCents = 12_000,
        ),
    ),
    ingresos = listOf(PortableIngreso("ingreso-file", "campaign-file", listOf(PortableShare(landId, 50_000)), "EQUAL", "2026-01-20", 50_000)),
)

private fun backupLand(id: String, name: String) = Land(
    id = id,
    name = name,
    zone = "Linde del arroyo",
    notes = "Nota del archivo",
    createdAtEpochMillis = 100,
    updatedAtEpochMillis = 200,
)

private fun backupSnapshot() = LandSnapshot(
    active = listOf(backupLand("b-1", "Del archivo"), backupLand("b-2", "Otra del archivo")),
    removed = listOf(RemovedLand(backupLand("b-3", "Eliminada del archivo"), 300)),
)

private class FakeFiles(
    var saveResult: LandBackupSaveResult = LandBackupSaveResult.Saved,
    var openResult: LandBackupOpenResult = LandBackupOpenResult.Cancelled,
) : LandBackupFiles {
    var saved: String? = null
    var savedName: String? = null
    var saveCalls = 0
    var openCalls = 0

    override suspend fun save(suggestedFileName: String, contents: String): LandBackupSaveResult {
        saveCalls++
        savedName = suggestedFileName
        if (saveResult == LandBackupSaveResult.Saved) saved = contents
        return saveResult
    }

    override suspend fun open(): LandBackupOpenResult {
        openCalls++
        return openResult
    }
}

private class RecordingStore : LandStorage, LandSnapshotStorage {
    var value: String? = null
    val snapshots = mutableListOf<String>()
    var purgeMarker: String? = null
    val writes = mutableListOf<String>()
    var refuseSnapshotRewrites = false
    var refuseSnapshotWritesAfterSetup = false
    var refusePrimaryWritesAfterSetup = false
    private var refusePrimary = false
    private var refuseSnapshots = false

    fun armRefusals() {
        refusePrimary = refusePrimaryWritesAfterSetup
        refuseSnapshots = refuseSnapshotWritesAfterSetup
    }

    override fun read(): String? = value

    override fun write(value: String) {
        if (refusePrimary) error("primary refused")
        writes += "primary"
        this.value = value
    }

    override fun readSnapshots(): List<String> = snapshots.toList()

    override fun writeSnapshot(value: String) {
        if (refuseSnapshots) error("copy refused")
        writes += "snapshot"
        snapshots.add(0, value)
        while (snapshots.size > MAX_AUTOMATIC_LAND_SNAPSHOTS) snapshots.removeAt(snapshots.lastIndex)
    }

    override fun replaceSnapshots(values: List<String>) {
        if (refuseSnapshotRewrites) error("copies refused")
        writes += "copies"
        snapshots.clear()
        snapshots.addAll(values.take(MAX_AUTOMATIC_LAND_SNAPSHOTS))
    }

    override fun readPurgeMarker(): String? = purgeMarker

    override fun writePurgeMarker(value: String?) {
        writes += "marker"
        purgeMarker = value
    }
}
