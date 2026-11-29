package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.CampaignDateProblem
import com.jamarglex.manijero.cuaderno.CampaignLabel
import com.jamarglex.manijero.cuaderno.CampaignRangeError
import com.jamarglex.manijero.cuaderno.CampaignState
import com.jamarglex.manijero.cuaderno.CampaignsAction
import com.jamarglex.manijero.cuaderno.CampaignsApiState
import com.jamarglex.manijero.cuaderno.CampaignsNotice
import com.jamarglex.manijero.cuaderno.CampaignsState
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.campaignState
import com.jamarglex.manijero.cuaderno.dayMonthYearText
import com.jamarglex.manijero.cuaderno.storedChoicesNewestFirst
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroMeasureField
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.campaign_dates_adjusted
import manijero.shared.generated.resources.campaign_dates_line
import manijero.shared.generated.resources.campaign_edit_action
import manijero.shared.generated.resources.campaign_edit_cancel
import manijero.shared.generated.resources.campaign_edit_day
import manijero.shared.generated.resources.campaign_edit_end
import manijero.shared.generated.resources.campaign_edit_failed
import manijero.shared.generated.resources.campaign_edit_month
import manijero.shared.generated.resources.campaign_edit_save
import manijero.shared.generated.resources.campaign_edit_saved
import manijero.shared.generated.resources.campaign_edit_start
import manijero.shared.generated.resources.campaign_edit_year
import manijero.shared.generated.resources.campaign_error_impossible
import manijero.shared.generated.resources.campaign_error_incomplete
import manijero.shared.generated.resources.campaign_error_order
import manijero.shared.generated.resources.campaign_error_overlap
import manijero.shared.generated.resources.campaign_error_year
import manijero.shared.generated.resources.campaign_records_outside_many
import manijero.shared.generated.resources.campaign_records_outside_one
import manijero.shared.generated.resources.campaign_state_ended
import manijero.shared.generated.resources.campaign_state_running
import manijero.shared.generated.resources.campaign_state_upcoming
import manijero.shared.generated.resources.campaigns_empty
import manijero.shared.generated.resources.campaigns_intro
import manijero.shared.generated.resources.campaigns_read_failed
import manijero.shared.generated.resources.campaigns_retry
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The `Campañas` detail route under `Ajustes`: every stored campaña with its plain state and dates,
 * the adjusted marker, a counted notice of records dated outside its range, and one inline editor
 * for the selected campaña's dates.
 *
 * It renders [state] and reports every interaction through [onAction]; the store, the clock, and the
 * writes live in `CampaignsController`. There is no create action: the first campaña is created when
 * the first record is saved. The route title is the top bar's one heading, so the content adds none.
 */
@Composable
internal fun CampaignsScreen(
    state: CampaignsState,
    onAction: (CampaignsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    ManijeroScreen(modifier = modifier) {
        Text(
            text = stringResource(Res.string.campaigns_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        state.notice?.let { notice -> CampaignsNoticeCallout(notice) }

        when (state.apiState) {
            CampaignsApiState.UNREADABLE -> ManijeroCallout(
                text = stringResource(Res.string.campaigns_read_failed),
                tone = ManijeroCalloutTone.Danger,
                action = {
                    TextButton(onClick = { onAction(CampaignsAction.Retry) }) {
                        Text(stringResource(Res.string.campaigns_retry))
                    }
                },
            )

            CampaignsApiState.READY -> if (state.campaigns.isEmpty()) {
                ManijeroCallout(
                    text = stringResource(Res.string.campaigns_empty),
                    tone = ManijeroCalloutTone.Info,
                )
            } else {
                storedChoicesNewestFirst(state.campaigns).forEach { stored ->
                    CampaignCard(state = state, campaign = stored.campaign, onAction = onAction)
                }
            }
        }
    }
}

@Composable
private fun CampaignsNoticeCallout(notice: CampaignsNotice) {
    when (notice) {
        CampaignsNotice.SAVED -> ManijeroCallout(
            text = stringResource(Res.string.campaign_edit_saved),
            tone = ManijeroCalloutTone.Confirmation,
        )

        CampaignsNotice.SAVE_FAILED -> ManijeroCallout(
            text = stringResource(Res.string.campaign_edit_failed),
            tone = ManijeroCalloutTone.Danger,
        )
    }
}

/**
 * One campaña: its label, state, dates, and the optional adjusted and out-of-range notes. When this
 * is the editing campaña the card holds the editor; while any editor is open the other cards drop
 * their edit action, so typed values can never be replaced by a second tap.
 */
@Composable
private fun CampaignCard(
    state: CampaignsState,
    campaign: Campaña,
    onAction: (CampaignsAction) -> Unit,
) {
    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        Text(
            text = campaign.label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = campaignStateText(campaignState(campaign, state.today)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(
                Res.string.campaign_dates_line,
                campaign.start.dayMonthYearText(),
                campaign.end.dayMonthYearText(),
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (campaign.datesAdjusted) {
            Text(
                text = stringResource(Res.string.campaign_dates_adjusted),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val outside = state.outsideRecords[campaign.id] ?: 0
        when {
            outside == 1 -> Text(
                text = stringResource(Res.string.campaign_records_outside_one),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            outside > 1 -> Text(
                text = stringResource(Res.string.campaign_records_outside_many, outside),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.editingId == campaign.id) {
            CampaignDatesEditor(state = state, onAction = onAction)
        } else if (state.editingId == null) {
            Button(
                onClick = { onAction(CampaignsAction.StartEdit(campaign.id)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ManijeroLayout.MinTouchTarget),
            ) {
                Text(stringResource(Res.string.campaign_edit_action))
            }
        }
    }
}

/**
 * The inline date editor: three numeric fields per date, prefilled from the stored range. A field
 * problem is attached to the field that explains it (the day, or the year), the range problem is a
 * callout below both dates, and every typed value stays on screen after a refusal.
 */
@Composable
private fun CampaignDatesEditor(
    state: CampaignsState,
    onAction: (CampaignsAction) -> Unit,
) {
    Text(
        text = stringResource(Res.string.campaign_edit_start),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    DateFieldsRow(
        day = state.startDay,
        month = state.startMonth,
        year = state.startYear,
        problem = state.startProblem,
        onDay = { onAction(CampaignsAction.StartDayChanged(it)) },
        onMonth = { onAction(CampaignsAction.StartMonthChanged(it)) },
        onYear = { onAction(CampaignsAction.StartYearChanged(it)) },
    )
    Text(
        text = stringResource(Res.string.campaign_edit_end),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
    DateFieldsRow(
        day = state.endDay,
        month = state.endMonth,
        year = state.endYear,
        problem = state.endProblem,
        onDay = { onAction(CampaignsAction.EndDayChanged(it)) },
        onMonth = { onAction(CampaignsAction.EndMonthChanged(it)) },
        onYear = { onAction(CampaignsAction.EndYearChanged(it)) },
    )
    when (val error = state.rangeError) {
        CampaignRangeError.Order -> ManijeroCallout(
            text = stringResource(Res.string.campaign_error_order),
            tone = ManijeroCalloutTone.Danger,
        )

        is CampaignRangeError.Overlap -> ManijeroCallout(
            text = stringResource(Res.string.campaign_error_overlap, error.label),
            tone = ManijeroCalloutTone.Danger,
        )

        null -> Unit
    }
    if (usesLargeText()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
        ) {
            CancelEditButton(
                onClick = { onAction(CampaignsAction.CancelEdit) },
                modifier = Modifier.fillMaxWidth(),
            )
            SaveButton(
                onClick = { onAction(CampaignsAction.Save) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
        ) {
            CancelEditButton(
                onClick = { onAction(CampaignsAction.CancelEdit) },
                modifier = Modifier.weight(1f),
            )
            SaveButton(
                onClick = { onAction(CampaignsAction.Save) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CancelEditButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.campaign_edit_cancel))
    }
}

@Composable
private fun SaveButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ManijeroLayout.MinTouchTarget),
    ) {
        Text(stringResource(Res.string.campaign_edit_save))
    }
}

/**
 * One date's three numeric fields, prefilled and reporting every keystroke.
 *
 * With large text each field takes its own full-width row: three equal fields at 360 dp otherwise
 * clip a four-digit year. Normal text keeps the three fields side by side.
 */
@Composable
private fun DateFieldsRow(
    day: String,
    month: String,
    year: String,
    problem: CampaignDateProblem?,
    onDay: (String) -> Unit,
    onMonth: (String) -> Unit,
    onYear: (String) -> Unit,
) {
    val dayError = problem
        ?.takeIf { it == CampaignDateProblem.INCOMPLETE || it == CampaignDateProblem.IMPOSSIBLE }
        ?.let { campaignDateProblemText(it) }
    val yearError = problem
        ?.takeIf { it == CampaignDateProblem.YEAR }
        ?.let { campaignDateProblemText(it) }

    if (usesLargeText()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
        ) {
            DateField(day, onDay, Res.string.campaign_edit_day, dayError, Modifier.fillMaxWidth())
            DateField(month, onMonth, Res.string.campaign_edit_month, null, Modifier.fillMaxWidth())
            DateField(year, onYear, Res.string.campaign_edit_year, yearError, Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
        ) {
            DateField(day, onDay, Res.string.campaign_edit_day, dayError, Modifier.weight(1f))
            DateField(month, onMonth, Res.string.campaign_edit_month, null, Modifier.weight(1f))
            DateField(year, onYear, Res.string.campaign_edit_year, yearError, Modifier.weight(1f))
        }
    }
}

@Composable
private fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: StringResource,
    errorText: String?,
    modifier: Modifier,
) {
    ManijeroMeasureField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(label),
        modifier = modifier,
        errorText = errorText,
        keyboardType = KeyboardType.Number,
    )
}

/** Text scale from which the editor stacks its fields and actions instead of squeezing them. */
private const val LargeTextFontScale = 1.5f

@Composable
private fun usesLargeText(): Boolean = LocalDensity.current.fontScale >= LargeTextFontScale

@Composable
private fun campaignDateProblemText(problem: CampaignDateProblem): String = when (problem) {
    CampaignDateProblem.INCOMPLETE -> stringResource(Res.string.campaign_error_incomplete)
    CampaignDateProblem.IMPOSSIBLE -> stringResource(Res.string.campaign_error_impossible)
    CampaignDateProblem.YEAR -> stringResource(Res.string.campaign_error_year)
}

@Composable
internal fun campaignStateText(state: CampaignState): String = when (state) {
    CampaignState.RUNNING -> stringResource(Res.string.campaign_state_running)
    CampaignState.ENDED -> stringResource(Res.string.campaign_state_ended)
    CampaignState.UPCOMING -> stringResource(Res.string.campaign_state_upcoming)
}

private val previewToday = CuadernoDate(2026, 11, 29)

private fun previewCampaign(
    id: String,
    label: String,
    start: CuadernoDate,
    end: CuadernoDate,
) = Campaña(id = id, label = label, start = start, end = end)

private fun previewCampaigns(): List<Campaña> = listOf(
    previewCampaign(
        id = "c-ended",
        label = "2025/2026",
        start = CuadernoDate(2025, 3, 1),
        end = CuadernoDate(2026, 2, 28),
    ),
    previewCampaign(
        id = "c-running",
        label = "2026/2027",
        start = CuadernoDate(2026, 3, 1),
        end = CuadernoDate(2026, 12, 31),
    ),
    previewCampaign(
        id = "c-upcoming",
        label = "2027/2028",
        start = CampaignLabel(2027).defaultStart,
        end = CampaignLabel(2027).defaultEnd,
    ),
)

private fun previewReadyState(): CampaignsState = CampaignsState(
    today = previewToday,
    campaigns = previewCampaigns(),
    outsideRecords = mapOf("c-running" to 1),
)

@Preview(name = "Campañas — lista clara")
@Composable
private fun CampaignsListLightPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(state = previewReadyState(), onAction = {})
    }
}

@Preview(name = "Campañas — lista oscura")
@Composable
private fun CampaignsListDarkPreview() {
    ManijeroTheme(darkTheme = true) {
        CampaignsScreen(state = previewReadyState(), onAction = {})
    }
}

@Preview(name = "Campañas — sin campañas")
@Composable
private fun CampaignsEmptyPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(state = CampaignsState(today = previewToday), onAction = {})
    }
}

@Preview(name = "Campañas — cuaderno ilegible")
@Composable
private fun CampaignsUnreadablePreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(
            state = CampaignsState(today = previewToday, apiState = CampaignsApiState.UNREADABLE),
            onAction = {},
        )
    }
}

@Preview(name = "Campañas — editor")
@Composable
private fun CampaignsEditorPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(
            state = previewReadyState().copy(
                editingId = "c-running",
                startDay = "1",
                startMonth = "3",
                startYear = "2026",
                endDay = "30",
                endMonth = "6",
                endYear = "2026",
            ),
            onAction = {},
        )
    }
}

@Preview(name = "Campañas — fechas rechazadas")
@Composable
private fun CampaignsEditorErrorsPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(
            state = previewReadyState().copy(
                editingId = "c-running",
                startDay = "1",
                startMonth = "3",
                startYear = "2026",
                endDay = "15",
                endMonth = "3",
                endYear = "2027",
                rangeError = CampaignRangeError.Overlap("2027/2028"),
            ),
            onAction = {},
        )
    }
}

@Preview(name = "Campañas — fechas guardadas")
@Composable
private fun CampaignsSavedPreview() {
    ManijeroTheme(darkTheme = true) {
        CampaignsScreen(
            state = previewReadyState().copy(notice = CampaignsNotice.SAVED),
            onAction = {},
        )
    }
}

@Preview(name = "Campañas — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun CampaignsLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(state = previewReadyState(), onAction = {})
    }
}

@Preview(name = "Campañas — editor, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun CampaignsEditorLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(
            state = previewReadyState().copy(
                editingId = "c-running",
                startDay = "1",
                startMonth = "3",
                startYear = "2026",
                endDay = "30",
                endMonth = "6",
                endYear = "2026",
            ),
            onAction = {},
        )
    }
}
