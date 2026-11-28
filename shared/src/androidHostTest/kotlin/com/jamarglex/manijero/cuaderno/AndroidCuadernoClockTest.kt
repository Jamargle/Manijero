package com.jamarglex.manijero.cuaderno

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Android host reads the device's local day; no shared code reads a clock. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidCuadernoClockTest {
    @Test
    fun todayComesFromTheInjectedInstantInTheDeviceZone() {
        val clock = AndroidCuadernoClock(
            Clock.fixed(Instant.parse("2026-11-29T10:15:30Z"), ZoneId.of("Europe/Madrid")),
        )

        assertEquals(CuadernoDate(2026, 11, 29), clock.today())
    }

    @Test
    fun theLocalDayCanDifferFromTheUtcDay() {
        val clock = AndroidCuadernoClock(
            Clock.fixed(Instant.parse("2026-11-29T23:30:00Z"), ZoneId.of("Europe/Madrid")),
        )

        assertEquals(CuadernoDate(2026, 11, 30), clock.today())
    }

    @Test
    fun aSingleDigitMonthAndDayStayNumbers() {
        val clock = AndroidCuadernoClock(
            Clock.fixed(Instant.parse("2027-01-05T09:00:00Z"), ZoneId.of("UTC")),
        )

        assertEquals(CuadernoDate(2027, 1, 5), clock.today())
    }
}
