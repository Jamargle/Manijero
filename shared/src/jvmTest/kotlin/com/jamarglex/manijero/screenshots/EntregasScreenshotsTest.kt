package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.EntregaFormScreen
import com.jamarglex.manijero.cuaderno.ui.EntregasListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression captures for the two delivery screens: the list at the wide viewport with one
 * pending prueba, and the filled form at the phone width with 2x text.
 */
class EntregasScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun entregasListLight() =
        capture(name = "entregas_list_light", width = LAND_WIDTH, height = LAND_HEIGHT) {
            ManijeroTheme(darkTheme = false) {
                EntregasListScreen(state = EntregasScreenshotFixtures.list, onAction = {})
            }
        }

    @Test
    fun entregasFormLargeText() =
        capture(
            name = "entregas_form_large_text",
            width = PHONE_WIDTH,
            height = FORM_LARGE_TEXT_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) {
                EntregaFormScreen(
                    state = EntregasScreenshotFixtures.form,
                    onAction = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }

    private companion object {
        /** Taller than a phone on purpose: at 2x text the whole form stacks and stays visible. */
        const val FORM_LARGE_TEXT_HEIGHT = 2400
    }
}
