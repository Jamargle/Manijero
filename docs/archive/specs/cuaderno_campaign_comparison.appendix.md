# Appendix: cuaderno_campaign_comparison

Contract: [`cuaderno_campaign_comparison.md`](cuaderno_campaign_comparison.md). Planned 2026-12-01 from the owner-approved brief; no owner walkthrough, validator accept is final.

## Repository research

- `docs/design/direction-b/cuaderno_campaign_comparison.brief.md` — behavior, owner decisions, five scenarios; kept, refined only by the findings and decisions below.
- `DESIGN.md` "Direction B" Campaign comparison (l. 458+) — selector, legend, thinner `outline` bar, `· antes`, arrow sentence, omission; "Icon set" (l. 183+) — sixteen glyphs, a new one is added by its feature; "Contrast contract" — `outline`/`surfaceContainerLowest` 4.49 light only.
- `cuaderno/CuadernoDate.kt` — `CuadernoDate` (comparable, refuses 29/2 in non-leap years, so the cut-off must clamp), `CampaignLabel(firstYear)`, `parse`, `text`.
- `cuaderno/CuadernoModel.kt` — `Campaña(id, label, start, end)` with label validated; `CuadernoSnapshot` is a data class (copyable for the date filter); `Gasto.date`, `Ingreso.date`.
- `cuaderno/CuadernoCampaigns.kt` — `campaignState(campaign, today)` gives RUNNING / ENDED / UPCOMING; `selectorChoice`.
- `cuaderno/CuadernoTotals.kt` — `landTotals` (no general), `campaignTotals` (general included); filter by `campaignId` only, so a filtered snapshot reuses them unchanged.
- `cuaderno/CuadernoCategoryTotals.kt` — `landCategoryTotals`, `campaignCategoryTotals`, private comparator; each side already sorted, so union rows need no comparator access.
- `cuaderno/CuadernoChart.kt` — `ChartRow(label, cents: Long, fraction)`, `moneyChart`, `categoryChart`, private `scaled`; built to take a second series.
- `cuaderno/{ProfitabilityController,ProfitabilityState,AllLandsController,AllLandsState}.kt` — one guarded read per open/retry/choice; `today` from `CuadernoClock` already in state; `AllLandsCardState` projection feeds `Mis terrenos`.
- `cuaderno/ui/ResumenScreen.kt` — `ProfitabilityCard` (merged figure lines + estimate note); `CuadernoCharts` last.
- `cuaderno/ui/AllLandsDetailScreen.kt` — private `CuadernoTotalsFigures` shared by `AllLandsCard` and the detail; the card must not change, hence a defaulted parameter.
- `cuaderno/ui/CuadernoCharts.kt`, `design/ManijeroBarRow.kt` — chart cards and the bar row (12 dp `primary`, 4 dp min, merged text, `clearAndSetSemantics` bar).
- `cuaderno/ui/CampaignSelector.kt`, `design/ManijeroFields.kt` `ManijeroDropdownField(label, options, selected, onSelect, supportingText)` — the outlined dropdown to reuse.
- `design/ManijeroIcon.kt` — `ManijeroIcon(resource, contentDescription, size, tint)`; `composeResources/drawable/ic_*.xml` — 16 glyphs, no arrows; `commonTest/.../design/BrandVectorBoard.kt` lists them (board goldens re-record).
- `commonTest/.../theme/ManijeroColorsTest.kt` l. 262 — light `outline`/`surfaceContainerLowest` asserted; no dark pair.
- `commonTest/.../screenshots/{Resumen,AllLands}ScreenshotFixtures.kt` — one campaña `2026/2027` only, so existing captures get no comparison and stay byte-identical.
- `docs/constraints/cuaderno.md` "Cuaderno derived totals" — home of the new MUST.
- Not inspected: `App.kt`, `AppNavigation.kt`, `CuadernoHomeScreen.kt`, `LandListScreen.kt` (no change expected).

## Decisions taken from the repository (no owner input needed)

1. "Previous" = stored campaña labelled one year earlier, never "the one before by dates"; a gap means no comparison (brief scenario 1).
2. Omission tests gastos and ingresos of the earlier campaña in scope, ignoring the cut-off; a same-date cut that leaves nothing shows `antes Sin datos` instead of hiding the selector, so `Campaña entera` stays reachable.
3. Cut-off clamps to `earlier.end` (brief); records outside the earlier campaña's dates still count when ≤ cut-off, because records belong to a campaña by id.
4. The current campaña's figures never get a cut-off; only the earlier side is cut.
5. Difference = current `rentabilidadCents` − earlier, absolute value in text; equal → `Lo mismo…` with no arrow.
6. One legend above the three cards; the thickness words make it readable without colour.
7. The comparison choice resets to the default on campaña change (an ended campaña cannot keep `Hasta la misma fecha`).
8. Earlier bar 6 dp, same 4 dp data end and 4 dp minimum; no bar for a `null` side on either series.
9. Arrows are two new glyphs rather than a rotated one, so each is reviewable on the board.

## Implementation plan

1. `CampaignComparison.kt`: mode enum, `previousCampaign`, `offeredModes`, `defaultMode`, `sameDateCutoff`, snapshot cut helper, `landComparison`, `campaignComparison`, `estimateDifference`; KDoc the sum invariant.
2. `CuadernoChart.kt`: nullable `cents`/`fraction`, `EarlierAmount`, union rows and shared scale in `moneyChart`/`categoryChart`; keep the single-series output identical.
3. States and controllers: `comparisonMode`, `comparison`, `SelectComparison` actions, reset on `SelectCampaign`, clear on unreadable.
4. `ManijeroBarRow`: nullable fraction, `BarComparison`; previews; one comparison entry in `ComponentGallery.kt`.
5. `ic_arrow_up.xml`, `ic_arrow_down.xml` (24×24, 2 dp stroke, original paths); add to `BrandVectorBoard.kt`.
6. `CampaignComparisonViews.kt`: selector, legend, difference line.
7. Wire into `ResumenScreen`, `AllLandsDetailScreen` (defaulted param on `CuadernoTotalsFigures`) and `CuadernoCharts`; previews per the contract.
8. Strings: the copy-table keys.
9. Tests, then fixtures and goldens; record only the frames named below.
10. Durable docs per the contract; evidence in this file.

## Verification plan

- `CampaignComparisonTest`: previous by label (present, gap → null, adjusted dates still matched); offered/default per RUNNING/ENDED/UPCOMING; cut-off for 29/11/2026 → 29/11/2025, 29/2/2028 → 28/2/2027, clamp to an edited earlier end; omission: no earlier campaña, entregas only, land with only other-land or general earlier gastos (land → null, all lands → present); same-date leaving nothing → present with null sides; record dated before the earlier start counted; earlier sums equal `landTotals`/`campaignTotals` of the cut snapshot and category sides sum to them; `OFF` → empty totals; `estimateDifference` positive, negative, zero, negative estimates, null when either side lacks an estimate.
- `CuadernoChartTest`: no `earlier` → identical to today's results; union rows with earlier-only rows last by earlier amount; null current/earlier sides have null fraction; shared max scale across series; collapsed top five + `Others` summing both sides over folded union categories, `Sin datos` side when none; expanded lists all.
- `ProfitabilityControllerTest`/`AllLandsControllerTest`: comparison per scope and default mode; `SelectComparison` re-reads and switches; `SelectCampaign` resets the mode; unreadable clears; `cardState` unchanged.
- `ManijeroColorsTest`: dark `outline`/`surfaceContainerLowest` ≥ 3:1 with the computed ratio.
- `CampaignComparisonInteractionTest` (jvmTest): selector absent when `null`; label `Comparar con 2025/2026`; options per state; choosing emits the action; `Cuenta los apuntes hasta el …` only for same date; `No comparar` hides legend, `antes`, sentence; legend texts; row merged text contains `antes …`; both bar nodes have no semantics; difference text per mode and sign, arrow node without description, none when equal; no node text `0 €`/`0,00 €`.
- `CuadernoChartsInteractionTest`, `ResumenScreenInteractionTest`, `AllLandsScreenInteractionTest`: selector sits after the campaña selector; figure lines carry `· antes`; nothing of the comparison without an earlier campaña; adjust exact `Sin datos` lookups.
- Screenshots: new `resumen_compare_light` (900 wide, tall), `resumen_compare_large_text` (360, 2×, tall), `all_lands_compare_light`, `all_lands_compare_large_text`, both hosts. Fixture: today 29/11/2026, `2025/2026` with records before and after 29/11/2025 (the later ones excluded), one category only earlier, one only current, figures and rows summing exactly. Re-record `component_gallery_*` and the brand-vector board frames; every other golden stays byte-identical.
- No persistent E2E command exists for these screens; shared, interaction and screenshot tests are the coverage.

## Evidence to capture

- Each focused-verification command with a one-line result, plus `./scripts/init.sh --fast`.
- Golden files added and re-recorded per host, each with its reason; new totals per host.
- The computed dark `outline`/`surfaceContainerLowest` ratio.
- `git diff --stat` showing `CuadernoTotals.kt`, `CuadernoCategoryTotals.kt`, store, navigation and `CampaignSelector.kt` untouched.

## Feature evidence

- `./gradlew :shared:jvmTest --tests 'cuaderno.*' --tests 'theme.*'`: pass (new `CampaignComparisonTest`, `CampaignComparisonInteractionTest`, chart/controller/color tests; one `ResumenScreenInteractionTest` lookup made `substring = true` because the earlier campaña now adds `· antes`).
- Computed dark `outline`/`surfaceContainerLowest` ratio: 6.13:1 (asserted in `ManijeroColorsTest`).
- `./gradlew :shared:recordScreenshots` once; changed goldens opened and checked. New per host: `resumen_compare_light`, `resumen_compare_large_text`, `all_lands_compare_light`, `all_lands_compare_large_text`. Re-recorded per host: four `component_gallery_*` (comparison bar row), `brand_vector_board_light/dark` (two arrow glyphs). No other golden changed. Totals 70 Desktop / 62 Android.
- `./scripts/init.sh --feature cuaderno_campaign_comparison`: passed (jvm tests, both host compiles, Desktop and Android screenshot verify).
- `./scripts/init.sh --fast`: passed (10 offline checks, backend 3654 passed).
- `git diff --stat`: `CuadernoTotals.kt`, `CuadernoCategoryTotals.kt`, `CampaignSelector.kt`, store, navigation, Gradle untouched.
- Note: at 360 dp 2x the dropdown label and value wrap/clip inside the outlined field (same `ManijeroDropdownField` as the campaña selector); figure lines and `antes` rows wrap without ellipsis.

## Validator checklist

- [ ] Earlier campaña is the previous label; every omission case of scenario 1 shows nothing of the comparison.
- [ ] Modes offered and defaulted per campaña state; reset on campaña change; never stored.
- [ ] Same-date cut-off: one year back, 29/2 → 28/2, clamped to the earlier end; `antes Sin datos` when the cut leaves nothing.
- [ ] Figure lines, legend, second bar and `antes` row text as scenario 4; arrow decorative and never the only cue; no success/danger colour.
- [ ] Union rows, earlier-only rows last, `Otras` sums both sides, shared scale (tests prove it).
- [ ] Scope: land without general gastos, all lands with them; earlier rows sum to earlier figures.
- [ ] No `0 €` anywhere; `Sin datos` for an absent side.
- [ ] 360 dp 2× captures: wrap, no ellipsis, 48 dp selector.
- [ ] `ManijeroBarRow` still internal, no copy or domain type; two new glyphs follow the asset policy and appear on the board.
- [ ] Copy matches the table verbatim; no other string changed; `AllLandsCard` unchanged.
- [ ] Durable docs updated as listed; goldens changed only where stated; no Gradle change or dependency.
- [ ] Focused verification passes as published.
