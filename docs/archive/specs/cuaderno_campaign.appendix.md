# cuaderno_campaign — appendix

## Repository research

### Files inspected

- `docs/specs/cuaderno_local_store.md` (accepted) — the data contract this feature consumes: `createCampaign`/`updateCampaign`, `adviseCampaign(today)`, `CuadernoDate`, `Campaña.datesAdjusted`, `CampaignAdvice`, the uniqueness/overlap refusal, and the rule that a record's date need not fall inside its campaña.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoRepository.kt` — `createCampaign`/`updateCampaign` return `Done`/`Missing`/`StorageFailed`, but `requireCampaignFits` **throws** on a duplicate label or an overlap, so callers must pre-check.
- `.../cuaderno/CuadernoModel.kt`, `CuadernoDate.kt`, `CuadernoDrafts.kt` — `Campaña`, `CampaignLabel.defaultStart/defaultEnd/forDate`, `adviseCampaign`, `CampaignDraft(label, start, end)`, `CuadernoDate` (validated, no clock, ISO stored).
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — `App(…, cuadernoRepository: CuadernoRepository? = null)` already exists; `destination` is a `remember`ed `AppDestination`; detail routes are wired per destination.
- `.../AppNavigation.kt` — `AppDestination`, `tabForDestination`, `screenTitleResource`, `showsUpNavigation`, `backTarget` must each learn the new route.
- `.../settings/SettingsScreen.kt` — `ManijeroScreen` + `ImprovementSection` + `SettingsRow(title, description, onClick)`; `onOpenBackup: (() -> Unit)? = null` shows how an optional local-store row is added.
- `.../lands/LandBackupScreen.kt`, `LandBackupState.kt`, `LandBackupController.kt` — the settings sub-screen pattern: pure state data class, composition-scoped controller with `mutableStateOf` on a `scope`, notice enum, no ViewModel or DI.
- `.../lands/EditLandState.kt` — how a form keeps raw text plus `show*Error` flags and derived issue objects.
- `.../design/ManijeroFields.kt` — `ManijeroDropdownField(label, options: List<String>, selected, onSelect, placeholder, isError, supportingText)` and `ManijeroMeasureField(value, onValueChange, label, supportingText, errorText, keyboardType)`; both take plain text and parse nothing.
- `DESIGN.md` "Shared component layer", "Layout and interaction", "App shell (adopted 2026-10-25)" — the `Ajustes` content list, the detail-route rule (up arrow, title in the top bar, tabs hidden, system back), and the component inventory.
- `shared/src/commonMain/composeResources/values/strings.xml` — per-feature key prefixes and duplicate-value keys (`land_list_retry`, `land_backup_cancel`).
- `shared/build.gradle.kts` — targets: `iosArm64`, `iosSimulatorArm64`, `jvm`, `android`; `minSdk` 29 (`android-minSdk` in `gradle/libs.versions.toml`), so `java.time` needs no desugaring. `jvmTest` excludes the screenshot package; `testAndroidHostTest` likewise; screenshot goldens are host-pinned and only the `record*` tasks rewrite them.
- `shared/src/jvmTest/.../screenshots/AppShellScreenshotsTest.kt` — `SettingsShell()` passes `onOpenBackup = {}` only, so a row gated by `onOpenCampaigns` leaves the existing golden unchanged.
- `docs/constraints/cuaderno.md`, `CONTEXT.md` (Campaña row), `docs/domain-model.md` "Cuaderno de campaña" — the durable rules and the already-reviewed domain wording.
- `shared/src/commonTest/.../cuaderno/CuadernoTestFixtures.kt` — `MemoryCuadernoStorage` with refusal switches and a deterministic id generator; every new test reuses it.

### Existing patterns to follow

- `CuadernoClock` mirrors `Platform`/`getPlatform`: commonMain declares the contract, the platform source set supplies the implementation, and the composition root injects it.
- Detail routes: `AppDestination` + `AppNavigation` helpers + `App` branch + `SettingsRow` entry; back returns to `Settings`.
- Store failures map to payload-free notices; nothing is logged (constraints: cuaderno logging and locality).
- Screens are preview-backed, take every string from `Res.string`, and put no copy in `commonMain` logic.

### Current gaps

- No clock anywhere in the client; nothing in `commonMain` may read one, and iOS has no host wiring.
- No date entry, no date picker, no date formatting helper exists in shared code.
- No campaign selector, no campaign list, no campaign copy in `strings.xml`.
- The Terrenos summary card and the per-land cuaderno do not exist yet (`all_lands_summary`, `land_profitability`); the selector therefore ships here mounted by the next features, exercised now only by its own previews and the selector-policy unit tests (`CampaignChoicesTest`), not by a screenshot capture: `CampaignsScreen` is the only campaign surface captured.

## Decisions taken while planning

1. **Clock injection, not `expect`/`actual`.** Two platform clocks plus an `App` parameter. iOS stays unwired, as `welcome_first_use` did, so no unverifiable iOS actual enters the build. Risk: a host that forgets to pass the clock silently hides `Campañas`; the interaction test asserts the row when both are injected.
2. **Creation happens only when a record is saved**, never on open, read, or day change, and there is no "Añadir campaña" action in `Ajustes`, so no deliberately empty campaña exists. Risk: a person cannot prepare a campaña before recording; they change its dates afterwards instead (`cuaderno_campaign` scenario 3).
3. **No relabelling.** The label is derived from the two years and is the uniqueness key; only dates are editable. Risk: a wrong-year campaña can only be corrected by adjusting dates; with a record-driven creation there is never a mistyped label to fix.
4. **The two writes are not atomic.** A later record form creates the campaña first (a record cannot reference a missing one) and then writes the record; a refused record write can leave an empty campaña. It reads `Sin datos`, is listed in `Ajustes`, and is never auto-deleted (the store has no campaign deletion). Recorded in `docs/risks-and-open-questions.md`.
5. **A collision names the other campaña and stops.** No silent shift, no record movement, no auto-created alternative; the form keeps the typed values and `Ajustes` is the only place to fix dates, per the owner decision.
6. **Out-of-range records are counted and left alone.** The count is per campaña and shown only in `Ajustes`; no warning in the record lists, so a later list never looks broken.
7. **Dates are typed as three numeric fields (`Día` / `Mes` / `Año`)** with numeric keypads; no picker and no `/` key, and no mask that could re-read `1/3` as `13`. Risk: six fields per editor is heavier than a picker; it stays forgiving because the values are pre-filled.
8. **One date format everywhere: `1/3/2026`.** No month-name copy keys, so every later surface reuses `dayMonthYearText()` and no two screens disagree.
9. **A third state, `Todavía no ha empezado`,** for a campaña whose start is after today; an adjusted or a future-dated campaña is not an error.

## Implementation plan

1. Add `CuadernoClock`, the two host clocks, and `App`'s `cuadernoClock` parameter; pass it from `MainActivity` and the Desktop `main.kt`.
2. Add `CuadernoCampaigns.kt`: `CampaignChoice`, `advisedChoice`, `storedChoicesNewestFirst`, `campaignState`, `campaignFit`.
3. Add `CampaignDates.kt`: `parseCampaignDate`, `CuadernoDate.dayMonthYearText`.
4. Add `CampaignsState` + `CampaignsController` on the `LandBackupController` pattern, including `recordsOutsideRange`.
5. Add `CampaignsScreen` with the list, the inline editor, the notices, and the empty, unreadable and confirmation states.
6. Add `CampaignSelector` with `includeNew`, the detail line, and previews for both the stored and the new choice.
7. Add `AppDestination.Campaigns` and its four `AppNavigation` branches; add the `Campañas` row to `SettingsScreen`; wire the destination in `App`.
8. Add the `campaign*` / `settings_campaigns_*` strings exactly as the copy table.
9. Write the commonTest suites: dates, fit (including adjacency and excluding self), choices/advice, state, controller refusals and no-write assertions, records outside the range.
10. Write `CampaignsScreenInteractionTest` (row opens the screen, back returns, adjust and save updates the card, overlap message keeps the store unchanged, unreadable store shows its notice).
11. Write `DesktopCuadernoClockTest` and `AndroidCuadernoClockTest`; add the two screenshot suites and record their goldens after review on each host.
12. Update `DESIGN.md`, `ARCHITECTURE.md`, `docs/constraints/cuaderno.md`, `docs/domain-model.md`, `docs/risks-and-open-questions.md`, `docs/screenshot-regression.md`, and the golden count in `docs/progress/known-limitations.md`.

## Verification plan

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests AppNavigationTest` — every cuaderno suite plus the new route's navigation branches.
- `./gradlew --quiet :shared:testAndroidHostTest --tests 'com.jamarglex.manijero.cuaderno.*'` — the Android host clock and the existing Android store test.
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both hosts still construct `App`.
- `./gradlew :shared:recordDesktopScreenshots --tests '…CampaignsScreenshotsTest'` then `verifyDesktopScreenshots`, and the same for Android, after human review of each new image; the two `verify*` commands are in the focused block.
- Manual, once: launch Desktop with a local store, open `Ajustes` → `Campañas`, confirm the empty state, then record through a temporary `createCampaign` call (or wait for `land_expenses`) to check `En curso` and `Fechas cambiadas`; confirm the editor at 2× text does not clip.
- E2E: no persistent client E2E command exists for the app; the Compose Desktop interaction test and the two host screenshot suites are the coverage, which is why they are in the block.
- Copy guard: assert no new string contains `garantiz`, `correct`, `vigente` or `cerrada`, and that every new key is reachable from the two surfaces.

## Evidence to capture

- Each command above with its one-line result.
- Names of the new tests and the behaviour each covers.
- The recorded golden paths and the human review that accepted them.
- The manual Desktop check in one or two lines.

## Feature evidence

2026-11-29 — implemented `cuaderno_campaign`.

- `./scripts/init.sh --feature cuaderno_campaign` — focused tier passed (5 command lines).
- `./scripts/init.sh --fast` — all 10 offline checks passed; backend 3526 passed, 137 skipped; harness 23 passed.
- `./scripts/init.sh --verify` — fast tier, quality gate, and the Android/Desktop full tier passed.
- `./gradlew --quiet :shared:verifyScreenshots` — every Desktop and Android golden matches.
- New tests: `CampaignDatesTest`, `CampaignFitTest`, `CampaignChoicesTest`, `CampaignsStateTest` cover parsing, range order, adjacency, excluding self, advice, selector policy, and pure state; `CampaignsControllerTest` covers open/retry with no writes, incomplete/impossible/order/overlap refusals with the store unchanged, a fitting save that keeps every record and counts the one outside, and a refused write; `CampaignsScreenInteractionTest` covers the row's gating, route and back, saved dates plus count, a named overlap with an unchanged store, and unreadable store with retry; `DesktopCuadernoClockTest` and `AndroidCuadernoClockTest` cover the host day and the UTC/local rollover.
- Goldens: `shared/src/jvmTest/screenshots/campaigns_light.png` and `shared/src/androidHostTest/screenshots/campaigns_light.png`, both 900×1000 dp; each was opened and reviewed for the three states, the adjusted marker, the out-of-range line, and no clipping. No existing golden changed.
- Manual Desktop: the offscreen Desktop interaction test boots the real `App` against an in-memory store and exercises `Ajustes` → `Campañas`, save, overlap and retry; a live window was not launched in this session.
- 2× text, 360 dp: the editor state has a `@Preview(widthDp = 360, fontScale = 2f)` and was rendered offscreen at that size (temporary capture, not committed). It first clipped the four-digit `Año` to `202` and broke `Cancelar`/`Guardar` mid-word; fixed by stacking the date fields and the two actions one per row from 1.5× text, while normal text keeps three fields side by side. The live-window manual once-check in the verification plan is still open, and no golden covers the editor or this state.
- Beyond the contract: `selectorChoice` is the pure default-policy selector (the spec named five functions), `CampaignSelector` is controlled and falls back to it, and `CampaignsControllerTest` is an extra refusal suite. `App` opens the store from a `LaunchedEffect` on route entry.
- Copy guard: no `garantiz`, `correct`, `vigente` or `cerrada` in the new keys; every new key is referenced from `commonMain`.

## Validator checklist

- [ ] Scope matches the contract; the selector ships here but no figures surface does; no store, model or totals change.
- [ ] Scenarios 1–9 pass with evidence, including "no creation on open/read/day change" and "a date change moves no record".
- [ ] A colliding range, an inverted range, a missing field and an impossible day each show their own message with no write.
- [ ] Every date-dependent rule takes `today`; no `commonMain` clock read (grep for `now(` / `Clock`).
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature cuaderno_campaign`.
- [ ] Copy matches the table verbatim; 48 dp targets, 2× text, and no colour-only state.
- [ ] Durable documentation impact followed; nothing restated across files.
