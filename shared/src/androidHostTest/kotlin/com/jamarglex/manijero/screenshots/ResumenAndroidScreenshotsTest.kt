package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.ResumenScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pixel regression captures for the read-only per-land summary, rendered by Android via Robolectric. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h800dp-mdpi")
class ResumenAndroidScreenshotsTest : AndroidScreenshotTestSupport() {

    @Test
    @Config(qualifiers = "es-rES-w900dp-h1000dp-mdpi")
    fun resumenLight() =
        capture("resumen_light") {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    fun resumenLargeText() =
        capture("resumen_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w900dp-h2000dp-mdpi")
    fun resumenChartsLight() =
        capture("resumen_charts_light") {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h4800dp-mdpi")
    fun resumenChartsLargeText() =
        capture("resumen_charts_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.populated, onAction = {})
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w900dp-h2600dp-mdpi")
    fun resumenCompareLight() =
        capture("resumen_compare_light") {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.comparing, onAction = {})
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h6400dp-mdpi")
    fun resumenCompareLargeText() =
        capture("resumen_compare_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                ResumenScreen(state = ResumenScreenshotFixtures.comparing, onAction = {})
            }
        }
}
