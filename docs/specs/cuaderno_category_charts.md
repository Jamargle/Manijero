# Show gastos and ingresos as bar charts by category in Resumen and the all-lands detail

## Source metadata

- `id`: `cuaderno_category_charts` · `area`: `cuaderno` · `depends_on`: `land_profitability`, `all_lands_summary`, `cuaderno_income_categories` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: the read-only `Resumen` of a land and the `Cuaderno de todos tus terrenos` detail gain three bar charts under their figures card: `Gastos e ingresos`, `Gastos por categoría` and `Ingresos por categoría`, for the campaña already chosen in the shared selector.
- Verification: focused shared tests for the per-category totals and the chart row model (ordering, top five plus `Otras categorías (N)`, absent sides, scaling), chart interaction tests, screenshot captures of both screens on both hosts including 360 dp at 2× text, and both host compiles; commands are in Focused verification.
- Notes — source: the owner-approved brief [`docs/design/direction-b/cuaderno_category_charts.brief.md`](../design/direction-b/cuaderno_category_charts.brief.md). Owner decisions 2026-12-01 (design direction B): horizontal bar lists, never pies; income and expenses per category, per land and for all lands; general gastos count only on the all-lands detail (unchanged rule); categories are the built-in lists plus the person's own gasto categories. Visual rules: [DESIGN.md](../../DESIGN.md) "Direction B: conversation first, Cuaderno charts". **No owner walkthrough: validator accept is final.**
- Store, units, categories and totals are unchanged: [`cuaderno_local_store`](cuaderno_local_store.md), [`cuaderno_income_categories`](cuaderno_income_categories.md). Figures card, selector, `Sin datos` and estimate wording are [`land_profitability`](land_profitability.md)'s and [`all_lands_summary`](all_lands_summary.md)'s.

## Goal

Let a grower see at a glance where the money of a campaña went and where it came from, for one land or for all of them, without reading a list of records.

## Non-goals

- No comparison with another campaña ([`cuaderno_campaign_comparison`](../design/direction-b/cuaderno_campaign_comparison.brief.md)); this feature only leaves the row model and bar row open for its second bar.
- No kilos, litres or rentabilidad bar; the `Resumen` stays money only.
- No pie, donut, line chart, chart library, Gradle change or new dependency.
- No change to how records are entered, stored, exported or totalled; no new category, store field, repository method or route.
- No chart on `Gastos`, `Aceituna entregada`, `Dinero recibido`, the Cuaderno home card or `Mis terrenos`.
- No persisted expand state; no clock read in `commonMain`; no network, telemetry or chat change.

## Job story

When I check how a campaña is going on one of my lands, or on all of them, I want to see which kinds of expense and income weigh most, so I can decide where to save or what to ask my cooperative.

## Acceptance Scenarios

### 1. Three charts in a fixed place and order

Given a readable cuaderno · When the `Resumen` renders · Then after its existing content (figures card, estimate sentence, general-gastos line, nudge callout) come three outlined cards `Gastos e ingresos`, `Gastos por categoría`, `Ingresos por categoría`, each title a real heading · Given the all-lands detail · Then the same three cards sit directly under the figures card and before `Por terreno` · Given the cuaderno cannot be read · Then neither screen shows any chart.

### 2. Each row reads as text first

Given any chart row · Then it shows the label and the amount in `formatCents` form as text, with one bar under them; the bar width is the row's share of the largest row shown in that chart, starts at the leading edge, has a 4 dp rounded data end, is at least 4 dp wide, and has no semantics · And a screen reader announces the row as one node: label then amount.

### 3. Largest first, top five plus the rest

Given `Gastos e ingresos` · Then its rows are `Gastos` and `Ingresos`, largest first (`Gastos` first on a tie) · Given a category chart with more than five categories with records · Then it shows the five largest, largest first, then `Otras categorías (N)` summing the other N, then a `Ver todas las categorías` button · When it is pressed · Then the full list replaces those rows in place, the `Otras` row disappears, bars rescale to the largest shown row, and the button reads `Ver menos categorías` and collapses again · And ties keep the built-in list order, then custom gasto categories by name · Given five or fewer categories · Then no `Otras` row and no button. Changing the campaña or leaving the screen collapses the list.

### 4. Absent stays absent

Given a side with no records (no ingresos, for example) · Then `Gastos e ingresos` shows only the side that exists and that side's category chart shows `Sin datos` under its heading · Given no records at all, or no stored campaña · Then all three charts show `Sin datos` · And no row ever reads `0 €` or `0,00 €`, and a category with no record of the campaña never appears.

### 5. Scope follows the screen

Given a land's `Resumen` · Then only that land's records of the campaña count, general gastos and other lands stay out, the standing general-gastos line stays, and each chart's rows add up exactly to the figures card's `Gastos`/`Ingresos` · Given the all-lands detail · Then every land's records (removed and unknown lands included) plus general gastos count, and the rows add up exactly to its three-figure card.

### 6. Category names

Given a gasto in a custom category · Then its row shows the person's current name for it (after a rename, the new name) · Given an ingreso stored before income categories existed or restored from a `version: 2` backup · Then it counts under `Venta de aceituna`, as the store already reads it.

### 7. Large text and narrow screens

Given 360 dp at 2× text · Then labels wrap by word instead of clipping, an amount that does not fit beside its label moves under it whole (never ellipsized), the button keeps a 48 dp target, and the charts never cover the selector or the figures card.

## Technical approach

- **Per-category totals are derived beside the existing totals.** New `cuaderno/CuadernoCategoryTotals.kt`: `CategoryTotal(categoryId, label: String?, cents)` and `CategoryTotals(gastos, ingresos)` (each list ordered by the rule of scenario 3, empty when the side is absent), with `landCategoryTotals(snapshot, campaignId, landId)` (same filter as `landTotals`) and `campaignCategoryTotals(snapshot, campaignId)` (same filter as `campaignTotals`). Labels resolve built-in gasto/ingreso constants first, then `snapshot.categories` names; an id that resolves to neither (the store decoder already drops such records) keeps `label = null`, sorts last by id, and renders `Sin datos`, exactly as `GastoRow` does. `CuadernoTotals.kt` and its helpers are unchanged.
- **One read, no new controller.** `ProfitabilityState` and `AllLandsState` gain `categories: CategoryTotals = CategoryTotals()`; `ProfitabilityController.refresh()` and `AllLandsController.read()` fill it from the snapshot they already read, reset it on an unreadable read, and write nothing. `AllLandsCardState` is unchanged, so the Cuaderno home card does not move.
- **A pure chart row model.** New `cuaderno/CuadernoChart.kt`: `ChartLabel` (`Gastos`, `Ingresos`, `Category(label: String?)`, `Others(count)`), `ChartRow(label, cents, fraction: Float)`, `CategoryChart(rows, expandable)`, `moneyChart(totals: CuadernoTotals)`, `categoryChart(totals: List<CategoryTotal>, expanded: Boolean)`, `TOP_CATEGORY_ROWS = 5`. `fraction = cents / max(cents of the rows shown)` is computed in one private function. The comparison feature will add `earlierCents`/`earlierFraction` defaults to `ChartRow` and widen that one scaling function; nothing here assumes a single series beyond it.
- **One shared bar row.** New `design/ManijeroBarRow.kt`: `internal fun ManijeroBarRow(label: String, value: String, fraction: Float, modifier)` — no copy, no domain type. A merged-semantics column: label (`bodyLarge`, `onSurface`, wraps) and value (`titleMedium`, `onSurface`, one line, no ellipsis) in a `FlowRow` (value at the end when it fits, otherwise under the label), then a 12 dp `primary` bar, `fraction` of the width with a 4 dp minimum, `RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)` (RTL-mirrored by start/end), `clearAndSetSemantics {}`. Comparison later adds an optional thinner second bar below as a defaulted parameter. Previews (light, dark, 360 dp at 2×) and one gallery entry.
- **One chart section for both screens.** New `cuaderno/ui/CuadernoCharts.kt`: `CuadernoCharts(totals: CuadernoTotals, categories: CategoryTotals, resetKey: Any?)` renders three `ManijeroCard(Outlined)` with `ManijeroSectionHeader(heading = true)`, the rows, `Sin datos` (`cuaderno_no_data`) for an empty chart, and the expand `TextButton`. Each category chart's expanded flag is `remember(resetKey) { mutableStateOf(false) }` with `resetKey` = the viewed campaña id, so it is never stored. `ResumenScreen` calls it last; `AllLandsDetailScreen` calls it between the figures card and `AllLandsBreakdown`.
- **Contrast.** Bars are decorative, yet `primary` on `surfaceContainerLowest` gains an asserted ≥ 3:1 pair in both themes in `ManijeroColorsTest`.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{CuadernoCategoryTotals.kt,CuadernoChart.kt}` — create: pure totals and row model.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{ProfitabilityState.kt,ProfitabilityController.kt,AllLandsState.kt,AllLandsController.kt}` — modify: the `categories` field and its fill.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/design/ManijeroBarRow.kt` — create; `cuaderno/ui/CuadernoCharts.kt` — create.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/{ResumenScreen.kt,AllLandsDetailScreen.kt}` — modify: placement and previews with categories.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the copy-table keys only.
- Tests: `commonTest/.../cuaderno/{CuadernoCategoryTotalsTest,CuadernoChartTest}.kt` (create), `{ProfitabilityControllerTest,AllLandsControllerTest}.kt`, `theme/ManijeroColorsTest.kt`, `design/ComponentGallery.kt`, `screenshots/{Resumen,AllLands}ScreenshotFixtures.kt` (extend); `jvmTest/.../cuaderno/CuadernoChartsInteractionTest.kt` (create), `{Resumen,AllLands}ScreenInteractionTest.kt` and `screenshots/{Resumen,AllLands}ScreenshotsTest.kt` (extend); `androidHostTest/.../screenshots/{Resumen,AllLands}AndroidScreenshotsTest.kt` (extend); goldens under `shared/src/*/screenshots/` as named in the appendix.
- Not expected: `CuadernoTotals.kt`, `CuadernoModel.kt`, store format, backup, repository, `App.kt`, `AppNavigation.kt`, record screens, `CampaignSelector.kt`, `CuadernoHomeScreen.kt`, `LandListScreen.kt`, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. Rules: [DESIGN.md](../../DESIGN.md) "Direction B" Cuaderno charts, "Shared component layer", "Accessibility and validation". Components: `ManijeroCard(Outlined)`, `ManijeroSectionHeader(heading = true)`, the new `ManijeroBarRow`, `TextButton` (48 dp). Bars `primary` on `surfaceContainerLowest`; meaning always in text, never colour alone. Previews: both screens with charts (both sides, only gastos, nothing, more than five categories collapsed and expanded), dark, 360 dp at 2× text, wide.

## Durable documentation impact (required)

- `DESIGN.md`: update — "Shared component layer" lists `ManijeroBarRow` (one line); the Direction B charts bullet records `Ver menos categorías`, the Resumen placement after the nudge, and adoption by this feature; the contrast lists gain `primary`/`surfaceContainerLowest` in both themes.
- `docs/constraints/cuaderno.md`: update — one MUST under "Cuaderno derived totals": per-category chart rows MUST be derived on read and MUST add up to the figures of the same screen (land: no general gastos; all lands: with them); an absent side or category MUST NOT appear as a `0 €` row.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — +4 captures per host and the re-recorded frames.
- `ARCHITECTURE.md`, `docs/domain-model.md`, `CONTEXT.md`, `AGENTS.md`, `CONSTRAINTS.md`, `docs/owner-guide/`, `docs/risks-and-open-questions.md`: not needed — no boundary, concept, glossary term, workflow, index row, owner command or new risk.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.theme.*'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.ResumenScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ComponentGalleryScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.ResumenAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ComponentGalleryAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim; `cuaderno_no_data` (`Sin datos`) is reused; amounts are `formatCents` output; `%1$d` is the count of categories folded into the row, always at least 1; category labels are the existing code constants or the person's names)

| Key | Text |
|---|---|
| `cuaderno_chart_money_title` · `cuaderno_chart_gastos_title` · `cuaderno_chart_ingresos_title` | Gastos e ingresos · Gastos por categoría · Ingresos por categoría |
| `cuaderno_chart_row_gastos` · `cuaderno_chart_row_ingresos` | Gastos · Ingresos |
| `cuaderno_chart_others` | Otras categorías (%1$d) |
| `cuaderno_chart_show_all` · `cuaderno_chart_show_less` | Ver todas las categorías · Ver menos categorías |

## Appendix

Research, plan, evidence and the validator checklist: [`docs/archive/specs/cuaderno_category_charts.appendix.md`](../archive/specs/cuaderno_category_charts.appendix.md).
