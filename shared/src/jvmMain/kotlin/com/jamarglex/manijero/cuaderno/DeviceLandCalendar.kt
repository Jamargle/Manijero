package com.jamarglex.manijero.cuaderno

import java.time.Instant
import java.time.ZoneId

/**
 * The Desktop host's land calendar: the day a land was created in the device's local zone, read through
 * `java.time`. The [zone] is injectable only so a test can pin one; production uses the default zone.
 */
class DeviceLandCalendar(private val zone: ZoneId = ZoneId.systemDefault()) : LandCalendar {
    override fun dayOf(epochMillis: Long): CuadernoDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toCuadernoDate()
}
