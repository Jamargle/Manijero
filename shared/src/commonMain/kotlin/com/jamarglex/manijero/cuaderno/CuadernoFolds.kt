package com.jamarglex.manijero.cuaderno

/** The two foldable sections of the Cuaderno tab. */
internal enum class CuadernoSection { ALL_LANDS, PER_LAND }

/**
 * Open or closed state of the Cuaderno sections on a phone. Both sections start open; wide windows never fold, so [isOpen] ignores the stored state there.
 */
internal data class CuadernoFolds(
    val allLandsOpen: Boolean = true,
    val perLandOpen: Boolean = true,
) {
    fun isOpen(section: CuadernoSection, wide: Boolean): Boolean = wide || when (section) {
        CuadernoSection.ALL_LANDS -> allLandsOpen
        CuadernoSection.PER_LAND -> perLandOpen
    }

    fun toggled(section: CuadernoSection): CuadernoFolds = when (section) {
        CuadernoSection.ALL_LANDS -> copy(allLandsOpen = !allLandsOpen)
        CuadernoSection.PER_LAND -> copy(perLandOpen = !perLandOpen)
    }

    fun opened(section: CuadernoSection): CuadernoFolds = when (section) {
        CuadernoSection.ALL_LANDS -> copy(allLandsOpen = true)
        CuadernoSection.PER_LAND -> copy(perLandOpen = true)
    }
}
