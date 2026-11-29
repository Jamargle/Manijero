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
- `ResumenScreenInteractionTest` — the campaña chosen in one land's Resumen opens the next land's
  Resumen on it (scenario 5 at the real `App`), the screen names its land, and with no stored campaña
  the empty sentence names none.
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
360 dp and 2× text a grouped amount can wrap inside the number on any surface; this feature does not
change the format, and the limit is now recorded in `docs/progress/known-limitations.md` (repair
below, F3).

Repair 2026-11-29 (validator `revise` on `0b49f21`; F1, F3, F4, F5):

- **F1 — scenario 5 pinned at the real `App`.** `ResumenScreenInteractionTest.theChosenCampaignTravelsFromOneLandsResumenToAnother`
  opens `El Llano`'s Resumen, chooses `2025/2026` in the selector, reads its figures, goes back, and
  reads `2025/2026` and its figures on `La Loma`'s Resumen. Two probes were applied, run and reverted:
  `controller.open(land.id, land.name, null)` fails it, and `onCampaignChosen = {}` fails it, both at
  the `2025/2026` selector assertion.
- **F3 — the large-text money wrap is durable.** One honest line added to the screenshot-baselines
  item in `docs/progress/known-limitations.md` (Desktop 2× splits `Ingresos: 1` / `450,00 €`;
  1.4×/1.5× orphan the `€`; nothing is clipped). `formatCents` is unchanged.
- **F4 — the Resumen names its land.** New `resumen_intro` sentence rendered as the screen's first
  line, as the record screens' intros do; copy table, scenario 2, empty-case copy, `DESIGN.md` and
  `docs/screenshot-regression.md` updated. The two resumen captures per host were the only goldens
  re-recorded (see below).
- **F5 — no campaña invented.** `ProfitabilityState.campaignLabel` is now `null` when the store holds
  no campaña, and the empty callout falls back to the new `resumen_empty_no_campaign` sentence, so it
  no longer names the advised label beside the selector's `Todavía no hay campañas.`
  `ProfitabilityControllerTest.with_no_stored_campaign_there_is_no_label_to_name` and
  `ResumenScreenInteractionTest.withNoStoredCampaignTheEmptySentenceNamesNone` pin it.

Commands, one line each:

- `./gradlew --quiet :shared:jvmTest --tests …ResumenScreenInteractionTest --tests …ProfitabilityControllerTest` — 10 + 10 passed.
- The same selection as the published block (`…cuaderno.*`, `…lands.*`, `AppNavigationTest`) — 56 suites, 465 tests, 0 failures; `:androidApp:compileDebugKotlin :desktopApp:compileKotlin` passed.
- The two F1 probes (`App.kt` edited, run, reverted) — the new journey failed on each.
- `./gradlew :shared:recordDesktopScreenshots --tests …ResumenScreenshotsTest` and `…recordAndroid…` — only the 4 `resumen_*` PNGs changed; no land-list capture moved.
- `./gradlew --quiet :shared:verifyScreenshots` — 56 Desktop + 48 Android captures, 0 failed.
- `./scripts/init.sh --feature land_profitability` — passed (4 command lines).
- `./scripts/init.sh --fast` — all 10 offline checks passed (backend 3526 passed / 137 skipped, harness 23, MRR 0.857).

**Golden review (repair):** compared the re-recorded `resumen_light`/`resumen_large_text` on both
hosts against the committed baseline pixel by pixel: at 900×1000 dp 947 of the 960 old rows are
identical at a 40 px offset, so the new intro band is the only addition; at 2× the card's own
wrapping is identical and only the visible part of the frame is shorter because the intro takes the
top. Totals stay 104 (56 Desktop, 48 Android).

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no litres, no all-lands card, no record actions on the Resumen).
- [ ] Acceptance scenarios pass, with evidence.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature land_profitability`.
- [ ] Rentabilidad is never shown without both totals and is always labelled an estimate.
- [ ] Durable documentation impact followed; nothing restated across files.
- [ ] Golden ownership respected: this feature re-records only the captures its own land-block change moves.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
