# Appendix: cuaderno_category_charts

Contract: [`cuaderno_category_charts.md`](cuaderno_category_charts.md). Planned 2026-12-01 from the owner-approved brief; no owner walkthrough, validator accept is final.

## Repository research

- `docs/design/direction-b/cuaderno_category_charts.brief.md` — behavior, owner decisions, seven scenarios; kept, refined only by the findings below.
- `docs/design/direction-b/cuaderno_campaign_comparison.brief.md` — the sibling adds a thinner `outline` bar under each row and `· antes` text; drives the defaulted extension points in `ChartRow` and `ManijeroBarRow`.
- `DESIGN.md` "Direction B" (l. 417+), "Shared component layer" (l. 219+), "Contrast contract" (l. 113+) — bar rules; component-layer rules (internal, no copy, preview-backed, gallery); `primary`/`surfaceContainerLowest` is not an asserted pair today.
- `cuaderno/CuadernoTotals.kt` — `landTotals` (land only, no general), `campaignTotals` (general included), `campaignBreakdown`; private `sumOrNull`. Category helpers mirror the two filters so sums match by construction.
- `cuaderno/CuadernoModel.kt` — `BUILT_IN_GASTO_CATEGORIES` (18, ordered), `BUILT_IN_INGRESO_CATEGORIES` (7, ordered), `GastoCategory(id, name)`, `Gasto.totalCents` (≥ 1), `Ingreso.amountCents` (≥ 1), `CuadernoSnapshot.categories`.
- `cuaderno/CuadernoStoreFormat.kt` — decode drops gastos with an unknown category and reads v1 ingresos as `venta_aceituna`; so a decoded snapshot never holds an unresolvable id (scenario 6 holds by the store).
- `cuaderno/GastosController.kt` `categoryLabel` (l. 437) and `ui/GastosScreen.kt` `GastoRow` (l. 233) — built-in first, then custom name, `Sin datos` when null; the chart follows the same rule.
- `cuaderno/ProfitabilityController.kt`, `ProfitabilityState.kt` — one guarded `snapshot()` per open/retry/choice; state gets `categories` from the same read.
- `cuaderno/AllLandsController.kt`, `AllLandsState.kt` — one guarded read feeds totals, breakdown, general; `cardState` projection feeds the Cuaderno home card. Answer to the brief's open point: the chart reuses this read; the projection stays unchanged.
- `cuaderno/ui/ResumenScreen.kt` — order: intro, selector, tonal figures card + estimate sentence, `resumen_general_note`, nudge callout; unreadable branch shows only the Danger callout.
- `cuaderno/ui/AllLandsDetailScreen.kt` — selector, tonal figures card, `AllLandsBreakdown` (`Por terreno`), general section; unreadable returns early.
- `design/ManijeroCard.kt` — `Outlined` paints `surfaceContainerLowest` with `outlineVariant` border; `design/ManijeroSectionHeader.kt` — `heading = true` gives a real heading.
- `cuaderno/CuadernoFormat.kt` — `formatCents` (internal, grouped, `€`).
- `commonTest/.../theme/ManijeroColorsTest.kt` — WCAG pair assertions; new pair goes here.
- `commonTest/.../design/ComponentGallery.kt` + `{jvmTest,androidHostTest}/.../ComponentGallery*ScreenshotsTest.kt` — every component appears; adding the bar row re-records gallery frames.
- `commonTest/.../screenshots/{Resumen,AllLands}ScreenshotFixtures.kt`, `jvmTest/.../{Resumen,AllLands}ScreenshotsTest.kt`, `androidHostTest/.../{Resumen,AllLands}AndroidScreenshotsTest.kt` — 900×1000 and 360×800 @2× today; charts fall below 800 dp, so new tall captures are needed.
- `jvmTest/.../cuaderno/{Resumen,AllLands}ScreenInteractionTest.kt` — assert exact texts such as `Sin datos`; chart `Sin datos` lines add matches.
- `docs/constraints/cuaderno.md` "Cuaderno derived totals" — home of the new MUST.
- Not inspected: `App.kt`, `AppNavigation.kt`, `CuadernoHomeScreen.kt` (no change expected; controllers already recompute on every read).

## Decisions taken from the repository (no owner input needed)

1. Expand in place (brief preference), toggling to `Ver menos categorías`; state is `remember(campaignId)`, never stored, no route.
2. `Gastos e ingresos` rows run largest first per DESIGN "Rows run largest first"; tie → `Gastos` first.
3. Resumen charts go after the nudge callout so `land_profitability`'s accepted reading order is untouched; all-lands charts sit between the figures card and `Por terreno` as the brief says.
4. Exactly six categories → top five plus `Otras categorías (1)`, as the brief's "more than five" rule reads.
5. Custom-name ties: `name.lowercase()` then `id`; unresolvable ids last by id, label `null`.
6. Bar 12 dp tall, 4 dp minimum width, no track; scale denominator includes the `Otras` row.

## Implementation plan

1. `CuadernoCategoryTotals.kt`: types, `landCategoryTotals`, `campaignCategoryTotals`, ordering comparator; KDoc the sum invariant.
2. `CuadernoChart.kt`: `ChartLabel`, `ChartRow`, `CategoryChart`, `moneyChart`, `categoryChart`, one private scaling function.
3. Add `categories` to `ProfitabilityState`/`AllLandsState`; fill in both controllers' read, clear on unreadable.
4. `design/ManijeroBarRow.kt` with previews; add one populated and one long-label row to `ComponentGallery.kt`.
5. `cuaderno/ui/CuadernoCharts.kt`: three cards, rows via `ManijeroBarRow`, label copy mapping from `ChartLabel`, `Sin datos`, expand button.
6. Wire into `ResumenScreen` (last) and `AllLandsDetailScreen` (before breakdown); extend previews with category data that sums to the figures.
7. Strings: the seven copy-table keys.
8. Tests (below), then fixtures and goldens; record only the frames named below.
9. Durable docs per the contract; feature evidence in this file.

## Verification plan

- `CuadernoCategoryTotalsTest`: land filter excludes general/other land/other campaña; campaign includes general and removed/unknown lands; Σ gastos/ingresos equal `landTotals`/`campaignTotals` and empty ↔ `null`; built-in-order tie; custom by name with rename; custom vs built-in tie; a `cuaderno-store-v1` value decoded by `CuadernoStoreFormat` counts under `venta_aceituna`; product lines and jornales count in the gasto's category.
- `CuadernoChartTest`: money chart both/one/none sides and tie order; ≤ 5 categories no `Others`, not expandable; 6 and 8 categories → five + `Others(1/3)` with correct sum; expanded → all rows, no `Others`; fractions in (0, 1], largest = 1, `Others` larger than the top row scales correctly; no row with 0 cents.
- `ProfitabilityControllerTest`/`AllLandsControllerTest`: categories filled per scope on open and on campaña change; reset on unreadable; card projection unchanged.
- `ManijeroColorsTest`: `primary` on `surfaceContainerLowest` ≥ 3:1, light and dark, with computed ratios.
- `CuadernoChartsInteractionTest` (jvmTest): heading order and `heading()` semantics; row merged text label + amount; bar node has no semantics; expand/collapse toggles text and rows; collapse on `resetKey` change; `Sin datos` per empty chart; no node text `0 €`/`0,00 €`; 2× text amount not ellipsized.
- `ResumenScreenInteractionTest`/`AllLandsScreenInteractionTest`: chart headings after the callout / before `Por terreno`; unreadable shows no chart heading; adjust existing single-node `Sin datos` lookups to stay exact.
- Screenshots: new `resumen_charts_light` (900 wide, tall), `resumen_charts_large_text` (360, 2×, tall), `all_lands_charts_light`, `all_lands_charts_large_text`, on both hosts (Android tall frames via `@Config` qualifiers); fixtures with 7 gasto categories (one custom) and 2 ingreso categories summing exactly to the figures (Resumen: 300 + 200 + 150 + 100 + 80 custom + 40 + 30 = 900,00 €; 1 200 + 250 = 1 450,00 €); all-lands fixture includes a general gasto category. Re-record `resumen_*`, `all_lands_detail_*` and gallery frames only if their pixels move; every other golden stays byte-identical.
- No persistent E2E command exists for these screens; shared interaction and screenshot tests are the coverage.

## Evidence to capture

- Each focused-verification command with a one-line result.
- List of golden files added and re-recorded, per host, with the reason each moved.
- The two computed contrast ratios.
- A note that `App.kt`, navigation, store, and `CuadernoTotals.kt` are untouched (`git diff --stat`).

## Feature evidence

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.theme.*'` — passed (new: CuadernoCategoryTotalsTest, CuadernoChartTest, CuadernoChartsInteractionTest, controller, screen and colour cases).
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — passed.
- `./gradlew :shared:verifyDesktopScreenshots` (Resumen, AllLands, ComponentGallery tests) — passed after recording.
- `./gradlew :shared:verifyAndroidScreenshots` (same three classes) — passed after recording.
- `./scripts/init.sh --fast` — passed (10 offline checks, 3654 backend tests).
- Contrast: `primary` on `surfaceContainerLowest` 10.68 light, 7.24 dark (asserted in `ManijeroColorsTest`).
- Goldens added per host: `resumen_charts_light`, `resumen_charts_large_text`, `all_lands_charts_light`, `all_lands_charts_large_text` (new tall frames). Re-recorded per host: `resumen_light`, `all_lands_detail_light`, `all_lands_detail_large_text` (charts now under the figures), four `component_gallery_*` (new bar-row entry). `resumen_large_text` unchanged. Totals 66 Desktop / 58 Android; every frame opened after recording.
- Untouched: `App.kt`, navigation, store, repository, `CuadernoTotals.kt`, Gradle. `--verify` not run (spec requires only the focused block and `--fast`).

## Validator checklist

- [ ] Three charts, headings, order and placement on both screens match scenario 1; none when unreadable.
- [ ] Row text is label + `formatCents` amount; bar decorative, leading-edge, 4 dp rounded end, scaled to the largest shown row.
- [ ] Top five + `Otras categorías (N)` + expand/collapse in place; ties as specified; collapses on campaña change.
- [ ] Absent side or category never shown, `Sin datos` per empty chart, no `0 €` anywhere.
- [ ] Rows sum to the same screen's figures: land without general gastos, all lands with them (tests prove it).
- [ ] Custom names and v1 ingresos resolve as scenario 6.
- [ ] 360 dp 2× captures: labels wrap, amounts whole, 48 dp button.
- [ ] `ManijeroBarRow` is internal, owns no copy or domain type, has previews and a gallery entry; no new dependency or Gradle change.
- [ ] Copy matches the table verbatim; no other string changed.
- [ ] Durable docs updated as listed; goldens changed only where stated.
- [ ] Focused verification passes as published.
