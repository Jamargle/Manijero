package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pixel regression captures for the two gasto screens, rendered by Android via Robolectric. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h800dp-mdpi")
class GastosAndroidScreenshotsTest : AndroidScreenshotTestSupport() {

    /** The gasto list with its total, its count and three rows, light appearance at 900 x 1000 dp. */
    @Test
    @Config(qualifiers = "es-rES-w900dp-h1000dp-mdpi")
    fun gastosListLight() =
        capture("gastos_list_light") {
            ManijeroTheme(darkTheme = false) {
                GastosListScreen(state = GastosScreenshotFixtures.list, onAction = {})
            }
        }

    /** The filled form at the phone width with 2x text on a tall viewport, light appearance. */
    @Test
    @Config(qualifiers = "es-rES-w360dp-h2100dp-mdpi")
    fun gastosFormLargeText() =
        capture("gastos_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(
                    state = GastosScreenshotFixtures.form,
                    onAction = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }
}
