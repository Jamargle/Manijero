package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/** Captures at 360 dp and 2x text: the spread option on, `Terminar` refused, and the part rows. */
class AmortizedExpensesScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun spreadFormLargeText() =
        capture(name = "spread_form_large_text", width = PHONE_WIDTH, height = TALL, fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(state = GastosScreenshotFixtures.spreadForm, onAction = {}, onSave = {}, onCancel = {})
            }
        }

    @Test
    fun spreadTerminateFormLargeText() =
        capture(name = "spread_terminate_form_large_text", width = PHONE_WIDTH, height = TALL, fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(state = GastosScreenshotFixtures.spreadTerminateForm, onAction = {}, onSave = {}, onCancel = {})
            }
        }

    @Test
    fun spreadListLargeText() =
        capture(name = "spread_list_large_text", width = PHONE_WIDTH, height = LIST_HEIGHT, fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastosListScreen(state = GastosScreenshotFixtures.spreadList, onAction = {})
            }
        }

    private companion object {
        const val TALL = 4200
        const val LIST_HEIGHT = 2000
    }
}
