package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.AllLandsDetailScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression captures for the read-only all-lands detail: the populated breakdown with a
 * removed land, an orphan id and the general section at the wide viewport, and the same screen at
 * a phone width with 2× text.
 */
class AllLandsScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun allLandsDetailLight() =
        capture(name = "all_lands_detail_light", width = LAND_WIDTH, height = LAND_HEIGHT) {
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
        capture(
            name = "all_lands_detail_large_text",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
            fontScale = 2f,
        ) {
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
    fun allLandsChartsLight() =
        capture(name = "all_lands_charts_light", width = LAND_WIDTH, height = CHARTS_LAND_HEIGHT) {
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
    fun allLandsChartsLargeText() =
        capture(
            name = "all_lands_charts_large_text",
            width = PHONE_WIDTH,
            height = CHARTS_PHONE_HEIGHT,
            fontScale = 2f,
        ) {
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
    fun allLandsCompareLight() =
        capture(name = "all_lands_compare_light", width = LAND_WIDTH, height = COMPARE_LAND_HEIGHT) {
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
    fun allLandsCompareLargeText() =
        capture(
            name = "all_lands_compare_large_text",
            width = PHONE_WIDTH,
            height = COMPARE_PHONE_HEIGHT,
            fontScale = 2f,
        ) {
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
