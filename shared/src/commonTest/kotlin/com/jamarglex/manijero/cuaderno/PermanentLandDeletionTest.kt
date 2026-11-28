package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.LandDraft
import com.jamarglex.manijero.lands.LandLifecycleResult
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.lands.LandStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The two stores in the only safe order: the cuaderno records of the target land go first, and the
 * land write is returned unchanged. A purge that hides nothing, a purge that cannot hide, and an
 * ordinary removal or restore are each distinguished from a cascade. Synthetic fixtures only.
 */
class PermanentLandDeletionTest {
    @Test
    fun a_permanent_deletion_purges_the_target_records_then_removes_the_land() {
        val fixture = Fixture()

        assertEquals(LandLifecycleResult.Done(fixture.target), fixture.deletion.permanentlyDelete(fixture.target.id))

        val after = fixture.cuaderno.snapshot()
        assertEquals(emptyList(), after.gastos.filter { it.landId == fixture.target.id })
        assertEquals(emptyList(), after.entregas.filter { it.landId == fixture.target.id })
        assertEquals(emptyList(), after.ingresos.filter { it.landId == fixture.target.id })
        assertEquals(listOf(fixture.general, fixture.otherLandExpense), after.gastos, "general and other land stay")
        assertEquals(listOf(fixture.otherLandEntrega), after.entregas)
        assertEquals(listOf(fixture.otherLandIngreso), after.ingresos)
        assertTrue(fixture.copies().none { it.contains(fixture.target.id) }, "every retained copy is clean")
        assertNull(fixture.cuadernoStorage.purgeMarker)
        assertEquals(emptyList(), fixture.lands.listRemoved())
        assertEquals(listOf(fixture.other), fixture.lands.list())
    }

    @Test
    fun an_unreadable_cuaderno_blocks_the_land_deletion_and_hides_nothing() {
        val fixture = Fixture()
        fixture.cuadernoStorage.primary = "esto no es un cuaderno"
        fixture.cuadernoStorage.copies.clear()

        assertEquals(LandLifecycleResult.StorageFailed, fixture.deletion.permanentlyDelete(fixture.target.id))

        assertEquals(listOf(fixture.target), fixture.lands.listRemoved().map { it.land })
        assertNull(fixture.cuadernoStorage.purgeMarker, "a refused purge writes no marker")
    }

    @Test
    fun a_refused_purge_marker_blocks_the_land_deletion_and_keeps_every_record() {
        val fixture = Fixture()
        fixture.cuadernoStorage.refuseMarkerWrite = true

        assertEquals(LandLifecycleResult.StorageFailed, fixture.deletion.permanentlyDelete(fixture.target.id))

        assertNull(fixture.cuadernoStorage.purgeMarker, "a refused marker leaves nothing pending")
        assertEquals(
            listOf(fixture.general, fixture.otherLandExpense, fixture.targetExpense),
            fixture.cuaderno.snapshot().gastos,
            "every record is still readable, the target one included",
        )
        assertEquals(
            listOf(fixture.target),
            fixture.lands.listRemoved().map { it.land },
            "the land is not deleted",
        )
    }

    @Test
    fun an_id_that_is_not_in_the_removed_list_is_missing_and_purges_nothing() {
        val fixture = Fixture()
        val writes = fixture.cuadernoStorage.primaryWrites

        assertEquals(LandLifecycleResult.Missing, fixture.deletion.permanentlyDelete(fixture.other.id))
        assertEquals(LandLifecycleResult.Missing, fixture.deletion.permanentlyDelete("land-99"))
        assertEquals(writes, fixture.cuadernoStorage.primaryWrites)
        assertEquals(listOf(fixture.target), fixture.lands.listRemoved().map { it.land })
        assertEquals(
            listOf(fixture.general, fixture.otherLandExpense, fixture.targetExpense),
            fixture.cuaderno.snapshot().gastos,
        )
    }

    @Test
    fun ordinary_removal_and_restore_never_touch_the_records() {
        val fixture = Fixture()

        assertEquals(LandLifecycleResult.Done(fixture.target), fixture.lands.restore(fixture.target.id))
        assertEquals(
            listOf(fixture.general, fixture.otherLandExpense, fixture.targetExpense),
            fixture.cuaderno.snapshot().gastos,
        )
        assertEquals(LandLifecycleResult.Done(fixture.target), fixture.lands.moveToRemoved(fixture.target.id, now = 9))
        assertEquals(
            listOf(fixture.general, fixture.otherLandExpense, fixture.targetExpense),
            fixture.cuaderno.snapshot().gastos,
        )
    }

    @Test
    fun without_a_cuaderno_repository_the_land_deletion_still_runs() {
        val fixture = Fixture()
        val deletion = PermanentLandDeletion(fixture.lands, null)

        assertEquals(LandLifecycleResult.Done(fixture.target), deletion.permanentlyDelete(fixture.target.id))
        assertEquals(emptyList(), fixture.lands.listRemoved())
        assertNotNull(fixture.cuaderno.snapshot().gastos.firstOrNull { it.landId == fixture.target.id })
    }

    @Test
    fun the_purge_runs_before_the_land_write_so_a_refused_land_write_leaves_the_records_purged() {
        val fixture = Fixture()
        fixture.landStorage.refuseWrites = true

        assertEquals(LandLifecycleResult.StorageFailed, fixture.deletion.permanentlyDelete(fixture.target.id))

        assertTrue(fixture.cuaderno.snapshot().gastos.none { it.landId == fixture.target.id })
        assertEquals(
            listOf(fixture.target),
            fixture.lands.listRemoved().map { it.land },
            "the accepted cross-store window: records purged, land still listed for a retry",
        )
    }

    /** Two lands, one general and two land records in the cuaderno, one land already removed. */
    private class Fixture {
        val landStorage = MemoryLandStorage()
        val lands = LandRepository(
            storage = landStorage,
            idGenerator = object : () -> String {
                private var next = 0
                override fun invoke(): String = "land-${next++}"
            },
        )
        val target = lands.create(LandDraft("Los Olivos", "El Llano"), now = 1)
        val other = lands.create(LandDraft("La Loma", "La Vega"), now = 2)

        val cuadernoStorage = MemoryCuadernoStorage()
        val cuaderno = testCuadernoRepository(cuadernoStorage)
        val general: Gasto
        val otherLandExpense: Gasto
        val targetExpense: Gasto
        val otherLandEntrega: Entrega
        val otherLandIngreso: Ingreso

        val deletion = PermanentLandDeletion(lands, cuaderno)

        init {
            cuaderno.createCampaign(marchDraft())
            val campaignId = cuaderno.campaignId()
            cuaderno.createGasto(gastoDraft(campaignId, landId = null, amount = "30,00"))
            cuaderno.createGasto(gastoDraft(campaignId, landId = other.id, amount = "20,00"))
            cuaderno.createGasto(gastoDraft(campaignId, landId = target.id, amount = "10,00"))
            cuaderno.createEntrega(entregaDraft(campaignId, landId = other.id))
            cuaderno.createEntrega(entregaDraft(campaignId, landId = target.id))
            cuaderno.createIngreso(ingresoDraft(campaignId, landId = other.id))
            cuaderno.createIngreso(ingresoDraft(campaignId, landId = target.id))
            val stored = cuaderno.snapshot()
            general = stored.gastos[0]
            otherLandExpense = stored.gastos[1]
            targetExpense = stored.gastos[2]
            otherLandEntrega = stored.entregas[0]
            otherLandIngreso = stored.ingresos[0]
            lands.moveToRemoved(target.id, now = 3)
        }

        fun copies(): List<String> = cuadernoStorage.copies
    }

    private class MemoryLandStorage : LandStorage {
        var value: String? = null
        var refuseWrites: Boolean = false

        override fun read(): String? = value

        override fun write(value: String) {
            if (refuseWrites) error("the device refused the land write")
            this.value = value
        }
    }
}
