package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pixel regression captures for the spread form and part rows, rendered by Android via Robolectric. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h4200dp-mdpi")
class AmortizedExpensesAndroidScreenshotsTest : AndroidScreenshotTestSupport() {

    @Test
    fun spreadFormLargeText() =
        capture("spread_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(state = GastosScreenshotFixtures.spreadForm, onAction = {}, onSave = {}, onCancel = {})
            }
        }

    @Test
    fun spreadTerminateFormLargeText() =
        capture("spread_terminate_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(state = GastosScreenshotFixtures.spreadTerminateForm, onAction = {}, onSave = {}, onCancel = {})
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h2000dp-mdpi")
    fun spreadListLargeText() =
        capture("spread_list_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastosListScreen(state = GastosScreenshotFixtures.spreadList, onAction = {})
            }
        }
}
