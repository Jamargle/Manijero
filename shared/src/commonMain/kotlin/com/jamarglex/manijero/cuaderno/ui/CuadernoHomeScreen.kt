package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.AllLandsAction
import com.jamarglex.manijero.cuaderno.AllLandsCardState
import com.jamarglex.manijero.cuaderno.CuadernoHomeLand
import com.jamarglex.manijero.cuaderno.CuadernoFolds
import com.jamarglex.manijero.cuaderno.CuadernoHomeState
import com.jamarglex.manijero.cuaderno.CuadernoSection
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.cuadernoFocusIndex
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.design.WideWindowBreakpoint
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.all_lands_scope
import manijero.shared.generated.resources.all_lands_title
import manijero.shared.generated.resources.campaigns_read_failed
import manijero.shared.generated.resources.campaigns_retry
import manijero.shared.generated.resources.cuaderno_home_description
import manijero.shared.generated.resources.cuaderno_home_lands_title
import manijero.shared.generated.resources.cuaderno_home_no_lands
import manijero.shared.generated.resources.land_list_load_failed
import manijero.shared.generated.resources.land_list_retry
import org.jetbrains.compose.resources.stringResource

/**
 * The Cuaderno tab: the description, the campaña selector with its scope line, the all-lands section
 * and one record card for each active land in the per-land section. Below [WideWindowBreakpoint] both
 * sections fold; on wide windows they are always open.
 */
@Composable
internal fun CuadernoHomeScreen(
    state: CuadernoHomeState,
    entries: List<CuadernoEntry>,
    onAllLandsAction: (AllLandsAction) -> Unit,
    onOpenAllLands: () -> Unit,
    onOpenEntry: (String, String, CuadernoEntry) -> Unit,
    onFocusHandled: () -> Unit,
    onRetryLands: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleSection: (CuadernoSection) -> Unit = {},
    onAddSharedGasto: () -> Unit = {},
    onAddSharedIngreso: () -> Unit = {},
) {
    val focusIndex = cuadernoFocusIndex(state.lands, state.focusLandId)
    val requester = remember(state.focusLandId) { BringIntoViewRequester() }
    LaunchedEffect(state.focusLandId, focusIndex) {
        if (state.focusLandId != null) {
            if (focusIndex != null) {
                withFrameNanos { }
                requester.bringIntoView()
            }
            onFocusHandled()
        }
    }
    BoxWithConstraints(modifier = modifier) {
        val wide = maxWidth >= WideWindowBreakpoint
        val allLandsOpen = state.folds.isOpen(CuadernoSection.ALL_LANDS, wide)
        val perLandOpen = state.folds.isOpen(CuadernoSection.PER_LAND, wide) || focusIndex != null
        ManijeroScreen {
            Text(
                text = stringResource(Res.string.cuaderno_home_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val allLands = state.allLands
            if (state.cuadernoUnreadable) {
                ManijeroCallout(
                    text = stringResource(Res.string.campaigns_read_failed),
                    tone = ManijeroCalloutTone.Danger,
                    action = {
                        TextButton(onClick = { onAllLandsAction(AllLandsAction.Retry) }) {
                            Text(stringResource(Res.string.campaigns_retry))
                        }
                    },
                )
            } else if (allLands != null) {
                CampaignSelector(
                    campaigns = allLands.campaigns,
                    today = allLands.today,
                    selected = allLands.selected,
                    onSelect = { onAllLandsAction(AllLandsAction.SelectCampaign(it)) },
                )
                allLands.campaignLabel?.let { label ->
                    Text(
                        text = stringResource(Res.string.all_lands_scope, label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CuadernoSectionHeader(
                    title = stringResource(Res.string.all_lands_title),
                    open = allLandsOpen,
                    foldable = !wide,
                    onToggle = { onToggleSection(CuadernoSection.ALL_LANDS) },
                )
                if (allLandsOpen) {
                    // The add buttons need an active land to tick and a readable store (this branch).
                    val canAdd = state.lands.isNotEmpty() && !state.landsFailed
                    AllLandsCard(
                        state = allLands,
                        onOpen = onOpenAllLands,
                        onAddGasto = onAddSharedGasto.takeIf { canAdd },
                        onAddIngreso = onAddSharedIngreso.takeIf { canAdd },
                    )
                }
            }
            if (entries.isNotEmpty()) {
                CuadernoSectionHeader(
                    title = stringResource(Res.string.cuaderno_home_lands_title),
                    open = perLandOpen,
                    foldable = !wide,
                    onToggle = { onToggleSection(CuadernoSection.PER_LAND) },
                )
                if (perLandOpen) {
                    PerLandSection(state, entries, focusIndex, requester, onRetryLands, onOpenEntry)
                }
            }
        }
    }
}

@Composable
private fun PerLandSection(
    state: CuadernoHomeState,
    entries: List<CuadernoEntry>,
    focusIndex: Int?,
    requester: BringIntoViewRequester,
    onRetryLands: () -> Unit,
    onOpenEntry: (String, String, CuadernoEntry) -> Unit,
) {
    when {
        state.landsFailed -> ManijeroCallout(
            text = stringResource(Res.string.land_list_load_failed),
            tone = ManijeroCalloutTone.Danger,
            action = {
                TextButton(onClick = onRetryLands) {
                    Text(stringResource(Res.string.land_list_retry))
                }
            },
        )
        state.lands.isEmpty() -> Text(
            text = stringResource(Res.string.cuaderno_home_no_lands),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Medium)) {
            state.lands.forEachIndexed { index, land ->
                ManijeroCard(
                    tone = ManijeroCardTone.Outlined,
                    modifier = if (index == focusIndex) {
                        Modifier.bringIntoViewRequester(requester)
                    } else {
                        Modifier
                    },
                ) {
                    Text(
                        text = land.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LandCuadernoButtons(
                        landName = land.name,
                        entries = entries,
                        onOpen = { entry -> onOpenEntry(land.id, land.name, entry) },
                    )
                }
            }
        }
    }
}

private val PreviewLands = listOf(
    CuadernoHomeLand("land-1", "El Llano"),
    CuadernoHomeLand("land-2", "La Loma"),
)

private val PreviewSummary = AllLandsCardState(
    today = CuadernoDate(2026, 11, 29),
    totals = CuadernoTotals(gastosCents = 12500, ingresosCents = 35000),
)

@Composable
private fun CuadernoHomePreviewFrame(state: CuadernoHomeState, dark: Boolean) {
    ManijeroTheme(darkTheme = dark) {
        CuadernoHomeScreen(
            state = state,
            entries = CuadernoEntry.entries,
            onAllLandsAction = {},
            onOpenAllLands = {},
            onOpenEntry = { _, _, _ -> },
            onFocusHandled = {},
            onRetryLands = {},
        )
    }
}

@Preview(name = "Cuaderno — terrenos", widthDp = 900, heightDp = 1000)
@Composable
private fun CuadernoHomePopulatedPreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(lands = PreviewLands, allLands = PreviewSummary),
    dark = false,
)

@Preview(name = "Cuaderno — vacío", widthDp = 900, heightDp = 1000)
@Composable
private fun CuadernoHomeEmptyPreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(allLands = PreviewSummary),
    dark = false,
)

@Preview(name = "Cuaderno — almacén ilegible", widthDp = 900, heightDp = 1000)
@Composable
private fun CuadernoHomeUnreadablePreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(lands = PreviewLands, cuadernoUnreadable = true),
    dark = true,
)

@Preview(name = "Cuaderno — terrenos ilegibles", widthDp = 900, heightDp = 1000)
@Composable
private fun CuadernoHomeLandFailurePreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(landsFailed = true, allLands = PreviewSummary),
    dark = false,
)

@Preview(name = "Cuaderno — ancho", widthDp = 1200, heightDp = 1000)
@Composable
private fun CuadernoHomeWidePreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(lands = PreviewLands, allLands = PreviewSummary),
    dark = false,
)

@Preview(name = "Cuaderno — texto grande", widthDp = 360, heightDp = 900, fontScale = 2f)
@Composable
private fun CuadernoHomeLargeTextPreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(lands = PreviewLands, allLands = PreviewSummary),
    dark = false,
)

@Preview(name = "Cuaderno — texto grande, ambas abiertas", widthDp = 360, heightDp = 1100, fontScale = 2f)
@Composable
private fun CuadernoHomeBothOpenLargeTextPreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(
        lands = PreviewLands,
        allLands = PreviewSummary,
        folds = CuadernoFolds(allLandsOpen = true, perLandOpen = true),
    ),
    dark = false,
)

@Preview(name = "Cuaderno — plegado en móvil", widthDp = 360, heightDp = 700)
@Composable
private fun CuadernoHomeFoldedPreview() = CuadernoHomePreviewFrame(
    state = CuadernoHomeState(
        lands = PreviewLands,
        allLands = PreviewSummary,
        folds = CuadernoFolds(allLandsOpen = false, perLandOpen = false),
    ),
    dark = false,
)
