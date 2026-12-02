# lands_list_lands_first — appendix

## Repository research

### Files inspected

- `docs/design/direction-b/lands_list_lands_first.brief.md` — owner-approved behavior, decisions and four scenarios.
- `DESIGN.md` "Direction B" → "Mis terrenos", "Layout and interaction" (floating `Añadir terreno`, top-bar search), "MVP surface intent" → Cuaderno (all-lands card lives on the `Cuaderno` tab).
- `docs/specs/land_search_and_summary.md` — summary meaning, denominators, `Sin datos`, `hasSearchTokens`, plurals pattern, `formatHectares`/`formatTreeCount` reuse.
- `docs/specs/lands_screens_refresh.md` — row layout, non-clickable rows, named row actions.
- `docs/specs/all_lands_summary.md` + `docs/specs/cuaderno_home_tab.md` — the all-lands card was planned for `Mis terrenos`, then moved to the `Cuaderno` tab ("`Mis terrenos` stops reading or rendering the all-lands card").
- `docs/specs/dat_topbar_access.md` (via DESIGN.md) — DAT pill in the `Mis terrenos`/`Cuaderno` top bar, owned by `App.kt`/`AppShell`.
- `docs/specs/chat_land_context_bar.md` — public entry point `ChatHomeAction.LandContextChosen(id)` then `Chat`; chat-entry land read with `ActiveLandsRead`.
- `shared/.../lands/LandListScreen.kt` — current order: title, description, recovery callout, `Terrenos eliminados`, confirmation, then `LandSummarySection` (`Resumen` header + three `ManijeroStatCard`s, one column < 840 dp), rows; FAB in a `BoxWithConstraints`; fixed `AddActionClearance = 72.dp`; `LandRow` actions `Editar`, `Quitar`, optional 48 dp `Cuaderno` link.
- `shared/.../App.kt` — `LandListScreen` wiring (lines ~758–792), `openSection` (sets `destination` and `previousSection`), `readChatLands` on chat entry, land search close-on-leave effect, `focusLandId`/`onFocusHandled` pattern for the Cuaderno tab, `conversation` instance.
- `shared/.../ChatHomeState.kt` — `landChoice`, `LandContextChosen` never submits, `ActiveLandsRead` resets a vanished choice.
- `shared/.../chat/ChatHomeScreen.kt` — `ChatComposer` `OutlinedTextField` (`ChatTestTags.QUESTION_FIELD`), no focus requester today; `LandContextBar.kt` uses `FocusRequester` + `runCatching { requestFocus() }`.
- `shared/src/commonMain/composeResources/values/strings.xml` — current `land_summary_*` keys and plurals, `land_list_edit_description` naming style, `land_list_zone` (`Zona: %1$s`).
- `shared/src/jvmTest/.../lands/LandScreenInteractionTest.kt`, `LandSearchTopBarInteractionTest.kt`, `dat/DatLinkInteractionTest.kt` — screen-level and `App(...)`-level Compose test patterns (`runDesktopComposeUiTest`, in-memory `LandStorage`).
- `shared/src/jvmTest/.../screenshots/LandListScreenshotsTest.kt`, `AppShellScreenshotsTest.kt` (`LandsShell`, `PHONE_WIDTH`/`PHONE_HEIGHT`, `fontScale = 2f`), Android `LandListAndroidScreenshotsTest.kt` (`w360dp-h800dp`), Android `AppShellScreenshotsTest.kt`.
- `docs/constraints/lands.md` "Land list search and summary"; `docs/risks-and-open-questions.md` row "Summary totals read as a verified or cadastral measurement"; `ARCHITECTURE.md` `Mis terrenos` clause; `scripts/lib/tiers.sh` (verify block runs under `bash -euo pipefail` with `REPO_ROOT`).

### Existing patterns to follow

- Optional callback hides a row control when null (`onOpenCuaderno`); accessible name via `semantics { contentDescription = … }` naming the land.
- One-shot cross-screen focus flag cleared by a callback (`focusLandId` / `onFocusHandled`).
- Labels resolved in the composable; pure layer stays resource-free (`LandSearchLabels`). The line needs no new pure layer: `summarizeLands` already returns every number it prints.
- Plurals via `pluralStringResource`; a value picks `_one`/`_other` in code (trees by `total == 1L`, a `Long`; surface by the rounded `total == 1.0`, a `Double`), as the accepted tree value already does.
- Screenshot captures per host with `fontScale = 2f`; record only intended goldens and open each changed image.

### Current gaps

- No way to focus the chat question field from outside the chat (added here as `focusQuestion`).
- Fixed 72 dp end clearance is below an extended FAB's height plus padding at 2× text (measured clearance added here).
- No phone-width app-shell capture of a populated `Mis terrenos` at 1× or 2× text (`app_shell_lands_search_open_light` shows the search state only).
- Not inspected: exact `AppShell` top-bar and navigation-bar heights; the fold test therefore runs inside the shell or records the content height it used.

## Implementation plan

1. `strings.xml`: add the Copy-table keys (two `<plurals>`, nine strings, including the four `anotado` value keys).
2. `LandListScreen.kt`: replace `LandSummarySection` with `LandSummaryLine`; drop `wideWindow` from `LandListContent`; keep the no-match / empty / failed branches lineless.
3. `LandListScreen.kt`: add `onAskAboutLand` and the ask `TextButton` (chat icon, 48 dp, named) in `LandRow` after the details, before `Editar`.
4. `LandListScreen.kt`: measure the FAB (`onSizeChanged`) and size the end spacer from it; update KDoc and previews (one preview with `onAskAboutLand`).
5. `ChatHomeScreen.kt`: `focusQuestion` + `onQuestionFocusHandled`; `FocusRequester` on the composer field; one guarded request per `true`.
6. `App.kt`: `focusChatQuestion` flag; wire `onAskAboutLand` (`LandContextChosen`, flag, `openSection(AppSection.Assistant)`) and the chat focus params.
7. Grep the repository for each stat-card key and `LandSummarySection`; remove unreferenced keys and imports; fix tests that asserted card copy (`Superficie anotada`, `Resumen`, captions).
8. Tests: `LandSummaryLineTest`, `LandsFirstLayoutTest`, `AskAboutLandFlowTest`, ask-row test in `LandScreenInteractionTest`, focus test in `ChatHomeInteractionTest`.
9. Screenshots: wire `onAskAboutLand = {}` in `LandsShell` and the populated `land_list_*` captures; add `app_shell_lands_compact_light` and `app_shell_lands_compact_large_text` on both hosts; re-record populated-list goldens; open every changed PNG.
10. Durable docs per the contract; append evidence below.

## Verification plan

- `LandSummaryLineTest` (jvmTest, Compose, exact text): three lands mixed → `3 terrenos · 2,25 ha anotadas (en 2 de 3) · 1 285 olivos anotados (en 2 de 3)`; all known (two lands) → `(en 2 de 2)` on both; none known → `superficie sin datos · olivos sin datos`; one land with `1` ha and one tree → `1 terreno · 1 ha anotada (en 1 de 1) · 1 olivo anotado (en 1 de 1)`; one land, one tree, no surface → `1 terreno · superficie sin datos · 1 olivo anotado (en 1 de 1)`; surfaces summing to `1,00` from two lands → `1 ha anotada (en 2 de 2)`; query matching 2 of 3 → `2 de 3 terrenos · 1,5 ha anotadas (en 1 de 2) · 85 olivos anotados (en 1 de 2)`; query matching the only land → `1 de 1 terreno …`; punctuation-only query → unfiltered wording; no match, empty store, failed read → no line; no node with `Resumen`, `Superficie anotada` or `0 ha`.
- `LandScreenInteractionTest` ask row: control exists per land with content description `Preguntar sobre <nombre>`, visible text `Preguntar sobre este terreno`, height ≥ 48 dp, click reports exactly that land, list unchanged; absent when the callback is null; duplicate names each report their own land.
- `ChatHomeInteractionTest`: `focusQuestion = true` focuses `QUESTION_FIELD` (`assertIsFocused`) and calls the handler once; default `false` never takes focus.
- `AskAboutLandFlowTest` (`App(...)` with in-memory land storage, two lands, a counting `AnswerService`): from `Mis terrenos`, click `Preguntar sobre La Loma` → `Asistente` tab selected, bar text contains `La Loma`, question field focused, service calls = 0, stored lands unchanged; with `hola` typed in the chat first, the field still reads `hola`; with the search open and filtered, the ask leaves and the query is cleared on return.
- `LandsFirstLayoutTest`: two-land fixture in the shell (or `LandListScreen` in a 360 dp × content-height box, recorded in evidence) at 1× → first land's name and `Zona: …` `assertIsDisplayed()` with `useUnmergedTree = true`, no scrolling; at 1× and 2× with one and three lands, after `performScrollTo` on the last card's last control, its bottom ≤ the FAB's top (`getBoundsInRoot`).
- Focused block: `./scripts/init.sh --feature lands_list_lands_first` — passes.
- Screenshots: review `app_shell_lands_compact_light` (first card name and zone above the fold, DAT pill and search icon present, FAB clear) and `_large_text` (line wraps, no clipping) on both hosts.
- E2E: no persistent E2E command covers Compose UI; the `App(...)`-level Compose test covers the cross-tab flow.

## Evidence to capture

- Each focused command with a one-line result; names of new tests and their pass counts.
- List of re-recorded and added goldens per host, and confirmation that empty/no-results goldens are byte-identical.
- The retired string keys and the grep that proved them unreferenced.
- The content height used by the fold test, if not hosted in the shell.

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

2026-12-01, implementer.
- `./scripts/init.sh --feature lands_list_lands_first` — passed (jvm tests for `lands.*`, `ChatHomeInteractionTest`, `LandContextBarInteractionTest`; both host compiles; Desktop and Android screenshot verify; grep gates).
- New tests: `LandSummaryLineTest` 11 passed, `AskAboutLandFlowTest` 3 passed, `LandsFirstLayoutTest` 2 passed (fold test hosted in the full `App` shell at 360x800 dp, 1x text; end-clearance at 1 and 3 lands, 1x and 2x text); `LandScreenInteractionTest` 10 passed (2 new ask-row tests); `ChatHomeInteractionTest` 14 passed (1 new focus test).
- `./scripts/init.sh --fast` — passed (gradle-jvm-test ok, backend-tests 3654 passed / 9 skipped, harness-tests 23 passed, offline evaluators ok).
- Goldens (each opened after recording): added `app_shell_lands_compact_light`, `app_shell_lands_compact_large_text` on both hosts; re-recorded Desktop `land_list_light`, `_light_phone`, `_recovery_{light,dark}`, `_recovery_{light,dark}_phone`, `_search_filtered`, `app_shell_lands_rail_dark`, `app_shell_lands_search_open_light`; Android the same minus `land_list_light_phone`. Empty and no-results goldens unchanged (no diff). On-disk images: 79 Desktop / 70 Android.
- Retired keys: `land_summary_{title,scope_all,scope_filtered,count_label,surface_label,surface_value,trees_label,trees_value_one,trees_value_other,no_data}` and six `*_caption*` plurals; `grep -rn land_summary_ shared` shows only `land_summary_line_*` remain; `ManijeroStatCard` kept in `design/`.
- Not run: `--verify` (Android/Desktop app packaging untouched; only shared Compose and tests changed, both host compiles and screenshot tiers pass).

## Validator checklist

- [ ] Scope matches the contract; no change to `ChatHomeState`, the land context bar, `LandSummary`/`LandSearch`/`LandListState`, `design/`, `cuaderno/`, contracts or backend.
- [ ] Every summary-line case in scenario 2 renders exactly the Copy-table wording, with `anotada(s)`/`anotado(s)` agreeing in gender and number (owner decision 2026-12-01); no zero for an unknown value; no line over zero shown lands.
- [ ] Ask action: visible text, accessible name with the land, 48 dp, before `Editar`; selects `Asistente` with that land in the bar and the field focused; nothing sent or written; typed draft kept.
- [ ] Lands above the fold at 360×800 1× text; FAB never covers the last control at 1× and 2× text.
- [ ] Search, DAT pill, `Cuaderno` link, `Terrenos eliminados`, recovery, confirmation and `Añadir terreno` unchanged; all-lands card untouched on the `Cuaderno` tab.
- [ ] Only populated-list goldens changed; two new shell captures per host reviewed.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature lands_list_lands_first`.
- [ ] Durable documentation impact followed (ARCHITECTURE clause, lands constraints, DESIGN, screenshot doc; the risks row keeps its reliance on `anotado` and only its card/`Sin datos` wording changes); nothing restated across files.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly. No owner walkthrough: validator accept is final.
