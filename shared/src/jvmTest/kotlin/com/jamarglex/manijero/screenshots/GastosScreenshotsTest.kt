package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression captures for the two gasto screens: the list at the wide viewport, and the form
 * at the phone width with 2x text, where its fields and its `Cancelar`/`Guardar` pair stack.
 */
class GastosScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun gastosListLight() =
        capture(name = "gastos_list_light", width = LAND_WIDTH, height = LAND_HEIGHT) {
            ManijeroTheme(darkTheme = false) {
                GastosListScreen(state = GastosScreenshotFixtures.list, onAction = {})
            }
        }

    @Test
    fun gastosFormLargeText() =
        capture(
            name = "gastos_form_large_text",
            width = PHONE_WIDTH,
            height = FORM_LARGE_TEXT_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(
                    state = GastosScreenshotFixtures.form,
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
