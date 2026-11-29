package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoAutomaticCopiesTest {
    @Test
    fun a_save_writes_the_primary_first_and_then_a_bounded_copy() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        repeat(5) { index -> repository.createIngreso(ingresoDraft(campaignId, amount = "${index + 1}0,00")) }

        assertEquals(MAX_AUTOMATIC_CUADERNO_SNAPSHOTS, storage.copies.size)
        assertEquals(
            repository.snapshot(),
            CuadernoSnapshotFormat.unwrap(storage.copies.first()),
            "the newest copy is the aggregate just written",
        )
        assertTrue(storage.copies.all { it.startsWith("manijero-cuaderno-snapshot-1\nchecksum=") })
    }

    @Test
    fun a_refused_copy_never_turns_a_save_into_a_failure() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val copiesBefore = storage.copies.size
        storage.refuseCopyWrite = true

        assertEquals(
            CuadernoWriteResult.Done,
            repository.createIngreso(ingresoDraft(repository.campaignId())),
        )
        assertEquals(1, repository.snapshot().ingresos.size)
        assertEquals(copiesBefore, storage.copies.size)
    }

    @Test
    fun a_damaged_primary_is_restored_once_from_the_newest_valid_copy() {
        val storage = MemoryCuadernoStorage()
        val ids = CuadernoIds()
        val repository = testCuadernoRepository(storage, ids)
        repository.createCampaign(marchDraft())
        repository.createIngreso(ingresoDraft(repository.campaignId(), amount = "75,50"))
        val expected = repository.snapshot()
        storage.primary = "esto no es un cuaderno"

        val reopened = testCuadernoRepository(storage, ids)

        assertEquals(expected, reopened.snapshot())
        assertEquals(
            CuadernoStoreRecovery.RESTORED_FROM_AUTOMATIC_COPY,
            reopened.consumeRecovery(),
        )
        assertNull(reopened.consumeRecovery(), "a recovery is announced only once")
        assertEquals(CuadernoStoreFormat.encode(expected), storage.primary)
    }

    @Test
    fun a_copy_with_one_dropped_record_is_never_offered_as_complete() {
        val danglingGasto = Gasto(
            id = "gasto-0",
            campaignId = "campaign-404",
            landId = "land-1",
            date = CuadernoDate(2026, 4, 1),
            categoryId = "abonos",
            description = null,
            amountCents = 100,
            productLines = emptyList(),
            jornales = null,
        )
        val partial = CuadernoStoreFormat.encode(CuadernoSnapshot(gastos = listOf(danglingGasto)))
        assertEquals(0, CuadernoStoreFormat.decode(partial)?.gastos?.size)
        assertNull(CuadernoSnapshotFormat.unwrap(CuadernoSnapshotFormat.wrap(partial)))
    }

    @Test
    fun a_v1_copy_and_a_v2_copy_are_both_readable_after_the_upgrade() {
        val v1Store = listOf(
            "cuaderno-store-v1",
            "campaigns",
            "campaign-0|2026/2027|2026-03-01|2027-02-28",
            "categories",
            "gastos",
            "entregas",
            "ingresos",
            "ingreso-0|campaign-0|land-1|2027-01-20|50000",
        ).joinToString("\n")
        val v2Snapshot = assertNotNull(CuadernoStoreFormat.decode(v1Store))
        val v2Store = CuadernoStoreFormat.encode(v2Snapshot)

        val fromV1 = assertNotNull(CuadernoSnapshotFormat.unwrap(CuadernoSnapshotFormat.wrap(v1Store)))
        val fromV2 = assertNotNull(CuadernoSnapshotFormat.unwrap(CuadernoSnapshotFormat.wrap(v2Store)))

        assertEquals(DEFAULT_INGRESO_CATEGORY_ID, fromV1.ingresos.single().categoryId)
        assertEquals(fromV1, fromV2)
        val skipped = v1Store.replace("|50000", "|no-es-un-numero")
        assertNull(CuadernoSnapshotFormat.unwrap(CuadernoSnapshotFormat.wrap(skipped)), "a skipped record still refuses the copy")
    }

    @Test
    fun a_damaged_copy_is_skipped_for_the_next_valid_one() {
        val storage = MemoryCuadernoStorage()
        val ids = CuadernoIds()
        val repository = testCuadernoRepository(storage, ids)
        repository.createCampaign(marchDraft())
        val expected = repository.snapshot()
        val validCopy = storage.copies.first()
        storage.primary = "esto no es un cuaderno"
        storage.copies.clear()
        storage.copies += "manijero-cuaderno-snapshot-1\nchecksum=0\nbasura"
        storage.copies += validCopy

        val reopened = testCuadernoRepository(storage, ids)
        assertEquals(expected, reopened.snapshot())
        assertEquals(CuadernoStoreRecovery.RESTORED_FROM_AUTOMATIC_COPY, reopened.consumeRecovery())
    }

    @Test
    fun with_no_readable_store_the_read_throws_instead_of_opening_empty() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        storage.primary = "esto no es un cuaderno"
        storage.copies.clear()

        assertFailsWith<CuadernoStoreUnreadableException> { repository.snapshot() }
        assertEquals(CuadernoPurgeResult.StorageFailed, repository.purgeLand("land-1"))
    }

    @Test
    fun a_refused_rebuild_fails_the_read_instead_of_pretending_to_recover() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val writes = storage.primaryWrites
        storage.primary = "esto no es un cuaderno"
        storage.refusePrimaryWrite = true

        assertFailsWith<IllegalStateException> { repository.snapshot() }
        assertEquals(writes, storage.primaryWrites, "the damaged value was not replaced")
    }
}
