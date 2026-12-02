package com.jamarglex.manijero.lands

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.theme.ManijeroTheme
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class LandScreenInteractionTest {
    @Test
    fun rowActionsNameAndSelectTheirLandWithoutChangingTheList() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val first = Land("first", "Los Olivos", "El Llano", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            val second = Land("second", "La Loma", "La Umbría", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            val edits = mutableListOf<Land>()
            val removals = mutableListOf<Land>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(first, second)),
                        onAddLand = {}, onEditLand = edits::add, onRemoveLand = removals::add,
                        onRetry = {}, onQueryChange = {},
                    )
                }
            }
            onNodeWithContentDescription("Editar el terreno «La Loma»").performClick()
            onNodeWithContentDescription("Quitar el terreno «Los Olivos»").performClick()
            assertEquals(listOf(second), edits)
            assertEquals(listOf(first), removals)
        }

    @Test
    fun theAddActionIsOneFloatingButtonInEveryStateExceptAFailedRead() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val land = Land("first", "Los Olivos", "El Llano", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            var added = 0
            var state by mutableStateOf(LandListState())
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = state,
                        onAddLand = { added++ },
                        onEditLand = {}, onRemoveLand = {}, onRetry = {}, onQueryChange = {},
                    )
                }
            }
            // Empty list: the one action floats in the corner, not inside the empty state.
            onAllNodesWithContentDescription("Añadir terreno").assertCountEquals(1)
            onNodeWithContentDescription("Añadir terreno").assertHeightIsAtLeast(48.dp).performClick()
            assertEquals(1, added)

            state = LandListState(lands = listOf(land))
            onAllNodesWithContentDescription("Añadir terreno").assertCountEquals(1)

            state = LandListState(loadFailed = true)
            onNodeWithContentDescription("Añadir terreno").assertDoesNotExist()
        }

    @Test
    fun theLandsListOnlyOpensTheRemovedListWhenItsCallbackIsWired() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            var opened = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenRemovedLands = { opened++ },
                    )
                }
            }
            onNodeWithText("Terrenos eliminados").performClick()
            assertEquals(1, opened)
        }

    @Test
    fun theCuadernoLinkOpensTheSelectedLand() =
        runDesktopComposeUiTest(width = 900, height = 1600) {
            val land = Land(
                id = "first",
                name = "Los Olivos",
                zone = "El Llano",
                createdAtEpochMillis = 0,
                updatedAtEpochMillis = 0,
            )
            val opened = mutableListOf<Land>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(land)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onOpenCuaderno = opened::add,
                    )
                }
            }

            onNodeWithContentDescription("Cuaderno de Los Olivos")
                .assertHeightIsAtLeast(48.dp)
                .performClick()

            assertEquals(listOf(land), opened)
        }

    @Test
    fun theAskActionNamesItsLandAndReportsExactlyThatLand() =
        runDesktopComposeUiTest(width = 900, height = 1800) {
            val first = Land("first", "Los Olivos", "El Llano", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            val second = Land("second", "La Loma", "La Umbría", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            val twin = Land("third", "La Loma", "El Cerro", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            val asked = mutableListOf<Land>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(first, second, twin)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        onAskAboutLand = asked::add,
                    )
                }
            }
            onAllNodesWithText("Preguntar sobre este terreno").assertCountEquals(3)
            onNodeWithContentDescription("Preguntar sobre Los Olivos")
                .assertHeightIsAtLeast(48.dp)
                .performClick()
            assertEquals(listOf(first), asked)
            onAllNodesWithContentDescription("Preguntar sobre La Loma")[1].performScrollTo().performClick()
            assertEquals(listOf(first, twin), asked)
        }

    @Test
    fun theAskActionIsAbsentWhenItsCallbackIsNotWired() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val land = Land("first", "Los Olivos", "El Llano", createdAtEpochMillis = 0, updatedAtEpochMillis = 0)
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(lands = listOf(land)),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                    )
                }
            }
            onAllNodesWithText("Preguntar sobre este terreno").assertCountEquals(0)
        }

    @Test
    fun theRecoveryNoticeExplainsTheRestoreAndIsDismissed() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            var dismissed = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    LandListScreen(
                        state = LandListState(
                            lands = listOf(
                                Land(
                                    id = "first",
                                    name = "Los Olivos",
                                    zone = "El Llano",
                                    createdAtEpochMillis = 0,
                                    updatedAtEpochMillis = 0,
                                ),
                            ),
                        ),
                        onAddLand = {}, onEditLand = {}, onRemoveLand = {},
                        onRetry = {}, onQueryChange = {},
                        recovery = LandStoreRecovery.RESTORED_FROM_AUTOMATIC_COPY,
                        onDismissRecovery = { dismissed++ },
                    )
                }
            }
            onNodeWithText("He recuperado tus terrenos").assertExists()
            onNodeWithText(
                "La copia principal no se podía leer. He usado la copia automática más reciente, " +
                    "guardada también en este dispositivo. Revisa que estén todos tus terrenos.",
            ).assertExists()
            assertEquals(0, dismissed)
            onNodeWithText("Entendido").performClick()
            assertEquals(1, dismissed)
        }

    @Test
    fun removeConfirmationMovesTheLandOnlyAfterExplicitConfirmation() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            var removed = 0
            var cancelled = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    RemoveLandScreen(
                        state = RemoveLandState(
                            landId = "land-1", name = "La Loma", zone = "El Llano",
                            municipality = null, waterRegime = WaterRegime.UNKNOWN,
                            productionMethod = ProductionMethod.UNKNOWN, variety = LandVariety.UNKNOWN,
                            varietyOther = null, areaHectares = null, treeCount = null,
                        ),
                        onRemove = { removed++ }, onCancel = { cancelled++ },
                    )
                }
            }
            assertEquals(0, removed)
            onNodeWithText("Cancelar").performClick()
            assertEquals(0, removed)
            assertEquals(1, cancelled)
            onNodeWithText("Quitar el terreno").performClick()
            assertEquals(1, removed)
        }

    @Test
    fun removedRowsRestoreOrOpenTheConfirmedDeletionForTheirOwnLand() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            val first = removed("first", "Los Olivos", "El Llano")
            val second = removed("second", "La Loma", "La Umbría")
            val restores = mutableListOf<RemovedLand>()
            val deletions = mutableListOf<RemovedLand>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    RemovedLandsScreen(
                        state = RemovedLandsState(lands = listOf(first, second)),
                        onBack = {},
                        onRestore = restores::add,
                        onDeletePermanently = deletions::add,
                        onRetry = {},
                    )
                }
            }
            assertEquals(0, restores.size)
            assertEquals(0, deletions.size)
            onNodeWithContentDescription("Restaurar el terreno «La Loma»").performClick()
            onNodeWithContentDescription("Borrar para siempre el terreno «Los Olivos»").performClick()
            assertEquals(listOf(second), restores)
            assertEquals(listOf(first), deletions)
        }

    @Test
    fun permanentDeletionDeletesOnlyAfterItsOwnConfirmation() =
        runDesktopComposeUiTest(width = 900, height = 1200) {
            var deleted = 0
            var cancelled = 0
            setContent {
                ManijeroTheme(darkTheme = false) {
                    PermanentlyDeleteLandScreen(
                        state = PermanentlyDeleteLandState(
                            landId = "land-1", name = "La Loma", zone = "El Llano",
                            municipality = null, waterRegime = WaterRegime.UNKNOWN,
                            productionMethod = ProductionMethod.UNKNOWN, variety = LandVariety.UNKNOWN,
                            varietyOther = null, areaHectares = null, treeCount = null,
                        ),
                        onDelete = { deleted++ }, onCancel = { cancelled++ },
                    )
                }
            }
            assertEquals(0, deleted)
            onNodeWithText("Cancelar").performClick()
            assertEquals(0, deleted)
            assertEquals(1, cancelled)
            onNodeWithText("Borrar para siempre el terreno").performClick()
            assertEquals(1, deleted)
        }

    private fun removed(id: String, name: String, zone: String): RemovedLand = RemovedLand(
        land = Land(
            id = id,
            name = name,
            zone = zone,
            createdAtEpochMillis = 0,
            updatedAtEpochMillis = 0,
        ),
        removedAtEpochMillis = 0,
    )
}
