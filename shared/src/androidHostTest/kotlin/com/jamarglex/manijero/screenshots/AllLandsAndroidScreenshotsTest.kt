package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.AllLandsDetailScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pixel regression captures for the read-only all-lands detail, rendered by Android via Robolectric. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h800dp-mdpi")
class AllLandsAndroidScreenshotsTest : AndroidScreenshotTestSupport() {

    @Test
    @Config(qualifiers = "es-rES-w900dp-h1000dp-mdpi")
    fun allLandsDetailLight() =
        capture("all_lands_detail_light") {
            ManijeroTheme(darkTheme = false) {
                AllLandsDetailScreen(
                    state = AllLandsScreenshotFixtures.detail,
                    sharedGastos = AllLandsScreenshotFixtures.sharedGastos,
                    sharedIngresos = AllLandsScreenshotFixtures.sharedIngresos,
                    onAction = {},
                    onGastosAction = {},
                    onIngresosAction = {},
                )
            }
        }

    @Test
    fun allLandsDetailLargeText() =
        capture("all_lands_detail_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                AllLandsDetailScreen(
                    state = AllLandsScreenshotFixtures.detail,
                    sharedGastos = AllLandsScreenshotFixtures.sharedGastos,
                    sharedIngresos = AllLandsScreenshotFixtures.sharedIngresos,
                    onAction = {},
                    onGastosAction = {},
                    onIngresosAction = {},
                )
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w900dp-h2000dp-mdpi")
    fun allLandsChartsLight() =
        capture("all_lands_charts_light") {
            ManijeroTheme(darkTheme = false) {
                AllLandsDetailScreen(
                    state = AllLandsScreenshotFixtures.detail,
                    sharedGastos = AllLandsScreenshotFixtures.sharedGastos,
                    sharedIngresos = AllLandsScreenshotFixtures.sharedIngresos,
                    onAction = {},
                    onGastosAction = {},
                    onIngresosAction = {},
                )
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h4800dp-mdpi")
    fun allLandsChartsLargeText() =
        capture("all_lands_charts_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                AllLandsDetailScreen(
                    state = AllLandsScreenshotFixtures.detail,
                    sharedGastos = AllLandsScreenshotFixtures.sharedGastos,
                    sharedIngresos = AllLandsScreenshotFixtures.sharedIngresos,
                    onAction = {},
                    onGastosAction = {},
                    onIngresosAction = {},
                )
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w900dp-h2600dp-mdpi")
    fun allLandsCompareLight() =
        capture("all_lands_compare_light") {
            ManijeroTheme(darkTheme = false) {
                AllLandsDetailScreen(
                    state = AllLandsScreenshotFixtures.comparingDetail,
                    sharedGastos = AllLandsScreenshotFixtures.sharedGastos,
                    sharedIngresos = AllLandsScreenshotFixtures.sharedIngresos,
                    onAction = {},
                    onGastosAction = {},
                    onIngresosAction = {},
                )
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h6400dp-mdpi")
    fun allLandsCompareLargeText() =
        capture("all_lands_compare_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                AllLandsDetailScreen(
                    state = AllLandsScreenshotFixtures.comparingDetail,
                    sharedGastos = AllLandsScreenshotFixtures.sharedGastos,
                    sharedIngresos = AllLandsScreenshotFixtures.sharedIngresos,
                    onAction = {},
                    onGastosAction = {},
                    onIngresosAction = {},
                )
            }
        }
}
