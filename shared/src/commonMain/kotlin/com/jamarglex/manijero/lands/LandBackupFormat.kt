package com.jamarglex.manijero.lands

import com.jamarglex.manijero.cuaderno.CuadernoBackup
import com.jamarglex.manijero.cuaderno.CuadernoBackupFormat
import com.jamarglex.manijero.cuaderno.CuadernoBackupShape
import com.jamarglex.manijero.cuaderno.toShareLands
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * The largest portable backup file the app reads or writes, in UTF-8 bytes.
 *
 * A complete record — a land or an apunte — is well under a kilobyte, so this leaves room for tens of
 * thousands of records while refusing to load an unrelated large file (a photo, a video) into memory.
 * The exporter refuses to write a file above this size, so the app never produces a file it would
 * then reject.
 */
const val MAX_BACKUP_BYTES: Int = 8 * 1024 * 1024

/** The file name the save dialog suggests. The person can change it and its location. */
const val LAND_BACKUP_SUGGESTED_FILE_NAME: String = "manijero-copia.json"

/** Why a file was not accepted as a backup. Every case leaves the store and its copies untouched. */
enum class LandBackupProblem {
    /** The file is larger than [MAX_BACKUP_BYTES]. */
    TOO_LARGE,

    /** The file is not a Manijero backup at all (another document, a photo, random text). */
    NOT_A_BACKUP,

    /** The file is a Manijero backup of a format version this app does not read. */
    UNSUPPORTED_VERSION,

    /** The file claims to be a backup but is truncated, malformed, or fails an integrity check. */
    DAMAGED,

    /** The file is well formed but a record breaks a stored rule (a repeated id, a blank zone…). */
    INVALID_CONTENT,
}

/**
 * The outcome of reading one candidate backup file: the complete aggregates, or why it was refused.
 *
 * [Valid.cuaderno] is `null` for a `version: 1` file, which carries lands only; the preview says so
 * and a restore of it never touches the cuaderno.
 */
sealed interface LandBackupDecodeResult {
    data class Valid(
        val snapshot: LandSnapshot,
        val cuaderno: CuadernoBackup? = null,
    ) : LandBackupDecodeResult

    data class Invalid(val problem: LandBackupProblem) : LandBackupDecodeResult
}

/**
 * The portable backup: one plaintext JSON file that Android and Desktop both write and read, holding
 * the lands **and** the whole cuaderno.
 *
 * This is the **external** contract, deliberately separate from the private `land-store-v3` and
 * `cuaderno-store-v4` codecs: the private stores may change shape without breaking files people keep.
 *
 * ```json
 * {
 *   "format": "manijero-land-backup",
 *   "version": 5,
 *   "checksum": "fnv1a64:<hex over lands>",
 *   "lands": { "active": [ … ], "removed": [ … ] },
 *   "cuaderno": { "campaigns": [ … ], "categories": [ … ], "gastos": [ … ], … },
 *   "cuadernoChecksum": "fnv1a64:<hex over cuaderno>"
 * }
 * ```
 *
 * - Only land and cuaderno data is written: no chat history, request log, device identifier, account,
 *   or service data. An absent optional value is omitted, never written as zero or as an empty string.
 * - `checksum` is FNV-1a 64 over the compact canonical JSON of `lands`, byte-for-byte the `version: 1`
 *   definition, so a file without a cuaderno is exactly what the earlier exporter wrote.
 *   `cuadernoChecksum` is the same over the compact canonical JSON of `cuaderno`, so damage in either
 *   section is reported on its own and a file is never half-imported.
 * - [decode] validates the **whole** file before anything else may look at it: size, format marker,
 *   version, strict shape (unknown or missing keys are refused), both checksums, every record value,
 *   and ids unique across all five cuaderno lists. It returns the aggregates only when every record
 *   is valid.
 * - The cuaderno section stays opaque here: it is validated by
 *   [com.jamarglex.manijero.cuaderno.CuadernoBackup], so this file never reads a gasto, entrega,
 *   campaña, or category field.
 */
object LandBackupFormat {
    const val FORMAT: String = "manijero-land-backup"

    /** The version this app writes: as [SHARES_VERSION], plus spread gastos and the land removal history. */
    const val VERSION: Int = 5

    /** The version whose gastos and ingresos carry shares but no spread; still read. */
    const val SHARES_VERSION: Int = 4

    /** The version whose gastos and ingresos name one `landId` each (a general gasto has none); still read. */
    const val ONE_LAND_VERSION: Int = 3

    /** The version that held lands and a cuaderno whose ingresos carry no category; still read. */
    const val NO_INGRESO_CATEGORY_VERSION: Int = 2

    /** The earlier version, which holds lands only and keeps restoring exactly as before. */
    const val LANDS_ONLY_VERSION: Int = 1

    private const val CHECKSUM_PREFIX = "fnv1a64:"
    private const val BYTE_ORDER_MARK = '﻿'

    private val fileJson = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val canonicalJson = Json {
        encodeDefaults = true
        explicitNulls = false
    }

    // Strict reading: unknown keys, lenient literals, and NaN/Infinity are refused.
    private val strictJson = Json {
        ignoreUnknownKeys = false
        isLenient = false
        explicitNulls = false
        allowSpecialFloatingPointValues = false
    }

    /**
     * A file that carries lands only (`version: 1`), which is what a host with no cuaderno store
     * exports and what every earlier export already is.
     */
    fun encode(snapshot: LandSnapshot): String =
        encodeFile(snapshot.copy(absences = emptyList()).toPortable(), version = LANDS_ONLY_VERSION)

    /** The complete backup file for both stores, active and removed lands in their stored order. */
    fun encode(snapshot: LandSnapshot, cuaderno: CuadernoBackup): String =
        encodeFile(snapshot.toPortable(), cuaderno, version = VERSION)

    /**
     * Writes [lands] (and [cuaderno] when given) as a file with correct checksums; tests use it to
     * build well-formed edge cases.
     */
    internal fun encodeFile(
        lands: PortableLands,
        cuaderno: CuadernoBackup? = null,
        version: Int = LANDS_ONLY_VERSION,
    ): String {
        val file = PortableLandBackupFile(
            format = FORMAT,
            version = version,
            checksum = checksumOf(lands),
            lands = lands,
            cuaderno = cuaderno?.let { canonicalJson.encodeToJsonElement(CuadernoBackup.serializer(), it) },
            cuadernoChecksum = cuaderno?.let { checksumOfCuaderno(canonicalCuaderno(it)) },
        )
        return fileJson.encodeToString(PortableLandBackupFile.serializer(), file) + "\n"
    }

    internal fun portable(snapshot: LandSnapshot): PortableLands = snapshot.toPortable()

    /** The checksum a file must carry for the cuaderno [element] it holds; tests build edge cases. */
    internal fun cuadernoChecksumOf(element: JsonElement): String =
        checksumOfCuaderno(canonicalJson.encodeToString(JsonElement.serializer(), element))

    /** Reads one candidate file completely; nothing is returned unless the whole file is valid. */
    fun decode(text: String): LandBackupDecodeResult {
        if (text.length > MAX_BACKUP_BYTES) return invalid(LandBackupProblem.TOO_LARGE)
        val content = text.removePrefix(BYTE_ORDER_MARK.toString())
        val element = runCatching { strictJson.parseToJsonElement(content) }.getOrNull()
            ?: return invalid(
                if (content.contains(FORMAT)) LandBackupProblem.DAMAGED else LandBackupProblem.NOT_A_BACKUP,
            )
        val header = element as? JsonObject ?: return invalid(LandBackupProblem.NOT_A_BACKUP)
        val format = header["format"] as? JsonPrimitive
        if (format == null || !format.isString || format.content != FORMAT) {
            return invalid(LandBackupProblem.NOT_A_BACKUP)
        }
        val version = (header["version"] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
            ?: return invalid(LandBackupProblem.DAMAGED)
        if (version !in setOf(VERSION, SHARES_VERSION, ONE_LAND_VERSION, NO_INGRESO_CATEGORY_VERSION, LANDS_ONLY_VERSION)) {
            return invalid(LandBackupProblem.UNSUPPORTED_VERSION)
        }
        return if (version == LANDS_ONLY_VERSION) {
            decodeLandsOnly(element)
        } else {
            decodeBoth(
                element,
                version,
                when (version) {
                    VERSION -> CuadernoBackupShape.SPREAD
                    SHARES_VERSION -> CuadernoBackupShape.SHARES
                    ONE_LAND_VERSION -> CuadernoBackupShape.ONE_LAND
                    else -> CuadernoBackupShape.NO_INGRESO_CATEGORY
                },
            )
        }
    }

    private fun decodeLandsOnly(element: JsonElement): LandBackupDecodeResult {
        // Unknown keys are refused, so a `version: 1` file that also carries a cuaderno is damaged.
        val file = runCatching {
            strictJson.decodeFromJsonElement(PortableLandsOnlyBackupFile.serializer(), element)
        }.getOrNull() ?: return invalid(LandBackupProblem.DAMAGED)
        if (file.checksum != checksumOf(file.lands)) return invalid(LandBackupProblem.DAMAGED)
        // The removal history belongs to `version: 5`; an older file that carries it mixes the shapes.
        if (file.lands.absences != null) return invalid(LandBackupProblem.DAMAGED)
        val snapshot = file.lands.toSnapshotOrNull() ?: return invalid(LandBackupProblem.INVALID_CONTENT)
        if (!hasUniqueIds(snapshot)) return invalid(LandBackupProblem.INVALID_CONTENT)
        return LandBackupDecodeResult.Valid(snapshot, cuaderno = null)
    }

    private fun decodeBoth(element: JsonElement, version: Int, shape: CuadernoBackupShape): LandBackupDecodeResult {
        val file = runCatching {
            strictJson.decodeFromJsonElement(PortableLandBackupFile.serializer(), element)
        }.getOrNull() ?: return invalid(LandBackupProblem.DAMAGED)
        if (file.checksum != checksumOf(file.lands)) return invalid(LandBackupProblem.DAMAGED)
        if (version != VERSION && file.lands.absences != null) return invalid(LandBackupProblem.DAMAGED)
        // Both keys are written by this app and their absence half-imports a file, so either one
        // missing is damage rather than an older shape.
        val cuadernoElement = file.cuaderno ?: return invalid(LandBackupProblem.DAMAGED)
        val cuadernoChecksum = file.cuadernoChecksum ?: return invalid(LandBackupProblem.DAMAGED)
        if (cuadernoChecksum != cuadernoChecksumOf(cuadernoElement)) {
            return invalid(LandBackupProblem.DAMAGED)
        }
        val snapshot = file.lands.toSnapshotOrNull() ?: return invalid(LandBackupProblem.INVALID_CONTENT)
        if (!hasUniqueIds(snapshot)) return invalid(LandBackupProblem.INVALID_CONTENT)
        // The file's own lands migrate an older cuaderno, so the section is read after them.
        val fileLands = snapshot.active.toShareLands(active = true) +
            snapshot.removed.map { it.land }.toShareLands(active = false)
        val cuaderno = CuadernoBackupFormat.fromJson(cuadernoElement, shape, fileLands)
            ?: return invalid(LandBackupProblem.INVALID_CONTENT)
        if (cuaderno.toSnapshotOrNull() == null) return invalid(LandBackupProblem.INVALID_CONTENT)
        return LandBackupDecodeResult.Valid(snapshot, cuaderno)
    }

    private fun checksumOf(lands: PortableLands): String =
        CHECKSUM_PREFIX + fnv1a64Hex(canonicalJson.encodeToString(PortableLands.serializer(), lands))

    private fun canonicalCuaderno(cuaderno: CuadernoBackup): String =
        canonicalJson.encodeToString(CuadernoBackup.serializer(), cuaderno)

    private fun checksumOfCuaderno(canonicalCuaderno: String): String =
        CHECKSUM_PREFIX + fnv1a64Hex(canonicalCuaderno)

    private fun hasUniqueIds(snapshot: LandSnapshot): Boolean {
        val ids = snapshot.active.map { it.id } + snapshot.removed.map { it.land.id }
        return ids.size == ids.toSet().size
    }

    private fun invalid(problem: LandBackupProblem) = LandBackupDecodeResult.Invalid(problem)
}

@Serializable
internal data class PortableLandsOnlyBackupFile(
    val format: String,
    val version: Int,
    val checksum: String,
    val lands: PortableLands,
)

@Serializable
internal data class PortableLandBackupFile(
    val format: String,
    val version: Int,
    val checksum: String,
    val lands: PortableLands,
    val cuaderno: JsonElement? = null,
    val cuadernoChecksum: String? = null,
)

@Serializable
internal data class PortableLands(
    val active: List<PortableLand>,
    val removed: List<PortableRemovedLand>,
    /** The closed removal periods (`version: 5`); omitted, not empty, when there are none. */
    val absences: List<PortableAbsence>? = null,
)

@Serializable
internal data class PortableAbsence(
    val landId: String,
    val removedAtEpochMillis: Long,
    val recoveredAtEpochMillis: Long,
)

@Serializable
internal data class PortableRemovedLand(
    val land: PortableLand,
    val removedAtEpochMillis: Long,
)

/**
 * One land in the portable file. Enum values are written by their stable names; they are kept as
 * text here so an unknown value is reported as invalid content instead of a parser failure.
 */
@Serializable
internal data class PortableLand(
    val id: String,
    val name: String,
    val zone: String,
    val municipality: String? = null,
    val waterRegime: String,
    val productionMethod: String,
    val variety: String,
    val varietyOther: String? = null,
    val areaHectares: Double? = null,
    val treeCount: Int? = null,
    val notes: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

private fun LandSnapshot.toPortable() = PortableLands(
    active = active.map { it.toPortable() },
    removed = removed.map { PortableRemovedLand(it.land.toPortable(), it.removedAtEpochMillis) },
    absences = absences.takeIf { it.isNotEmpty() }?.map {
        PortableAbsence(it.landId, it.removedAtEpochMillis, it.recoveredAtEpochMillis)
    },
)

private fun Land.toPortable() = PortableLand(
    id = id,
    name = name,
    zone = zone,
    municipality = municipality,
    waterRegime = waterRegime.name,
    productionMethod = productionMethod.name,
    variety = variety.name,
    varietyOther = varietyOther,
    areaHectares = areaHectares,
    treeCount = treeCount,
    notes = notes,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

private fun PortableLands.toSnapshotOrNull(): LandSnapshot? {
    val activeLands = active.map { it.toLandOrNull() ?: return null }
    val removedLands = removed.map { removed ->
        RemovedLand(
            land = removed.land.toLandOrNull() ?: return null,
            removedAtEpochMillis = removed.removedAtEpochMillis,
        )
    }
    val knownIds = activeLands.map { it.id } + removedLands.map { it.land.id }
    val closed = absences.orEmpty().map { absence ->
        if (absence.landId !in knownIds || absence.recoveredAtEpochMillis < absence.removedAtEpochMillis) return null
        LandAbsence(absence.landId, absence.removedAtEpochMillis, absence.recoveredAtEpochMillis)
    }
    return LandSnapshot(active = activeLands, removed = removedLands, absences = closed)
}

/**
 * One record, or `null` when any value breaks a rule every stored land satisfies: a non-empty id and
 * name, a non-blank zone, known enum names, custom variety text only (and always) for `OTHER`, a
 * finite non-negative surface, at least one tree, and no empty text standing in for an absent value.
 */
private fun PortableLand.toLandOrNull(): Land? {
    if (id.isEmpty() || name.isEmpty() || zone.isBlank()) return null
    val water = WaterRegime.entries.firstOrNull { it.name == waterRegime } ?: return null
    val production = ProductionMethod.entries.firstOrNull { it.name == productionMethod } ?: return null
    val landVariety = LandVariety.entries.firstOrNull { it.name == variety } ?: return null
    if (landVariety == LandVariety.OTHER) {
        if (varietyOther.isNullOrBlank()) return null
    } else if (varietyOther != null) {
        return null
    }
    val area = areaHectares
    if (area != null && (!area.isFinite() || area < 0.0)) return null
    val trees = treeCount
    if (trees != null && trees < 1) return null
    if (municipality?.isEmpty() == true || notes?.isEmpty() == true) return null
    return Land(
        id = id,
        name = name,
        zone = zone,
        municipality = municipality,
        waterRegime = water,
        productionMethod = production,
        variety = landVariety,
        varietyOther = varietyOther,
        areaHectares = area,
        treeCount = trees,
        notes = notes,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
}
