package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.lands.LandBackupDecodeResult
import com.jamarglex.manijero.lands.LandBackupFormat
import com.jamarglex.manijero.lands.LandBackupProblem
import com.jamarglex.manijero.lands.LandSnapshot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/**
 * The cuaderno inside a land backup: the current version carries every share and split, the two
 * older shapes import through the file's own lands, and a file that mixes shapes is damaged.
 */
class CuadernoBackupSharesTest {
    private val lands = LandSnapshot(
        active = listOf(
            Land("land-1", "El Llano", "Zona", createdAtEpochMillis = 0, updatedAtEpochMillis = 0),
            Land("land-2", "La Loma", "Zona", createdAtEpochMillis = 0, updatedAtEpochMillis = 0),
        ),
    )

    private fun cuaderno(): CuadernoSnapshot {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "10,00"))
        repository.createGasto(sharedGastoDraft(campaignId, split = SplitMode.TREES, amount = "10,01"))
        repository.createIngreso(sharedIngresoDraft(campaignId, amount = "50,01"))
        return repository.snapshot()
    }

    private fun decoded(text: String): LandBackupDecodeResult = LandBackupFormat.decode(text)

    /**
     * Rewrites a current file as the version 3 shape and gives it the checksum that shape carries: a
     * one-land record names its land, a shared gasto becomes a general one (no land), and a shared
     * ingreso keeps its first land, as that version could only hold.
     */
    private fun olderFile(): String {
        val file = Json.parseToJsonElement(LandBackupFormat.encode(lands, CuadernoBackup.of(cuaderno()))).jsonObject
        val section = file.getValue("cuaderno").jsonObject
        fun legacy(record: JsonElement, general: Boolean): JsonElement {
            val fields = record.jsonObject.toMutableMap()
            val shares = fields.remove("shares")!!.jsonArray
            fields.remove("split")
            if (shares.size == 1 || !general) fields["landId"] = shares.first().jsonObject.getValue("landId")
            return JsonObject(fields)
        }
        val converted = JsonObject(
            section + mapOf(
                "gastos" to JsonArray(section.getValue("gastos").jsonArray.map { legacy(it, general = true) }),
                "ingresos" to JsonArray(section.getValue("ingresos").jsonArray.map { legacy(it, general = false) }),
            ),
        )
        return Json.encodeToString(
            JsonElement.serializer(),
            JsonObject(
                file + mapOf(
                    "version" to JsonPrimitive(3),
                    "cuaderno" to converted,
                    "cuadernoChecksum" to JsonPrimitive(LandBackupFormat.cuadernoChecksumOf(converted)),
                ),
            ),
        )
    }

    @Test
    fun a_current_file_round_trips_every_share_and_split() {
        val snapshot = cuaderno()
        val text = LandBackupFormat.encode(lands, CuadernoBackup.of(snapshot))

        val valid = assertIs<LandBackupDecodeResult.Valid>(decoded(text))

        assertEquals(snapshot, valid.cuaderno?.toSnapshotOrNull())
        assertEquals(5, Json.parseToJsonElement(text).jsonObject.getValue("version").jsonPrimitive.content.toInt())
        assertEquals(
            listOf(SplitMode.EQUAL, SplitMode.TREES),
            valid.cuaderno?.toSnapshotOrNull()?.gastos?.map { it.split },
        )
    }

    @Test
    fun a_version_3_file_keeps_its_one_land_records_and_splits_a_general_gasto_over_the_files_own_lands() {
        val valid = assertIs<LandBackupDecodeResult.Valid>(decoded(olderFile()))
        val snapshot = assertNotNull(valid.cuaderno?.toSnapshotOrNull())

        assertEquals(listOf("land-1"), snapshot.gastos.first().landIds)
        val general = snapshot.gastos.last()
        assertEquals(listOf("land-1", "land-2"), general.landIds, "the general gasto is split over the file's lands")
        assertEquals(1_001L, general.totalCents)
        assertEquals(listOf(501L, 500L), general.shares.map { it.cents })
        assertEquals(listOf("land-1"), snapshot.ingresos.single().landIds, "an ingreso keeps the one land it named")
    }

    @Test
    fun a_file_mixing_old_and_new_shapes_is_damaged() {
        val file = Json.parseToJsonElement(LandBackupFormat.encode(lands, CuadernoBackup.of(cuaderno()))).jsonObject
        val oldVersion = Json.encodeToString(JsonElement.serializer(), JsonObject(file + ("version" to JsonPrimitive(3))))

        assertEquals(
            LandBackupDecodeResult.Invalid(LandBackupProblem.INVALID_CONTENT),
            decoded(oldVersion),
            "a version 3 file may not carry shares",
        )
    }

    @Test
    fun the_lands_only_version_is_untouched() {
        val text = LandBackupFormat.encode(lands)

        val valid = assertIs<LandBackupDecodeResult.Valid>(decoded(text))
        assertEquals(null, valid.cuaderno)
    }

    @Test
    fun a_version_3_file_whose_lands_are_all_removed_keeps_its_general_gasto_unassigned() {
        val removedOnly = LandSnapshot(removed = lands.active.map { com.jamarglex.manijero.lands.RemovedLand(it, 1) })
        val file = Json.parseToJsonElement(olderFile()).jsonObject
        // Rebuild a file whose lands are all removed around the same older cuaderno section.
        val rebuilt = Json.parseToJsonElement(LandBackupFormat.encode(removedOnly, CuadernoBackup.of(CuadernoSnapshot()))).jsonObject
        val section = file.getValue("cuaderno")
        val withOldSection = Json.encodeToString(
            JsonElement.serializer(),
            JsonObject(
                rebuilt + mapOf(
                    "version" to JsonPrimitive(3),
                    "cuaderno" to section,
                    "cuadernoChecksum" to JsonPrimitive(LandBackupFormat.cuadernoChecksumOf(section)),
                ),
            ),
        )

        val valid = assertIs<LandBackupDecodeResult.Valid>(decoded(withOldSection))
        val snapshot = assertNotNull(valid.cuaderno?.toSnapshotOrNull())

        assertEquals(listOf("land-1"), snapshot.gastos.first().landIds)
        assertEquals(true, snapshot.gastos.last().isUnassigned)
        assertEquals(1_001L, snapshot.gastos.last().totalCents)
    }
}
