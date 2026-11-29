package com.jamarglex.manijero.lands

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jamarglex.manijero.cuaderno.CuadernoBackup
import com.jamarglex.manijero.cuaderno.CuadernoBackupCounts
import com.jamarglex.manijero.cuaderno.CuadernoReplaceResult
import com.jamarglex.manijero.cuaderno.CuadernoRepository
import com.jamarglex.manijero.cuaderno.CuadernoSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Composition-scoped owner of the portable backup flow. It applies the pure [reduce] reducer and runs
 * the single in-flight picker or write on [scope], so the screen never touches a file itself.
 *
 * - [export] reads the whole land aggregate and, when [cuadernoRepository] is present, the whole
 *   cuaderno **through its own read path** before anything is encoded: a cuaderno that cannot be read
 *   refuses the export instead of writing a file that claims an empty one. The encoded file is decoded
 *   once more, so an export never writes a copy this app would refuse to restore. It writes nothing
 *   locally.
 * - [chooseFile] reads one file and validates **all** of it before anything else happens. A refused
 *   file only produces a message: neither repository is called for writing, so neither store nor any
 *   automatic copy can change. A file with a cuaderno also needs both stores readable before its
 *   preview is offered; a `version: 1` file never reads the cuaderno at all.
 * - [confirmRestore] is the only path that writes, and only for the preview the person is looking at.
 *   The cuaderno and its purge marker are read before the land write, then the lands are replaced and
 *   then the cuaderno. The two stores are not one transaction: a cuaderno refusal after a land success
 *   says exactly that and keeps the preview so the same file can be confirmed again.
 * - [onRestored] lets the caller re-read the lists afterwards.
 *
 * Thrown failures are mapped to payload-free notices; no file content, land value, or exception text
 * is logged or shown.
 */
class LandBackupController(
    private val repository: LandRepository,
    private val files: LandBackupFiles,
    private val scope: CoroutineScope,
    private val cuadernoRepository: CuadernoRepository? = null,
    private val onRestored: () -> Unit = {},
) {
    var state: LandBackupState by mutableStateOf(LandBackupState())
        private set

    fun reset() {
        if (!state.working) state = state.reduce(LandBackupAction.Reset)
    }

    fun export() = runExclusive(LandBackupNotice.EXPORT_FAILED) {
        val snapshot = runCatching { repository.snapshot() }.getOrNull()
            ?: return@runExclusive finish(LandBackupNotice.STORE_UNREADABLE)
        val contents = when (val cuaderno = readCuadernoForExport()) {
            ExportCuaderno.Unreadable -> return@runExclusive finish(LandBackupNotice.CUADERNO_UNREADABLE)
            ExportCuaderno.Absent -> LandBackupFormat.encode(snapshot)
            is ExportCuaderno.Read -> LandBackupFormat.encode(snapshot, CuadernoBackup.of(cuaderno.snapshot))
        }
        if (contents.encodeToByteArray().size > MAX_BACKUP_BYTES) {
            return@runExclusive finish(LandBackupNotice.EXPORT_FAILED)
        }
        // A store can be readable and still hold something the reader refuses, such as one id shared
        // by a gasto and an ingreso. Saving it would tell the person the copy is safe when this very
        // app could not restore it, so the export refuses what the restore would refuse.
        if (LandBackupFormat.decode(contents) !is LandBackupDecodeResult.Valid) {
            return@runExclusive finish(LandBackupNotice.EXPORT_FAILED)
        }
        val result = files.save(LAND_BACKUP_SUGGESTED_FILE_NAME, contents)
        finish(
            when (result) {
                LandBackupSaveResult.Saved -> LandBackupNotice.EXPORTED
                LandBackupSaveResult.Cancelled -> null
                LandBackupSaveResult.Failed -> LandBackupNotice.EXPORT_FAILED
            },
        )
    }

    fun chooseFile() = runExclusive(LandBackupNotice.OPEN_FAILED) {
        val text = when (val opened = files.open()) {
            is LandBackupOpenResult.Opened -> opened.text
            LandBackupOpenResult.Cancelled -> return@runExclusive finish(null)
            LandBackupOpenResult.TooLarge -> return@runExclusive finish(LandBackupNotice.FILE_TOO_LARGE)
            LandBackupOpenResult.Failed -> return@runExclusive finish(LandBackupNotice.OPEN_FAILED)
        }
        val valid = when (val decoded = LandBackupFormat.decode(text)) {
            is LandBackupDecodeResult.Valid -> decoded
            is LandBackupDecodeResult.Invalid -> return@runExclusive finish(decoded.problem.toNotice())
        }
        val current = runCatching { repository.snapshot() }.getOrNull()
            ?: return@runExclusive finish(LandBackupNotice.STORE_UNREADABLE)
        val cuaderno = valid.cuaderno
        val currentCuaderno = if (cuaderno == null) {
            null
        } else {
            val deviceCuaderno = runCatching { cuadernoRepository?.snapshot() }.getOrNull()
                ?: return@runExclusive finish(LandBackupNotice.CUADERNO_UNREADABLE)
            CuadernoBackupCounts.of(deviceCuaderno)
        }
        state = state.reduce(
            LandBackupAction.PreviewReady(
                LandBackupPreview(
                    backup = valid.snapshot,
                    currentActiveCount = current.active.size,
                    currentRemovedCount = current.removed.size,
                    cuaderno = cuaderno,
                    currentCuaderno = currentCuaderno,
                ),
            ),
        )
    }

    fun confirmRestore() {
        val preview = state.preview ?: return
        runExclusive(LandBackupNotice.RESTORE_FAILED) {
            val cuaderno = preview.cuaderno
            val deviceCuaderno = if (cuaderno == null) {
                null
            } else {
                // Read the cuaderno and its purge marker before the land write, so an unreadable
                // cuaderno costs nothing and no store is left half restored.
                readDeviceCuaderno() ?: return@runExclusive finish(LandBackupNotice.CUADERNO_UNREADABLE)
            }
            when (runCatching { repository.replaceAll(preview.backup) }.getOrNull()) {
                LandReplaceResult.Replaced -> Unit
                LandReplaceResult.CurrentUnreadable -> return@runExclusive finish(LandBackupNotice.STORE_UNREADABLE)
                LandReplaceResult.StorageFailed, null -> return@runExclusive finish(LandBackupNotice.RESTORE_FAILED)
            }
            if (cuaderno == null || deviceCuaderno == null) {
                state = state.reduce(LandBackupAction.RestoredLandsOnly)
                onRestored()
                return@runExclusive
            }
            val replacement = cuaderno.toSnapshotOrNull()
            val repository = cuadernoRepository
            if (replacement == null || repository == null) {
                onRestored()
                return@runExclusive finish(LandBackupNotice.CUADERNO_RESTORE_FAILED)
            }
            when (runCatching { repository.replaceAll(replacement, fileLandIds(preview)) }.getOrNull()) {
                CuadernoReplaceResult.Replaced -> {
                    state = state.reduce(LandBackupAction.Restored)
                    onRestored()
                }

                // The lands are the file's and the cuaderno is still this device's previous one; the
                // preview stays so confirming the same file again completes the restore.
                CuadernoReplaceResult.CurrentUnreadable,
                CuadernoReplaceResult.StorageFailed,
                null,
                -> {
                    onRestored()
                    finish(LandBackupNotice.CUADERNO_RESTORE_FAILED)
                }
            }
        }
    }

    fun dismissPreview() {
        if (!state.working) state = state.reduce(LandBackupAction.PreviewDismissed)
    }

    private fun finish(notice: LandBackupNotice?) {
        state = state.reduce(LandBackupAction.Finished(notice))
    }

    /** What the export found about the cuaderno: absent on this host, read, or unreadable. */
    private sealed interface ExportCuaderno {
        data object Absent : ExportCuaderno
        data object Unreadable : ExportCuaderno
        data class Read(val snapshot: CuadernoSnapshot) : ExportCuaderno
    }

    private fun readCuadernoForExport(): ExportCuaderno {
        val repository = cuadernoRepository ?: return ExportCuaderno.Absent
        val snapshot = runCatching { repository.snapshot() }.getOrNull() ?: return ExportCuaderno.Unreadable
        return ExportCuaderno.Read(snapshot)
    }

    private fun readDeviceCuaderno(): CuadernoSnapshot? =
        runCatching { cuadernoRepository?.snapshot() }.getOrNull()

    /** Every land id the file names, in its land lists or only in a cuaderno record. */
    private fun fileLandIds(preview: LandBackupPreview): Set<String> = buildSet {
        preview.backup.active.forEach { add(it.id) }
        preview.backup.removed.forEach { add(it.land.id) }
        preview.cuaderno?.landIds()?.let(::addAll)
    }

    /** Runs one picker/write at a time; an unexpected failure ends with [failureNotice]. */
    private fun runExclusive(failureNotice: LandBackupNotice, block: suspend () -> Unit) {
        if (state.working) return
        state = state.reduce(LandBackupAction.Started)
        scope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                state = state.reduce(LandBackupAction.Finished(null))
                throw cancellation
            } catch (_: Exception) {
                finish(failureNotice)
            }
        }
    }
}
