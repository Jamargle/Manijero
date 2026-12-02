# Tidy Mis terrenos and Cuaderno headings, fold Cuaderno sections on phones, and keep record lists in date order

## Source metadata

- `id`: `cuaderno_screens_tidy` · `area`: `cuaderno` · `depends_on`: `lands_list_lands_first`, `cuaderno_home_tab`, `cuaderno_campaign_comparison` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: `Mis terrenos` loses its big heading and shows `Terrenos eliminados` after the last land card. `Cuaderno` loses its `Cuaderno de campaña` heading and reads top to bottom: campaña selector with its scope line, the all-lands section, the per-land section; on a phone the two sections fold. Every gasto, ingreso and entrega list is in one stated date order.
- Verification: focused shared tests for the list order on every list, the fold model, the Cuaderno home folds and the removed-link position; screenshot captures of both screens at 360 dp 2× text and wide; both host compiles. Commands are in Focused verification.
- Notes — source: the owner-approved brief [`docs/design/cuaderno-refinements/cuaderno_screens_tidy.brief.md`](../design/cuaderno-refinements/cuaderno_screens_tidy.brief.md); its "Owner decisions (2026-12-02)" are final and are not reopened. **No owner walkthrough: validator accept is final.** The add actions on the all-lands section are `cuaderno_shared_records`'s, the add-campaña action is `cuaderno_add_campaign`'s.

## Goal

Make the two busiest screens quieter and easier to scan: no heading that repeats the tab, the controls in the order a person uses them, the long per-land list out of the way on a phone, and every record list in the order a person expects.

## Non-goals

- No change to totals, charts, comparison, forms, record storage, store format, backup, campaña rules, `AllLandsController`/`AllLandsState`, or the all-lands detail screen (`AllLandsDetailScreen` keeps its own selector).
- No new route, tab, icon asset, dependency, Gradle change, clock read, or persistence: the fold state lives in memory for the session only.
- No creation timestamp on records and no store migration; "most recently entered" is derived from stored order.
- No change to the one-line land summary, the land search, `Preguntar sobre`, `Editar`, `Quitar`, `Cuaderno` link, DAT pill or `Añadir terreno` behavior.
- No change to the top bar or tab labels; the tab bar and top bar stay as accepted.

## Job story

When I open `Mis terrenos` or `Cuaderno`, I want to land on the thing I came for without a repeated title or a long list in the way, and to see my latest entries first, so I can find and add records quickly.

## Acceptance Scenarios

### 1. Mis terrenos starts with the description

Given the land list in any state (populated, filtered, no results, empty, failed read, recovered) · Then no `Mis terrenos` heading text is drawn in the content; the first content line is `Estos son los terrenos guardados en este dispositivo.` followed by the recovery notice, confirmation and list exactly as accepted · And the tab and screen reader still name the screen through the shell's `Mis terrenos` tab.

### 2. `Terrenos eliminados` sits after the last land card

Given the land store was read and `onOpenRemovedLands` is wired · Then the `Terrenos eliminados` link is a full-width 48 dp text button placed after the last land card (after the no-results panel or empty state when those show), never above the lands · And it is not filtered by the search: it shows for an empty search result and for any query · And when scrolled to the end at 1× and 2× text the link ends above the floating `Añadir terreno` with nothing overlapping · Given the list read failed · Then the link still shows where it showed before, after `Reintentar`, so a removed land stays findable.

### 3. Cuaderno reads in one order, without the old heading

Given two active lands and a stored campaña · When `Cuaderno` is shown · Then in reading order: the description `Apunta la aceituna entregada, el dinero recibido y los gastos de cada terreno.` (no `Cuaderno de campaña` heading), the campaña selector, its scope line `Campaña 2026/2027`, the all-lands section (`Cuaderno de todos tus terrenos`: the three figures, the estimate sentence, the empty-campaña note when it applies, `Ver el desglose por terreno`), then the per-land section (`Cuadernos por terreno` and one card per active land) · And choosing another campaña in the selector still changes the all-lands figures, scope line and note exactly as before; the selector and scope line are outside the all-lands section so they stay visible when it is folded.

### 4. Failure and empty states claim nothing

Given the cuaderno cannot be read · Then the selector, scope line, figures and `Sin datos` are absent, `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar` shows at that place (not foldable, so a failure is never hidden), and the per-land section still renders from the land store · Given the land store cannot be read · Then the selector, scope line and all-lands section are absent (as accepted) and the per-land section shows its own failure with `Reintentar` · Given no active land · Then the per-land section shows the accepted `Todavía no hay terrenos…` sentence.

### 5. On a phone both sections fold

Given the content width is below `WideWindowBreakpoint` · Then each of the two section headers is a button at least 48 dp tall, full width, with the section title, a decorative arrow (`ic_arrow_up` when open, `ic_arrow_down` when closed), heading semantics, and a state description `Abierta` or `Cerrada` read by screen readers · And on first show the all-lands section is open and the per-land section is closed · When the person taps a header · Then that section opens or closes and its state description changes; the other section is untouched · And the choice survives going to a record screen, `Resumen` or the all-lands detail and back, and switching tabs and back, while the app stays open; a restart returns to the defaults.

### 6. On wide windows nothing folds

Given the content width is at or above `WideWindowBreakpoint` · Then both sections are always open, their titles are plain headings (no button, no arrow, no state description), and the stored fold state is ignored but not lost when the window narrows again.

### 7. A land focus request opens the per-land section

Given a phone width, the per-land section closed, and `Mis terrenos`' `Cuaderno` link for land X (`focusLandId`) · When `Cuaderno` opens · Then the per-land section is open (and stays open afterwards) and land X's card is brought into view as accepted · Given the id names a land that is no longer listed · Then nothing opens or scrolls because of it (the accepted no-op).

### 8. One date order on every record list

Given a land's `Gastos`, `Aceituna entregada`, `Dinero recibido` lists and the all-lands general-gastos list · Then rows run newest date first; for records on the same date the most recently entered comes first, meaning the reverse of stored order (creating appends; editing a record keeps its place; so an edited old record does not jump up) · And the order is independent of the selected campaña, row count or text size, and totals, counts and pending-prueba logic are unchanged.

### 9. Large text and narrow screens

Given 360 dp at 2× text · Then the section headers, selector, scope line and the `Terrenos eliminados` link wrap by word, keep 48 dp targets, and nothing overlaps or is clipped.

## Technical approach

- **Fold model (pure).** New `cuaderno/CuadernoFolds.kt`: `enum class CuadernoSection { ALL_LANDS, PER_LAND }`; `data class CuadernoFolds(allLandsOpen = true, perLandOpen = false)` with `isOpen(section, wide)` (always true when `wide`), `toggled(section)` and `opened(section)`. `CuadernoHomeState` gains `folds: CuadernoFolds = CuadernoFolds()`.
- **State holder.** `App.kt` keeps `var cuadernoFolds by remember { mutableStateOf(CuadernoFolds()) }` next to `viewedCampaign` (in memory, never `rememberSaveable`, never stored) and passes it with an `onToggleSection` callback; the `Cuaderno` link handler that sets `focusLandId` also sets `cuadernoFolds = cuadernoFolds.opened(PER_LAND)`. `CuadernoHomeScreen` additionally renders the per-land section open whenever `focusLandId` resolves to a listed land, so the first frame already contains the card to bring into view.
- **Cuaderno screen.** `CuadernoHomeScreen` reads the content width from a `BoxWithConstraints` (as `LandListScreen`/`screenHorizontalPadding` do) and compares it with `WideWindowBreakpoint`. Drop the heading `Text`. Render `CampaignSelector` and the `all_lands_scope` line directly from `AllLandsCardState` (campaigns, today, selected, campaignLabel). `AllLandsCard` loses its heading, selector, scope line and `onSelectCampaign`, becoming the section body (figures, empty note, `Ver el desglose por terreno`); the section header is the new `cuaderno/ui/CuadernoSectionHeader.kt` (title, open, foldable, onToggle) used for both sections: a `clickable(role = Button)` row with `stateDescription` and `heading()` when foldable, `ManijeroSectionHeader` as today when not. A closed section composes no body.
- **Mis terrenos.** In `LandListScreen`, delete the heading `Text`; move the existing removed-link block from above the confirmation to after the `when` that renders the failed/empty/populated content and before the end-clearance `Spacer`. The measured `endClearance` already keeps the last control above the floating action.
- **List order (pure).** New `cuaderno/CuadernoRecordOrder.kt`: `internal fun <T> List<T>.newestFirst(date: (T) -> CuadernoDate): List<T> = asReversed().sortedByDescending(date)` (a stable sort, so same-date rows keep the reversed stored order). `GastosController`, `EntregasController` and `IngresosController` replace their `sortedByDescending { it.date }` with it; the all-lands general list is `GastosController` with `general = true`, so it follows.
- **Copy.** Two new keys in `strings.xml`: `cuaderno_section_open` = `Abierta`, `cuaderno_section_closed` = `Cerrada`. Remove `cuaderno_home_title` and `chat_home_lands` once nothing references them.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{CuadernoFolds.kt,CuadernoRecordOrder.kt}` — create; `cuaderno/{CuadernoHomeState.kt,GastosController.kt,EntregasController.kt,IngresosController.kt}` — modify.
- `cuaderno/ui/CuadernoSectionHeader.kt` — create; `cuaderno/ui/{CuadernoHomeScreen.kt,AllLandsDetailScreen.kt}` — modify (screen, `AllLandsCard`, previews incl. a folded and a wide one).
- `lands/LandListScreen.kt` — modify; `App.kt` — modify (fold state, focus open, new parameters); `composeResources/values/strings.xml` — copy keys only.
- Tests: `commonTest/.../cuaderno/{CuadernoFoldsTest,CuadernoRecordOrderTest}.kt` (create), `{GastosControllerTest,EntregasControllerTest,IngresosControllerTest}.kt` (extend: same-date order, edit keeps place); `jvmTest/.../cuaderno/{CuadernoHomeInteractionTest,AllLandsScreenInteractionTest,GastosScreenInteractionTest,ResumenScreenInteractionTest}.kt` (extend or update the old heading assertion), `cuaderno/CuadernoFoldNavigationTest.kt` (create), `lands/LandsFirstLayoutTest.kt` (extend); `jvmTest/.../screenshots/{CuadernoHome,LandList}ScreenshotsTest.kt` and `androidHostTest/.../screenshots/{CuadernoHome,LandList}AndroidScreenshotsTest.kt` (extend); goldens as named in the appendix.
- Not expected: `AllLandsController.kt`, `AllLandsState.kt`, `CampaignSelector.kt`, `CuadernoTotals.kt`, repository, store, backup, navigation table, record screens, drawables, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. Rules: [DESIGN.md](../../DESIGN.md) "Direction B" (Mis terrenos bullet), "MVP surface intent" (Cuaderno bullet), "Icon set", "Accessibility and validation" (48 dp targets, state announced, no colour-only meaning). Folded headers use `onSurface` text and the existing arrow glyphs at `ManijeroIconSize.Inline`. Previews and captures: Cuaderno at 360 dp 2× text with the default folds and with both open, Cuaderno wide, `Mis terrenos` at 360 dp 2× text and wide.

## Durable documentation impact (required)

- `DESIGN.md`: update — "Mis terrenos" bullet (no big heading, `Terrenos eliminados` after the last card); "Cuaderno" bullet (order: description, selector and scope, all-lands section, per-land section; phone fold defaults, 48 dp button headers announcing `Abierta`/`Cerrada`, session-only state, wide never folds, focus opens per-land); "Icon set" notes the two arrows also mark an open/closed section.
- `docs/constraints/cuaderno.md`: update — one MUST: every gasto, ingreso and entrega list MUST show the newest date first and, on the same date, the most recently entered first (reverse of stored order); no creation timestamp is added.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — new captures and re-recorded frames per host.
- `ARCHITECTURE.md`, `AGENTS.md`, `CONSTRAINTS.md`, `CONTEXT.md`, `docs/domain-model.md`, `docs/owner-guide/`, `docs/risks-and-open-questions.md`: not needed — no boundary, workflow, index row, term, owner command or risk changes. The accepted `docs/specs/cuaderno_home_tab.md` is history and is not edited.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests 'com.jamarglex.manijero.AppLaunchTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim)

| Key | Text |
|---|---|
| `cuaderno_section_open` · `cuaderno_section_closed` | Abierta · Cerrada |

## Appendix

See [`cuaderno_screens_tidy.appendix.md`](cuaderno_screens_tidy.appendix.md) for research, plan, evidence, and the validator checklist.
