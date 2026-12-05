package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoPurgeTest {
    @Test
    fun purging_a_land_removes_only_its_records_from_the_primary_and_every_copy() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val before = repository.snapshot()
        val general = before.gastos.first { it.onlyLandId == null }
        val otherLand = before.gastos.first { it.onlyLandId == "land-2" }

        assertEquals(CuadernoPurgeResult.Done, repository.purgeLand("land-1"))

        val after = repository.snapshot()
        assertEquals(
            listOf(otherLand, general.copy(shares = listOf(LandShare("land-2", 3_000)))),
            after.gastos,
            "a shared gasto keeps the other land's whole part and re-splits the rest",
        )
        assertEquals(emptyList(), after.entregas.filter { it.landId == "land-1" })
        assertEquals(emptyList(), after.ingresos.filter { it.includes("land-1") })
        assertEquals(1, after.campaigns.size, "the campaña is not a record of a land")
        assertEquals(1, after.categories.size)
        assertNull(storage.purgeMarker, "a complete purge clears its marker")
        assertTrue(storage.copies.isNotEmpty())
        storage.copies.forEach { copy ->
            val decoded = assertNotNull(CuadernoSnapshotFormat.unwrap(copy))
            assertTrue(decoded.gastos.none { it.includes("land-1") })
            assertTrue(decoded.entregas.none { it.landId == "land-1" })
            assertTrue(decoded.ingresos.none { it.includes("land-1") })
            assertTrue(copy.contains("land-2"), "the other land's record stays in the copy")
        }
        assertTrue(
            storage.copies.none { it.contains("land-1") },
            "no retained copy keeps the purged land id",
        )
    }

    @Test
    fun a_refused_primary_rewrite_leaves_a_durable_marker_and_reads_hide_the_records() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val ids = CuadernoIds()
        storage.refusePrimaryWrite = true

        assertEquals(CuadernoPurgeResult.Pending, repository.purgeLand("land-1"))
        assertNotNull(storage.purgeMarker)
        assertTrue(repository.snapshot().gastos.none { it.includes("land-1") })

        val reopened = testCuadernoRepository(storage, ids)
        assertTrue(reopened.snapshot().entregas.none { it.landId == "land-1" })
        assertTrue(reopened.snapshot().ingresos.none { it.includes("land-1") })

        storage.refusePrimaryWrite = false
        assertEquals(CuadernoPurgeResult.Done, reopened.purgeLand("land-1"))
        assertNull(storage.purgeMarker)
        assertTrue(storage.copies.none { it.contains("land-1") })
    }

    @Test
    fun a_refused_copy_rewrite_is_pending_and_a_later_call_finishes_it() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        storage.refuseCopyWrite = true

        assertEquals(CuadernoPurgeResult.Pending, repository.purgeLand("land-1"))
        assertNotNull(storage.purgeMarker)
        assertEquals(emptyList(), repository.snapshot().gastos.filter { it.includes("land-1") })
        assertTrue(storage.copies.any { it.contains("land-1") }, "the old bytes are still there")

        storage.refuseCopyWrite = false
        assertEquals(CuadernoPurgeResult.Done, repository.purgeLand("land-1"))
        assertNull(storage.purgeMarker)
        assertTrue(storage.copies.none { it.contains("land-1") })
    }

    @Test
    fun a_new_record_for_a_land_still_held_by_the_marker_is_refused() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        storage.refuseCopyWrite = true
        assertEquals(CuadernoPurgeResult.Pending, repository.purgeLand("land-1"))
        val writes = storage.primaryWrites

        assertEquals(
            CuadernoWriteResult.Missing,
            repository.createGasto(gastoDraft(repository.campaignId(), amount = "5,00")),
        )
        assertEquals(
            CuadernoWriteResult.Missing,
            repository.createIngreso(ingresoDraft(repository.campaignId())),
        )
        assertEquals(writes, storage.primaryWrites)
    }

    @Test
    fun a_land_with_no_records_is_done_without_any_write() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val writes = storage.primaryWrites

        assertEquals(CuadernoPurgeResult.Done, repository.purgeLand("land-9"))
        assertEquals(writes, storage.primaryWrites)
        assertNull(storage.purgeMarker)
    }

    @Test
    fun an_unreadable_store_refuses_the_purge_and_hides_nothing() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        storage.primary = "esto no es un cuaderno"
        storage.copies.clear()

        assertEquals(CuadernoPurgeResult.StorageFailed, repository.purgeLand("land-1"))
        assertNull(storage.purgeMarker)
    }

    @Test
    fun a_refused_marker_write_reports_a_storage_failure_and_hides_nothing() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val before = repository.snapshot()
        val writes = storage.primaryWrites
        storage.refuseMarkerWrite = true

        assertEquals(CuadernoPurgeResult.StorageFailed, repository.purgeLand("land-1"))

        assertNull(storage.purgeMarker, "a refused marker leaves nothing pending")
        assertEquals(writes, storage.primaryWrites, "nothing was rewritten")
        assertEquals(before, repository.snapshot(), "every record is still readable")
        assertTrue(before.gastos.any { it.includes("land-1") })
    }

    @Test
    fun a_refused_marker_read_is_reported_instead_of_escaping() {
        val purgeStorage = MemoryCuadernoStorage()
        val purgeRepository = seededRepository(purgeStorage)
        val before = purgeRepository.snapshot()
        purgeStorage.refuseMarkerReadAfter = 1

        assertEquals(CuadernoPurgeResult.StorageFailed, purgeRepository.purgeLand("land-1"))
        assertNull(purgeStorage.purgeMarker, "a failed marker read writes no marker")

        purgeStorage.refuseMarkerReadAfter = null
        assertEquals(before, purgeRepository.snapshot(), "every record is still readable")

        val writeStorage = MemoryCuadernoStorage()
        val writeRepository = seededRepository(writeStorage)
        val campaignId = writeRepository.campaignId()
        val ingresos = writeRepository.snapshot().ingresos
        val target = ingresos.first { it.includes("land-1") }
        val writes = writeStorage.primaryWrites
        writeStorage.refuseMarkerReadAfter = 1

        assertEquals(
            CuadernoWriteResult.StorageFailed,
            writeRepository.updateIngreso(target.id, ingresoDraft(campaignId, amount = "125,75")),
            "the write guard reports the failed marker read instead of letting it escape",
        )
        assertEquals(writes, writeStorage.primaryWrites, "nothing is written")

        writeStorage.refuseMarkerReadAfter = null
        assertEquals(ingresos, writeRepository.snapshot().ingresos)
    }

    private fun seededRepository(storage: MemoryCuadernoStorage): CuadernoRepository {
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        repository.createCategory(CategoryDraft("Vivero"))
        repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "10,00"))
        repository.createGasto(gastoDraft(campaignId, landId = "land-2", amount = "20,00"))
        repository.createGasto(sharedGastoDraft(campaignId, amount = "30,00"))
        repository.createEntrega(entregaDraft(campaignId, landId = "land-1"))
        repository.createEntrega(entregaDraft(campaignId, landId = "land-2"))
        repository.createIngreso(ingresoDraft(campaignId, landId = "land-1"))
        repository.createIngreso(ingresoDraft(campaignId, landId = "land-2"))
        return repository
    }
}
