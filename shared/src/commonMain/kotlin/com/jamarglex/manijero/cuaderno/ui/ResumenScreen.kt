package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.CategoryTotal
import com.jamarglex.manijero.cuaderno.CategoryTotals
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.ProfitabilityAction
import com.jamarglex.manijero.cuaderno.ProfitabilityApiState
import com.jamarglex.manijero.cuaderno.ProfitabilityNudge
import com.jamarglex.manijero.cuaderno.ProfitabilityState
import com.jamarglex.manijero.cuaderno.formatCents
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.campaigns_read_failed
import manijero.shared.generated.resources.campaigns_retry
import manijero.shared.generated.resources.cuaderno_line_gastos
import manijero.shared.generated.resources.cuaderno_line_ingresos
import manijero.shared.generated.resources.cuaderno_line_rentabilidad
import manijero.shared.generated.resources.cuaderno_no_data
import manijero.shared.generated.resources.cuaderno_rentabilidad_missing_note
import manijero.shared.generated.resources.cuaderno_rentabilidad_note
import manijero.shared.generated.resources.resumen_empty
import manijero.shared.generated.resources.resumen_empty_no_campaign
import manijero.shared.generated.resources.resumen_general_note
import manijero.shared.generated.resources.resumen_intro
import manijero.shared.generated.resources.resumen_missing_gastos
import manijero.shared.generated.resources.resumen_missing_ingresos
import org.jetbrains.compose.resources.stringResource

/**
 * One land's `Resumen` for the viewed campaña: what it cost, what it earned and the estimated
 * difference, taken from [com.jamarglex.manijero.cuaderno.landTotals] and from nothing else.
 *
 * The three lines are one merged semantics node read `Gastos` → `Ingresos` → `Rentabilidad
 * estimada`, so the estimate is always heard with the two figures it subtracts, and its sentence
 * follows as its own quiet line. A side with no record reads `Sin datos`, never `0 €`, and one
 * `Info` callout names what is still missing through [ProfitabilityState.nudge]. The standing line
 * keeps general gastos out of this screen: they belong to no land and are counted only in the
 * summary of all lands. No kilos or litres figure appears here at all, and the screen has no
 * primary action and no record action: it is read-only and writes nothing.
 *
 * The first line names the land whose numbers these are, as one plain sentence like the record
 * screens' intros, because the top bar only says `Resumen`.
 *
 * An unreadable store shows only its failure and `Reintentar`, exactly like the record lists, and
 * renders no selector, no figure and no `Sin datos`.
 */
@Composable
internal fun ResumenScreen(
    state: ProfitabilityState,
    onAction: (ProfitabilityAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    ManijeroScreen(modifier = modifier) {
        if (state.apiState == ProfitabilityApiState.UNREADABLE) {
            ManijeroCallout(
                text = stringResource(Res.string.campaigns_read_failed),
                tone = ManijeroCalloutTone.Danger,
                action = {
                    TextButton(onClick = { onAction(ProfitabilityAction.Retry) }) {
                        Text(stringResource(Res.string.campaigns_retry))
                    }
                },
            )
        } else {
            Text(
                text = stringResource(Res.string.resumen_intro, state.landName),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CampaignSelector(
                campaigns = state.campaigns,
                today = state.today,
                selected = state.selected,
                onSelect = { choice -> onAction(ProfitabilityAction.SelectCampaign(choice)) },
            )
            state.comparison?.let { comparison ->
                ComparisonSelector(
                    comparison = comparison,
                    onSelect = { mode -> onAction(ProfitabilityAction.SelectComparison(mode)) },
                )
            }
            ProfitabilityCard(state)
            Text(
                text = stringResource(Res.string.resumen_general_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = ManijeroSpacing.Compact),
            )
            state.nudgeText()?.let { text ->
                ManijeroCallout(text = text, tone = ManijeroCalloutTone.Info)
            }
            CuadernoCharts(
                totals = state.totals,
                categories = state.categories,
                resetKey = (state.selected as? CampaignChoice.Stored)?.campaign?.id,
                comparison = state.comparison,
                currentLabel = (state.selected as? CampaignChoice.Stored)?.campaign?.label,
            )
        }
    }
}

/**
 * The three figures and what the estimate means. The figures merge into one node, so a screen
 * reader states them together and in this order; the sentence is its own line, quiet enough not to
 * compete with them.
 */
@Composable
private fun ProfitabilityCard(state: ProfitabilityState) {
    val noData = stringResource(Res.string.cuaderno_no_data)
    val gastos = state.totals.gastosCents?.let(::formatCents) ?: noData
    val ingresos = state.totals.ingresosCents?.let(::formatCents) ?: noData
    val rentabilidad = state.totals.rentabilidadCents?.let(::formatCents) ?: noData
    val comparison = state.comparison
    ManijeroCard(tone = ManijeroCardTone.Tonal) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            Text(
                text = comparedFigureLine(
                    stringResource(Res.string.cuaderno_line_gastos, gastos),
                    comparison?.totals?.gastosCents,
                    comparison,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = comparedFigureLine(
                    stringResource(Res.string.cuaderno_line_ingresos, ingresos),
                    comparison?.totals?.ingresosCents,
                    comparison,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = comparedFigureLine(
                    stringResource(Res.string.cuaderno_line_rentabilidad, rentabilidad),
                    comparison?.totals?.rentabilidadCents,
                    comparison,
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = stringResource(
                if (state.totals.rentabilidadCents == null) {
                    Res.string.cuaderno_rentabilidad_missing_note
                } else {
                    Res.string.cuaderno_rentabilidad_note
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        EstimateDifferenceLine(state.totals, comparison)
    }
}

/** The one missing-side sentence, or `null` when there is nothing to report. */
@Composable
private fun ProfitabilityState.nudgeText(): String? = when (nudge) {
    ProfitabilityNudge.EMPTY -> campaignLabel
        ?.let { label -> stringResource(Res.string.resumen_empty, label) }
        ?: stringResource(Res.string.resumen_empty_no_campaign)
    ProfitabilityNudge.MISSING_INGRESOS -> stringResource(Res.string.resumen_missing_ingresos)
    ProfitabilityNudge.MISSING_GASTOS -> stringResource(Res.string.resumen_missing_gastos)
    ProfitabilityNudge.NONE -> null
}

// --- Previews -----------------------------------------------------------------------------------

private val previewToday = CuadernoDate(2026, 11, 29)

private fun previewCampaign(): Campaña = Campaña(
    id = "c-running",
    label = "2026/2027",
    start = CuadernoDate(2026, 3, 1),
    end = CuadernoDate(2027, 2, 28),
)

private fun categoriesFor(totals: CuadernoTotals): CategoryTotals = CategoryTotals(
    gastos = totals.gastosCents?.let { listOf(CategoryTotal("recoleccion", "Recolección", it)) }
        .orEmpty(),
    ingresos = totals.ingresosCents
        ?.let { listOf(CategoryTotal("venta_aceite", "Venta de aceite", it)) }
        .orEmpty(),
)

private fun previewState(
    totals: CuadernoTotals = CuadernoTotals(gastosCents = 90_000L, ingresosCents = 145_000L),
    categories: CategoryTotals = categoriesFor(totals),
): ProfitabilityState = ProfitabilityState(
    landId = "land-1",
    landName = "El Llano",
    today = previewToday,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
    totals = totals,
    categories = categories,
)

private val unreadablePreview: ProfitabilityState = previewState().copy(
    apiState = ProfitabilityApiState.UNREADABLE,
    campaigns = emptyList(),
    totals = CuadernoTotals(),
)

@Composable
private fun ResumenPreview(state: ProfitabilityState, dark: Boolean) {
    ManijeroTheme(darkTheme = dark) {
        ResumenScreen(state = state, onAction = {})
    }
}

@Preview(name = "Resumen — con las dos cifras", widthDp = 400)
@Composable
private fun ResumenBothFiguresPreview() = ResumenPreview(previewState(), dark = false)

@Preview(name = "Resumen — con las dos cifras, oscuro", widthDp = 400)
@Composable
private fun ResumenBothFiguresDarkPreview() = ResumenPreview(previewState(), dark = true)

@Preview(name = "Resumen — rentabilidad negativa", widthDp = 400)
@Composable
private fun ResumenNegativePreview() = ResumenPreview(
    previewState(CuadernoTotals(gastosCents = 200_000L, ingresosCents = 50_000L)),
    dark = false,
)

@Preview(name = "Resumen — rentabilidad negativa, oscuro", widthDp = 400)
@Composable
private fun ResumenNegativeDarkPreview() = ResumenPreview(
    previewState(CuadernoTotals(gastosCents = 200_000L, ingresosCents = 50_000L)),
    dark = true,
)

@Preview(name = "Resumen — solo gastos", widthDp = 400)
@Composable
private fun ResumenOnlyGastosPreview() =
    ResumenPreview(previewState(CuadernoTotals(gastosCents = 90_000L)), dark = false)

@Preview(name = "Resumen — solo gastos, oscuro", widthDp = 400)
@Composable
private fun ResumenOnlyGastosDarkPreview() =
    ResumenPreview(previewState(CuadernoTotals(gastosCents = 90_000L)), dark = true)

@Preview(name = "Resumen — solo ingresos", widthDp = 400)
@Composable
private fun ResumenOnlyIngresosPreview() =
    ResumenPreview(previewState(CuadernoTotals(ingresosCents = 145_000L)), dark = false)

@Preview(name = "Resumen — solo ingresos, oscuro", widthDp = 400)
@Composable
private fun ResumenOnlyIngresosDarkPreview() =
    ResumenPreview(previewState(CuadernoTotals(ingresosCents = 145_000L)), dark = true)

@Preview(name = "Resumen — sin apuntes", widthDp = 400)
@Composable
private fun ResumenNothingPreview() = ResumenPreview(previewState(CuadernoTotals()), dark = false)

@Preview(name = "Resumen — sin apuntes, oscuro", widthDp = 400)
@Composable
private fun ResumenNothingDarkPreview() = ResumenPreview(previewState(CuadernoTotals()), dark = true)

@Preview(name = "Resumen — cuaderno ilegible", widthDp = 400)
@Composable
private fun ResumenUnreadablePreview() = ResumenPreview(unreadablePreview, dark = false)

@Preview(name = "Resumen — cuaderno ilegible, oscuro", widthDp = 400)
@Composable
private fun ResumenUnreadableDarkPreview() = ResumenPreview(unreadablePreview, dark = true)

@Preview(name = "Resumen — texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun ResumenLargeTextPreview() =
    ResumenPreview(previewState(CuadernoTotals(gastosCents = 90_000L)), dark = false)

@Preview(name = "Resumen — ancho", widthDp = 900)
@Composable
private fun ResumenWidePreview() = ResumenPreview(previewState(), dark = false)
