# cuaderno_home_tab — appendix

## Repository research

### Files inspected

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/AppNavigation.kt` — the pure route table: `AppSection`, `AppDestination`, `availableSections`, `initialDestination`/`initialSection`, `sectionDestination`, `tabForDestination`, `rememberedSectionAfterBack`, `navigationVisible`, `screenTitleResource`, `showsUpNavigation`, `backTarget`. Every rule this feature changes lives here.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/AppShell.kt` — builds the bottom bar/rail from `availableSections` and maps each section to `nav_*` + `ic_*`; the only shell change is the fourth section.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — composition root: one `destination`, `previousSection`, `privacyReturn`, the guarded `readLands`/`readAllLands`, `AllLandsController`, `ProfitabilityController`, `EntregasController`, `IngresosController`, `GastosController`, the `when (destination)` screen table, and the land-list cuaderno callbacks plus the all-lands card wiring that move to the new screen.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt` — hosts `AllLandsCard` and, per row, `LandCuadernoButtons`; the block to move and the row that gains one link.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/AllLandsDetailScreen.kt` — `AllLandsCard`, `AllLandsDetailScreen`, `CuadernoTotalsFigures`; reused unchanged.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/LandCuadernoButtons.kt` — `CuadernoEntry` and the `FlowRow` of plain buttons; reused unchanged on the new per-land cards.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CuadernoScaffold.kt` — the list/form frames and the delete confirmation; untouched.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/AllLandsState.kt` — `AllLandsCardState`, `AllLandsState.cardState`, `AllLandsApiState`; the summary projection the screen receives.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{AllLandsController,ProfitabilityController,GastosController}.kt` — `open(landId, landName)`, `openGeneral(selected)`, `onCampaignChosen`; a land id plus its name is enough to open any per-land surface.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/design/ManijeroScreen.kt` — the one vertical scroll, `rememberScrollState()` created internally and **not** exposed.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/chat/ChatHomeScreen.kt` — the accepted `BringIntoViewRequester` + `LaunchedEffect` pattern, including the warning that a zero-height node is silently ignored.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/design/BrandVectorBoard.kt` — the review board lists all fifteen glyphs in `chunked(4)` rows; a new glyph needs an entry.
- `shared/src/commonTest/kotlin/com/jamarglex/manijero/AppNavigationTest.kt` — pins the tab list, the launch rule, `tabForDestination`, `backTarget`, the bar/title/up-arrow invariants; several tests hardcode "the three tab screens".
- `shared/src/commonTest/kotlin/com/jamarglex/manijero/screenshots/{ScreenshotFixtures,AllLandsScreenshotFixtures}.kt` — the fixtures the land-list and shell captures render.
- `shared/src/jvmTest/.../{lands/LandScreenInteractionTest,cuaderno/*InteractionTest,navigation/UpNavigationInteractionTest}.kt` — App-level and component-level interaction tests that start from `Mis terrenos` or assume the four row buttons.
- `shared/src/{jvmTest,androidHostTest}/.../screenshots/{AppShell,LandList,AllLands,BrandVectorBoard}*ScreenshotsTest.kt` — the capture classes and names that move or stay.
- `shared/src/commonMain/composeResources/values/strings.xml` and `drawable/*.xml` — fifteen `ic_*` glyphs at 24 dp, `nav_*` labels, `all_lands_*`, `cuaderno_*`, `land_list_*`.
- `docs/constraints/ui-shell.md`, `CONSTRAINTS.md` — the three-tab text, the fifteen-glyph count, the insets and back rules.
- `docs/constraints/cuaderno.md` — the record/total/backup rules; no new rule belongs here.
- `DESIGN.md` (§ "Icon set", "App shell", "MVP surface intent — Cuaderno"), `ARCHITECTURE.md` (cuaderno screen layer), `docs/screenshot-regression.md`, `docs/progress/known-limitations.md` — the durable text this feature must move.
- `scripts/lib/tiers.sh` — `--feature <id>` runs the `verify:start` block verbatim, fences stripped, one command per line.

### Existing patterns to follow

- Every navigation rule is a pure function in `AppNavigation.kt` and is pinned by `AppNavigationTest` without rendering.
- A tab is available only when the store behind it is injected; `selectedDestinationIndex` already resolves an absent section to "nothing selected".
- A per-land cuaderno entry appears only when its callback is wired, so previews and a host without a cuaderno never show a dead control.
- `bringIntoView` scrolls "just enough" and takes no focus; the chat uses it for the same reason.
- A screen's own `ManijeroScreen` owns the scroll, so a parent never passes offsets in.
- Goldens live per host with identical names; recording is an explicit, reviewed step that a verification run can never perform.

### Current gaps

- `ManijeroScreen` exposes no `ScrollState`, so a target-land scroll cannot be an `animateScrollTo(offset)`; `BringIntoViewRequester` is the only path that needs no component change.
- `availableSections`/`initialDestination`/`initialSection` take one boolean and are called from `App`, `AppShell` and `AppNavigationTest`; the signature change touches all three.
- `cuaderno/ui` imports nothing from `lands` today (`lands/LandListScreen.kt` imports `cuaderno.ui`, not the reverse), so the new screen takes an id/name projection built in `App`, not `Land`.
- `AppNavigationTest` hardcodes "the three tab screens" in four tests; they must become one named set.
- App-level tests assume the app launches on `Mis terrenos` and that a land row carries the four entries: `cuaderno/{AllLands,Entregas,Gastos,Resumen,Campaigns}ScreenInteractionTest`, `cuaderno/PermanentLandDeletionCascadeTest`, `lands/LandScreenInteractionTest`, `lands/PermanentlyDeleteLandWarningTest`. `lands/LandBackupFlowInteractionTest`, `lands/LandSearchTopBarInteractionTest` and the `App()`-only tests pass no cuaderno store, so they keep launching on `Mis terrenos` under the stated rule.
- The accepted `all_lands_summary`, `land_profitability` and `dat_link` specs describe the old placement; they stay historical and are not rewritten — `DESIGN.md` is the current surface description.

## Implementation plan

1. Add `nav_cuaderno`, `cuaderno_home_title`, `cuaderno_home_description`, `cuaderno_home_lands_title`, `cuaderno_home_no_lands`, `cuaderno_link` to `strings.xml`; add `drawable/ic_cuaderno.xml` (24 dp, 2 dp stroke, no fill, inside 2–22 dp) and its `BrandVectorBoard` entry.
2. Create `cuaderno/CuadernoHomeState.kt` (`CuadernoHomeLand`, `CuadernoHomeState`, `cuadernoFocusIndex`) and `cuaderno/CuadernoHomeStateTest.kt` for the focus index (match, no match, absent id) and the projection's honest flags.
3. Rewrite the route table in `AppNavigation.kt` and update its doc comments; keep `AppSection` declaration order as tab order.
4. Pass `cuadernoAvailable` through `AppShell`, map `Cuaderno` to its label and icon, and add the fourth tab to the shell previews.
5. Create `cuaderno/ui/CuadernoHomeScreen.kt` with the heading, description, reusable `AllLandsCard`, section header, one card per land with `LandCuadernoButtons`, the scenario-3 states, the `BringIntoViewRequester` on the focused card, and previews (populated, no lands, unreadable cuaderno, failed land read, wide, 360 dp at 2×).
6. In `LandListScreen.kt`, drop `allLands`/`onOpenAllLands`/`onSelectAllLandsCampaign` and `onOpenResumen|Entregas|Ingresos|Gastos`; add `onOpenCuaderno: ((Land) -> Unit)?` rendered as one `TextButton` named `Cuaderno de <land>`; prune the previews that rendered the removed block.
7. In `App.kt`, add `cuadernoAvailable`, the `focusLandId` state, the `CuadernoHome` entry read, the `CuadernoHome` branch of the screen table, and move the per-land callbacks and the all-lands read/wiring off `LandList`; set `previousSection = Cuaderno` on the land link.
8. Update `AppNavigationTest`: tab order and availability, the launch rule, the cuaderno/lands `tabForDestination` split, the new back targets, and one shared `topLevelTabs` set for the bar/title/up-arrow invariants.
9. Replace `LandScreenInteractionTest.theResumenButtonOpensExactlyItsLand` with a link test; add `cuaderno/CuadernoHomeInteractionTest` (launch, link scrolled into view, unknown land, up arrow to `CuadernoHome`, no tab bar on a detail route); fix the App-level tests that assumed the old launch screen and row buttons.
10. Update the shell and land-list screenshot fixtures (four sections; no card; one link), add `CuadernoHomeScreenshotsTest` and `CuadernoHomeAndroidScreenshotsTest`, record, review each moved PNG, then verify.
11. Update the durable docs listed in the contract and append the evidence below.

## Verification plan

- `./scripts/init.sh --feature cuaderno_home_tab` — runs the published block unchanged; expect one quiet line per task and no screenshot re-record.
- `:shared:jvmTest` filters — `AppNavigationTest` (route tables), `cuaderno.*` (the new screen's interaction test plus the untouched controllers), `lands.*` (the one link and the land screens), `navigation.*` (up arrow and bars).
- `:androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both hosts compile after the `AppShell` and `App` signature changes.
- Filtered screenshot tasks — the four owned capture classes per host; a failure means a frame moved beyond the documented threshold, so inspect `shared/build/reports/screenshot-regression*/` before any re-record.
- Manual, recorded as evidence: open the new `cuaderno_home_light` and `cuaderno_home_large_text` PNGs and the five `app_shell_*` frames per host; confirm the four labels, the missing card on `Mis terrenos`, the one link, and that `all_lands_detail_*` is byte-identical (`git status` on the PNG paths).
- E2E: this repository has no separate browser/device E2E command for shared UI; Desktop Compose interaction tests through `App()` are its end-to-end level, and they are included above. No backend, contract, or knowledge check is needed — nothing outside `shared/` changes.

## Evidence to capture

- Result of the four verification commands (one line each).
- Names of the new and changed tests, with the behavior each pins.
- The list of re-recorded goldens per host, with one line per group saying which pixels changed and that each PNG was opened.
- The two new capture names per host and the viewports used.
- The `git status` proof that no `all_lands_detail_*`, `entregas_*`, `ingresos_*`, `gastos_*` or `resumen_*` baseline changed.
- The baseline count actually committed (expected 60 Desktop / 52 Android).

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

- 2026-11-29 — `./scripts/init.sh --feature cuaderno_home_tab`: passed; focused JVM tests, Android/Desktop compilation and screenshot verification succeeded.
- 2026-11-29 — `./scripts/init.sh --fast`: all 10 offline checks passed (including 3,526 backend tests).
- 2026-11-29 — `./scripts/init.sh --verify`: passed; reviewed retrieval/abstention quality gate, Android host tests, Android debug assembly and Desktop build.
- 2026-11-29 — Repair after independent review: `./gradlew :shared:jvmTest --tests 'com.jamarglex.manijero.lands.LandBackupFlowInteractionTest' --tests 'com.jamarglex.manijero.lands.PermanentlyDeleteLandWarningTest' --tests 'com.jamarglex.manijero.cuaderno.PermanentLandDeletionCascadeTest' --tests 'com.jamarglex.manijero.cuaderno.CampaignsScreenInteractionTest'`: 14 tests passed, 0 failed. App-level tests that exercise a cuaderno-enabled host now inject a fixed clock; the one no-clock campaigns-gate test remains intentionally clock-free. The backup composition also asserts the home summary and a land entry render.
- 2026-11-29 — `./scripts/init.sh --feature cuaderno_home_tab` after repair: passed; JVM, Android/Desktop compile and both screenshot suites.
- 2026-11-29 — `./gradlew :shared:recordDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.BrandVectorBoardScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest'`: passed (20 captures).
- 2026-11-29 — `./gradlew :shared:recordAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.BrandVectorBoardAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest'`: passed (18 captures).
- Reviewed every changed/new PNG at full size on both hosts. Home captures show the intended scrollable page; the large-text frames end above content below the fold. Shell captures show four tabs and the Cuaderno icon; only documented mid-word label wrapping appears at 2×. Changed land-list frames show the moved summary/entries removed and one Cuaderno link per saved land. No `all_lands_detail_*`, `entregas_*`, `ingresos_*`, `gastos_*` or `resumen_*` golden changed. Baselines now total 60 Desktop / 52 Android.
- New tests: `CuadernoHomeStateTest` pins requested/unknown focus indices and independent read failures; `CuadernoHomeInteractionTest` pins named per-land entries, selected-land navigation, empty/unreadable states and focus scrolling; `AppNavigationTest` pins the four-tab order, store-gated tab/launch rules and Back fallback without a cuaderno store.

## Validator checklist

- [ ] Scope matches the contract; the cuaderno block exists once, on `Cuaderno`, and `Mis terrenos` keeps land management with one link per land.
- [ ] Scenarios 1–7 pass with evidence, including the unknown-land case and the states of scenario 3.
- [ ] The focused verification block runs unchanged through `./scripts/init.sh --feature cuaderno_home_tab`.
- [ ] Every re-recorded or new golden was opened; the untouched families are byte-identical; the counts in `docs/screenshot-regression.md` and `docs/progress/known-limitations.md` match the committed PNGs.
- [ ] Durable documentation impact followed (`DESIGN.md`, `docs/constraints/ui-shell.md`, `ARCHITECTURE.md`, screenshot docs), with nothing restated across files.
- [ ] `feature_list.json` and `PROGRESS.md` updated on acceptance, not during planning.
