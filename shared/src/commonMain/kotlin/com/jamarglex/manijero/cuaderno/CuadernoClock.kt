package com.jamarglex.manijero.cuaderno

/**
 * The device's local calendar day, supplied by the host.
 *
 * Shared code never reads a clock: every date-dependent cuaderno rule takes `today` as a parameter,
 * and the composition root reads this one value once when a screen opens (or a write is prepared).
 * `AndroidCuadernoClock` and `DesktopCuadernoClock` map `java.time.LocalDate.now()` in the device
 * zone; no `expect`/`actual` exists, so no unverified iOS implementation is invented here.
 */
fun interface CuadernoClock {
    fun today(): CuadernoDate
}
