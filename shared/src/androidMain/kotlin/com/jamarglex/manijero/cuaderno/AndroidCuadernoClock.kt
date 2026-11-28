package com.jamarglex.manijero.cuaderno

import java.time.Clock
import java.time.LocalDate

/**
 * The Android host's clock: the device's local day, read through `java.time` (`minSdk` 29, so no
 * desugaring is needed). The [clock] is injectable only so a test can pin one instant.
 */
class AndroidCuadernoClock(private val clock: Clock = Clock.systemDefaultZone()) : CuadernoClock {
    override fun today(): CuadernoDate = LocalDate.now(clock).toCuadernoDate()
}

internal fun LocalDate.toCuadernoDate(): CuadernoDate =
    CuadernoDate(year = year, month = monthValue, day = dayOfMonth)
