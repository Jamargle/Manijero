package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.CampaignsState
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.ui.CampaignsScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression capture for the `Campañas` list. The other states (empty, unreadable, editor,
 * refused range, saved notice) are covered by the screen's previews; this wide capture shows the
 * three plain states, the adjusted marker and the out-of-range count in one frame.
 */
class CampaignsScreenshotsTest : ScreenshotTestSupport() {
    @Test
    fun campaignsLight() =
        capture(name = "campaigns_light", width = 900, height = 1000) {
            ManijeroTheme(darkTheme = false) {
                CampaignsScreen(state = campaignsState(), onAction = {})
            }
        }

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
