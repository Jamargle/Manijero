package com.jamarglex.manijero.lands

/**
 * One closed period a land spent in `Terrenos eliminados`: it was removed at [removedAtEpochMillis]
 * and recovered at [recoveredAtEpochMillis]. The period a land is still removed is not stored here:
 * it is [RemovedLand.removedAtEpochMillis]. A permanent deletion drops the land's absences.
 *
 * A gasto spread over several campañas uses these days to know which lands were in the app during
 * each campaña.
 */
data class LandAbsence(
    val landId: String,
    val removedAtEpochMillis: Long,
    val recoveredAtEpochMillis: Long,
) {
    init {
        require(landId.isNotBlank()) { "An absence needs its land" }
    }
}
