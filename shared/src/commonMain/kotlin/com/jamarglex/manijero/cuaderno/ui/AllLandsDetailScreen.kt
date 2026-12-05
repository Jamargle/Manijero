package com.jamarglex.manijero.cuaderno.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.jamarglex.manijero.cuaderno.AllLandsAction
import com.jamarglex.manijero.cuaderno.AllLandsApiState
import com.jamarglex.manijero.cuaderno.AllLandsCardState
import com.jamarglex.manijero.cuaderno.AllLandsState
import com.jamarglex.manijero.cuaderno.BreakdownRow
import com.jamarglex.manijero.cuaderno.BreakdownRowKind
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.CampaignComparison
import com.jamarglex.manijero.cuaderno.CategoryTotal
import com.jamarglex.manijero.cuaderno.CategoryTotals
import com.jamarglex.manijero.cuaderno.Campaña
import com.jamarglex.manijero.cuaderno.CuadernoDate
import com.jamarglex.manijero.cuaderno.CuadernoTotals
import com.jamarglex.manijero.cuaderno.GastoRowState
import com.jamarglex.manijero.cuaderno.GastosAction
import com.jamarglex.manijero.cuaderno.GastosApiState
import com.jamarglex.manijero.cuaderno.GastosListState
import com.jamarglex.manijero.cuaderno.GastosNotice
import com.jamarglex.manijero.cuaderno.IngresoRowState
import com.jamarglex.manijero.cuaderno.IngresosAction
import com.jamarglex.manijero.cuaderno.IngresosApiState
import com.jamarglex.manijero.cuaderno.IngresosListState
import com.jamarglex.manijero.cuaderno.Gasto
import com.jamarglex.manijero.cuaderno.Ingreso
import com.jamarglex.manijero.cuaderno.LandShare
import com.jamarglex.manijero.cuaderno.SplitMode
import com.jamarglex.manijero.cuaderno.formatCents
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.design.ManijeroSectionHeader
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.theme.ManijeroTheme
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.all_lands_breakdown_note
import manijero.shared.generated.resources.all_lands_breakdown_title
import manijero.shared.generated.resources.all_lands_empty
import manijero.shared.generated.resources.all_lands_add_gasto
import manijero.shared.generated.resources.all_lands_add_ingreso
import manijero.shared.generated.resources.all_lands_shared_gastos_empty
import manijero.shared.generated.resources.all_lands_shared_gastos_title
import manijero.shared.generated.resources.all_lands_unassigned_gastos_title
import manijero.shared.generated.resources.all_lands_unassigned_gastos_total
import manijero.shared.generated.resources.all_lands_shared_gastos_total
import manijero.shared.generated.resources.all_lands_shared_ingresos_empty
import manijero.shared.generated.resources.all_lands_shared_ingresos_title
import manijero.shared.generated.resources.all_lands_shared_ingresos_total
import manijero.shared.generated.resources.all_lands_land_empty
import manijero.shared.generated.resources.all_lands_general_row
import manijero.shared.generated.resources.all_lands_land_removed
import manijero.shared.generated.resources.all_lands_open
import manijero.shared.generated.resources.all_lands_unknown_land
import manijero.shared.generated.resources.campaigns_read_failed
import manijero.shared.generated.resources.campaigns_retry
import manijero.shared.generated.resources.cuaderno_line_gastos
import manijero.shared.generated.resources.cuaderno_line_ingresos
import manijero.shared.generated.resources.cuaderno_line_rentabilidad
import manijero.shared.generated.resources.cuaderno_no_data
import manijero.shared.generated.resources.cuaderno_rentabilidad_missing_note
import manijero.shared.generated.resources.cuaderno_rentabilidad_note
import org.jetbrains.compose.resources.stringResource

/**
 * The body of the all-lands section on the Cuaderno tab: the three figures of every land together,
 * the empty-campaña sentence when there is one, and `Ver el desglose por terreno` as its own 48 dp
 * button. The section header, the campaña selector and its scope line are the screen's.
 *
 * The card is never clickable: only the button navigates. An absent side reads `Sin datos`, never
 * `0 €`, and the empty sentence names the campaña only when the store holds one, so a store with no
 * campaña never hears a label it cannot read.
 */
@Composable
internal fun AllLandsCard(
    state: AllLandsCardState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onAddGasto: (() -> Unit)? = null,
    onAddIngreso: (() -> Unit)? = null,
) {
    val campaignLabel = state.campaignLabel
    ManijeroCard(tone = ManijeroCardTone.Tonal, modifier = modifier.fillMaxWidth()) {
        CuadernoTotalsFigures(state.totals)
        if (state.isEmpty && campaignLabel != null) {
            ManijeroCallout(
                text = stringResource(Res.string.all_lands_empty, campaignLabel),
                tone = ManijeroCalloutTone.Info,
            )
        }
        TextButton(
            onClick = onOpen,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ManijeroLayout.MinTouchTarget),
        ) {
            Text(stringResource(Res.string.all_lands_open))
        }
        // `Añadir gasto` and `Añadir dinero recibido` sit with the breakdown button; the caller
        // passes them only when an active land exists and the store could be read.
        if (onAddGasto != null) {
            TextButton(
                onClick = onAddGasto,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ManijeroLayout.MinTouchTarget),
            ) {
                Text(stringResource(Res.string.all_lands_add_gasto))
            }
        }
        if (onAddIngreso != null) {
            TextButton(
                onClick = onAddIngreso,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ManijeroLayout.MinTouchTarget),
            ) {
                Text(stringResource(Res.string.all_lands_add_ingreso))
            }
        }
    }
}

/**
 * The all-lands detail of the viewed campaña: the shared selector, the three figures of every land
 * together, `Por terreno` with one card per row of [AllLandsState.breakdown], and the shared gastos
 * and shared dinero recibido sections (records of two or more lands) with their rows, totals and
 * honest empty lines. The add actions live in the top bar, not here.
 *
 * The breakdown rows always equal the all-lands figures, because every figure
 * comes from the pure helpers over the one snapshot that was read. A land with no apunte of the
 * campaña reads `Sin apuntes en esta campaña.` instead of three figures, a removed land's row carries
 * `Terreno quitado`, and a record naming a land the app no longer lists is one `Otros terrenos` row.
 *
 * An unreadable store shows only its failure and `Reintentar`, and renders no selector, no figure
 * and no `Sin datos`, exactly like the read-only land summary.
 */
@Composable
internal fun AllLandsDetailScreen(
    state: AllLandsState,
    sharedGastos: GastosListState,
    sharedIngresos: IngresosListState,
    onAction: (AllLandsAction) -> Unit,
    onGastosAction: (GastosAction) -> Unit,
    onIngresosAction: (IngresosAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    ManijeroScreen(modifier = modifier) {
        if (state.apiState == AllLandsApiState.UNREADABLE) {
            ManijeroCallout(
                text = stringResource(Res.string.campaigns_read_failed),
                tone = ManijeroCalloutTone.Danger,
                action = {
                    TextButton(onClick = { onAction(AllLandsAction.Retry) }) {
                        Text(stringResource(Res.string.campaigns_retry))
                    }
                },
            )
            return@ManijeroScreen
        }
        CampaignSelector(
            campaigns = state.campaigns,
            today = state.today,
            selected = state.selected,
            onSelect = { choice -> onAction(AllLandsAction.SelectCampaign(choice)) },
        )
        state.comparison?.let { comparison ->
            ComparisonSelector(
                comparison = comparison,
                onSelect = { mode -> onAction(AllLandsAction.SelectComparison(mode)) },
            )
        }
        ManijeroCard(tone = ManijeroCardTone.Tonal) {
            CuadernoTotalsFigures(state.totals, state.comparison)
        }
        CuadernoCharts(
            totals = state.totals,
            categories = state.categories,
            resetKey = (state.selected as? CampaignChoice.Stored)?.campaign?.id,
            comparison = state.comparison,
            currentLabel = state.campaignLabel,
        )
        AllLandsBreakdown(state)
        SharedGastosSection(sharedGastos, onGastosAction)
        UnassignedGastosSection(sharedGastos, onGastosAction)
        SharedIngresosSection(sharedIngresos, onIngresosAction)
    }
}

/**
 * The three figures and what the estimate means. The figures merge into one node, so a screen reader
 * states them together and in this order; the sentence is its own line, quiet enough not to compete
 * with them.
 */
@Composable
private fun CuadernoTotalsFigures(totals: CuadernoTotals, comparison: CampaignComparison? = null) {
    val noData = stringResource(Res.string.cuaderno_no_data)
    val gastos = totals.gastosCents?.let(::formatCents) ?: noData
    val ingresos = totals.ingresosCents?.let(::formatCents) ?: noData
    val rentabilidad = totals.rentabilidadCents?.let(::formatCents) ?: noData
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
            if (totals.rentabilidadCents == null) {
                Res.string.cuaderno_rentabilidad_missing_note
            } else {
                Res.string.cuaderno_rentabilidad_note
            },
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    EstimateDifferenceLine(totals, comparison)
}

/** `Por terreno` plus one card per breakdown row, in the exact order the helper derived. */
@Composable
private fun AllLandsBreakdown(state: AllLandsState) {
    ManijeroSectionHeader(
        title = stringResource(Res.string.all_lands_breakdown_title),
        description = stringResource(Res.string.all_lands_breakdown_note),
        heading = true,
    )
    state.breakdown.forEach { row -> BreakdownRowCard(row) }
}

/** One breakdown row: a land's own figures (its shares) or the unknown lands. */
@Composable
private fun BreakdownRowCard(row: BreakdownRow) {
    val noData = stringResource(Res.string.cuaderno_no_data)
    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            Text(
                text = rowTitle(row),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (row.kind == BreakdownRowKind.REMOVED) {
                Text(
                    text = stringResource(Res.string.all_lands_land_removed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (row.kind == BreakdownRowKind.GENERAL) {
                Text(
                    text = row.totals.gastosCents?.let(::formatCents) ?: noData,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else if (row.hasRecords) {
                Text(
                    text = stringResource(
                        Res.string.cuaderno_line_gastos,
                        row.totals.gastosCents?.let(::formatCents) ?: noData,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        Res.string.cuaderno_line_ingresos,
                        row.totals.ingresosCents?.let(::formatCents) ?: noData,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        Res.string.cuaderno_line_rentabilidad,
                        row.totals.rentabilidadCents?.let(::formatCents) ?: noData,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                Text(
                    text = stringResource(Res.string.all_lands_land_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun rowTitle(row: BreakdownRow): String = when (row.kind) {
    BreakdownRowKind.UNKNOWN -> stringResource(Res.string.all_lands_unknown_land)
    BreakdownRowKind.GENERAL -> stringResource(Res.string.all_lands_general_row)
    BreakdownRowKind.LAND,
    BreakdownRowKind.REMOVED,
    -> row.landName ?: stringResource(Res.string.all_lands_unknown_land)
}

/**
 * The shared gastos section: one row per gasto of two or more lands with its own `Cambiar`/`Quitar`,
 * the total of those gastos and the honest empty line.
 *
 * The list is a separate read from the all-lands picture, so it can fail on its own. When it does,
 * the section shows the same failure and retry as every other cuaderno read and claims neither an
 * empty campaña nor a total it did not read.
 */
@Composable
private fun SharedGastosSection(shared: GastosListState, onAction: (GastosAction) -> Unit) {
    ManijeroSectionHeader(
        title = stringResource(Res.string.all_lands_shared_gastos_title),
        heading = true,
    )
    if (shared.apiState == GastosApiState.UNREADABLE) {
        SharedReadFailure { onAction(GastosAction.Retry) }
        return
    }
    shared.notice?.let { notice -> GastosNoticeCallout(notice) }
    val rows = shared.rows.filterNot { it.gasto.isUnassigned }
    if (rows.isEmpty()) {
        ManijeroCallout(
            text = stringResource(Res.string.all_lands_shared_gastos_empty, shared.campaignLabel),
            tone = ManijeroCalloutTone.Info,
        )
        return
    }
    rows.forEach { row ->
        GastoRow(
            row = row,
            deleteOpen = shared.deleteId == row.gasto.id,
            deleteFailed = shared.deleteFailed,
            onEdit = { onAction(GastosAction.StartEdit(row.gasto.id)) },
            onRemove = { onAction(GastosAction.AskDelete(row.gasto.id)) },
            onCancelDelete = { onAction(GastosAction.CancelDelete) },
            onConfirmDelete = { onAction(GastosAction.ConfirmDelete) },
        )
    }
    SharedTotal(stringResource(Res.string.all_lands_shared_gastos_total, totalText(rows.sumOf { it.amountCents })))
}

/**
 * Old general gastos that no land holds yet, in their own section shown only while such gastos exist
 * in the viewed campaña. Each has `Cambiar`/`Quitar`; editing one needs a ticked land once a land exists.
 */
@Composable
private fun UnassignedGastosSection(shared: GastosListState, onAction: (GastosAction) -> Unit) {
    if (shared.apiState == GastosApiState.UNREADABLE) return
    val rows = shared.rows.filter { it.gasto.isUnassigned }
    if (rows.isEmpty()) return
    ManijeroSectionHeader(
        title = stringResource(Res.string.all_lands_unassigned_gastos_title),
        heading = true,
    )
    rows.forEach { row ->
        GastoRow(
            row = row,
            deleteOpen = shared.deleteId == row.gasto.id,
            deleteFailed = shared.deleteFailed,
            onEdit = { onAction(GastosAction.StartEdit(row.gasto.id)) },
            onRemove = { onAction(GastosAction.AskDelete(row.gasto.id)) },
            onCancelDelete = { onAction(GastosAction.CancelDelete) },
            onConfirmDelete = { onAction(GastosAction.ConfirmDelete) },
        )
    }
    SharedTotal(stringResource(Res.string.all_lands_unassigned_gastos_total, totalText(rows.sumOf { it.amountCents })))
}

/** The shared dinero recibido section, on the same terms as [SharedGastosSection]. */
@Composable
private fun SharedIngresosSection(shared: IngresosListState, onAction: (IngresosAction) -> Unit) {
    ManijeroSectionHeader(
        title = stringResource(Res.string.all_lands_shared_ingresos_title),
        heading = true,
    )
    if (shared.apiState == IngresosApiState.UNREADABLE) {
        SharedReadFailure { onAction(IngresosAction.Retry) }
        return
    }
    shared.notice?.let { notice -> IngresosNoticeCallout(notice) }
    if (shared.rows.isEmpty()) {
        ManijeroCallout(
            text = stringResource(Res.string.all_lands_shared_ingresos_empty, shared.campaignLabel),
            tone = ManijeroCalloutTone.Info,
        )
        return
    }
    shared.rows.forEach { row ->
        IngresoRow(
            row = row,
            deleteOpen = shared.deleteId == row.ingreso.id,
            deleteFailed = shared.deleteFailed,
            onEdit = { onAction(IngresosAction.StartEdit(row.ingreso.id)) },
            onRemove = { onAction(IngresosAction.AskDelete(row.ingreso.id)) },
            onCancelDelete = { onAction(IngresosAction.CancelDelete) },
            onConfirmDelete = { onAction(IngresosAction.ConfirmDelete) },
        )
    }
    SharedTotal(stringResource(Res.string.all_lands_shared_ingresos_total, totalText(shared.ingresosCents)))
}

@Composable
private fun totalText(cents: Long?): String =
    cents?.let(::formatCents) ?: stringResource(Res.string.cuaderno_no_data)

@Composable
private fun SharedTotal(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SharedReadFailure(onRetry: () -> Unit) {
    ManijeroCallout(
        text = stringResource(Res.string.campaigns_read_failed),
        tone = ManijeroCalloutTone.Danger,
        action = {
            TextButton(onClick = onRetry) {
                Text(stringResource(Res.string.campaigns_retry))
            }
        },
    )
}

// --- Previews -----------------------------------------------------------------------------------

private val previewToday = CuadernoDate(2026, 11, 29)

private fun previewCampaign(): Campaña = Campaña(
    id = "c-running",
    label = "2026/2027",
    start = CuadernoDate(2026, 3, 1),
    end = CuadernoDate(2027, 2, 28),
)

private fun previewCard(
    totals: CuadernoTotals = CuadernoTotals(gastosCents = 285_000L, ingresosCents = 445_000L),
    campaigns: List<Campaña> = listOf(previewCampaign()),
    selected: CampaignChoice? = CampaignChoice.Stored(previewCampaign()),
): AllLandsCardState = AllLandsCardState(
    campaigns = campaigns,
    today = previewToday,
    selected = selected,
    totals = totals,
)

private fun previewSharedGastos(
    rows: List<GastoRowState> = listOf(
        GastoRowState(
            gasto = Gasto(
                id = "g-shared",
                campaignId = "c-running",
                shares = listOf(LandShare("land-1", 45_000L), LandShare("land-2", 45_000L)),
                split = SplitMode.EQUAL,
                date = CuadernoDate(2026, 5, 4),
                categoryId = "seguros",
                description = "Seguro del tractor",
                amountCents = 90_000L,
                productLines = emptyList(),
                jornales = null,
            ),
            categoryLabel = "Seguros",
            amountCents = 90_000L,
        ),
    ),
    apiState: GastosApiState = GastosApiState.READY,
): GastosListState = GastosListState(
    today = previewToday,
    shared = true,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
    rows = rows,
    totalCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
    apiState = apiState,
    notice = null,
)

private fun previewSharedIngresos(
    rows: List<IngresoRowState> = listOf(
        IngresoRowState(
            Ingreso(
                id = "i-shared",
                campaignId = "c-running",
                shares = listOf(LandShare("land-1", 100_000L), LandShare("land-2", 50_000L)),
                split = SplitMode.TREES,
                date = CuadernoDate(2026, 12, 3),
                categoryId = "subvenciones_ayudas",
                amountCents = 150_000L,
            ).let { it.copy(shares = it.shares.map { share -> share.copy(trees = if (share.landId == "land-1") 80 else 40) }) },
            150_000L,
        ),
    ),
    apiState: IngresosApiState = IngresosApiState.READY,
): IngresosListState = IngresosListState(
    today = previewToday,
    shared = true,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
    rows = rows,
    ingresosCents = rows.takeIf { it.isNotEmpty() }?.sumOf { it.amountCents },
    apiState = apiState,
)

private fun previewDetail(
    totals: CuadernoTotals = CuadernoTotals(gastosCents = 285_000L, ingresosCents = 445_000L),
    breakdown: List<BreakdownRow> = listOf(
        BreakdownRow(
            kind = BreakdownRowKind.LAND,
            landId = "land-1",
            landName = "Los Olivos",
            totals = CuadernoTotals(gastosCents = 150_000L, ingresosCents = 300_000L),
        ),
        BreakdownRow(
            kind = BreakdownRowKind.LAND,
            landId = "land-2",
            landName = "La Loma",
            totals = CuadernoTotals(gastosCents = 45_000L, ingresosCents = 145_000L),
        ),
    ),
): AllLandsState = AllLandsState(
    today = previewToday,
    campaigns = listOf(previewCampaign()),
    selected = CampaignChoice.Stored(previewCampaign()),
    totals = totals,
    breakdown = breakdown,
    categories = CategoryTotals(
        gastos = totals.gastosCents?.let { listOf(CategoryTotal("recoleccion", "Recolección", it)) }
            .orEmpty(),
        ingresos = totals.ingresosCents
            ?.let { listOf(CategoryTotal("venta_aceite", "Venta de aceite", it)) }
            .orEmpty(),
    ),
)

@Preview(name = "Todos los terrenos — tarjeta clara")
@Composable
private fun AllLandsCardLightPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsCard(state = previewCard(), onOpen = {})
    }
}

@Preview(name = "Todos los terrenos — tarjeta sin datos")
@Composable
private fun AllLandsCardEmptyPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsCard(state = previewCard(totals = CuadernoTotals()), onOpen = {})
    }
}

@Preview(name = "Todos los terrenos — tarjeta sin campaña")
@Composable
private fun AllLandsCardNoCampaignPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsCard(
            state = previewCard(totals = CuadernoTotals(), campaigns = emptyList(), selected = null),
            onOpen = {},
        )
    }
}

@Preview(name = "Todos los terrenos — tarjeta, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun AllLandsCardLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsCard(state = previewCard(), onOpen = {})
    }
}

@Preview(name = "Todos los terrenos — desglose claro", widthDp = 400)
@Composable
private fun AllLandsDetailLightPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsDetailScreen(
            state = previewDetail(),
            sharedGastos = previewSharedGastos(),
            sharedIngresos = previewSharedIngresos(),
            onAction = {},
            onGastosAction = {},
            onIngresosAction = {},
        )
    }
}

@Preview(name = "Todos los terrenos — campaña sin apuntes", widthDp = 400)
@Composable
private fun AllLandsDetailEmptyPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsDetailScreen(
            state = previewDetail(
                totals = CuadernoTotals(),
                breakdown = listOf(
                    BreakdownRow(
                        kind = BreakdownRowKind.LAND,
                        landId = "land-1",
                        landName = "Los Olivos",
                        totals = CuadernoTotals(),
                    ),
                ),
            ),
            sharedGastos = previewSharedGastos(rows = emptyList()),
            sharedIngresos = previewSharedIngresos(rows = emptyList()),
            onAction = {},
            onGastosAction = {},
            onIngresosAction = {},
        )
    }
}

@Preview(name = "Todos los terrenos — cuaderno ilegible", widthDp = 400)
@Composable
private fun AllLandsDetailUnreadablePreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsDetailScreen(
            state = AllLandsState(
                today = previewToday,
                apiState = AllLandsApiState.UNREADABLE,
            ),
            sharedGastos = previewSharedGastos(rows = emptyList()),
            sharedIngresos = previewSharedIngresos(rows = emptyList()),
            onAction = {},
            onGastosAction = {},
            onIngresosAction = {},
        )
    }
}

@Preview(name = "Todos los terrenos — gastos de varios terrenos ilegibles", widthDp = 400)
@Composable
private fun AllLandsDetailSharedUnreadablePreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsDetailScreen(
            state = previewDetail(),
            sharedGastos = previewSharedGastos(rows = emptyList(), apiState = GastosApiState.UNREADABLE),
            sharedIngresos = previewSharedIngresos(rows = emptyList(), apiState = IngresosApiState.UNREADABLE),
            onAction = {},
            onGastosAction = {},
            onIngresosAction = {},
        )
    }
}

@Preview(name = "Todos los terrenos — desglose, texto grande", widthDp = 360, fontScale = 2f)
@Composable
private fun AllLandsDetailLargeTextPreview() {
    ManijeroTheme(darkTheme = false) {
        AllLandsDetailScreen(
            state = previewDetail(),
            sharedGastos = previewSharedGastos(rows = emptyList()),
            sharedIngresos = previewSharedIngresos(rows = emptyList()),
            onAction = {},
            onGastosAction = {},
            onIngresosAction = {},
        )
    }
}

@Preview(name = "Todos los terrenos — desglose oscuro", widthDp = 400)
@Composable
private fun AllLandsDetailDarkPreview() {
    ManijeroTheme(darkTheme = true) {
        AllLandsDetailScreen(
            state = previewDetail(),
            sharedGastos = previewSharedGastos(),
            sharedIngresos = previewSharedIngresos(),
            onAction = {},
            onGastosAction = {},
            onIngresosAction = {},
        )
    }
}
