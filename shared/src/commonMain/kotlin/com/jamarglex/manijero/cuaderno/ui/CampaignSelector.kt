package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.CampaignLabel
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.campaignState
import com.jamarglex.manijero.cuaderno.dayMonthYearText
import com.jamarglex.manijero.cuaderno.selectorChoice
import com.jamarglex.manijero.cuaderno.storedChoicesNewestFirst
import com.jamarglex.manijero.design.ManijeroDropdownField
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.campaign_selector_detail
import manijero.shared.generated.resources.campaign_selector_label
import manijero.shared.generated.resources.campaign_selector_new
import manijero.shared.generated.resources.campaign_selector_none
import manijero.shared.generated.resources.campaign_selector_none_hint
import org.jetbrains.compose.resources.stringResource

/**
 * The one campaña selector every cuaderno surface mounts.
 *
 * It offers the stored campañas newest first, preselected on [selectorChoice] for [today]. When
 * [includeNew] is given (a surface that can save a record), one extra first option offers to create
 * that campaña on save; a read-only surface passes nothing and therefore can never offer a creation.
 * Choosing another option only reports [onSelect]: the choice is screen state and is never persisted
 * or written here. With no campañas and no creation to offer, the dropdown is replaced by the plain
 * `Todavía no hay campañas.` line and the March campaña a first record would create.
 */
@Composable
internal fun CampaignSelector(
    campaigns: List<Campaña>,
    today: CuadernoDate,
    onSelect: (CampaignChoice) -> Unit,
    modifier: Modifier = Modifier,
    selected: CampaignChoice? = null,
    includeNew: CampaignChoice.New? = null,
    /** A label for the dropdown other than the shared one, e.g. the first campaña of a spread. */
    label: String? = null,
) {
    val creation = includeNew?.takeIf { candidate -> campaigns.none { it.label == candidate.label } }
    val choices: List<CampaignChoice> = listOfNotNull(creation) + storedChoicesNewestFirst(campaigns)
    val effective = selected?.takeIf { candidate -> candidate in choices }
        ?: selectorChoice(campaigns, today, creation)

    if (effective == null) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            Text(
                text = stringResource(Res.string.campaign_selector_none),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    Res.string.campaign_selector_none_hint,
                    CampaignLabel.forDate(today).text,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val newSuffix = stringResource(Res.string.campaign_selector_new)
    val optionTexts = choices.map { choice -> choice.optionText(newSuffix) }
    ManijeroDropdownField(
        label = label ?: stringResource(Res.string.campaign_selector_label),
        options = optionTexts,
        selected = effective.optionText(newSuffix),
        onSelect = { text ->
            optionTexts.indexOf(text).takeIf { it >= 0 }?.let { index -> onSelect(choices[index]) }
        },
        modifier = modifier,
        supportingText = effective.detailText(newSuffix, today),
    )
}

private fun CampaignChoice.optionText(newSuffix: String): String = when (this) {
    is CampaignChoice.New -> "$label · $newSuffix"
    is CampaignChoice.Stored -> campaign.label
}

@Composable
private fun CampaignChoice.detailText(newSuffix: String, today: CuadernoDate): String = when (this) {
    is CampaignChoice.New -> stringResource(
        Res.string.campaign_selector_detail,
        start.dayMonthYearText(),
        end.dayMonthYearText(),
        newSuffix,
    )

    is CampaignChoice.Stored -> stringResource(
        Res.string.campaign_selector_detail,
        campaign.start.dayMonthYearText(),
        campaign.end.dayMonthYearText(),
        campaignStateText(campaignState(campaign, today)),
    )
}

private fun selectorPreviewCampaigns(): List<Campaña> = listOf(
    Campaña(
        id = "c-ended",
        label = "2025/2026",
        start = CuadernoDate(2025, 3, 1),
        end = CuadernoDate(2026, 2, 28),
    ),
    Campaña(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2027, 2, 28),
    ),
)

@Preview(name = "Selector de campaña — clara")
@Composable
private fun CampaignSelectorLightPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignSelector(
            campaigns = selectorPreviewCampaigns(),
            today = CuadernoDate(2026, 11, 29),
            onSelect = {},
        )
    }
}

@Preview(name = "Selector de campaña — oscura")
@Composable
private fun CampaignSelectorDarkPreview() {
    ManijeroTheme(darkTheme = true) {
        CampaignSelector(
            campaigns = selectorPreviewCampaigns(),
            today = CuadernoDate(2026, 11, 29),
            onSelect = {},
        )
    }
}

@Preview(name = "Selector de campaña — se creará")
@Composable
private fun CampaignSelectorNewPreview() {
    val today = CuadernoDate(2026, 11, 29)
    val label = CampaignLabel.forDate(today)
    ManijeroTheme(darkTheme = false) {
        CampaignSelector(
            campaigns = emptyList(),
            today = today,
            onSelect = {},
            includeNew = CampaignChoice.New(label.text, label.defaultStart, label.defaultEnd),
        )
    }
}

@Preview(name = "Selector de campaña — sin campañas", widthDp = 360, fontScale = 2f)
@Composable
private fun CampaignSelectorNoneLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignSelector(
            campaigns = emptyList(),
            today = CuadernoDate(2026, 11, 29),
            onSelect = {},
        )
    }
}
