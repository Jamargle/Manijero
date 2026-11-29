package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.LandLifecycleResult
import com.jamarglex.manijero.lands.LandRepository

/**
 * One permanent land deletion across both local stores, in the only safe order.
 *
 * Only an id already in the removed list is a target, so the two confirmations the person went
 * through are still the only way to reach this. The cuaderno records are purged first; if that purge
 * cannot even mark the land the action aborts with `StorageFailed` and the land stays where it was,
 * so a land is never deleted while its records would be orphaned. A durable pending purge proceeds:
 * its records are already invisible to every read and the next purge retries the physical cleanup.
 * Only then does [LandRepository.permanentlyDelete] run, and its result is returned unchanged.
 *
 * The two stores share no transaction: a storage failure between the purge and the land write can
 * leave the records purged and the removed land still listed. That window is accepted by
 * `cuaderno_local_store` and must not be reordered without re-planning.
 */
class PermanentLandDeletion(
    private val lands: LandRepository,
    private val cuaderno: CuadernoRepository?,
) {
    fun permanentlyDelete(landId: String): LandLifecycleResult {
        require(landId.isNotBlank()) { "A permanent deletion needs its land" }
        if (lands.listRemoved().none { it.land.id == landId }) return LandLifecycleResult.Missing
        val store = cuaderno ?: return lands.permanentlyDelete(landId)
        when (store.purgeLand(landId)) {
            CuadernoPurgeResult.StorageFailed -> return LandLifecycleResult.StorageFailed
            CuadernoPurgeResult.Done, CuadernoPurgeResult.Pending -> Unit
        }
        return lands.permanentlyDelete(landId)
    }
}
