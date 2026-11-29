# Cuaderno as the tab the app opens on

## Source metadata

- `id`: `cuaderno_home_tab` · `area`: `cuaderno` · `depends_on`: `all_lands_summary`, `land_entregas_income` (accepted) · `status` at planning: `not_started`
- User-visible behavior: the app opens on a new `Cuaderno` tab that shows the all-lands summary and, under it, one card per active land with its four accesses (`Resumen`, `Aceituna entregada`, `Dinero recibido`, `Gastos`). Tabs read `Mis terrenos · Cuaderno · Asistente · Ajustes`; `Mis terrenos` keeps land management and gives each land one `Cuaderno` link that opens that tab with the land in view.
- Verification: focused route-table, home-screen and land-list tests, both host compiles, and the re-recorded shell, land-list and icon-board captures plus two new captures per host; commands in Focused verification.
- Notes — owner decisions 2026-11-29: the cuaderno block is *moved*, never duplicated; `Cuaderno` opens by default; the tab exists only when a cuaderno store is injected. This delivery's siblings are referenced, not duplicated: `dat_topbar_access` (DAT badge in the top bars of `Mis terrenos` and `Cuaderno`), `cuaderno_form_defaults` (form date/`Vuelo`/campaña defaults), `cuaderno_income_categories` (categories and their store/backup versions).

## Goal

Put the cuaderno where the person opens the app, so writing down the harvest never requires passing through land management, and leave `Mis terrenos` about the lands themselves.

## Non-goals

- No new record, total, campaña rule, form default, category, store field, format version, repository method, or backup change; the siblings own those.
- No DAT badge, menu item, or top-bar control here: `dat_topbar_access` owns the badge on this tab's top bar.
- No second copy of the all-lands card, of the four per-land entries, or of the land search, and no change to `AllLandsCard`, `LandCuadernoButtons`, `CuadernoScaffold`, or the detail screens.
- No `Resumen` figures on the per-land cards, no per-land total on the tab, no removal, add, edit, or restore of a land outside `Mis terrenos`.
- No new Gradle module or dependency, no `expect`/`actual`, no new clock read in `commonMain`, no persistence of the tab or of the focused land.

## Job story

When I open the app to write down what I harvested or spent, I want the cuaderno in front of me and every land one tap away, so I do not have to go through the list of lands first.

## Acceptance Scenarios

### 1. The app opens on the cuaderno, in the agreed order

Given a land store and a cuaderno store · When the app starts · Then the `Cuaderno` tab is selected and the screen is its top-level screen (brand mark and `Manijero` in the top bar, no up arrow, tab bar or rail visible), and the tabs read `Mis terrenos`, `Cuaderno`, `Asistente`, `Ajustes` in that order with a visible label and its own icon each.

### 2. The Cuaderno screen shows the whole cuaderno

Given two active lands, one removed land and a stored campaña · When `Cuaderno` is shown · Then in reading order it reads the heading `Cuaderno de campaña`, the description `Apunta la aceituna entregada, el dinero recibido y los gastos de cada terreno.`, the all-lands card exactly as `all_lands_summary` defines it (its `Cuaderno de todos tus terrenos` heading, the shared selector, the three figures, the estimate sentence and `Ver el desglose por terreno`), then `Cuadernos por terreno`, then one card per **active** land in the order `Mis terrenos` lists them — the saved name, `Cuaderno de este terreno`, and the four buttons `Resumen`, `Aceituna entregada`, `Dinero recibido`, `Gastos`, each named after the land (`Gastos de El Llano`). The removed land appears in neither the card list nor a figure of its own, and no card is clickable.

### 3. Empty, unreadable and no-lands states claim nothing

Given no active land · Then the summary still renders when the cuaderno can be read, and the card section shows `Todavía no hay terrenos. Cuando añadas uno en Mis terrenos, aparecerá aquí con su cuaderno.` with no button, instead of an empty list of cards. Given the cuaderno cannot be read · Then the summary's place shows `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar`, no selector, no figure and no `Sin datos`, and the land cards still render from the land store. Given the land store cannot be read · Then the summary is absent (the accepted `all_lands_summary` rule) and the card section shows its own failure with `Reintentar`. Given no cuaderno store is injected · Then the `Cuaderno` tab does not exist and the app opens as it does today without one (`Mis terrenos` with a land store, `Asistente` with neither).

### 4. Mis terrenos keeps the lands and one link

Given the cuaderno store is present · When `Mis terrenos` is shown · Then the `Cuaderno de todos tus terrenos` card, its selector and `Ver el desglose por terreno` are gone from it, the four per-land buttons and `Cuaderno de este terreno` are gone from every row, and the heading, description, recovery notice, removed-lands link, search, summary, `Editar`, `Quitar` and `Añadir terreno` are unchanged. Each saved row ends with one `Cuaderno` link at least 48 dp tall whose accessible name is `Cuaderno de <name>`; with no cuaderno store wired the link is absent rather than dead.

### 5. The land link opens the tab with that land visible

Given a land at the bottom of a long list · When its `Cuaderno` link is activated · Then `Cuaderno` becomes the selected tab, no detail route opens, the campaña choice is unchanged, and the screen is scrolled just enough that the land's card is visible — without moving keyboard focus, adding a highlight, or opening the tab twice. Given the land was removed or renamed away in the meantime · Then the tab opens at the top with no card for it and no failure. Given the `Cuaderno` tab itself is tapped · Then the screen always opens at the top.

### 6. Tabs, back and details keep one owner

Given any cuaderno route (`Resumen`, `Aceituna entregada`/its forms, `Dinero recibido`/its forms, `Gastos`/its forms, the all-lands detail and the general-gasto forms) · Then `Cuaderno` reads as selected, the tab bar and rail are hidden, and both the up arrow and system back return to the `Cuaderno` screen (to their own list from a form, as today). The land-management routes stay under `Mis terrenos`; system back from `Mis terrenos` returns to `Cuaderno` and from `Cuaderno` lets the host close the app. `Asistente` keeps the platform default, and `Ajustes` still returns to the tab it was entered from.

### 7. Screen reader and 2× text

Given a screen reader · Then the screen heading is a real heading, `Cuadernos por terreno` is a heading, each land card announces its name once, the four buttons keep their `entry + land` accessible names and 48 dp targets, and the cards themselves are not focusable. Given 2× text on a 360 dp phone · Then the four buttons wrap inside the card instead of clipping, and the four tab labels stay visible (they wrap mid-word, as `docs/progress/known-limitations.md` already records for the compact bar).

## Technical approach

- **Routes.** `AppNavigation.kt`: `AppSection { Lands, Cuaderno, Assistant, Settings }` (declaration order is tab order) and `AppDestination.CuadernoHome`. `availableSections(landsAvailable, cuadernoAvailable)` omits `Cuaderno` without a cuaderno store and `Lands` without a land store; `initialDestination(landsAvailable, cuadernoAvailable)` is `CuadernoHome` when a cuaderno store exists and otherwise keeps today's rule (`LandList` with a land store, `Chat` with neither); `initialSection` follows it. `sectionDestination(Cuaderno) = CuadernoHome`. `tabForDestination` puts `CuadernoHome`, `Resumen`, `Entregas`/`AddEntrega`/`EditEntrega`, `Ingresos`/`AddIngreso`/`EditIngreso`, `Gastos`/`AddGasto`/`EditGasto`, `AllLandsDetail`/`AddGeneralGasto`/`EditGeneralGasto` under `Cuaderno`, and keeps `LandList`, `AddLand`, `EditLand`, `RemoveLand`, `RemovedLands`, `PermanentlyDeleteLand` under `Lands`. `backTarget`: `CuadernoHome` → `null`; `LandList` and the five cuaderno list/detail routes (`Resumen`, `Entregas`, `Ingresos`, `Gastos`, `AllLandsDetail`) → `CuadernoHome`; forms → their own list or the all-lands detail. `rememberedSectionAfterBack(CuadernoHome) = Cuaderno`; `showsUpNavigation(CuadernoHome) = false`; `screenTitleResource(CuadernoHome) = null`. Update the "three top-level places" doc comments with the code.
- **Shell.** `AppShell` takes `cuadernoAvailable: Boolean`, resolves `AppSection.Cuaderno` to `nav_cuaderno` and the new `ic_cuaderno`, and changes nothing else: bars, insets, search, menu, title and up arrow stay exactly as they are.
- **State.** New `cuaderno/CuadernoHomeState.kt`: `CuadernoHomeLand(id, name)`, `CuadernoHomeState(lands, landsFailed, allLands: AllLandsCardState?, cuadernoUnreadable, focusLandId)`, and the pure `cuadernoFocusIndex(lands, focusLandId): Int?`. `App` maps `landListState.lands` into `CuadernoHomeLand`, so `cuaderno/ui` never imports `lands.Land` and the layer dependency stays one way (`lands` → `cuaderno`).
- **Screen.** New `cuaderno/ui/CuadernoHomeScreen.kt`: one `ManijeroScreen`, the heading and description, the `AllLandsCard` reused unchanged, `ManijeroSectionHeader(heading = true)`, and one `ManijeroCard(Outlined)` per land holding the name and the `LandCuadernoButtons` reused unchanged. It reports the all-lands actions, one callback per entry and per land, and renders the states of scenario 3 with copy already accepted elsewhere. A card whose four callbacks are not wired renders no button, and with none wired the section renders no card, the same rule the land row follows today.
- **Scroll to one land.** The screen puts a `BringIntoViewRequester` on the focused land's card and, in a `LaunchedEffect(focusLandId)`, calls `bringIntoView()` once and reports it handled so `App` clears the id — the pattern `chat/ChatHomeScreen.kt` already uses. It needs no scroll state from `ManijeroScreen`, no `focusRequester`, no animation and no highlight; an unknown id is a no-op, and tapping the tab clears the id before navigating so the tab opens at the top.
- **Composition root.** `App` gains `cuadernoAvailable`, one `focusLandId` state, a `CuadernoHome` entry trigger (`readAllLands()` plus the guarded `readLands()`), the four per-land callbacks and `onOpenAllLands`/`onSelectAllLandsCampaign` moved from `LandListScreen` to the new screen, and the land link (`focusLandId = land.id`, `previousSection = Cuaderno`, `destination = CuadernoHome`). `Mis terrenos` stops reading or rendering the all-lands card.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/AppNavigation.kt` — modify: the section, the destination, four route tables, doc comments.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/AppShell.kt` — modify: `cuadernoAvailable`, label and icon mapping, previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoHomeState.kt` — create: the land projection, the screen state, the focus index.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CuadernoHomeScreen.kt` — create: the screen and its previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt` — modify: drop the card and the four callbacks, add `onOpenCuaderno`, update previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — modify: launch, availability, focus state, reads, route table.
- `shared/src/commonMain/composeResources/drawable/ic_cuaderno.xml` — create: one 24 dp outline glyph.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the six keys in the copy table and nothing else.
- `shared/src/commonTest/kotlin/com/jamarglex/manijero/{AppNavigationTest.kt,cuaderno/CuadernoHomeStateTest.kt,design/BrandVectorBoard.kt}` — extend: route tables, the new pure state, the new glyph's board entry.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/{cuaderno/CuadernoHomeInteractionTest.kt,lands/LandScreenInteractionTest.kt,cuaderno/*InteractionTest.kt,screenshots/*}` and the matching `shared/src/androidHostTest/.../screenshots/*` — create/extend as the appendix lists.
- Not expected: `cuaderno/ui/{AllLandsDetailScreen,LandCuadernoButtons,CuadernoScaffold}.kt`, `cuaderno/AllLands*.kt`, the stores, codecs, adapters, `design/` components, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. One new top-level surface, one new tab and one new glyph; no new component, token, colour, or spacing value. Components reused unchanged: `ManijeroScreen`, `ManijeroSectionHeader`, `ManijeroCard(Outlined/Tonal)`, `ManijeroCallout(Info/Danger)`, `TextButton`, `AllLandsCard`, `LandCuadernoButtons`, the 48 dp target and the non-clickable card rules ([DESIGN.md](../../DESIGN.md) "App shell", "Shared component layer", "Accessibility and validation"). The new glyph follows the 24 dp outline grid of "Brand vectors and iconography" and gets its `BrandVectorBoard` entry. Previews: the screen populated, no lands, unreadable cuaderno, failed land read, 360 dp at 2× text, wide; the land row with the one link; the shell with four tabs on the bar and on the rail. The four-tab bar at 2× text is the one visual regression this feature accepts: it is the `docs/progress/known-limitations.md` wrap limitation with one more label, not a clip.

## Durable documentation impact (required)

- `DESIGN.md`: update — "Icon set" becomes sixteen glyphs; "App shell" records the four tabs in order, the `Cuaderno` launch, which routes each tab owns and the new back rules; the `Cuaderno` bullet under "MVP surface intent" moves the all-lands card off `Mis terrenos` and turns the land card's four buttons into the one `Cuaderno` link.
- `docs/constraints/ui-shell.md`: update — sixteen `ic_*` glyphs; the tab row becomes `Mis terrenos`, `Cuaderno`, `Asistente`, `Ajustes`; MUST: the `Cuaderno` tab is omitted without a cuaderno store; the back rule becomes `Cuaderno` → host, `Mis terrenos` → `Cuaderno`, cuaderno details → `Cuaderno`.
- `ARCHITECTURE.md`: update — one clause: the cuaderno routes and the all-lands card are owned by the `Cuaderno` tab, `Mis terrenos` keeps land management and one link per land; no new boundary or dependency.
- `docs/screenshot-regression.md` and the baseline count in `docs/progress/known-limitations.md`: update — the new record paragraph, and 108 (58/50) becomes 112 (60/52); the 2× compact-navigation note now covers four labels.
- `docs/domain-model.md`, `CONTEXT.md`, `AGENTS.md`, `docs/constraints/cuaderno.md`, `docs/owner-guide/`, `feature_list.json`, `PROGRESS.md`: not needed here — no new term, rule, workflow, owner command, or status change; status is written on acceptance.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.AppNavigationTest' --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests 'com.jamarglex.manijero.navigation.*'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.BrandVectorBoardScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.BrandVectorBoardAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeAndroidScreenshotsTest'
```
<!-- verify:end -->

Goldens this feature owns: the five tab-bearing `app_shell_*` frames per host (`app_shell_help_compact_up_light` has no tab bar and must not change); every `land_list_*` frame per host (card and four buttons out, one link in); `brand_vector_board_light` and `brand_vector_board_dark` per host (the new glyph and its row); and two new captures per host from `CuadernoHome*ScreenshotsTest`. Every `all_lands_detail_*`, `entregas_*`, `ingresos_*`, `gastos_*` and `resumen_*` frame must stay byte-identical: those screens do not change. Each re-recorded or new frame is opened at full size before committing and the record paragraph states which frames moved and why, per [`docs/screenshot-regression.md`](../../docs/screenshot-regression.md).

## Copy table (new keys; pinned verbatim; everything else is reused unchanged — `all_lands_title`/`_scope`/`_open`/`_empty`, `cuaderno_section_caption`, `cuaderno_entry_*` and `cuaderno_entry_description` (so the land link reads `Cuaderno de El Llano`), `campaigns_read_failed`/`_retry` for an unreadable cuaderno, `land_list_load_failed`/`_retry` for a failed land read)

| Key | Text |
|---|---|
| `nav_cuaderno` | Cuaderno |
| `cuaderno_home_title` · `cuaderno_home_description` | Cuaderno de campaña · Apunta la aceituna entregada, el dinero recibido y los gastos de cada terreno. |
| `cuaderno_home_lands_title` | Cuadernos por terreno |
| `cuaderno_home_no_lands` | Todavía no hay terrenos. Cuando añadas uno en Mis terrenos, aparecerá aquí con su cuaderno. |
| `cuaderno_link` | Cuaderno |

## Appendix

See [`cuaderno_home_tab.appendix.md`](cuaderno_home_tab.appendix.md) for research, the plan, evidence and the validator checklist.
