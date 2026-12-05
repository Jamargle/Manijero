package com.jamarglex.manijero.cuaderno

/** Small land projection owned by the Cuaderno screen; it does not expose the lands model. */
internal data class CuadernoHomeLand(val id: String, val name: String)

/** State the Cuaderno home needs to render its two independent local reads. */
internal data class CuadernoHomeState(
    val lands: List<CuadernoHomeLand> = emptyList(),
    val landsFailed: Boolean = false,
    val allLands: AllLandsCardState? = null,
    val cuadernoUnreadable: Boolean = false,
    val focusLandId: String? = null,
    val folds: CuadernoFolds = CuadernoFolds(),
)

/** The requested card's index, or null when the id is absent or no card was requested. */
internal fun cuadernoFocusIndex(lands: List<CuadernoHomeLand>, focusLandId: String?): Int? =
    focusLandId?.let { id -> lands.indexOfFirst { it.id == id }.takeIf { it >= 0 } }
