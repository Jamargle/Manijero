# all_lands_summary — appendix

## Repository research

### Files inspected

- `docs/specs/land_profitability.md` (this batch) — the shared campaña choice, the `cuaderno_line_*` copy, and the per-land figures the breakdown must agree with.
- `docs/specs/cuaderno_local_store.md` — `campaignTotals` includes general gastos, `landTotals` excludes them, `generalGastosCents` exposes the general share; the purge cascade order.
- `docs/specs/land_expenses.md` — the gasto form, `CuadernoFormScaffold`, the shared keys and the `GastoDraft(landId = null)` the general expense reuses.
- `docs/specs/recover_removed_lands.md` — the two confirmations and the ordinary-removal guarantee.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoTotals.kt` — the three derived helpers; `landTotals` and `campaignTotals` already produce the figures the invariant test compares.
- `…/cuaderno/CuadernoDrafts.kt` — `GastoDraft.landId` is already nullable and `toGasto` treats `null` as general.
- `…/cuaderno/GastosState.kt` / `GastosController.kt` — `GastoFormState.landId: String` and `landName: String` are the only land coupling in the form; the list filter is `it.landId == listState.landId`.
- `…/cuaderno/ui/CuadernoScaffold.kt` — owns its `ManijeroScreen`; a multi-section screen must not compose it (nested scroll).
- `…/cuaderno/ui/GastosScreen.kt` — `GastoRow(row, state, onAction)` is list-coupled; the general section needs it with narrow parameters.
- `…/lands/LandListScreen.kt` — the header, recovery callout, removed-lands link and the `LandSummarySection` the card is placed above.
- `…/lands/{PermanentlyDeleteLandState,PermanentlyDeleteLandScreen,RemoveLandScreen}.kt` — where the counts sentence and the removal hint go.
- `…/App.kt` — `onDeletePermanently` builds the confirmation state from the removed record only, so the counts need the cuaderno read there.
- `…/AppNavigation.kt` — the route/tab/title/back pattern for three new destinations.
- `DESIGN.md` — the Cuaderno bullet, the components list, and the no clickable card rule.
- `docs/constraints/cuaderno.md` — the MUST list the new invariants extend.
- `docs/screenshot-regression.md` — which land-list captures exist on each host (Android has no `*_phone` captures for the populated and empty states).
- `.agents/skills/android-compose-components/SKILL.md` — narrow parameters and one preview per state.

### Existing patterns to follow

- A card is never clickable: the interaction is its own `TextButton` inside it.
- Removed lands' records survive ordinary removal, so any all-lands figure must include them until the land is deleted for good.
- A pure helper in `cuaderno` derives every figure; no screen sums records itself.
- `CuadernoStoreUnreadableException` is caught by the controller, and an unreadable store shows only the failure and its retry.
- Plural copy uses `<plurals>` in `composeResources/values/strings.xml` (`gastos_count`, `entregas_count`), so `0` reads the `other` form.

### Current gaps

- No all-lands read surface, no breakdown helper, and no `Mis terrenos` card.
- The gasto form and list are land-only: `GastoFormState.landId` is non-null and `GastosController` always filters one land.
- `PermanentlyDeleteLandScreen` says nothing about the records that leave with the land, and `RemoveLandScreen` does not say they are kept.
- The land-list goldens will move for every state because the card sits above the list and above the empty state.

## Implementation plan

1. Add `campaignBreakdown`/`BreakdownRow` and `landRecordCounts`/`LandRecordCounts` to `cuaderno`; test the sums and the counts including zero and a cross-campaña record.
2. Add `AllLandsState`/`AllLandsController` (totals, breakdown, `AllLandsCardState`, guarded read, `Retry`).
3. Make `GastoFormState.landId`/`landName` nullable, add `newFor`/`fromGasto` general support, `GastosController.openGeneral(selected)` and the `general` row filter plus the `onChanged` hook.
4. Promote `GastoRow` to `internal` with `row`/`deleteOpen`/`onEdit`/`onRemove`, and add the general intro branch to `GastoFormScreen`.
5. Add `AllLandsDetailScreen` with previews for each state (populated, empty campaña, general only, unreadable, 360 dp 2× text).
6. Add the Card to `LandListScreen` (state + two callbacks + placement + previews), hidden when the state is `null`.
7. Add the counts to `PermanentlyDeleteLandState`/`Screen` and `App`; add the removal hint to `RemoveLandScreen`.
8. Add the three routes, mount `viewedCampaign` on the card and the detail, re-read on entering `LandList` and after every general write.
9. Add the copy; update `DESIGN.md`, `ARCHITECTURE.md`, `docs/constraints/cuaderno.md`, `docs/domain-model.md`, `docs/risks-and-open-questions.md`.
10. Add `AllLandsScreenshotsTest`/`AllLandsAndroidScreenshotsTest`; re-record every land-list capture; open each; update `docs/screenshot-regression.md` and the golden count.

## Verification plan

- `:shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — the invariant, controller, general-form, deletion-warning and navigation tests pass.
- `:androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both hosts compile.
- `verifyDesktopScreenshots` / `verifyAndroidScreenshots` for `LandList*` and `AllLands*` — the new captures exist and every re-recorded land-list capture matches.
- E2E: no persistent E2E harness exists for shared Compose screens; the interaction tests plus the goldens are the coverage, as for the accepted cuaderno features.
- Manual: with two lands, one general gasto, an app with no campaña, and a removed land with records, read the card, the breakdown and the deletion warning with a screen reader at 2× text.

## Evidence to capture

- `CuadernoTotalsTest` — `Σ row gastos + general = campaignTotals.gastos` (and ingresos), `null` sides stay `null`, each row equals `landTotals`, plus `landRecordCounts` across two campañas and a zero case.
- `AllLandsControllerTest` — both sides, one side, none, no campaña, unreadable, removed land's records included, unknown land row.
- `GastosControllerTest` — `openGeneral` stores `landId = null`, the general list filters to no land, a general gasto never changes a land's list, and the scenario where a land gasto is invisible in the general list.
- `PermanentlyDeleteLandWarningTest` — counts sentence with plurals, no-records line, count-failure line, and that the counts read does not write.
- `AllLandsScreenshotsTest`, `AllLandsAndroidScreenshotsTest` — the two captures per host.
- The re-recorded land-list capture names in `docs/screenshot-regression.md`.

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

2026-11-29 · implementer (session resumed from the plan's handoff).

Commands, one line each:

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — 492 tests, 0 failures, 0 errors, 0 skipped (59 classes).
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both host compiles passed.
- `./gradlew :shared:verifyDesktopScreenshots --tests …LandListScreenshotsTest --tests …AllLandsScreenshotsTest` — 12 passed: 2 new `all_lands_detail_*` + 10 re-recorded land-list captures match.
- `./gradlew :shared:verifyAndroidScreenshots --tests …LandListAndroidScreenshotsTest --tests …AllLandsAndroidScreenshotsTest` — 10 passed: 2 new `all_lands_detail_*` + 8 re-recorded land-list captures match.
- `./scripts/init.sh --feature all_lands_summary` — passed (4 command lines; focused log `build/verify-logs/feature-all_lands_summary.log`).
- `./scripts/init.sh --fast` — all 10 offline checks passed (backend 3526 passed, 137 skipped; harness 23; evaluators 0 differing).
- `./scripts/init.sh --verify` — fast tier, quality gate and full tier passed.

**Golden review:** every changed PNG was opened after recording. The 10 Desktop + 8 Android land-list captures now carry the `Cuaderno de todos tus terrenos` card between the description and `Resumen`; the card's heading, selector, three figures, estimate sentence and its own 48 dp `Ver el desglose por terreno` `TextButton` are the only new content, and every element below renders as before, only shifted down. The `app_shell_*` goldens did not change. The two new captures per host show the detail (`all_lands_detail_light` at 900×1000 dp and `all_lands_detail_large_text` at 360 dp, 2×). Totals moved from 104 to 108 baselines (58 Desktop, 50 Android); `docs/screenshot-regression.md`, `docs/progress/known-limitations.md` and `PROGRESS.md` carry that count.

**Manual:** no device or screen-reader run in this session. The jvmTest cases assert the card opens the detail, the several card states, the 48 dp `Ver el desglose por terreno` target, the breakdown rows and the general section; the 2× capture shows the card and detail reflow without clipping. The screen-reader read of the card, breakdown and deletion warning at 2× text remains for the validator or a later manual pass.

2026-11-29 · repair after the independent validator returned `revise` on `ab54911`.

- F1: `AllLandsScreenInteractionTest.a_card_with_no_stored_campaign_names_no_campaign_and_keeps_its_button` pins the no-campaña card (three `Sin datos`, `Todavía no hay campañas.`, no scope label, no empty sentence, the button still opens); `CuadernoTotalsTest.a_general_only_campaign_lists_every_active_land_empty_and_the_general_row_last` pins the general-only breakdown.
- F2: `AllLandsScreenInteractionTest.the_chosen_campaign_travels_from_the_card_through_the_detail_to_a_lands_resumen` drives two campañas through the real `App` and asserts the general rows follow and the snapshot is unchanged.
- F3: `docs/screenshot-regression.md` now says the 900×1000 pair carries `Por terreno` with its note and rows, the 360×800 2× rows stay below the fold on both hosts (the Android frame peeks at the heading and the first lines of its note), and the general section sits below the fold of both.
- F4: the general section renders the shared `campaigns_read_failed` + `Reintentar` (`GastosAction.Retry`) when its own read failed, with an unreadable-state preview; `the_general_section_reports_its_own_failed_read_and_retries` pins it.
- Re-ran focused `:shared:jvmTest`, both host compiles, `verifyDesktopScreenshots`, `verifyAndroidScreenshots` and `./scripts/init.sh --fast`: green, and no golden changed.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (gastos only for general records, no per-land change, no scaffold fork).
- [ ] Acceptance scenarios pass, with evidence.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature all_lands_summary`.
- [ ] The breakdown plus general gastos always equals the all-lands totals, and no land row shows a general gasto.
- [ ] Deletion warning names all three counts in plain Spanish; zero and unreadable cases read as pinned.
- [ ] Durable documentation impact followed; nothing restated across files.
- [ ] Golden ownership respected: every land-list capture re-recorded once, by this feature, with each opened.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
