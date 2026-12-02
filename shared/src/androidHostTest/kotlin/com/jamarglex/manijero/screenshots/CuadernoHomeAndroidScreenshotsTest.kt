package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.AllLandsCardState
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoFolds
import com.jamarglex.manijero.cuaderno.CuadernoHomeLand
import com.jamarglex.manijero.cuaderno.CuadernoHomeState
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.ui.CuadernoEntry
import com.jamarglex.manijero.cuaderno.ui.CuadernoHomeScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h800dp-mdpi")
class CuadernoHomeAndroidScreenshotsTest : AndroidScreenshotTestSupport() {
    private val campaign = Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    )
    private val state = CuadernoHomeState(
        lands = listOf(CuadernoHomeLand("land-1", "El Llano"), CuadernoHomeLand("land-2", "La Loma")),
        allLands = AllLandsCardState(
            campaigns = listOf(campaign),
            today = CuadernoDate(2026, 11, 29),
            selected = CampaignChoice.Stored(campaign),
            totals = CuadernoTotals(gastosCents = 12500, ingresosCents = 35000),
        ),
    )

    @Test
    @Config(qualifiers = "es-rES-w900dp-h1000dp-mdpi")
    fun cuadernoHomeLight() = capture("cuaderno_home_light") {
        ManijeroTheme(darkTheme = false) {
            CuadernoHomeScreen(
                state = state,
                entries = CuadernoEntry.entries,
                onAllLandsAction = {}, onOpenAllLands = {},
                onOpenEntry = { _, _, _ -> }, onFocusHandled = {}, onRetryLands = {},
            )
        }
    }

    @Test
    fun cuadernoHomeLargeText() = capture("cuaderno_home_large_text", fontScale = 2f) {
        ManijeroTheme(darkTheme = false) {
            CuadernoHomeScreen(
                state = state,
                entries = CuadernoEntry.entries,
                onAllLandsAction = {}, onOpenAllLands = {},
                onOpenEntry = { _, _, _ -> }, onFocusHandled = {}, onRetryLands = {},
            )
        }
    }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h1800dp-mdpi")
    fun cuadernoHomeBothOpenLargeText() = capture("cuaderno_home_both_open_large_text", fontScale = 2f) {
        ManijeroTheme(darkTheme = false) {
            CuadernoHomeScreen(
                state = state.copy(folds = CuadernoFolds(allLandsOpen = true, perLandOpen = true)),
                entries = CuadernoEntry.entries,
                onAllLandsAction = {}, onOpenAllLands = {},
                onOpenEntry = { _, _, _ -> }, onFocusHandled = {}, onRetryLands = {},
            )
        }
    }
}
