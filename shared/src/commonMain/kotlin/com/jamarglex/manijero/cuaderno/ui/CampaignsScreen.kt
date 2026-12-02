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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.CampaignLabel
import com.jamarglex.manijero.cuaderno.CampaignRangeError
import com.jamarglex.manijero.cuaderno.CampaignState
import com.jamarglex.manijero.cuaderno.CampaignsAction
import com.jamarglex.manijero.cuaderno.NewCampaignLabelProblem
import com.jamarglex.manijero.cuaderno.ParsedNewCampaignYear
import com.jamarglex.manijero.cuaderno.parseNewCampaignYear
import com.jamarglex.manijero.design.ManijeroMeasureField
import androidx.compose.ui.text.input.KeyboardType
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
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.campaign_add_action
import manijero.shared.generated.resources.campaign_add_error_taken
import manijero.shared.generated.resources.campaign_add_failed
import manijero.shared.generated.resources.campaign_add_intro
import manijero.shared.generated.resources.campaign_add_label_line
import manijero.shared.generated.resources.campaign_add_saved
import manijero.shared.generated.resources.campaign_add_title
import manijero.shared.generated.resources.campaign_add_year
import manijero.shared.generated.resources.campaign_dates_adjusted
import manijero.shared.generated.resources.campaign_dates_line
import manijero.shared.generated.resources.campaign_edit_action
import manijero.shared.generated.resources.campaign_edit_cancel
import manijero.shared.generated.resources.campaign_edit_end
import manijero.shared.generated.resources.campaign_edit_failed
import manijero.shared.generated.resources.campaign_edit_save
import manijero.shared.generated.resources.campaign_edit_saved
import manijero.shared.generated.resources.campaign_edit_start
import manijero.shared.generated.resources.campaign_error_order
import manijero.shared.generated.resources.campaign_error_year
import manijero.shared.generated.resources.campaign_error_overlap
import manijero.shared.generated.resources.campaign_records_outside_many
import manijero.shared.generated.resources.campaign_records_outside_one
import manijero.shared.generated.resources.campaign_state_ended
import manijero.shared.generated.resources.campaign_state_running
import manijero.shared.generated.resources.campaign_state_upcoming
import manijero.shared.generated.resources.campaigns_empty
import manijero.shared.generated.resources.campaigns_intro
import manijero.shared.generated.resources.campaigns_read_failed
import manijero.shared.generated.resources.campaigns_retry
import org.jetbrains.compose.resources.stringResource

/**
 * The `Campañas` detail route under `Ajustes`: every stored campaña with its plain state and dates,
 * the adjusted marker, a counted notice of records dated outside its range, and one inline editor
 * for the selected campaña's dates.
 *
 * It renders [state] and reports every interaction through [onAction]; the store, the clock, and the
 * writes live in `CampaignsController`. A campaña can also be added here through one explicit `Guardar`; opening or
 * changing a field writes nothing. The route title is the top bar's one heading, so the content adds none.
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

            CampaignsApiState.READY -> {
                if (state.adding) {
                    NewCampaignCard(state = state, onAction = onAction)
                } else if (state.editingId == null) {
                    Button(
                        onClick = { onAction(CampaignsAction.StartAdd) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ManijeroLayout.MinTouchTarget),
                    ) {
                        Text(stringResource(Res.string.campaign_add_action))
                    }
                }
                if (state.campaigns.isEmpty()) {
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

        CampaignsNotice.ADDED -> ManijeroCallout(
            text = stringResource(Res.string.campaign_add_saved),
            tone = ManijeroCalloutTone.Confirmation,
        )

        CampaignsNotice.ADD_FAILED -> ManijeroCallout(
            text = stringResource(Res.string.campaign_add_failed),
            tone = ManijeroCalloutTone.Danger,
        )
    }
}

/** The add form: the typed first year, the derived label line, and the shared date editor. */
@Composable
private fun NewCampaignCard(
    state: CampaignsState,
    onAction: (CampaignsAction) -> Unit,
) {
    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        Text(
            text = stringResource(Res.string.campaign_add_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(Res.string.campaign_add_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val yearError = when (state.labelProblem) {
            NewCampaignLabelProblem.TAKEN -> stringResource(Res.string.campaign_add_error_taken)
            NewCampaignLabelProblem.YEAR -> stringResource(Res.string.campaign_error_year)
            null -> null
        }
        ManijeroMeasureField(
            value = state.newYear,
            onValueChange = { onAction(CampaignsAction.NewYearChanged(it)) },
            label = stringResource(Res.string.campaign_add_year),
            modifier = Modifier.fillMaxWidth(),
            errorText = yearError,
            keyboardType = KeyboardType.Number,
        )
        val typed = parseNewCampaignYear(state.newYear, emptyList())
        if (typed is ParsedNewCampaignYear.Label) {
            Text(
                text = stringResource(Res.string.campaign_add_label_line, typed.label.text),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        CampaignDatesEditor(state = state, onAction = onAction)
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
        } else if (state.editingId == null && !state.adding) {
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

@Preview(name = "Campañas — nueva campaña")
@Composable
private fun CampaignsAddFormPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(state = previewAddState(), onAction = {})
    }
}

@Preview(name = "Campañas — nueva campaña, año repetido, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun CampaignsAddFormLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        CampaignsScreen(
            state = previewAddState().copy(
                newYear = "2026",
                labelProblem = NewCampaignLabelProblem.TAKEN,
            ),
            onAction = {},
        )
    }
}

private fun previewAddState(): CampaignsState = previewReadyState().copy(
    adding = true,
    newYear = "2028",
    startDay = "1",
    startMonth = "3",
    startYear = "2028",
    endDay = "28",
    endMonth = "2",
    endYear = "2029",
)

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
