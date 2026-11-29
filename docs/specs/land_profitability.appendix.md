# land_profitability — appendix

## Repository research

### Files inspected

- `docs/specs/cuaderno_local_store.md` — the accepted store contract: `CuadernoTotals`, `landTotals`/`campaignTotals`/`generalGastosCents`, `Sin datos` and the estimate rule.
- `docs/specs/land_expenses.md` — the shared screen layer, the land-block entries, the route/copy conventions this feature extends.
- `docs/specs/land_entregas_income.md` — the controller shape, the selector-in-screen-state rule, and the partial-litres wording this screen deliberately omits.
- `docs/specs/cuaderno_campaign.md` (read through the two specs above) — the selector and campaña-creation rules this feature must not change.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoTotals.kt` — `rentabilidadCents` already exists and is `null` unless both sides exist; no new helper is needed.
- `…/cuaderno/CuadernoModel.kt` — `CuadernoSnapshot`, `Gasto.landId`, and the derived figures the screen reads.
- `…/cuaderno/CuadernoFormat.kt` — `formatCents` (`1 234,56 €`, hyphen on a negative value) is the only money format.
- `…/cuaderno/IngresosController.kt`, `IngresosState.kt` — the closest controller/state shape to copy.
- `…/cuaderno/ui/CuadernoScaffold.kt`, `CampaignSelector.kt` — the selector's contract and the read-failure vocabulary reused here.
- `…/cuaderno/ui/LandCuadernoButtons.kt` — `CuadernoEntry` and its `Resumen` TODO.
- `…/lands/LandListScreen.kt` — how a nullable cuaderno callback adds an entry and hides the block.
- `…/AppNavigation.kt` — `AppDestination`, `tabForDestination`, `screenTitleResource`, `backTarget`.
- `…/App.kt` — the per-route controller lifetimes and `LaunchedEffect(controller) { controller.open() }`.
- `DESIGN.md` — "Shared component layer", "Layout and interaction", "Accessibility and validation", "MVP surface intent" Cuaderno bullet.
- `.agents/skills/android-compose-components/SKILL.md` — narrow component parameters, one preview per distinct state, `internal` visibility.
- `docs/screenshot-regression.md` — the land-list captures `land_expenses` and `land_entregas_income` already re-recorded.
- `scripts/lib/tiers.sh` — `./scripts/init.sh --feature <id>` runs the `verify` block verbatim.

### Existing patterns to follow

- One pure state file plus one controller per record surface; the controller reads one guarded `snapshot()` and writes nothing on open, read, or retry.
- The viewed campaña is screen state: the controller takes the caller's `CampaignChoice` and reports a new one; `resolveSelected` falls back to `selectorChoice(campaigns, today)`.
- A nullable `onOpen*` callback on `LandListScreen` adds a land-card entry only when the app can open it; no dead buttons in previews.
- An absent figure is `null` and renders `cuaderno_no_data`; an empty list shows its sentence and no total card.
- Every new screen ships a light and a 2× large-text capture per host, and re-records only the captures its own change moves.

### Current gaps

- `CuadernoEntry` has no `RESUMEN`; `LandListScreen` has no callback for it.
- No `AppDestination` for a per-land summary and no controller that reads one land's totals for a screen.
- `DESIGN.md` does not yet state the Resumen reading order, the estimate sentence, or the `Sin datos` rule for a missing side on a summary screen.

## Implementation plan

1. Add `ProfitabilityState`/`ProfitabilityController` over `landTotals`; cover both sides, one side, none, and a read failure.
2. Add `ResumenScreen` with the selector, the three-line card, the estimate/missing sentence, the standing general-gastos line, the nudge callout, the read-failure state, and previews for each state in light/dark and at 360 dp with 2× text.
3. Append `RESUMEN` as the first `CuadernoEntry`, wire `onOpenResumen` in `LandListScreen` and its previews.
4. Add `AppDestination.Resumen` with title, tab, back target; mount the controller and `viewedCampaign` in `App`.
5. Add the copy table keys; update `DESIGN.md`, `docs/constraints/cuaderno.md`, `docs/domain-model.md`, `docs/risks-and-open-questions.md`.
6. Add `ResumenScreenshotsTest`/`ResumenAndroidScreenshotsTest` and re-record the populated land-list captures; open every recorded capture; update `docs/screenshot-regression.md` and the golden count.

## Verification plan

- `:shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — the state, controller, totals and land-block tests pass, including `Resumen` in the block and the `Resumen` route in navigation.
- `:androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both hosts compile the shared screen.
- `verifyDesktopScreenshots` / `verifyAndroidScreenshots` for `LandList*` and `Resumen*` — the new captures exist and every re-recorded land-list capture matches.
- E2E: no persistent E2E harness exists for shared Compose screens; the jvmTest interaction tests plus the golden captures are the coverage, as for `land_expenses` and `land_entregas_income`.
- Manual: open one land with both figures, one with only gastos, one with nothing, and read the screen with a screen reader at 2× text.

## Evidence to capture

- `ProfitabilityControllerTest` — both sides, negative, one side, none, unreadable, and that general gastos and other lands never change a figure.
- `LandCuadernoButtonsTest`/`LandScreenInteractionTest` — `Resumen` is first, named `Resumen de El Llano`, opens the route, and is absent with no store.
- `AppNavigationTest` — `Resumen` keeps the `Lands` tab and backs to `LandList`.
- `ResumenScreenshotsTest`, `ResumenAndroidScreenshotsTest` — the two captures per host.
- The re-recorded land-list capture names in `docs/screenshot-regression.md`.

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no litres, no all-lands card, no record actions on the Resumen).
- [ ] Acceptance scenarios pass, with evidence.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature land_profitability`.
- [ ] Rentabilidad is never shown without both totals and is always labelled an estimate.
- [ ] Durable documentation impact followed; nothing restated across files.
- [ ] Golden ownership respected: this feature re-records only the captures its own land-block change moves.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
