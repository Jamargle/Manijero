package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.EntregaFormScreen
import com.jamarglex.manijero.cuaderno.ui.EntregasListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pixel regression captures for the two delivery screens, rendered by Android via Robolectric. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h800dp-mdpi")
class EntregasAndroidScreenshotsTest : AndroidScreenshotTestSupport() {

    /** The delivery list with its kilos, its partial litres and one pending row, at 900 x 1000 dp. */
    @Test
    @Config(qualifiers = "es-rES-w900dp-h1000dp-mdpi")
    fun entregasListLight() =
        capture("entregas_list_light") {
            ManijeroTheme(darkTheme = false) {
                EntregasListScreen(state = EntregasScreenshotFixtures.list, onAction = {})
            }
        }

    /** The filled form at the phone width with 2x text on a tall viewport, light appearance. */
    @Test
    @Config(qualifiers = "es-rES-w360dp-h2100dp-mdpi")
    fun entregasFormLargeText() =
        capture("entregas_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                EntregaFormScreen(
                    state = EntregasScreenshotFixtures.form,
                    onAction = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }
}
