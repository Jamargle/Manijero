package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.ResumenScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression captures for the read-only per-land summary: the populated three-line card at
 * the wide viewport, and the same screen at a phone width with 2× text, where the three lines and
 * the estimate sentence reflow.
 */
class ResumenScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun resumenLight() =
        capture(name = "resumen_light", width = LAND_WIDTH, height = LAND_HEIGHT) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    fun resumenLargeText() =
        capture(
            name = "resumen_large_text",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    fun resumenChartsLight() =
        capture(name = "resumen_charts_light", width = LAND_WIDTH, height = CHARTS_LAND_HEIGHT) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    fun resumenChartsLargeText() =
        capture(
            name = "resumen_charts_large_text",
            width = PHONE_WIDTH,
            height = CHARTS_PHONE_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    fun resumenCompareLight() =
        capture(name = "resumen_compare_light", width = LAND_WIDTH, height = COMPARE_LAND_HEIGHT) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.comparing, onAction = {})
            }
        }

    @Test
    fun resumenCompareLargeText() =
        capture(
            name = "resumen_compare_large_text",
            width = PHONE_WIDTH,
            height = COMPARE_PHONE_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.comparing, onAction = {})
            }
        }
}
