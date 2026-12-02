# Show lands first in Mis terrenos with a one-line summary and an ask action

## Source metadata

- `id`: `lands_list_lands_first` · `area`: `lands` · `depends_on`: `land_search_and_summary`, `lands_screens_refresh`, `chat_land_context_bar` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: `Mis terrenos` opens on the lands themselves. The three summary stat cards become one text line above the list that keeps the "counted only where noted" meaning, and each land card gains `Preguntar sobre este terreno`, which opens `Asistente` with that land chosen in the land context bar and the question field focused, sending nothing.
- Verification: shared Compose tests for every summary-line case, the ask action (name, 48 dp, chosen land, focus, nothing sent), lands above the fold and floating-action clearance at 2× text; phone screenshots on both hosts at 1× and 2× text; both host compiles. Commands in Focused verification.
- Notes: from the owner-approved brief [`docs/design/direction-b/lands_list_lands_first.brief.md`](../design/direction-b/lands_list_lands_first.brief.md) and [DESIGN.md](../../DESIGN.md) "Direction B" → "Mis terrenos". Owner decisions 2026-12-01: lands come first; the stat cards become one line; one ask action per land; search, the DAT pill, the per-land `Cuaderno` link and the floating `Añadir terreno` stay. Owner decision 2026-12-01 (coordinator): the line keeps the word `anotado`, agreeing in gender and number (`1,5 ha anotadas`, `1 ha anotada`, `85 olivos anotados`, `1 olivo anotado`). **The all-lands Cuaderno card is not on this screen**: [`cuaderno_home_tab`](cuaderno_home_tab.md) moved it to the `Cuaderno` tab, so it "stays" by staying there unchanged and needs no placement decision here. No new dependency. **No owner walkthrough: validator accept is final.**

## Goal

Put the person's lands on the first screen of `Mis terrenos`, keep the summary honest in one line, and make asking about one land a single tap that never sends anything by itself.

## Non-goals

- No change to land fields, the add/edit/remove/restore forms, backup, search matching or the search top bar, the land store, or `LandSummary`/`summarizeLands` meaning.
- No change to the `Cuaderno` tab, the all-lands card, the per-land `Cuaderno` link, the DAT pill, or the floating `Añadir terreno` (beyond its end clearance).
- No change to `ChatHomeState`, `/ask`, `contracts/`, `backend/`, the land context bar or its chooser; the ask action only uses the accepted `LandContextChosen` entry point.
- No question pre-filled, no automatic send, no stored choice.

## Job story

When I look at my lands and wonder something about one of them, I want to see them straight away and ask about that land in one tap, so I do not have to scroll past figures or pick the land again in the chat.

## Acceptance Scenarios

### 1. Lands above the fold

Given two or more lands, no recovery notice and no confirmation · When `Mis terrenos` is shown in the app shell on a 360×800 dp phone at 1× text · Then the first land card's name and `Zona: …` line are visible without scrolling, under the one summary line (`2 terrenos · 1,5 ha anotadas (en 1 de 2) · 85 olivos anotados (en 1 de 2)` for the two-land fixture) · And no `Resumen` heading or stat card remains.

### 2. The summary line, every case

Given the shown set (every land for a blank query, only matches for an active one) · Then the line is `<count> · <surface> · <trees>` joined by ` · `, built from the Copy table:
- count: `N terrenos` (`1 terreno`); with a query active `n de M terrenos` (`1 de 1 terreno`), pluralized on `M`;
- surface: known on `k ≥ 1` shown lands → `<total> ha anotadas (en k de n)`, or `1 ha anotada (en k de n)` when the rounded total is exactly 1; known on none → `superficie sin datos`;
- trees: known on `k ≥ 1` → `<total> olivos anotados (en k de n)`, or `1 olivo anotado (en k de n)` when the total is 1; none → `olivos sin datos`;
- `n` is the shown count; the denominator appears whenever a total appears, including `(en 2 de 2)` and `(en 1 de 1)`; totals use `formatHectares` and `formatTreeCount` (`2,25 ha anotadas`, `1 285 olivos anotados`); a value is never `0 ha`/`0 olivos` and never inferred from another attribute; the count part carries no `anotado`.
Examples: three lands `1,5`/`0,75`/none ha and `85`/none/`1 200` trees → `3 terrenos · 2,25 ha anotadas (en 2 de 3) · 1 285 olivos anotados (en 2 de 3)`; none known → `3 terrenos · superficie sin datos · olivos sin datos`; one land with `1` ha and one tree → `1 terreno · 1 ha anotada (en 1 de 1) · 1 olivo anotado (en 1 de 1)`; one land with one tree and no surface → `1 terreno · superficie sin datos · 1 olivo anotado (en 1 de 1)`; query matching two of three → `2 de 3 terrenos · 1,5 ha anotadas (en 1 de 2) · 85 olivos anotados (en 1 de 2)`; query matching the only land → `1 de 1 terreno · …`.
Given no match, an empty store or a failed read · Then there is no line (the accepted no-results panel, empty state and retry stay as they are).

### 3. Ask about this land

Given a land card · Then, after its details and before `Editar`, it offers a full-width text button with the chat icon and the visible text `Preguntar sobre este terreno`, at least 48 dp tall, whose accessible name is `Preguntar sobre <nombre>` (`Preguntar sobre Los Olivos`) · When it is activated (touch, Enter or Space) · Then the `Asistente` tab is selected, the land context bar shows that land, and the question field has focus · And no request is sent, any question already typed stays as it was, and no land, store or setting is written · And leaving `Mis terrenos` this way closes and clears the land search exactly as any other exit does.

### 4. Nothing hidden by the floating action

Given the floating `Añadir terreno` · When the list is scrolled to its end at 1× and 2× text on a 360 dp phone · Then the last card's last control ends above the floating action's top edge.

### 5. Everything else unchanged

Given the populated, filtered, no-results, empty, failed-read and recovered states · Then title, description, recovery callout, `Terrenos eliminados` link, confirmation, rows, chips, `Editar`, `Quitar`, `Cuaderno`, search, DAT pill and `Añadir terreno` behave and read exactly as accepted; only the summary presentation and the new action differ.

## Technical approach

- **Summary line.** In `lands/LandListScreen.kt`, replace the private `LandSummarySection` (header + three `ManijeroStatCard`s) with a private `LandSummaryLine(summary, savedTotal, filtered)`: one `Text`, `bodyLarge`, `onSurfaceVariant`, full width, wrapping (never clipped), not a heading and not a live region. Parts are resolved with `pluralStringResource`/`stringResource` and joined with ` · ` exactly as `LandDetails` joins its unknown labels. `filtered` keeps using `hasSearchTokens`; the inputs stay `summarizeLands(matches)` and `state.lands.size`. `LandListContent` drops `wideWindow`.
- **Ask action.** `LandListScreen` gains `onAskAboutLand: ((Land) -> Unit)? = null` (null → no button, so previews and older callers are unchanged), passed to `LandRow` like `onOpenCuaderno`. The button follows the `Cuaderno` link's pattern: `TextButton`, `fillMaxWidth`, `heightIn(min = ManijeroLayout.MinTouchTarget)`, `contentDescription` from `land_list_ask_description`, plus a decorative `ManijeroIcon(Res.drawable.ic_chat, contentDescription = null)`.
- **Focus.** `ChatHomeScreen` gains `focusQuestion: Boolean = false` and `onQuestionFocusHandled: () -> Unit = {}` (the `focusLandId`/`onFocusHandled` pattern of the Cuaderno tab). `ChatComposer` attaches a `FocusRequester` to the question field; a `LaunchedEffect(focusQuestion)` requests focus once (guarded with `runCatching`, as the chooser does) and calls `onQuestionFocusHandled`.
- **Wiring (`App.kt`).** `var focusChatQuestion by remember { mutableStateOf(false) }`. `LandListScreen(onAskAboutLand = { land -> conversation.onAction(ChatHomeAction.LandContextChosen(land.id)); focusChatQuestion = true; openSection(AppSection.Assistant) })`; `ChatHomeScreen(focusQuestion = focusChatQuestion, onQuestionFocusHandled = { focusChatQuestion = false })`. The accepted chat-entry read and `ActiveLandsRead` then keep the choice (or reset it if the land vanished).
- **Clearance.** Replace the fixed `AddActionClearance = 72.dp` spacer with the floating action's measured height (`onSizeChanged`, converted with `LocalDensity`) plus its bottom padding (`ManijeroSpacing.Comfortable`) plus `ManijeroSpacing.Small`; keep 72 dp as the value before the first measurement.
- **Copy.** Add only the Copy-table keys. Singular/plural of the values is chosen in code like today's tree value: surface `_one` when `surfaceTotal == 1.0` (already rounded by `summarizeLands`), trees `_one` when `treeTotal == 1L`. Remove the keys only the stat cards used (`land_summary_title`, `_scope_all`, `_scope_filtered`, `_count_label`, `_surface_label`, `_surface_value`, `_trees_label`, `_trees_value_one/other`, `_no_data` and the six `*_caption*` plurals) once a repository grep shows no other reference. `ManijeroStatCard` stays in `design/` for the component gallery.
- Rules: [lands constraints](../constraints/lands.md) "Land list search and summary"; [client-chat constraints](../constraints/client-chat.md) "Client land context" (unchanged: one chosen land sends `mode: selected` for that land only).

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt` — modify: summary line, ask action, measured clearance, KDoc, previews.
- `.../chat/ChatHomeScreen.kt` — modify: `focusQuestion` / `onQuestionFocusHandled`, focus requester on the field.
- `.../App.kt` — modify: ask wiring and the one-shot focus flag.
- `shared/src/commonMain/composeResources/values/strings.xml` — add the Copy keys; retire the unreferenced stat-card keys.
- Tests (jvmTest, package `lands` unless noted): new `LandSummaryLineTest.kt`, `LandsFirstLayoutTest.kt`, `AskAboutLandFlowTest.kt`; update `LandScreenInteractionTest.kt` and any test asserting removed card copy; `chat/ChatHomeInteractionTest.kt` (focus parameter).
- Screenshots: Desktop `screenshots/LandListScreenshotsTest.kt`, `AppShellScreenshotsTest.kt`; Android `LandListAndroidScreenshotsTest.kt`, `AppShellScreenshotsTest.kt` — wire `onAskAboutLand = {}`, add `app_shell_lands_compact_light` and `app_shell_lands_compact_large_text` (360×800, 2× text) per host, re-record only goldens that render a populated list.
- Docs per Durable documentation impact. Do not change `ChatHomeState.kt`, `ChatConversation.kt`, `chat/LandContextBar.kt`, `lands/LandSummary.kt`, `lands/LandSearch.kt`, `lands/LandListState.kt`, `design/`, `cuaderno/`, `contracts/`, `backend/`, `knowledge/`, Gradle files or platform entry points.

## Copy

| Key | Spanish |
|---|---|
| `land_summary_line_count` (plurals on N) | one `%1$d terreno` · other `%1$d terrenos` |
| `land_summary_line_count_filtered` (plurals on M) | one `%1$d de %2$d terreno` · other `%1$d de %2$d terrenos` |
| `land_summary_line_surface_one` | `%1$s ha anotada` |
| `land_summary_line_surface_other` | `%1$s ha anotadas` |
| `land_summary_line_trees_one` | `%1$s olivo anotado` |
| `land_summary_line_trees_other` | `%1$s olivos anotados` |
| `land_summary_line_partial` | `%1$s (en %2$d de %3$d)` |
| `land_summary_line_surface_none` | `superficie sin datos` |
| `land_summary_line_trees_none` | `olivos sin datos` |
| `land_list_ask` | `Preguntar sobre este terreno` |
| `land_list_ask_description` | `Preguntar sobre %1$s` |

`_partial` wraps the value (`1,5 ha anotadas (en 1 de 2)`). The separator ` · ` is joined in code.

## Visual design impact

UI involved: yes. `Mis terrenos` populated and filtered states lose the `Resumen` header and the stat-card grid (one column on phones, three from 840 dp) and gain one wrapping text line; each land card gains one text-button row with the chat icon. DESIGN.md "Direction B" → "Mis terrenos", "Layout and interaction" (floating action) and "Shared component layer" apply. No new token, colour, icon or component. At 2× text the line may take four or five lines; it is reviewed in the large-text capture, not hidden.

## Durable documentation impact (required)

- `ARCHITECTURE.md`: update — the `Mis terrenos` clause gains "and one `Preguntar sobre este terreno` action that opens `Asistente` through `ChatHomeAction.LandContextChosen`"; no new boundary.
- `docs/constraints/lands.md`: update — "Land list search and summary": the summary is one line; every total MUST read `anotada(s)`/`anotado(s)` and MUST carry `(en x de y)` over the shown lands, the filtered count reads `x de y terrenos`, nothing annotated reads `superficie sin datos` / `olivos sin datos`, never a zero; no line over zero shown lands. Ask action MUST NOT send or write anything.
- `docs/constraints/client-chat.md`: not needed — the entry point is the accepted `LandContextChosen`, which never sends.
- `DESIGN.md`: update — mark "Mis terrenos" adopted with the line shape, the ask button and its accessible name; the floating-action clearance is measured, so it holds at 2× text.
- `docs/risks-and-open-questions.md`: keep the "Summary totals read as a verified…" row and its reliance on `anotado`; only change "every card carries" to "the summary line carries" and `Sin datos` to `superficie sin datos` / `olivos sin datos`.
- `docs/screenshot-regression.md`: update the capture list and counts. `AGENTS.md`, `CONTEXT.md`, `docs/domain-model.md`: not needed — no new term or concept.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.lands.*' --tests 'com.jamarglex.manijero.chat.ChatHomeInteractionTest' --tests 'com.jamarglex.manijero.chat.LandContextBarInteractionTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest'
screen="$REPO_ROOT/shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt"
strings="$REPO_ROOT/shared/src/commonMain/composeResources/values/strings.xml"
if grep -n 'ManijeroStatCard' "$screen"; then echo "stat cards still on Mis terrenos" >&2; exit 1; fi
for key in land_summary_line_surface_one land_summary_line_surface_other land_summary_line_trees_one land_summary_line_trees_other land_summary_line_partial land_summary_line_surface_none land_summary_line_trees_none land_list_ask land_list_ask_description; do
  grep -q "<string name=\"$key\"" "$strings" || { echo "missing string: $key" >&2; exit 1; }
done
for key in land_summary_line_count land_summary_line_count_filtered; do
  grep -q "<plurals name=\"$key\"" "$strings" || { echo "missing plurals: $key" >&2; exit 1; }
done
```
<!-- verify:end -->

## Appendix

See [`lands_list_lands_first.appendix.md`](../archive/specs/lands_list_lands_first.appendix.md) for research, plan, evidence, and the validator checklist.
