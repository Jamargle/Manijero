package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Shared records in the figures: a land counts exactly its share, the all-lands totals count each
 * record once in full, the breakdown rows add up to the all-lands totals, and a permanent deletion
 * re-splits the rest the same way on every read, copy and retry.
 */
class SharedFiguresTest {
    private fun land(id: String) = Land(id = id, name = id, zone = "Zona", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)

    private val storage = MemoryCuadernoStorage()
    private val repository = testCuadernoRepository(storage).also { it.createCampaign(marchDraft()) }
    private val campaignId = repository.campaignId()

    private fun seed() {
        repository.createGasto(gastoDraft(campaignId, landId = "land-1", amount = "100,00"))
        repository.createGasto(sharedGastoDraft(campaignId, amount = "100,01", categoryId = "seguros"))
        repository.createIngreso(sharedIngresoDraft(campaignId, amount = "50,00"))
    }

    @Test
    fun a_land_counts_exactly_its_shares_in_totals_and_categories() {
        seed()
        val snapshot = repository.snapshot()

        assertEquals(CuadernoTotals(gastosCents = 15_001, ingresosCents = 2_500), landTotals(snapshot, campaignId, "land-1"))
        assertEquals(CuadernoTotals(gastosCents = 5_000, ingresosCents = 2_500), landTotals(snapshot, campaignId, "land-2"))
        assertEquals(
            listOf("abonos" to 10_000L, "seguros" to 5_001L),
            landCategoryTotals(snapshot, campaignId, "land-1").gastos.map { it.categoryId to it.cents },
        )
    }

    @Test
    fun all_lands_count_each_record_once_at_its_full_amount() {
        seed()
        val snapshot = repository.snapshot()

        assertEquals(CuadernoTotals(gastosCents = 20_001, ingresosCents = 5_000), campaignTotals(snapshot, campaignId))
        assertEquals(20_001L, campaignCategoryTotals(snapshot, campaignId).gastos.sumOf { it.cents })
    }

    @Test
    fun the_breakdown_rows_add_up_to_the_all_lands_totals_with_a_removed_land_and_an_unknown_one() {
        seed()
        repository.createGasto(sharedGastoDraft(campaignId, landIds = listOf("land-2", "land-gone"), amount = "10,00"))
        val snapshot = repository.snapshot()

        val rows = campaignBreakdown(snapshot, campaignId, listOf(land("land-1")), listOf(land("land-2")))
        val totals = campaignTotals(snapshot, campaignId)

        assertEquals(
            listOf(BreakdownRowKind.LAND, BreakdownRowKind.REMOVED, BreakdownRowKind.UNKNOWN),
            rows.map { it.kind },
        )
        assertEquals(totals.gastosCents, rows.sumOf { it.totals.gastosCents ?: 0L })
        assertEquals(totals.ingresosCents, rows.sumOf { it.totals.ingresosCents ?: 0L })
    }

    @Test
    fun an_absent_side_stays_absent() {
        repository.createGasto(sharedGastoDraft(campaignId))
        val snapshot = repository.snapshot()

        assertNull(landTotals(snapshot, campaignId, "land-1").ingresosCents)
        assertNull(campaignTotals(snapshot, campaignId).ingresosCents)
    }

    @Test
    fun counts_name_the_shared_records_of_a_land() {
        seed()
        assertEquals(2, landRecordCounts(repository.snapshot(), "land-1").shared, "one gasto and one dinero recibido")
    }

    @Test
    fun purging_a_land_re_splits_the_full_amount_among_the_rest() {
        repository.createGasto(sharedGastoDraft(campaignId, landIds = listOf("land-1", "land-2", "land-3"), amount = "100,00"))

        repository.purgeLand("land-2")

        val gasto = repository.snapshot().gastos.single()
        assertEquals(listOf("land-1" to 5_000L, "land-3" to 5_000L), gasto.shares.map { it.landId to it.cents })
    }

    @Test
    fun purging_by_trees_re_splits_by_the_stored_tree_counts() {
        repository.createGasto(
            GastoDraft(
                campaignId, CuadernoDate(2026, 4, 2), "abonos",
                lands = listOf(LandTarget("land-1", 10), LandTarget("land-2", 20), LandTarget("land-3", 30)),
                split = SplitMode.TREES, amount = "10,00",
            ),
        )

        repository.purgeLand("land-1")

        val gasto = repository.snapshot().gastos.single()
        assertEquals(SplitMode.TREES, gasto.split)
        assertEquals(listOf("land-2" to 400L, "land-3" to 600L), gasto.shares.map { it.landId to it.cents })
    }

    @Test
    fun a_record_left_with_no_land_is_deleted() {
        repository.createGasto(sharedGastoDraft(campaignId, landIds = listOf("land-1", "land-2")))

        repository.purgeLand("land-1")
        repository.purgeLand("land-2")

        assertTrue(repository.snapshot().gastos.isEmpty())
    }

    @Test
    fun a_pending_purge_re_splits_on_every_read_copy_and_retry() {
        repository.createGasto(sharedGastoDraft(campaignId, landIds = listOf("land-1", "land-2", "land-3"), amount = "100,00"))
        storage.refusePrimaryWrite = true

        assertEquals(CuadernoPurgeResult.Pending, repository.purgeLand("land-2"))

        val expected = listOf("land-1" to 5_000L, "land-3" to 5_000L)
        assertEquals(expected, repository.snapshot().gastos.single().shares.map { it.landId to it.cents })
        assertTrue(storage.copies.isNotEmpty())
        storage.copies.forEach { copy ->
            assertTrue(!copy.contains("land-2") || storage.purgeMarker != null, "a copy is read through the marker")
        }
        storage.refusePrimaryWrite = false
        assertEquals(CuadernoPurgeResult.Done, repository.purgeLand("land-2"), "the retry converges")
        assertEquals(expected, repository.snapshot().gastos.single().shares.map { it.landId to it.cents })
        assertEquals(CuadernoPurgeResult.Done, repository.purgeLand("land-2"), "and is idempotent")
        assertEquals(expected, repository.snapshot().gastos.single().shares.map { it.landId to it.cents })
    }

    private fun unassignedStore(): CuadernoSnapshot {
        val old = listOf(
            "cuaderno-store-v2", "campaigns", "campaign-0|2026/2027|2026-03-01|2027-02-28", "categories", "gastos",
            "gasto-g|campaign-0||2026-04-02|seguros||10001|||0", "entregas", "ingresos",
            "ingreso-0|campaign-0|land-1|2027-01-20|venta_aceituna|50000",
        ).joinToString("\n")
        val oldStorage = MemoryCuadernoStorage().also { it.primary = old }
        return CuadernoRepository(oldStorage, oldStorage, CuadernoIds()::next).snapshot()
    }

    @Test
    fun an_unassigned_gasto_has_its_own_breakdown_row_and_counts_only_in_the_all_lands_totals() {
        val snapshot = unassignedStore()

        val rows = campaignBreakdown(snapshot, "campaign-0", listOf(land("land-1")), emptyList())
        val totals = campaignTotals(snapshot, "campaign-0")

        assertEquals(listOf(BreakdownRowKind.LAND, BreakdownRowKind.GENERAL), rows.map { it.kind })
        assertNull(rows.first().totals.gastosCents, "no land holds it")
        assertEquals(10_001L, rows.last().totals.gastosCents)
        assertEquals(totals.gastosCents, rows.sumOf { it.totals.gastosCents ?: 0L })
        assertEquals(10_001L, campaignCategoryTotals(snapshot, "campaign-0").gastos.sumOf { it.cents })
        assertEquals(0, campaignBreakdown(repository.snapshot(), campaignId, emptyList(), emptyList()).count { it.kind == BreakdownRowKind.GENERAL })
    }

    @Test
    fun a_purge_never_touches_an_unassigned_gasto() {
        val oldStorage = MemoryCuadernoStorage().also {
            it.primary = listOf(
                "cuaderno-store-v2", "campaigns", "campaign-0|2026/2027|2026-03-01|2027-02-28", "categories", "gastos",
                "gasto-g|campaign-0||2026-04-02|seguros||10001|||0", "entregas", "ingresos",
            ).joinToString("\n")
        }
        val repository = CuadernoRepository(oldStorage, oldStorage, CuadernoIds()::next)

        repository.purgeLand("land-1")

        assertTrue(repository.snapshot().gastos.single().isUnassigned)
    }
}
