package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** `cuaderno-store-v4`: the spread fields, the derived part never written, and v3 read as ordinary. */
class CuadernoStoreSpreadTest {
    private fun spreadRepository(storage: MemoryCuadernoStorage = MemoryCuadernoStorage()): CuadernoRepository {
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "300,00").copy(spread = SpreadPlan(3, "2027/2028")))
        return repository
    }

    @Test
    fun `a v4 store round trips the spread plan`() {
        val storage = MemoryCuadernoStorage()
        val stored = spreadRepository(storage).snapshot().gastos.single()
        assertEquals(SpreadPlan(3, "2027/2028"), stored.spread)
        assertNull(stored.part)
        assertEquals(stored, CuadernoStoreFormat.decode(storage.primary, requireEveryRecord = true)?.gastos?.single())
        assertTrue(assertNotNull(storage.primary).startsWith("cuaderno-store-v4\n"))
    }

    @Test
    fun `a v3 store reads as not spread is written back as v4 and the old store is kept`() {
        val storage = MemoryCuadernoStorage()
        val v3 = listOf(
            "cuaderno-store-v3", "campaigns", "c|2026/2027|2026-03-01|2027-02-28", "categories", "gastos",
            "g|c|2026-04-02|abonos||1000|||0|EQUAL|1|land-1|1000|", "entregas", "ingresos",
        ).joinToString("\n")
        storage.primary = v3
        val repository = testCuadernoRepository(storage)
        assertNull(repository.snapshot().gastos.single().spread)
        assertTrue(storage.primary!!.startsWith("cuaderno-store-v4\n"))
        assertTrue(storage.copies.any { it.endsWith(v3) })
        val after = storage.primary
        repository.snapshot()
        assertEquals(after, storage.primary, "the second read is identical")
    }

    @Test
    fun `a refused migration write is an unreadable cuaderno`() {
        val storage = MemoryCuadernoStorage()
        storage.primary = "cuaderno-store-v3\ncampaigns\ncategories\ngastos\nentregas\ningresos"
        storage.refusePrimaryWrite = true
        val repository = testCuadernoRepository(storage)
        kotlin.test.assertFailsWith<CuadernoStoreUnreadableException> { repository.snapshot() }
    }

    @Test
    fun `a v3 header with a v4 line is skipped`() {
        val mixed = "cuaderno-store-v3\ncampaigns\nc|2026/2027|2026-03-01|2027-02-28\ncategories\ngastos\n" +
            "g|c|2026-04-02|abonos||1000|||0|EQUAL|1|land-1|1000||3|\nentregas\ningresos"
        assertEquals(0, CuadernoStoreFormat.decode(mixed)?.gastos?.size)
    }
}
