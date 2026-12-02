package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.lands.LandAbsence
import com.jamarglex.manijero.lands.LandBackupDecodeResult
import com.jamarglex.manijero.lands.LandBackupFormat
import com.jamarglex.manijero.lands.LandBackupProblem
import com.jamarglex.manijero.lands.LandSnapshot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Backup `version: 5`: spread gastos and land absences round trip; older files stay ordinary. */
class CuadernoBackupSpreadTest {
    private val lands = LandSnapshot(
        active = listOf(Land("land-1", "El Llano", "Zona", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)),
        absences = listOf(LandAbsence("land-1", 5, 9)),
    )

    private fun cuaderno(): CuadernoSnapshot {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft())
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "300,00").copy(spread = SpreadPlan(3, "2027/2028")))
        return repository.snapshot()
    }

    private fun withVersion(text: String, version: Int): String {
        val file = Json.parseToJsonElement(text).jsonObject
        return Json.encodeToString(JsonElement.serializer(), JsonObject(file + ("version" to JsonPrimitive(version))))
    }

    @Test
    fun `version 5 round trips every spread gasto and the land history`() {
        val text = LandBackupFormat.encode(lands, CuadernoBackup.of(cuaderno()))
        val valid = assertIs<LandBackupDecodeResult.Valid>(LandBackupFormat.decode(text))
        assertEquals(lands.absences, valid.snapshot.absences)
        assertEquals(SpreadPlan(3, "2027/2028"), valid.cuaderno?.toSnapshotOrNull()?.gastos?.single()?.spread)
    }

    @Test
    fun `an older version carrying the new shapes is damaged`() {
        val text = LandBackupFormat.encode(lands, CuadernoBackup.of(cuaderno()))
        assertEquals(LandBackupDecodeResult.Invalid(LandBackupProblem.DAMAGED), LandBackupFormat.decode(withVersion(text, 4)))
    }

    @Test
    fun `an ordinary file omits both new keys and version 1 checksums hold`() {
        val ordinary = LandSnapshot(active = lands.active)
        val text = LandBackupFormat.encode(ordinary, CuadernoBackup.of(CuadernoSnapshot()))
        assertEquals(false, text.contains("absences"))
        assertEquals(false, text.contains("spread"))
        val v1 = LandBackupFormat.encode(lands)
        assertEquals(false, v1.contains("absences"))
        assertIs<LandBackupDecodeResult.Valid>(LandBackupFormat.decode(v1))
    }

    @Test
    fun `a version 4 file without spread imports as not spread`() {
        val text = LandBackupFormat.encode(LandSnapshot(active = lands.active), CuadernoBackup.of(CuadernoSnapshot()))
        val valid = assertIs<LandBackupDecodeResult.Valid>(LandBackupFormat.decode(withVersion(text, 4)))
        assertNull(valid.cuaderno?.toSnapshotOrNull()?.gastos?.firstOrNull()?.spread)
    }
}
