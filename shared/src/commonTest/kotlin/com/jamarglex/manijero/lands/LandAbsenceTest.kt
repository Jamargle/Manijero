package com.jamarglex.manijero.lands

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The land removal history: closed periods, the v3 store, the v2 migration. */
class LandAbsenceTest {
    private class Memory : LandStorage, LandSnapshotStorage {
        var value: String? = null
        val copies = mutableListOf<String>()
        var marker: String? = null
        var refuse = false
        override fun read() = value
        override fun write(value: String) { if (refuse) error("refused"); this.value = value }
        override fun readSnapshots() = copies.toList()
        override fun writeSnapshot(value: String) { copies.add(0, value) }
        override fun replaceSnapshots(values: List<String>) { copies.clear(); copies += values }
        override fun readPurgeMarker() = marker
        override fun writePurgeMarker(value: String?) { marker = value }
    }

    private fun repository(storage: Memory) = LandRepository(storage, idGenerator = object : () -> String {
        var n = 0
        override fun invoke() = "land-${n++}"
    })

    @Test
    fun `restoring closes a period and repeated removals keep each one`() {
        val repository = repository(Memory())
        val land = repository.create(LandDraft("A", "Z"), 1)
        repository.moveToRemoved(land.id, 10); repository.restore(land.id, 20)
        repository.moveToRemoved(land.id, 30); repository.restore(land.id, 40)
        assertEquals(listOf(LandAbsence(land.id, 10, 20), LandAbsence(land.id, 30, 40)), repository.snapshot().absences)
        repository.moveToRemoved(land.id, 50)
        assertEquals(2, repository.snapshot().absences.size, "the open removal is not an absence")
    }

    @Test
    fun `permanent deletion drops the history and replaceAll carries it`() {
        val repository = repository(Memory())
        val a = repository.create(LandDraft("A", "Z"), 1)
        val b = repository.create(LandDraft("B", "Z"), 1)
        repository.moveToRemoved(a.id, 10); repository.restore(a.id, 20)
        repository.moveToRemoved(b.id, 10); repository.restore(b.id, 20)
        repository.moveToRemoved(a.id, 30)
        repository.permanentlyDelete(a.id)
        assertEquals(listOf(b.id), repository.snapshot().absences.map { it.landId })
        val snapshot = repository.snapshot()
        assertEquals(LandReplaceResult.Replaced, repository.replaceAll(snapshot))
        assertEquals(snapshot.absences, repository.snapshot().absences)
    }

    @Test
    fun `a v3 store round trips and a v2 store and its copy read as empty and are written back as v3`() {
        val snapshot = LandSnapshot(absences = listOf(LandAbsence("x", 1, 2)))
        assertEquals(snapshot, LandStoreFormat.decode(LandStoreFormat.encode(snapshot)))
        val storage = Memory()
        val v2 = "land-store-v2\nactive\nland-1|Los Olivos|El Llano||DRYLAND|ORGANIC|PICUAL||1.5|85||1|2\nremoved"
        storage.value = v2
        assertEquals(1, repository(storage).list().size)
        assertTrue(storage.value!!.startsWith("land-store-v3\n"))
        assertTrue(storage.copies.any { assertNotNull(LandSnapshotFormat.unwrap(it)).active.size == 1 })
        assertEquals(LandSnapshot().absences, LandStoreFormat.decode(v2)!!.absences)
    }

    @Test
    fun `a refused migration write reads as a failed read`() {
        val storage = Memory()
        storage.value = "land-store-v2\nactive\nremoved"
        storage.refuse = true
        kotlin.test.assertFailsWith<Exception> { repository(storage).list() }
    }
}
