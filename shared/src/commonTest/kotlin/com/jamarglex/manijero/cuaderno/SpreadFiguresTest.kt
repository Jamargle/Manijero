package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.lands.LandAbsence
import com.jamarglex.manijero.lands.LandSnapshot
import com.jamarglex.manijero.lands.RemovedLand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spread gastos in the figures: parts per campaña, land presence, purge and unreadable lands. */
class SpreadFiguresTest {
    private fun millis(date: CuadernoDate): Long {
        val y = if (date.month <= 2) date.year - 1 else date.year
        val era = y.floorDiv(400)
        val yoe = y - era * 400
        val doy = (153 * (date.month + (if (date.month > 2) -3 else 9)) + 2) / 5 + date.day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return (era * 146_097L + doe - 719_468) * 86_400_000L
    }

    private fun land(id: String, created: CuadernoDate = CuadernoDate(2020, 1, 1), trees: Int? = null) =
        Land(id, id, "Z", treeCount = trees, createdAtEpochMillis = millis(created), updatedAtEpochMillis = 0)

    private fun repository(
        lands: () -> LandSnapshot,
        labels: List<String> = listOf("2026/2027", "2027/2028", "2028/2029"),
        landIds: List<String> = listOf("land-1", "land-2"),
        amount: String = "300,00",
        plan: SpreadPlan = SpreadPlan(3),
        split: SplitMode = SplitMode.EQUAL,
    ): CuadernoRepository {
        val repository = CuadernoRepository(MemoryCuadernoStorage(), idGenerator = CuadernoIds()::next, landsForMigration = lands)
        labels.forEach { repository.createCampaign(marchDraft(it)) }
        repository.createGasto(
            GastoDraft(
                campaignId = repository.campaignId("2026/2027"), date = CuadernoDate(2026, 4, 2), categoryId = "abonos",
                lands = landIds.map { LandTarget(it, if (split == SplitMode.TREES) (if (it == "land-1") 100 else 300) else null) },
                split = split, amount = amount, spread = plan,
            ),
        )
        return repository
    }

    private val both = LandSnapshot(active = listOf(land("land-1"), land("land-2")))

    private fun CuadernoRepository.id(label: String) = campaignId(label)

    @Test
    fun `each existing campana counts only its part and the purchase campana not the whole`() {
        val repository = repository({ both })
        assertEquals(10_000L, campaignTotals(repository.effectiveSnapshot(), repository.id("2026/2027")).gastosCents)
        assertEquals(10_000L, campaignTotals(repository.effectiveSnapshot(), repository.id("2028/2029")).gastosCents)
        assertEquals(5_000L, landTotals(repository.effectiveSnapshot(), repository.id("2027/2028"), "land-1").gastosCents)
        assertEquals(30_000L, repository.snapshot().gastos.single().totalCents, "the raw gasto stays whole")
    }

    @Test
    fun `a missing campana counts nowhere`() {
        val repository = repository({ both }, labels = listOf("2026/2027", "2028/2029"))
        assertEquals(listOf(10_000L, 10_000L), repository.effectiveSnapshot().gastos.map { it.totalCents })
    }

    @Test
    fun `a first campana later than the date is allowed and the part date is the campana start`() {
        val repository = repository({ both }, plan = SpreadPlan(2))
        val parts = repository.effectiveSnapshot().gastos
        assertEquals(listOf(CuadernoDate(2026, 3, 1), CuadernoDate(2027, 3, 1)), parts.map { it.date })
        assertEquals(listOf(1, 2), parts.map { it.part?.number })
    }

    @Test
    fun `a land removed before a campana starts stops sharing and one recovered shares again`() {
        val removed = RemovedLand(land("land-2"), millis(CuadernoDate(2027, 1, 10)))
        val lands = LandSnapshot(active = listOf(land("land-1")), removed = listOf(removed))
        val repository = repository({ lands })
        val parts = repository.effectiveSnapshot().gastos
        assertEquals(listOf(2, 1, 1), parts.map { it.shares.size })
        assertEquals(10_000L, parts[1].shareOf("land-1"))
        val recovered = LandSnapshot(
            active = listOf(land("land-1"), land("land-2")),
            absences = listOf(LandAbsence("land-2", millis(CuadernoDate(2027, 1, 10)), millis(CuadernoDate(2028, 6, 1)))),
        )
        assertEquals(listOf(2, 1, 2), repository({ recovered }).effectiveSnapshot().gastos.map { it.shares.size })
    }

    @Test
    fun `edge days count and a land added mid campana shares it`() {
        val lastDay = LandSnapshot(active = listOf(land("land-1"), land("land-2", created = CuadernoDate(2027, 2, 28))))
        assertEquals(2, repository({ lastDay }).effectiveSnapshot().gastos[1].shares.size)
        val after = LandSnapshot(active = listOf(land("land-1"), land("land-2", created = CuadernoDate(2027, 3, 1))))
        assertEquals(listOf(1, 2, 2), repository({ after }).effectiveSnapshot().gastos.map { it.shares.size })
    }

    @Test
    fun `no present land makes an unassigned part counted in all-lands totals only`() {
        val lands = LandSnapshot(active = listOf(land("land-1", CuadernoDate(2027, 6, 1)), land("land-2", CuadernoDate(2027, 6, 1))))
        val repository = repository({ lands })
        val effective = repository.effectiveSnapshot()
        assertTrue(effective.gastos[0].isUnassigned)
        assertEquals(10_000L, campaignTotals(effective, repository.id("2026/2027")).gastosCents)
        assertNull(landTotals(effective, repository.id("2026/2027"), "land-1").gastosCents)
    }

    @Test
    fun `trees split by the stored counts and rows sum to the totals`() {
        val repository = repository({ both }, split = SplitMode.TREES)
        val campaignId = repository.id("2026/2027")
        val effective = repository.effectiveSnapshot()
        assertEquals(listOf(2_500L, 7_500L), effective.gastos[0].shares.map { it.cents })
        val rows = campaignBreakdown(effective, campaignId, both.active, emptyList())
        assertEquals(10_000L, rows.sumOf { it.totals.gastosCents ?: 0 })
    }

    @Test
    fun `an unknown land id is never present`() {
        val lands = LandSnapshot(active = listOf(land("land-1")))
        val parts = repository({ lands }).effectiveSnapshot().gastos
        assertEquals(listOf("land-1"), parts[0].shares.map { it.landId })
        val none = repository({ LandSnapshot() }).effectiveSnapshot().gastos
        assertTrue(none.all { it.isUnassigned })
    }

    @Test
    fun `ending in the last campana is recorded and ending moves the remaining parts`() {
        val last = repository({ both }, plan = SpreadPlan(3, "2028/2029")).effectiveSnapshot().gastos
        assertEquals(listOf(false, false, true), last.map { it.part?.includesRemaining })
        val mid = repository({ both }, plan = SpreadPlan(3, "2027/2028")).effectiveSnapshot().gastos
        assertEquals(listOf(10_000L, 20_000L), mid.map { it.totalCents })
    }

    @Test
    fun `the whole part counts in the same date comparison`() {
        val repository = repository({ both })
        val later = repository.snapshot().campaigns.first { it.label == "2027/2028" }
        val comparison = campaignComparison(repository.effectiveSnapshot(), later, CuadernoDate(2027, 3, 2), ComparisonMode.SAME_DATE)
        assertEquals(10_000L, comparison?.totals?.gastosCents)
    }

    @Test
    fun `a purge re-splits the shares and every campana follows`() {
        val repository = repository({ both })
        repository.purgeLand("land-2")
        val parts = repository.effectiveSnapshot().gastos
        assertEquals(listOf(10_000L, 10_000L, 10_000L), parts.map { it.shareOf("land-1") })
        repository.purgeLand("land-1")
        assertTrue(repository.snapshot().gastos.isEmpty())
    }

    @Test
    fun `an unreadable land source makes the effective read fail but not the raw one`() {
        val repository = repository({ both })
        assertEquals(3, repository.effectiveSnapshot().gastos.size)
        val failing = CuadernoRepository(
            MemoryCuadernoStorage(), idGenerator = CuadernoIds()::next, landsForMigration = { error("unreadable") },
        )
        failing.createCampaign(marchDraft())
        assertTrue(failing.effectiveSnapshot().gastos.isEmpty(), "no spread gasto: the land source is not read")
        failing.createGasto(
            GastoDraft(failing.campaignId(), CuadernoDate(2026, 4, 2), "abonos", "land-1", amount = "10,00").copy(spread = SpreadPlan(2)),
        )
        assertFailsWith<CuadernoStoreUnreadableException> { failing.effectiveSnapshot() }
        assertEquals(1, failing.snapshot().gastos.size)
    }

    @Test
    fun `outside range never counts a spread gasto`() {
        val repository = repository({ both })
        val campaign = repository.snapshot().campaigns.first { it.label == "2027/2028" }
        assertEquals(0, recordsOutsideRange(repository.snapshot(), campaign))
    }
}
