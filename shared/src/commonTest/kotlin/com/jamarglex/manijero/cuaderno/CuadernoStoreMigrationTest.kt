package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.lands.LandSnapshot
import com.jamarglex.manijero.lands.RemovedLand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Reading a `v1` or `v2` store: every general gasto becomes a shared gasto over the lands that
 * existed on its date, else over every active land, else over the removed lands, and only with no
 * land at all is it dropped. The old store is kept as an automatic copy before anything is rewritten.
 */
class CuadernoStoreMigrationTest {
    private val aprilSecond = 1_775_088_000_000L // 2026-04-02T00:00Z
    private val december = 1_796_169_600_000L // 2026-12-02T00:00Z

    private fun land(id: String, created: Long) =
        Land(id = id, name = id, zone = "Zona", createdAtEpochMillis = created, updatedAtEpochMillis = created)

    private fun v2(vararg gastoLines: String): String = listOf(
        "cuaderno-store-v2",
        "campaigns",
        "campaign-0|2026/2027|2026-03-01|2027-02-28",
        "categories",
        "gastos",
        *gastoLines,
        "entregas",
        "ingresos",
        "ingreso-0|campaign-0|land-1|2027-01-20|venta_aceituna|50000",
    ).joinToString("\n")

    private val general = "gasto-g|campaign-0||2026-04-02|seguros||10001|||0"
    private val oneLand = "gasto-1|campaign-0|land-1|2026-04-02|abonos||2000|||0"

    private fun open(
        storage: MemoryCuadernoStorage,
        lands: () -> LandSnapshot,
    ) = CuadernoRepository(storage, storage, CuadernoIds()::next, lands)

    private fun migrated(lands: LandSnapshot, vararg lines: String = arrayOf(general)): CuadernoSnapshot {
        val storage = MemoryCuadernoStorage().also { it.primary = v2(*lines) }
        return open(storage) { lands }.snapshot()
    }

    @Test
    fun a_general_gasto_splits_over_the_lands_created_on_or_before_its_date() {
        val snapshot = migrated(
            LandSnapshot(active = listOf(land("land-1", 0), land("land-2", aprilSecond), land("land-3", december))),
        )
        val gasto = snapshot.gastos.single { it.id == "gasto-g" }
        assertEquals(listOf("land-1" to 5_001L, "land-2" to 5_000L), gasto.shares.map { it.landId to it.cents })
        assertEquals(SplitMode.EQUAL, gasto.split)
    }

    @Test
    fun a_general_gasto_with_no_land_by_its_date_splits_over_every_active_land() {
        val snapshot = migrated(LandSnapshot(active = listOf(land("land-1", december), land("land-2", december))))
        assertEquals(listOf("land-1", "land-2"), snapshot.gastos.single().landIds)
        assertEquals(10_001L, snapshot.gastos.single().totalCents)
    }

    @Test
    fun a_general_gasto_with_no_active_land_stays_unassigned_and_is_never_split_among_removed_lands() {
        val snapshot = migrated(LandSnapshot(removed = listOf(RemovedLand(land("land-9", 0), 1))))
        val gasto = snapshot.gastos.single()
        assertTrue(gasto.isUnassigned)
        assertEquals(10_001L, gasto.totalCents)
        assertEquals(0L, landTotals(snapshot, "campaign-0", "land-9").gastosCents ?: 0L)
        assertEquals(10_001L, campaignTotals(snapshot, "campaign-0").gastosCents)
    }

    @Test
    fun a_general_gasto_with_no_land_at_all_is_kept_unassigned_with_the_rest() {
        val snapshot = migrated(LandSnapshot(), general, oneLand)
        assertEquals(listOf("gasto-g", "gasto-1"), snapshot.gastos.map { it.id })
        assertTrue(snapshot.gastos.first().isUnassigned)
        assertEquals(1, snapshot.ingresos.size)
    }

    @Test
    fun a_store_without_a_general_gasto_keeps_its_records_unchanged() {
        val snapshot = migrated(LandSnapshot(active = listOf(land("land-1", 0))), oneLand)
        assertEquals(listOf("land-1"), snapshot.gastos.single().landIds)
        assertEquals(2_000L, snapshot.gastos.single().shareOf("land-1"))
    }

    @Test
    fun the_first_read_rewrites_the_store_and_keeps_the_old_one_as_a_copy() {
        val old = v2(general)
        val storage = MemoryCuadernoStorage().also { it.primary = old }
        val repository = open(storage) { LandSnapshot(active = listOf(land("land-1", 0))) }

        val first = repository.snapshot()

        assertTrue(assertNotNull(storage.primary).startsWith("cuaderno-store-v4\n"))
        assertTrue(storage.copies.any { it.contains(old) }, "the old store is kept as an automatic copy")
        val writes = storage.primaryWrites
        assertEquals(first, repository.snapshot(), "a second read is identical")
        assertEquals(first, open(storage) { LandSnapshot() }.snapshot())
        assertEquals(writes, storage.primaryWrites, "a v3 store is not rewritten again")
    }

    @Test
    fun a_refused_rewrite_reads_as_unreadable_and_writes_nothing() {
        val old = v2(general)
        val storage = MemoryCuadernoStorage().also { it.primary = old; it.refusePrimaryWrite = true }
        val repository = open(storage) { LandSnapshot(active = listOf(land("land-1", 0))) }

        assertFailsWith<CuadernoStoreUnreadableException> { repository.snapshot() }
        assertEquals(old, storage.primary)
    }

    @Test
    fun a_refused_copy_also_stops_the_rewrite() {
        val old = v2(general)
        val storage = MemoryCuadernoStorage().also { it.primary = old; it.refuseCopyWrite = true }
        val repository = open(storage) { LandSnapshot(active = listOf(land("land-1", 0))) }

        assertFailsWith<CuadernoStoreUnreadableException> { repository.snapshot() }
        assertEquals(old, storage.primary)
    }

    @Test
    fun an_unreadable_land_list_reads_as_unreadable_and_writes_nothing() {
        val old = v2(general)
        val storage = MemoryCuadernoStorage().also { it.primary = old }
        val repository = open(storage) { error("The lands cannot be read") }

        assertFailsWith<CuadernoStoreUnreadableException> { repository.snapshot() }
        assertEquals(old, storage.primary)
        assertEquals(0, storage.primaryWrites)
        assertTrue(storage.copies.isEmpty())
    }

    @Test
    fun an_automatic_copy_in_the_old_version_migrates_when_it_is_recovered() {
        val old = v2(general)
        val storage = MemoryCuadernoStorage().also {
            it.primary = "damaged"
            it.copies += CuadernoSnapshotFormat.wrap(old)
        }
        val repository = open(storage) { LandSnapshot(active = listOf(land("land-1", 0), land("land-2", 0))) }

        val snapshot = repository.snapshot()

        assertEquals(listOf("land-1", "land-2"), snapshot.gastos.single().landIds)
        assertNotNull(repository.consumeRecovery())
    }

    @Test
    fun a_v3_store_round_trips_without_any_land_source() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft())
        repository.createGasto(sharedGastoDraft(repository.campaignId(), split = SplitMode.TREES, amount = "10,01"))
        val stored = repository.snapshot()

        assertEquals(stored, CuadernoStoreFormat.decode(CuadernoStoreFormat.encode(stored), requireEveryRecord = true))
    }
}
