package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.cuaderno.ui.IngresoFormScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pixel regression captures for the shared-record forms and list, rendered by Android via Robolectric. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "es-rES-w360dp-h3200dp-mdpi")
class SharedRecordsAndroidScreenshotsTest : AndroidScreenshotTestSupport() {

    @Test
    fun sharedGastoFormLargeText() =
        capture("shared_gasto_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastoFormScreen(
                    state = GastosScreenshotFixtures.sharedForm,
                    onAction = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }

    @Test
    fun sharedIngresoFormLargeText() =
        capture("shared_ingreso_form_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                IngresoFormScreen(
                    state = GastosScreenshotFixtures.sharedIngresoForm,
                    onAction = {},
                    onSave = {},
                    onCancel = {},
                )
            }
        }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h2000dp-mdpi")
    fun sharedGastosListLargeText() =
        capture("shared_gastos_list_large_text", fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastosListScreen(state = GastosScreenshotFixtures.sharedList, onAction = {})
            }
        }
}
