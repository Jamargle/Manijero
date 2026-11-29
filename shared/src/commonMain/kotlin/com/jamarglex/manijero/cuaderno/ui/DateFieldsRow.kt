package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import com.jamarglex.manijero.cuaderno.CampaignDateProblem
import com.jamarglex.manijero.cuaderno.RecordDateProblem
import com.jamarglex.manijero.design.ManijeroMeasureField
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.campaign_edit_day
import manijero.shared.generated.resources.campaign_edit_month
import manijero.shared.generated.resources.campaign_edit_year
import manijero.shared.generated.resources.campaign_error_impossible
import manijero.shared.generated.resources.campaign_error_incomplete
import manijero.shared.generated.resources.campaign_error_year
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One date's three numeric fields, prefilled and reporting every keystroke.
 *
 * With large text each field takes its own full-width row: three equal fields at 360 dp otherwise
 * clip a four-digit year. Normal text keeps the three fields side by side. The caller owns the
 * typed values, the problem, and what a save does with them.
 */
@Composable
internal fun DateFieldsRow(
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

/**
 * The selector-style problem one of a record's three date fields shows in [DateFieldsRow], or
 * `null` when the whole date is blank: a blank date has its own sentence under the row.
 */
internal fun RecordDateProblem.dateFieldsProblem(): CampaignDateProblem? = when (this) {
    RecordDateProblem.MISSING -> null
    RecordDateProblem.INCOMPLETE -> CampaignDateProblem.INCOMPLETE
    RecordDateProblem.IMPOSSIBLE -> CampaignDateProblem.IMPOSSIBLE
    RecordDateProblem.YEAR -> CampaignDateProblem.YEAR
}

/** Text scale from which a form stacks its fields and actions instead of squeezing them. */
private const val LargeTextFontScale = 1.5f

/** Whether the current text scale needs the stacked layout every cuaderno form shares. */
@Composable
internal fun usesLargeText(): Boolean = LocalDensity.current.fontScale >= LargeTextFontScale

/** The pinned plain-Spanish text for one campaign/date problem. */
@Composable
internal fun campaignDateProblemText(problem: CampaignDateProblem): String = when (problem) {
    CampaignDateProblem.INCOMPLETE -> stringResource(Res.string.campaign_error_incomplete)
    CampaignDateProblem.IMPOSSIBLE -> stringResource(Res.string.campaign_error_impossible)
    CampaignDateProblem.YEAR -> stringResource(Res.string.campaign_error_year)
}
