package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.CampaignsState
import com.jamarglex.manijero.cuaderno.NewCampaignLabelProblem
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.ui.CampaignsScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pixel regression capture for `Campañas`, rendered by Android via Robolectric. One wide frame shows
 * the three plain states, the adjusted marker and the out-of-range count.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w900dp-h1000dp-mdpi")
class CampaignsAndroidScreenshotsTest : AndroidScreenshotTestSupport() {
    @Test
    fun campaignsLight() =
        capture("campaigns_light") {
            ManijeroTheme(darkTheme = false) {
                CampaignsScreen(state = campaignsState(), onAction = {})
            }
        }

    /** The add form at 360 dp and 2x text with a refused (already stored) first year. */
    @Test
    @Config(qualifiers = "es-rES-w360dp-h2300dp-mdpi")
    fun campaignsAddFormLargeText() =
        capture("campaigns_add_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                CampaignsScreen(state = addFormState(), onAction = {})
            }
        }

    private fun addFormState(): CampaignsState = campaignsState().copy(
        adding = true,
        newYear = "2026",
        labelProblem = NewCampaignLabelProblem.TAKEN,
        startDay = "1",
        startMonth = "3",
        startYear = "2026",
        endDay = "28",
        endMonth = "2",
        endYear = "2027",
    )

    private fun campaignsState(): CampaignsState {
        val ended = Campaña(
            id = "c-ended",
            label = "2025/2026",
            start = CuadernoDate(2025, 3, 1),
            end = CuadernoDate(2026, 2, 28),
        )
        val running = Campaña(
            id = "c-running",
            label = "2026/2027",
            start = CuadernoDate(2026, 3, 1),
            end = CuadernoDate(2026, 12, 31),
        )
        val upcoming = Campaña(
            id = "c-upcoming",
            label = "2027/2028",
            start = CuadernoDate(2027, 3, 1),
            end = CuadernoDate(2028, 2, 29),
        )
        return CampaignsState(
            today = CuadernoDate(2026, 11, 29),
            campaigns = listOf(ended, running, upcoming),
            outsideRecords = mapOf(running.id to 1),
        )
    }
}
