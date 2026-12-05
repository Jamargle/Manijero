# Compare a campaña with the previous one, up to the same date or whole

## Source metadata

- `id`: `cuaderno_campaign_comparison` · `area`: `cuaderno` · `depends_on`: `cuaderno_category_charts`, `cuaderno_campaign` (both accepted) · `status` at planning: `not_started`
- User-visible behavior: on a land's `Resumen` and the `Cuaderno de todos tus terrenos` detail, a `Comparar con <label>` selector compares the viewed campaña with the one before it: `Hasta la misma fecha` (default while the campaña is `En curso`), `Campaña entera`, or `No comparar`. The figures and every chart then show the earlier amounts beside the current ones. When the earlier campaña has no gasto or ingreso for that scope, nothing about the comparison appears.
- Verification: focused shared tests for picking the earlier campaña, the same-date cut-off (29 February, edited campaña dates), omission when the earlier side is empty, the comparison row model and the difference sentence; interaction tests; screenshot captures with a comparison on both hosts, including 360 dp at 2× text; both host compiles. Commands are in Focused verification.
- Notes — source: the owner-approved brief [`docs/design/direction-b/cuaderno_campaign_comparison.brief.md`](../design/direction-b/cuaderno_campaign_comparison.brief.md). Owner decisions 2026-12-01: compare with the immediately previous campaña; default to the same point in time while the campaña runs and let the person choose; omit everything when there is no earlier data; campaña dates stay configurable in `Ajustes` → `Campañas` (already true). Visual rules: [DESIGN.md](../../DESIGN.md) "Direction B" → Campaign comparison. **No owner walkthrough: validator accept is final.**
- Charts, totals, scopes and `Sin datos` are [`cuaderno_category_charts`](cuaderno_category_charts.md)'s; campaña states, labels and the selector are [`cuaderno_campaign`](cuaderno_campaign.md)'s.

## Goal

Answer "am I doing better or worse than last year?" honestly, without comparing two months of this campaña with twelve months of the last one.

## Non-goals

- No comparison with any campaña other than the immediately earlier one; no multi-year trend.
- No percentages, forecasts, or good/bad colouring; amounts and one plain sentence only.
- No stored preference: the comparison choice is screen state, like the campaña choice.
- No change to campaña storage, date editing, records, store format, backup, `CuadernoTotals.kt` or the current campaña's figures.
- No comparison on the `Mis terrenos` all-lands card, the Cuaderno home card, or record screens.
- No chart library, Gradle change, new dependency, network, telemetry or clock read in `commonMain`.

## Job story

When I look at how this campaña is going, I want to see what I had spent and earned at the same point last campaña, so I can tell whether I am doing better or worse without being misled by a half-finished year.

## Acceptance Scenarios

### 1. Which campaña is "the previous one", and when nothing shows

Given the viewed campaña `2026/2027` · Then the earlier one is the stored campaña labelled `2025/2026`, whatever its dates · Given no such campaña is stored, or it has no gasto and no ingreso in this screen's scope (entregas do not count), or no campaña is viewed, or the store is unreadable · Then the selector, legend, second bars, `antes` amounts and difference sentence are all absent and the screen is exactly `cuaderno_category_charts`'s.

### 2. Same date by default while a campaña runs

Given the viewed campaña is `En curso` · Then the selector reads `Comparar con 2025/2026` with `Hasta la misma fecha` chosen, its supporting line reads `Cuenta los apuntes hasta el 29/11/2025.` for today 29/11/2026, and the earlier amounts count only that campaña's records dated on or before the cut-off: today's day and month one year back (29 February maps to 28 February), but never later than the earlier campaña's own end date · And records are matched to the earlier campaña by the campaña they belong to, as everywhere else, so edited dates change only the cut-off clamp · Given the earlier campaña has records in scope but none on or before the cut-off · Then the comparison still shows, every earlier amount reads `Sin datos`, no second bar is drawn and no difference sentence appears.

### 3. Whole campaña and no comparison

Given `Campaña entera` · Then the earlier amounts count every record of that campaña and the selector has no supporting line · Given `No comparar` · Then only the selector remains; legend, `antes` text, second bars and sentence are gone · Given the viewed campaña is `Terminada` or `Todavía no ha empezado` · Then only `Campaña entera` and `No comparar` are offered and `Campaña entera` is chosen · Given the person changes the viewed campaña or leaves the screen · Then the comparison choice returns to that campaña's default; nothing is stored.

### 4. How a comparison reads

Given a comparison · Then each figure line gains its earlier amount (`Gastos: 900,00 € · antes 700,00 €`; `· antes Sin datos` when that earlier side is absent) · And above the three chart cards one legend names both campañas: `2026/2027 (barra gruesa)` and `2025/2026 (barra fina)` · And each chart row keeps its label and current amount, then the current `primary` bar, then directly below it a thinner `outline` bar for the earlier amount, then the line `antes 700,00 €`; the whole row is one screen-reader node (label, amount, `antes …`) and both bars are decorative · And when both estimates exist, under the estimate note one line reads `500,00 € más que en 2025/2026 a estas alturas` (`menos que`; `Lo mismo que en 2025/2026 a estas alturas` when equal; `… en toda la campaña 2025/2026` for `Campaña entera`), led by an up or down arrow icon with no description (no arrow when equal), in `onSurface` with no success or danger colour · And a side or category present on only one campaña shows `Sin datos` for the other and draws no bar for it; no text ever reads `0 €`.

### 5. Rows, order and scale with a comparison

Given a comparison · Then a chart lists every side or category with a record in either campaña: rows with a current amount first in the existing order, then rows present only earlier, largest earlier amount first · And the top-five rule counts those rows: `Otras categorías (N)` folds the rest of both campañas, with N the number of folded categories and each side summed over them (`Sin datos` when that side has none) · And both bars of a chart scale against the single largest amount, current or earlier, shown in that chart.

### 6. Scope follows the screen

Given a land's `Resumen` · Then the earlier amounts are that land's records only, without general gastos · Given the all-lands detail · Then they include every land (removed and unknown included) plus general gastos · And in each case the earlier chart rows add up exactly to the earlier figures of the same screen.

### 7. Large text and narrow screens

Given 360 dp at 2× text · Then figure lines and the difference sentence wrap by word, `antes` amounts are never ellipsized, the selector keeps a 48 dp target, and nothing overlaps the campaña selector or the figures card.

## Technical approach

- **Pure comparison model.** New `cuaderno/CampaignComparison.kt`: `enum class ComparisonMode { SAME_DATE, WHOLE, OFF }`; `previousCampaign(campaigns, viewed)` (label with `firstYear - 1` via `CampaignLabel`); `offeredModes(viewed, today)` and `defaultMode(viewed, today)` from `campaignState`; `sameDateCutoff(earlier, today)` = min(day-and-month one year back with 29/2 → 28/2, `earlier.end`); `data class CampaignComparison(earlierLabel, mode, offered, cutoff: CuadernoDate?, totals: CuadernoTotals, categories: CategoryTotals)` (totals/categories empty when `OFF`); `landComparison(snapshot, viewed, landId, today, requested: ComparisonMode?)` and `campaignComparison(snapshot, viewed, today, requested)` return `null` when scenario 1 omits it. The cut-off is applied by filtering a copy of the snapshot's gastos and ingresos by `date <= cutoff`, then calling the unchanged `landTotals`/`campaignTotals`/`landCategoryTotals`/`campaignCategoryTotals`, so sums match by construction. `estimateDifference(current, earlier): Long?` is `null` unless both `rentabilidadCents` exist.
- **State and controllers.** `ProfitabilityState` and `AllLandsState` gain `comparisonMode: ComparisonMode? = null` (the person's choice; `null` = default) and `comparison: CampaignComparison? = null`. Both controllers fill `comparison` in the same read as the totals, clear both on unreadable, and handle new `SelectComparison(mode)` actions by re-reading; `SelectCampaign` resets `comparisonMode` to `null`. `AllLandsCardState` is unchanged.
- **Chart model.** `cuaderno/CuadernoChart.kt`: `ChartRow(label, cents: Long?, fraction: Float?, earlier: EarlierAmount? = null)` with `EarlierAmount(cents: Long?, fraction: Float?)`; `moneyChart(totals, earlier: CuadernoTotals? = null)` and `categoryChart(totals, expanded, earlier: List<CategoryTotal>? = null)` build the union rows of scenario 5; the one private scaling function takes the max over both series. Without `earlier`, output is unchanged (cents and fraction never null).
- **Bar row.** `design/ManijeroBarRow.kt`: `fraction: Float?` (null draws no bar) and defaulted `earlier: BarComparison? = null`, a design-layer `BarComparison(value: String, fraction: Float?)`; when given, a 6 dp `outline` bar with the same 4 dp data end sits directly under the 12 dp bar, then `value` in `bodyMedium`/`onSurfaceVariant`, one line, no ellipsis, inside the same merged node. Still no copy and no domain type; previews and one gallery entry gain a comparison row.
- **UI.** New `cuaderno/ui/CampaignComparisonViews.kt`: `ComparisonSelector` (a `ManijeroDropdownField`, the `CampaignSelector` style), `ComparisonLegend` (two decorative swatches plus text, one merged node), `EstimateDifferenceLine` (`ManijeroIcon(..., contentDescription = null)` + text). `ResumenScreen` and `AllLandsDetailScreen` place the selector directly under `CampaignSelector`, pass the comparison into their figures (`AllLandsDetailScreen`'s shared `CuadernoTotalsFigures` gets a defaulted parameter so `AllLandsCard` is unchanged) and into `CuadernoCharts(…, comparison = null)`, which draws the legend first and passes earlier values to the chart model.
- **Icons.** Two new outline glyphs `ic_arrow_up` and `ic_arrow_down` under `composeResources/drawable/`, following DESIGN "Icon set" and "Asset and tint policy" (original path data), added to `BrandVectorBoard`.
- **Contrast.** `outline` on `surfaceContainerLowest` ≥ 3:1 is asserted in light; add the dark assertion in `ManijeroColorsTest`.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CampaignComparison.kt` — create.
- `cuaderno/{CuadernoChart.kt,ProfitabilityState.kt,ProfitabilityController.kt,AllLandsState.kt,AllLandsController.kt}` — modify.
- `design/ManijeroBarRow.kt` — modify; `cuaderno/ui/CampaignComparisonViews.kt` — create; `cuaderno/ui/{CuadernoCharts.kt,ResumenScreen.kt,AllLandsDetailScreen.kt}` — modify (placement and previews with a comparison).
- `composeResources/drawable/{ic_arrow_up.xml,ic_arrow_down.xml}` — create; `composeResources/values/strings.xml` — the copy-table keys only.
- Tests: `commonTest/.../cuaderno/CampaignComparisonTest.kt` (create), `{CuadernoChartTest,ProfitabilityControllerTest,AllLandsControllerTest}.kt`, `theme/ManijeroColorsTest.kt`, `design/{ComponentGallery,BrandVectorBoard}.kt`, `screenshots/{Resumen,AllLands}ScreenshotFixtures.kt` (extend); `jvmTest/.../cuaderno/CampaignComparisonInteractionTest.kt` (create), `{CuadernoChartsInteractionTest,ResumenScreenInteractionTest,AllLandsScreenInteractionTest}.kt`, `screenshots/{Resumen,AllLands}ScreenshotsTest.kt` (extend); `androidHostTest/.../screenshots/{Resumen,AllLands}AndroidScreenshotsTest.kt` (extend); goldens as named in the appendix.
- Not expected: `CuadernoTotals.kt`, `CuadernoCategoryTotals.kt`, `CuadernoModel.kt`, `CuadernoCampaigns.kt`, `CampaignSelector.kt`, store, backup, repository, `App.kt`, navigation, record screens, `CuadernoHomeScreen.kt`, `LandListScreen.kt`, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. Rules: [DESIGN.md](../../DESIGN.md) "Direction B" Campaign comparison and Cuaderno charts, "Icon set", "Shared component layer", "Accessibility and validation". Earlier bars `outline` (4.49:1 light on `surfaceContainerLowest`), current bars `primary`; thickness and text carry the meaning, never colour alone. Previews: both screens comparing same-date and whole, earlier-only category, `No comparar`, dark, 360 dp at 2× text, wide.

## Durable documentation impact (required)

- `DESIGN.md`: update — Campaign comparison bullet records adoption, the cut-off supporting line, `antes Sin datos`, the equal wording, the legend text and the reset on campaña change; "Icon set" becomes eighteen glyphs with `ic_arrow_up`/`ic_arrow_down`; "Shared component layer" notes `ManijeroBarRow`'s comparison bar; dark non-text list gains `outline`/`surfaceContainerLowest`.
- `docs/constraints/cuaderno.md`: update — one MUST under "Cuaderno derived totals": the comparison MUST be derived on read from the previous-label campaña with the screen's own scope filters and cut-off, MUST NOT be stored, and MUST be omitted entirely when that campaña has no gasto or ingreso in scope.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — +4 captures per host and the re-recorded frames.
- `ARCHITECTURE.md`, `docs/domain-model.md`, `CONTEXT.md`, `AGENTS.md`, `CONSTRAINTS.md`, `docs/owner-guide/`, `docs/risks-and-open-questions.md`: not needed — no boundary, concept, glossary term, workflow, index row, owner command or new risk.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.theme.*'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.ResumenScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ComponentGalleryScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.BrandVectorBoardScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.ResumenAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ComponentGalleryAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.BrandVectorBoardAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim; `cuaderno_no_data` (`Sin datos`) is reused; amounts are `formatCents` output (the difference is its absolute value); labels are stored campaña labels; the date is `dayMonthYearText()`; `%1$s` of `cuaderno_compare_line` is the existing figure line)

| Key | Text |
|---|---|
| `cuaderno_compare_label` | Comparar con %1$s |
| `cuaderno_compare_same_date` · `cuaderno_compare_whole` · `cuaderno_compare_off` | Hasta la misma fecha · Campaña entera · No comparar |
| `cuaderno_compare_until` | Cuenta los apuntes hasta el %1$s. |
| `cuaderno_compare_line` | %1$s · antes %2$s |
| `cuaderno_compare_before` | antes %1$s |
| `cuaderno_compare_legend_current` · `cuaderno_compare_legend_earlier` | %1$s (barra gruesa) · %1$s (barra fina) |
| `cuaderno_compare_more_same_date` · `cuaderno_compare_less_same_date` · `cuaderno_compare_equal_same_date` | %1$s más que en %2$s a estas alturas · %1$s menos que en %2$s a estas alturas · Lo mismo que en %1$s a estas alturas |
| `cuaderno_compare_more_whole` · `cuaderno_compare_less_whole` · `cuaderno_compare_equal_whole` | %1$s más que en toda la campaña %2$s · %1$s menos que en toda la campaña %2$s · Lo mismo que en toda la campaña %1$s |

## Appendix

Research, plan, evidence and the validator checklist: [`docs/archive/specs/cuaderno_campaign_comparison.appendix.md`](../archive/specs/cuaderno_campaign_comparison.appendix.md).
