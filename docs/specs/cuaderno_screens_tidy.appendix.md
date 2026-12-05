# cuaderno_screens_tidy — appendix

## Repository research

### Files inspected

- `docs/design/cuaderno-refinements/cuaderno_screens_tidy.brief.md` — the six final owner decisions.
- `shared/.../lands/LandListScreen.kt` — heading `Text` (`chat_home_lands`, `headlineMedium`) at the top of `ManijeroScreen`; the removed-link block sits above the confirmation and shows in every state when `onOpenRemovedLands` is wired; the measured `endClearance` spacer comes after the `when` content.
- `shared/.../cuaderno/ui/CuadernoHomeScreen.kt` — heading `Text` (`cuaderno_home_title`), description, then `AllLandsCard`, then `ManijeroSectionHeader` plus the per-land cards; focus uses `BringIntoViewRequester` after `withFrameNanos`; the screen has no width read today.
- `shared/.../cuaderno/ui/AllLandsDetailScreen.kt` — `AllLandsCard` owns heading, `CampaignSelector`, the `all_lands_scope` line, figures, empty note and the open button; only `CuadernoHomeScreen` and tests/previews call it. The all-lands detail screen has its own selector and is unchanged.
- `shared/.../cuaderno/CuadernoHomeState.kt` — `CuadernoHomeState` and `cuadernoFocusIndex`; `AllLandsCardState` already carries campaigns, selected, today, campaignLabel and totals.
- `shared/.../App.kt` — `viewedCampaign`/`focusLandId` are plain `remember` state (the precedent for session-only state); `focusLandId` is set in the `Cuaderno` link handler, cleared by `openSection(Cuaderno)` and `onFocusHandled`.
- `shared/.../design/ManijeroScreen.kt` — `WideWindowBreakpoint = 840.dp`; `screenHorizontalPadding(width)` uses the screen's own width, the same read this spec takes.
- `shared/.../chat/LandContextBar.kt` — precedent for `maxWidth >= WideWindowBreakpoint` inside a screen's own `BoxWithConstraints`.
- `shared/.../cuaderno/{GastosController,EntregasController,IngresosController}.kt` — the only three record lists; each does `sortedByDescending { it.date }` (stable, date only), so same-date rows keep stored order, oldest entry first. `GastosController` serves the general list with `general = true` (`AllLandsDetailScreen` renders `general.rows`). `EntregasController.oldestPendingId` uses `minByOrNull` over date; it is not a displayed order and is unchanged.
- `shared/.../cuaderno/CuadernoRepository.kt` — `create*` appends to the end of the list and `update*` replaces in place, so stored order reversed is most-recently-created first and an edit keeps its slot.
- `shared/.../cuaderno/CuadernoDate.kt` — `Comparable` by year, month, day, so date comparison itself is correct.
- `shared/.../cuaderno/ui/CuadernoCharts.kt` — existing 48 dp `TextButton` expand/collapse pattern; no shared disclosure component exists.
- `DESIGN.md` — "Direction B" Mis terrenos bullet (line ~454), "MVP surface intent" Cuaderno bullet (~489), "Icon set" (`ic_chevron_down` was removed; arrows exist).
- Tests naming the old text: `jvmTest/.../cuaderno/GastosScreenInteractionTest.kt:100` and `ResumenScreenInteractionTest.kt:340` assert `Cuaderno de campaña` after `Volver`; `AllLandsScreenInteractionTest` drives `AllLandsCard` directly (heading and selector assertions); `lands/LandsFirstLayoutTest.kt` holds the floating-action clearance test; `jvmTest/.../screenshots/{CuadernoHome,LandList}ScreenshotsTest.kt` and the Android pair hold the captures. The `AppShellScreenshotsTest` "Cuaderno de campaña" strings are literal fake content, not the resource.
- Not inspected: how backup restore (`CuadernoBackup.kt`, `CuadernoStoreFormat.kt`) orders records on import; the rule assumes restore keeps stored order, and the implementer should confirm it with one test or one line of reading.

### Existing patterns to follow

- Session-only UI state lives in `App.kt` `remember` and flows down as state plus callbacks; screens stay controlled.
- Pure helpers in `cuaderno/` with `commonTest` tests; interaction tests in `jvmTest` with `runDesktopComposeUiTest`.
- Screenshot captures go through `ScreenshotTestSupport.capture(name, width, height, fontScale)`; goldens are recorded per host (see `docs/screenshot-regression.md`).
- A fold header that is a `clickable(role = Role.Button)` plus `stateDescription` follows the 48 dp rule via `ManijeroLayout.MinTouchTarget`.

### Current gaps

- Audit finding for decision 6: nothing sorts by anything but date, so the "looks wrong" order is the same-day tie (oldest entry first) and nothing else; there is no second sorting site. The order rule is therefore one helper, not a redesign.
- The top bar of the tab screens shows the app title and the tab label names the screen; the owner's removal of the in-content headings stands as decided.
- Breakpoint is read from the screen's own content width (as precedent); with the navigation rail on wide windows the content is narrower than the window, which the owner's "below `WideWindowBreakpoint`" is read against the same way `screenHorizontalPadding` already does. No decision is open.

## Implementation plan

1. Add `CuadernoRecordOrder.kt` and `CuadernoRecordOrderTest`; switch the three controllers to it.
2. Extend the three controller tests: two same-date records, newest-entered first; an edited old record keeps its place; a different date still wins; the general list (`openGeneral`) follows.
3. Add `CuadernoFolds.kt` and `CuadernoFoldsTest` (defaults, toggle independence, `opened`, wide always open).
4. Add `CuadernoSectionHeader.kt` (foldable button with arrow, `stateDescription`, `heading()`; plain header when not foldable) and the two `strings.xml` keys.
5. Rework `AllLandsCard` into the section body (no heading, selector, scope or `onSelectCampaign`); update its previews and `AllLandsScreenInteractionTest`.
6. Rework `CuadernoHomeScreen`: `BoxWithConstraints` width, no heading, selector and scope line, all-lands section, per-land section with folds, focus guard; add `folds` to `CuadernoHomeState` and an `onToggleSection` parameter with a default so previews and old callers compile.
7. Wire `App.kt`: `cuadernoFolds` state, toggle callback, `opened(PER_LAND)` in the `Cuaderno` link handler.
8. `LandListScreen.kt`: delete the heading, move the removed link after the content `when`; drop unused imports and strings (`chat_home_lands`, `cuaderno_home_title`) after a reference grep.
9. Update the two `Cuaderno de campaña` assertions to the description line; extend `CuadernoHomeInteractionTest` (phone defaults, toggle, state description, 48 dp, wide has no header buttons, focus opens per-land, unreadable and land-failed states, order) and add `CuadernoFoldNavigationTest` (open per-land, go to `Gastos`, `Volver`, still open; tab switch round trip).
10. Extend `LandsFirstLayoutTest`: with `onOpenRemovedLands`, the link is after the last card and above the floating action at 1× and 2×; with a search query it is still present; add a populated and an empty/failed check that the heading text is gone.
11. Screenshot captures on both hosts: re-record the existing `cuaderno_home_*` and every `land_list_*` frame; add `cuaderno_home_both_open_large_text` (360 dp, 2×, both sections open) and `land_list_large_text` (360 dp, 2×, scrolled content showing the link). Record goldens through the documented record task, never by hand.
12. Docs: `DESIGN.md`, `docs/constraints/cuaderno.md`, `docs/screenshot-regression.md`, `docs/progress/known-limitations.md` golden count.
13. Run the focused verification block; run `./scripts/init.sh --feature cuaderno_screens_tidy`.

## Verification plan

- `./scripts/init.sh --feature cuaderno_screens_tidy` — runs the four commands of the contract unchanged; all pass.
- Order tests are named per list (gastos, entregas, ingresos, general gastos) so each of the four lists has its own pin.
- E2E: no persistent E2E command covers Compose screens; the `App`-level interaction tests (`CuadernoFoldNavigationTest`, `LandsFirstLayoutTest`) cover the navigation and layout flows.
- Manual: none required; no owner walkthrough. The validator reads the captures at 360 dp 2× and wide for both screens.

## Evidence to capture

- Test names for scenarios 1–9, one line each, and the audit note (single sorting site per list).
- The golden names recorded or re-recorded per host and the updated golden count.
- The answer to the backup-restore order question (test or reading).

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

2026-12-02 implementer. The focused block ran unchanged and was correct as written.
- `./scripts/init.sh --feature cuaderno_screens_tidy` — passed (jvmTest cuaderno/lands/AppLaunch, both host compiles, Desktop and Android screenshot verify after recording).
- `./scripts/init.sh --fast` — passed (backend 3654 passed, 9 skipped; harness 23 passed; offline evaluators ok).
- Scenario tests: 1 and 2 `LandsFirstLayoutTest` (`noMisTerrenosHeading…`, `theRemovedLandsLink…` x3); 3, 4, 5, 6, 7 `CuadernoHomeInteractionTest` (`aPhoneReadsInOneOrder…`, `tappingAHeader…`, `aWideWindowNeverFolds…`, `aKnownLandFocus…`, `anUnreadableCuaderno…`, `aFailedLandRead…`, `unknownFocusId…`) and `CuadernoFoldNavigationTest` (survives record screen and tab trip); 8 `CuadernoRecordOrderTest` plus one same-date and edit-keeps-place test per list in `GastosControllerTest` (land and general), `EntregasControllerTest`, `IngresosControllerTest`; folds model `CuadernoFoldsTest`. 9 via the 360 dp 2x captures. Old `Cuaderno de campaña` assertions replaced in Gastos and Resumen interaction tests; tests that tap a land card now open `Cuadernos por terreno` first.
- Audit: one sorting site per list (the three controllers); all now use `newestFirst`. Backup restore: `CuadernoStoreFormat` decoding rejects out-of-order sections and no backup or restore code sorts records, so restore keeps stored order.
- Goldens recorded with `:shared:recordDesktopScreenshots` / `recordAndroidScreenshots` and opened: new `land_list_large_text`, `cuaderno_home_both_open_large_text` (both hosts); re-recorded every `land_list_*`, `cuaderno_home_light`, `cuaderno_home_large_text`, `app_shell_lands_*` (4). Files on disk 82 Desktop / 73 Android (`docs/screenshot-regression.md`).

2026-12-02 repair (owner decision 5 revised: both sections start open on phones; backup order pinned).
- `CuadernoFolds` default `perLandOpen = true`; tests updated, and the taps on `Cuadernos por terreno` removed from Gastos, Entregas, Resumen, AllLands and backup-flow interaction tests.
- New `CuadernoRestoreTest` case `export then restore keeps the stored order of same-date records…`: backup section encode, decode, `replaceAll`, then gastos, entregas and ingresos keep stored order and `newestFirst` gives the tie-break.
- Goldens: re-recorded both hosts, no PNG changed (the 2x 360 dp frames are filled by the all-lands section either way). Files on disk 82 Desktop / 73 Android; `known-limitations.md` updated to 155 (82 + 73).
- `./scripts/init.sh --feature cuaderno_screens_tidy` and `--fast`: see the final run below.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no totals, store, backup or `AllLands*` controller/state change).
- [ ] Acceptance scenarios 1–9 pass, with evidence; no `Mis terrenos` or `Cuaderno de campaña` content heading remains.
- [ ] Each of the four lists has its own order test, including a same-date tie and an edited record.
- [ ] Section headers are 48 dp buttons on a phone with `Abierta`/`Cerrada`, plain headings when wide, and the state survives navigation but not a restart.
- [ ] Captures reviewed at 360 dp 2× and wide for both screens; goldens recorded with the task, not by hand.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature cuaderno_screens_tidy`.
- [ ] Durable documentation impact followed; nothing restated across files.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
