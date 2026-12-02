package com.jamarglex.manijero.cuaderno

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.App
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The `Ajustes` → `Campañas` flow on the real composition root: the row's gating, the route and its
 * back arrow, an adjusted range with its out-of-range count, a refused overlap, and an unreadable
 * store. Shared code never reads a clock, so every test injects 29/11/2026.
 */
@OptIn(ExperimentalTestApi::class)
class CampaignsScreenInteractionTest {
    private val today = CuadernoDate(2026, 11, 29)
    private val clock = CuadernoClock { today }

    private fun ComposeUiTest.openCampaigns() {
        onNodeWithText("Ajustes").performClick()
        onNodeWithText("Campañas").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
    }

    @Test
    fun theCampaignsRowNeedsBothTheStoreAndTheClock() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            val repository = testCuadernoRepository(MemoryCuadernoStorage())
            // Deliberately omit the date source to pin the independent Campañas-row gate. Production
            // Android and Desktop hosts always inject this alongside the repository.
            setContent { App(cuadernoRepository = repository) }

            onNodeWithText("Ajustes").performClick()
            onNodeWithText("Campañas").assertDoesNotExist()
            onNodeWithText("Ayúdanos a mejorar").assertExists()
        }

    @Test
    fun theRowOpensTheListAndTheUpArrowReturnsToSettings() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            val repository = testCuadernoRepository(MemoryCuadernoStorage())
            repository.createCampaign(marchDraft())
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()

            onAllNodesWithText("Campañas")[0].assertExists()
            onNodeWithContentDescription("Volver").assertHeightIsAtLeast(48.dp)
            onNodeWithText("2026/2027").assertExists()
            onNodeWithText("En curso").assertExists()
            onNodeWithText("Del 1/3/2026 al 28/2/2027").assertExists()
            onNodeWithText("Cambiar las fechas").assertExists()

            onNodeWithContentDescription("Volver").performClick()

            onNodeWithText("Ayúdanos a mejorar").assertExists()
            onNodeWithText("Campañas").assertExists()
        }

    @Test
    fun savingAShorterRangeShowsTheSavedDatesAndCountsTheRecordItLeavesOutside() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            val id = repository.campaignId()
            repository.createGasto(gastoDraft(id, amount = "10,00"))
            repository.createEntrega(
                EntregaDraft(id, "land-1", CuadernoDate(2027, 2, 28), "900", EntregaOrigin.VUELO),
            )
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()
            onNodeWithText("Cambiar las fechas").performScrollTo().performClick()

            val endFields = onAllNodesWithText("Día")
            endFields[1].performScrollTo().performTextReplacement("31")
            onAllNodesWithText("Mes")[1].performTextReplacement("12")
            onAllNodesWithText("Año")[1].performTextReplacement("2026")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Fechas guardadas.").assertExists()
            onNodeWithText("Del 1/3/2026 al 31/12/2026").assertExists()
            onNodeWithText("Fechas cambiadas").assertExists()
            onNodeWithText("Hay 1 apunte con fecha fuera de estas fechas. Se queda como está.")
                .assertExists()
            assertEquals(CuadernoDate(2026, 12, 31), repository.snapshot().campaigns.single().end)
            assertEquals(
                CuadernoDate(2027, 2, 28),
                repository.snapshot().entregas.single().date,
                "the entrega keeps its own date",
            )
        }

    @Test
    fun anOverlapNamesTheOtherCampaignAndKeepsTheStoreUnchanged() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            val later = CampaignLabel.parse("2027/2028")!!
            repository.createCampaign(CampaignDraft("2027/2028", later.defaultStart, later.defaultEnd))
            val before = storage.primary
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()
            onNodeWithText("2027/2028").assertExists()
            onAllNodesWithText("Cambiar las fechas")[0].performScrollTo().performClick()

            onAllNodesWithText("Año")[0].performTextReplacement("2026")
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Estas fechas se solapan con la campaña 2026/2027. Elige otras fechas.")
                .assertExists()
            assertEquals(before, storage.primary, "a refused range writes nothing")
        }

    @Test
    fun anUnreadableStoreNamesItselfAndRetryReadsAgain() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            storage.refuseMarkerReadAfter = 0
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()

            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertExists()
            onNodeWithText("Cambiar las fechas").assertDoesNotExist()

            storage.refuseMarkerReadAfter = null
            onNodeWithText("Reintentar").performClick()

            onNodeWithText("2026/2027").assertExists()
            onNodeWithText("No se ha podido abrir el cuaderno. Inténtalo otra vez.").assertDoesNotExist()
        }

    @Test
    fun theAddButtonOpensAPrefilledFormAndSavingAPastYearAddsItAfterTheNewerOnes() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            val before = storage.primary
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()
            onNodeWithText("Añadir una campaña").assertHeightIsAtLeast(48.dp).performClick()
            assertEquals(before, storage.primary, "opening the form writes nothing")

            onNodeWithText("Nueva campaña").assertExists()
            onNodeWithText("Añadir una campaña").assertDoesNotExist()
            onNodeWithText("Cambiar las fechas").assertDoesNotExist()
            onNodeWithText("Campaña 2027/2028").assertExists()

            onNodeWithText("Primer año de la campaña").performTextReplacement("2024")
            onNodeWithText("Campaña 2024/2025").assertExists()
            onNodeWithText("Guardar").performScrollTo().performClick()

            onNodeWithText("Campaña añadida.").assertExists()
            onNodeWithText("2024/2025").assertExists()
            onNodeWithText("Del 1/3/2024 al 28/2/2025").assertExists()
            assertEquals(2, repository.snapshot().campaigns.size)
        }

    @Test
    fun aStoredYearIsRefusedAndCancelLeavesTheListAsItWas() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            val before = storage.primary
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()
            onNodeWithText("Añadir una campaña").performClick()
            onNodeWithText("Primer año de la campaña").performTextReplacement("2026")
            onNodeWithText("Guardar").performScrollTo().performClick()
            onNodeWithText("Esa campaña ya existe. Elige otro año.").assertExists()

            onNodeWithText("Primer año de la campaña").performTextReplacement("2025")
            onAllNodesWithText("Año")[1].performTextReplacement("2026")
            onAllNodesWithText("Mes")[1].performTextReplacement("3")
            onAllNodesWithText("Día")[1].performTextReplacement("1")
            onNodeWithText("Guardar").performScrollTo().performClick()
            onNodeWithText("Estas fechas se solapan con la campaña 2026/2027. Elige otras fechas.")
                .assertExists()

            onNodeWithText("Cancelar").performScrollTo().performClick()
            onNodeWithText("Nueva campaña").assertDoesNotExist()
            onNodeWithText("Añadir una campaña").assertExists()
            assertEquals(before, storage.primary)
        }

    @Test
    fun theAddButtonIsOfferedForAnEmptyStore() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }
            openCampaigns()
            onNodeWithText("Añadir una campaña").assertHeightIsAtLeast(48.dp)
            onNodeWithText("Todavía no hay campañas.", substring = true).assertExists()
        }

    @Test
    fun noAddButtonWhenTheStoreCannotBeRead() =
        runDesktopComposeUiTest(width = 900, height = 1400) {
            val storage = MemoryCuadernoStorage()
            val repository = testCuadernoRepository(storage)
            repository.createCampaign(marchDraft())
            storage.refuseMarkerReadAfter = 0
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()

            onNodeWithText("Añadir una campaña").assertDoesNotExist()
        }

    @Test
    fun noAddButtonWhileADateEditorIsOpen() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val repository = testCuadernoRepository(MemoryCuadernoStorage())
            repository.createCampaign(marchDraft())
            setContent { App(cuadernoRepository = repository, cuadernoClock = clock) }

            openCampaigns()
            onNodeWithText("Cambiar las fechas").performScrollTo().performClick()

            onNodeWithText("Añadir una campaña").assertDoesNotExist()
        }
}
