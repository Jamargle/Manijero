package com.jamarglex.manijero.screenshots

import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.cuaderno.ui.IngresoFormScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression captures for the shared-record surfaces at 360 dp with 2x text: the gasto form
 * with the land checklist, the by-trees split and its preview; the dinero recibido form with the
 * missing-trees refusal; and a land's list with a `General` row showing the land's share.
 */
class SharedRecordsScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun sharedGastoFormLargeText() =
        capture(name = "shared_gasto_form_large_text", width = PHONE_WIDTH, height = TALL, fontScale = 2f) {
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
        capture(name = "shared_ingreso_form_large_text", width = PHONE_WIDTH, height = TALL, fontScale = 2f) {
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
    fun sharedGastosListLargeText() =
        capture(name = "shared_gastos_list_large_text", width = PHONE_WIDTH, height = LIST_HEIGHT, fontScale = 2f) {
            ManijeroTheme(darkTheme = false) {
                GastosListScreen(state = GastosScreenshotFixtures.sharedList, onAction = {})
            }
        }

    private companion object {
        const val TALL = 3200
        const val LIST_HEIGHT = 2000
    }
}
