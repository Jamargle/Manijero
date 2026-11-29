package com.jamarglex.manijero.cuaderno

import java.time.Clock
import java.time.LocalDate

/**
 * The Desktop host's clock: the computer's local day, read through `java.time`. The [clock] is
 * injectable only so a test can pin one instant; production uses the device's default zone.
 */
class DesktopCuadernoClock(private val clock: Clock = Clock.systemDefaultZone()) : CuadernoClock {
    override fun today(): CuadernoDate = LocalDate.now(clock).toCuadernoDate()
}

internal fun LocalDate.toCuadernoDate(): CuadernoDate =
    CuadernoDate(year = year, month = monthValue, day = dayOfMonth)
