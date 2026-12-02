package com.jamarglex.manijero.cuaderno

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `CuadernoRepository.replaceAll`, the cuaderno half of a confirmed portable restore: the whole
 * aggregate is replaced (nothing merged), one pre-restore copy is kept, and the purge marker is
 * narrowed to the ids the file mentions nowhere. Every refusal leaves the previous cuaderno in the
 * primary store. No file or device is involved.
 */
class CuadernoRestoreTest {
    @Test
    fun `a restore replaces the whole aggregate and keeps a pre-restore copy`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val before = repository.snapshot()
        val replacement = replacementSnapshot()

        assertEquals(
            CuadernoReplaceResult.Replaced,
            repository.replaceAll(replacement, fileLandIds = setOf("land-1", "solo-en-apunte")),
        )

        assertEquals(replacement, repository.snapshot(), "nothing of the previous cuaderno is merged")
        assertEquals(replacement, CuadernoSnapshotFormat.unwrap(storage.copies.first()))
        assertTrue(
            storage.copies.any { CuadernoSnapshotFormat.unwrap(it) == before },
            "the state before the restore stays recoverable on this device",
        )
        assertNull(storage.purgeMarker, "a clean restore clears its marker")
    }

    @Test
    fun `export then restore keeps the stored order of same-date records so newest-first survives`() {
        val source = testCuadernoRepository(MemoryCuadernoStorage())
        source.createCampaign(marchDraft())
        val campaignId = source.campaignId()
        // Same date, deliberately entered out of any alphabetical or amount order.
        listOf("30,00", "10,00", "20,00").forEach { source.createGasto(gastoDraft(campaignId, amount = it)) }
        listOf("300", "100", "200").forEach { source.createEntrega(entregaDraft(campaignId, weightKilos = it)) }
        listOf("30,00", "10,00", "20,00").forEach { source.createIngreso(ingresoDraft(campaignId, amount = it)) }
        val exported = source.snapshot()

        val text = Json { encodeDefaults = true; explicitNulls = false }
            .encodeToString(CuadernoBackup.serializer(), CuadernoBackup.of(exported))
        val decoded = Json.decodeFromString(CuadernoBackup.serializer(), text)
        val target = testCuadernoRepository(MemoryCuadernoStorage())
        assertEquals(CuadernoReplaceResult.Replaced, target.replaceAll(assertNotNull(decoded.toSnapshotOrNull()), emptySet()))
        val restored = target.snapshot()

        assertEquals(exported.gastos.map { it.id }, restored.gastos.map { it.id })
        assertEquals(exported.entregas.map { it.id }, restored.entregas.map { it.id })
        assertEquals(exported.ingresos.map { it.id }, restored.ingresos.map { it.id })
        assertEquals(listOf(2_000L, 1_000L, 3_000L), restored.gastos.newestFirst { it.date }.map { it.totalCents })
        assertEquals(listOf(200_000L, 100_000L, 300_000L), restored.entregas.newestFirst { it.date }.map { it.weightGrams })
        assertEquals(listOf(2_000L, 1_000L, 3_000L), restored.ingresos.newestFirst { it.date }.map { it.amountCents })
    }

    @Test
    fun `an unreadable current store is never overwritten`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        storage.primary = "esto no es un cuaderno"
        storage.copies.clear()
        val writes = storage.primaryWrites
        val copyWrites = storage.copyWrites

        assertEquals(
            CuadernoReplaceResult.CurrentUnreadable,
            repository.replaceAll(replacementSnapshot(), fileLandIds = emptySet()),
        )

        assertEquals("esto no es un cuaderno", storage.primary)
        assertEquals(writes, storage.primaryWrites)
        assertEquals(copyWrites, storage.copyWrites, "no copy is written for a store we cannot read")
        assertNull(storage.purgeMarker)
    }

    @Test
    fun `a marker that cannot be read fails the restore before anything is written`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val primary = storage.primary
        val writes = storage.primaryWrites
        val copyWrites = storage.copyWrites
        storage.refuseMarkerReadAfter = 1

        assertEquals(
            CuadernoReplaceResult.StorageFailed,
            repository.replaceAll(replacementSnapshot(), fileLandIds = emptySet()),
        )

        assertEquals(primary, storage.primary)
        assertEquals(writes, storage.primaryWrites)
        assertEquals(copyWrites, storage.copyWrites)
        assertNull(storage.purgeMarker)
    }

    @Test
    fun `only the ids the file mentions nowhere stay marked`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val seeded = repository.snapshot()
        val replacement = replacementSnapshot()
        storage.purgeMarker = CuadernoPurgeMarkerFormat.encode(setOf("land-1", "land-2"))
        storage.refuseCopyRewrite = true

        assertEquals(
            CuadernoReplaceResult.Replaced,
            repository.replaceAll(
                replacement,
                fileLandIds = setOf("land-1", "solo-en-apunte"),
            ),
        )

        assertEquals(
            setOf("land-2"),
            CuadernoPurgeMarkerFormat.decode(storage.purgeMarker),
            "land-1 is named by the file, land-2 is not",
        )
        val restored = repository.snapshot()
        assertTrue(restored.gastos.any { it.onlyLandId == "land-1" }, "the file's record for land-1 is visible")
        assertTrue(restored.gastos.any { it.onlyLandId == "solo-en-apunte" })
        assertTrue(restored.gastos.none { it.onlyLandId == "land-2" })
        assertTrue(
            storage.copies.any { copy -> CuadernoSnapshotFormat.unwrap(copy) == replacement },
            "the restored content becomes the newest copy even when the rewrite fails",
        )
        assertTrue(storage.copies.any { it.contains("land-2") }, "an old copy still holds the marked land")

        // A recovery from that old copy must still hide the records of the land the marker keeps.
        storage.primary = "esto no es un cuaderno"
        storage.copies.clear()
        storage.copies.add(CuadernoSnapshotFormat.wrap(CuadernoStoreFormat.encode(seeded)))
        val reopened = testCuadernoRepository(storage, CuadernoIds())
        val recovered = reopened.snapshot()
        assertTrue(recovered.gastos.none { it.onlyLandId == "land-2" })
        assertTrue(recovered.entregas.none { it.landId == "land-2" })
        assertTrue(recovered.ingresos.none { it.onlyLandId == "land-2" })
    }

    @Test
    fun `an id named only by a cuaderno record is no longer marked`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        storage.purgeMarker = CuadernoPurgeMarkerFormat.encode(setOf("solo-en-apunte"))

        assertEquals(
            CuadernoReplaceResult.Replaced,
            repository.replaceAll(replacementSnapshot(), fileLandIds = setOf("solo-en-apunte")),
        )

        assertNull(storage.purgeMarker)
        assertTrue(repository.snapshot().gastos.any { it.onlyLandId == "solo-en-apunte" })
        assertTrue(
            repository.createGasto(
                gastoDraft(repository.campaignId("2025/2026"), landId = "solo-en-apunte"),
            ) is CuadernoWriteResult.Done,
            "the land is free again after the restore",
        )
    }

    @Test
    fun `a refused primary write leaves the previous cuaderno and restores the marker`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        storage.purgeMarker = CuadernoPurgeMarkerFormat.encode(setOf("land-1"))
        val before = repository.snapshot()
        val primary = storage.primary
        storage.refusePrimaryWrite = true

        assertEquals(
            CuadernoReplaceResult.StorageFailed,
            repository.replaceAll(replacementSnapshot(), fileLandIds = emptySet()),
        )

        assertEquals(primary, storage.primary)
        assertEquals(
            setOf("land-1"),
            CuadernoPurgeMarkerFormat.decode(storage.purgeMarker),
            "the marker goes back to what it held before the refused restore",
        )
        storage.refusePrimaryWrite = false
        assertEquals(before, repository.snapshot())
    }

    @Test
    fun `a refused marker write reports a failure and leaves the primary untouched`() {
        val storage = MemoryCuadernoStorage()
        val repository = seededRepository(storage)
        val before = repository.snapshot()
        val primary = storage.primary
        storage.refuseMarkerWrite = true

        assertEquals(
            CuadernoReplaceResult.StorageFailed,
            repository.replaceAll(replacementSnapshot(), fileLandIds = emptySet()),
        )

        assertEquals(primary, storage.primary)
        assertNull(storage.purgeMarker, "a refused marker leaves nothing pending")
        storage.refuseMarkerWrite = false
        assertEquals(before, repository.snapshot())
    }

    @Test
    fun `a store without automatic copies still replaces the aggregate`() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage, automaticSnapshots = null)
        repository.createCampaign(marchDraft())

        assertEquals(
            CuadernoReplaceResult.Replaced,
            repository.replaceAll(replacementSnapshot(), fileLandIds = emptySet()),
        )

        assertEquals(replacementSnapshot(), repository.snapshot())
        assertTrue(storage.copies.isEmpty())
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

    private fun replacementSnapshot(): CuadernoSnapshot = assertNotNull(
        CuadernoBackup(
            campaigns = listOf(PortableCampaign("campaign-n", "2025/2026", "2025-03-01", "2026-02-28")),
            categories = listOf(PortableCategory("cat-n", "Riego")),
            gastos = listOf(
                PortableGasto(
                    id = "gasto-n1",
                    campaignId = "campaign-n",
                    shares = listOf(PortableShare("land-1", 10_000)),
                    split = "EQUAL",
                    date = "2025-04-02",
                    categoryId = "cat-n",
                    amountCents = 10_000,
                ),
                PortableGasto(
                    id = "gasto-n2",
                    campaignId = "campaign-n",
                    shares = listOf(PortableShare("solo-en-apunte", 20_000)),
                    split = "EQUAL",
                    date = "2025-05-02",
                    categoryId = "cat-n",
                    amountCents = 20_000,
                ),
            ),
            entregas = listOf(
                PortableEntrega("entrega-n1", "campaign-n", "land-1", "2025-12-03", 1_000_000, origin = "VUELO"),
            ),
            ingresos = listOf(
                PortableIngreso(
                    "ingreso-n1", "campaign-n", listOf(PortableShare("land-1", 5_000)), "EQUAL", "2026-01-20", 5_000,
                ),
            ),
        ).toSnapshotOrNull(),
    )
}
