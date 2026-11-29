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

2026-11-29 · implementer (interrupted session resumed; leftovers completed).

**Kept from the interrupted session:** `ProfitabilityState`, the controller shape, the `ResumenScreen`
body and its six state previews (light/dark, 360 dp 2×, wide), the pinned copy keys, `CuadernoEntry.RESUMEN`
first, the `LandListScreen`/`AppNavigation`/`App` wiring, and the new controller, interaction and
screenshot tests. **Rewritten:** the controller-test write baselines (seeding already wrote), two `0 €`
assertions (exact text, because `900,00 €` contains `0 €`), and the App journey's land id (the fixture
default while `LandRepository.create` generates one).

**Leftover repair:** `resolveSelected` returned `null` when the caller's named campaña was no longer
stored, contradicting the contract's "falls back to `selectorChoice(campaigns, today)` like the gasto
list". It now falls back; `a_campaign_the_store_no_longer_holds_falls_back_to_the_advised_one` pins it.
No store, format, repository or public API changed.

Commands, one line each:

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — passed; the whole host suite then reported 832 tests, 0 failed.
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — passed.
- `./gradlew :shared:recordDesktopScreenshots --tests …LandListScreenshotsTest --tests …ResumenScreenshotsTest` — 4 land-list PNGs re-recorded, 2 new `resumen_*` captures.
- `./gradlew :shared:recordAndroidScreenshots --tests …LandListAndroidScreenshotsTest --tests …ResumenAndroidScreenshotsTest` — 3 land-list PNGs re-recorded, 2 new `resumen_*` captures.
- `./scripts/init.sh --feature land_profitability` — passed (4 command lines; screenshot verification 12 Desktop / 10 Android captures, 0 failed).
- `./scripts/init.sh --fast` — all 10 offline checks passed.
- `./scripts/init.sh --verify` — fast tier, quality gate and full tier passed (Android host tests 610, 0 failed).

**Golden review:** every changed PNG was opened after recording and compared pixel by pixel against
the committed baseline: on each of the 7 re-recorded land-list captures the only difference is one new
48 dp button row, `Resumen` first with no clipping or reflow (Desktop y 644 / 632 / 832–879, Android y
632 / 832–879). The phone-width land captures did not change and still end above the block. Totals
moved from 100 to 104 baselines (56 Desktop, 48 Android); `docs/screenshot-regression.md`,
`docs/progress/known-limitations.md` and `PROGRESS.md` carry that count.

**Manual:** no device or screen-reader run in this session; the jvmTest cases assert the merged
three-line node read `Gastos` → `Ingresos` → `Rentabilidad estimada`, the 48 dp `Resumen de El Llano`
target, and the no-action rule. Note for the validator: `formatCents` groups with a plain space, so at
360 dp and 2× text a grouped amount can wrap inside the number on any surface (existing known
limitation); this feature does not change the format.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no litres, no all-lands card, no record actions on the Resumen).
- [ ] Acceptance scenarios pass, with evidence.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature land_profitability`.
- [ ] Rentabilidad is never shown without both totals and is always labelled an estimate.
- [ ] Durable documentation impact followed; nothing restated across files.
- [ ] Golden ownership respected: this feature re-records only the captures its own land-block change moves.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
