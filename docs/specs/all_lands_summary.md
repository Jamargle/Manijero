# Show all-lands totals and record general expenses from the Terrenos screen

## Source metadata

- `id`: `all_lands_summary` · `area`: `cuaderno` · `depends_on`: `land_profitability`, `lands_screens_refresh` (accepted) · `status` at planning: `not_started`
- User-visible behavior: `Mis terrenos` opens with a card for the chosen campaña that shows the gastos, ingresos and estimated rentabilidad of every land together; tapping `Ver el desglose por terreno` opens a detail with one row per land plus the general gastos, and general gastos (belonging to no land) are recorded, changed and removed from there. The permanent-deletion warning now names how many gastos, entregas and ingresos go with the land, and the removal confirmation says the records are kept.
- Verification: focused shared totals/state/controller tests, deletion-warning and land-block tests, navigation tests, both host compiles, the re-recorded land-list captures and two new captures per host; commands are in Focused verification.
- Notes — owner decisions 2026-11-29: all-lands gastos include general gastos and every land's gastos, so a per-land row plus general gastos always equals the all-lands total; a general gasto is an ordinary `Gasto` with `landId == null`, entered with the same form and never counted in a land's totals; the deletion warning states counts before the existing confirmation, and ordinary removal keeps the records. Removed lands' records still count until the land is deleted for good.
- Store, units and derived totals are unchanged: [`cuaderno_local_store`](cuaderno_local_store.md). The shared campaña choice and the `cuaderno_line_*` copy are [`land_profitability`](land_profitability.md)'s. The list scaffold and gasto form are [`land_expenses`](land_expenses.md)'s and are reused, not forked.

## Goal

A person who wants the whole campaña in one figure can read it at the top of `Mis terrenos`, open the per-land breakdown when a total surprises them, and write down the expenses that belong to no land at all — while a permanent land deletion tells them exactly how many apuntes leave with it.

## Non-goals

- No change to a land's own `Gastos`/`Dinero recibido`/`Resumen`: general gastos never appear there.
- No income or entregas without a land; a general record is a gasto only.
- No per-campaign comparison, chart, export, date range, month grouping, search, filter, paging, totals on the chat or assistant side.
- No new store field, format version, repository method, codec, adapter, Gradle module, or dependency; no new `CuadernoScaffold` variant.
- No change to `landTotals`, `campaignTotals`, `generalGastosCents`, the stored fields of `CuadernoTotals`, or the purge order; the new helpers are pure additions in the same file.
- No clock read in `commonMain`, no persistence of the viewed campaña, no network, account, telemetry, or OS backup.

## Job story

When I want to know how the campaña is going across all my lands, and some of what I paid was not for one land in particular, I want the whole picture in one place and a way to write those shared expenses down, so the totals I read are the money I actually spent and not a sum that leaves things out.

## Acceptance Scenarios

### 1. The card sits at the top of `Mis terrenos` with the shared selector

Given a cuaderno store and clock injected and two saved lands · When `Mis terrenos` renders · Then under the description it reads `Cuaderno de todos tus terrenos`, then the shared campaña selector, then the card; the card is the same in the empty, populated and search-filtered states, is not filtered by the land search, and never becomes a clickable card — `Ver el desglose por terreno` is its own 48 dp `TextButton`. Given the land store failed to read, or no cuaderno store is injected · Then no card, no selector and no header are shown.

### 2. What the card shows, never `0 €`

Given the campaña `2026/2027` with 2 850,00 € of gastos (900,00 € of it general) and 4 450,00 € of ingresos · Then the card reads `Campaña 2026/2027`, `Gastos: 2 850,00 €`, `Ingresos: 4 450,00 €`, `Rentabilidad estimada: 1 600,00 €` and `cuaderno_rentabilidad_note`. Given the campaña has no apuntes · Then the three lines read `Sin datos`, `Sin datos`, `Sin datos`, the sentence is `Para calcularla hacen falta gastos e ingresos de esta campaña.`, and one line reads `Todavía no hay apuntes en la campaña 2026/2027.` Given only gastos · Then `Ingresos` and the rentabilidad read `Sin datos` with that sentence. Given an app with no campaña, no land and no record · Then the selector shows its accepted `Todavía no hay campañas.` line, the card shows the three `Sin datos` lines and no empty sentence, and `Ver el desglose por terreno` still opens the detail.

### 3. The breakdown adds up to the all-lands total

Given the detail is open · Then it reads the all-lands three figures first, then `Por terreno` with the line `Los gastos generales no son de un terreno: cuentan solo en el total de todos.` under that heading, then one card per active land in the same order as `Mis terrenos` with `Gastos: …`, `Ingresos: …` and `Rentabilidad estimada: …` (each `Sin datos` when absent) · And a land with no apunte of the campaña reads `Sin apuntes en esta campaña.` instead of three figures. Then the general gastos row, `Gastos generales (sin terreno)` with its amount, only when it exists · And the rows plus that row always equal the all-lands figures, including a removed land's records (its row carries `Terreno quitado`) and any record naming a land the app no longer lists (`Otros terrenos`).

### 4. A general gasto is an ordinary gasto with no land

Given the detail · When `Añadir un gasto general` opens · Then the form is the shared gasto form with date, category, description, optional amount, product lines and jornales, and its intro reads `Apunta un gasto que no es de un terreno concreto, como el seguro o la luz.` with no land named anywhere · And a valid save stores `landId = null`, shows `Gasto guardado.`, and the row appears under `Gastos generales` with `Total de gastos generales: …`. Then neither land's `Gastos` list, nor any Resumen, shows it, and the all-lands gastos grows by exactly that amount while no land row changes. Given a general row · Then `Cambiar` prefills it exactly and keeps its id, and `Quitar` shows `¿Quitar este gasto?` with the accepted `cuaderno_delete_body` and `Sí, quitar`/`No, dejarlo`, then `Gasto quitado.`; a refused write or delete shows the accepted failure and changes no total. Given no general gasto · Then the section reads `Todavía no hay gastos generales en la campaña 2026/2027.` above the primary action.

### 5. One campaña choice across card, detail and Resumen

Given the card shows `2025/2026` · When `Ver el desglose por terreno` opens · Then the detail's selector starts on `2025/2026`, and choosing `2026/2027` there updates the card on return and the next `Resumen` opened · And no surface writes the choice anywhere.

### 6. The deletion warning names what leaves with the land

Given a removed land with 3 gastos, 12 entregas and 2 ingresos across its campañas · When the `Borrar para siempre` confirmation opens · Then under `¿Seguro que quieres borrar para siempre el terreno …?` it reads `Se borrarán también los apuntes de este terreno en el cuaderno: 3 gastos, 12 entregas y 2 ingresos.`, then the details card and the two actions · And a land with no apunte reads `Este terreno no tiene apuntes en el cuaderno.` instead. The counts include every campaña, exclude general gastos and every other land, and are read once when the confirmation opens; if the cuaderno cannot be read the line reads `No se han podido contar los apuntes de este terreno en el cuaderno.` and the existing write-failure path still blocks the deletion. Given `Quitar terreno` · Then its confirmation adds `Quitar no borra sus apuntes del cuaderno: si lo recuperas, seguirán ahí.` and restoring the land brings them back unchanged.

### 7. A store that cannot be read claims nothing

Given the cuaderno cannot be read · When `Mis terrenos` renders · Then the card is absent and no figure, `Sin datos`, or `Todavía no hay apuntes` line is invented · And the detail shows only `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar`, which re-reads and renders the figures when it succeeds.

## Technical approach

- **One read-only controller for the whole picture.** `cuaderno/AllLandsState.kt` holds `AllLandsState(campaigns, today, selected, totals: CuadernoTotals, breakdown: List<BreakdownRow>, generalCents: Long?, apiState)` and a narrow `AllLandsCardState` projection for the lands screen. `cuaderno/AllLandsController.kt` reads one guarded `snapshot()`, keeps the campaign the caller named or falls back to `selectorChoice(campaigns, today)`, and derives from `campaignTotals` and `generalGastosCents`; it writes nothing.
- **The breakdown is derived so it cannot disagree.** New pure `campaignBreakdown(snapshot, campaignId, activeLands, removedLands): List<BreakdownRow>` — rows grouped by `landId` from the records, ordered as active lands (always listed) → removed lands with at least one record → an `Otros terrenos` row for a land id in neither list → the general row last. A test asserts `Σ row gastos + general = campaignTotals.gastos` and the same for ingresos, with `null` sides staying `null`, and that each row's figures equal that land's `landTotals`, which is what `Resumen` shows.
- **General gastos reuse the accepted gasto code.** `GastoFormState.landId`/`landName` become `String?` (`null` = general) and `newFor`/`fromGasto` accept them; `GastosController` gains `openGeneral(selected)` and a `general` flag on `GastosListState` whose row filter is `landId == null`; the form picks `general_gastos_intro` instead of `gastos_intro` and the routes pick the general titles. `CuadernoScaffold.kt`, the fields, validation, category behaviour and `GastoDraft(landId = null)` stay exactly as they are. `GastosController` gains an `onChanged` hook called after every `Done` write so `App` re-reads `AllLandsController`.
- **One screen, one scroll.** `cuaderno/ui/AllLandsDetailScreen.kt` is one `ManijeroScreen` with the selector, the all-lands totals card, `Por terreno` with one `ManijeroCard(Outlined)` per row, the general section (rows via the gasto row, promoted to `internal` with narrow `row`/`deleteOpen`/`onEdit`/`onRemove` parameters), and the one primary action `Añadir un gasto general`. The list scaffold is not composed here (it owns its own `ManijeroScreen`), so no nested scroll and no forked scaffold. Rows are merged semantics nodes; every action is its own 48 dp control.
- **The card.** `LandListScreen` gains `allLands: AllLandsCardState? = null` and `onOpenAllLands: (() -> Unit)? = null` and `onSelectAllLandsCampaign: ((CampaignChoice) -> Unit)? = null`; with no state it renders nothing, so previews and a host without a cuaderno stay unchanged. It renders above the removed-lands link and above the land summary, outside the search filter.
- **Counts before a permanent deletion.** New pure `landRecordCounts(snapshot, landId): LandRecordCounts(gastos, entregas, ingresos)` counts across every campaña and every record whose `landId` matches; `PermanentlyDeleteLandState` gains `counts: LandRecordCounts? = null` and `toPermanentlyDeleteLandState(counts)`; `App` reads the snapshot once when opening the confirmation (`null` if the read throws, zeros when no cuaderno store is injected) and the screen renders the three plural phrases, the no-records line, or the count-failure line.
- **Routes and the shared choice.** New `AppDestination.AllLandsDetail`, `AddGeneralGasto`, `EditGeneralGasto`; `tabForDestination` → `Lands`; titles `all_lands_title` / `general_gastos_add_title` / `general_gastos_edit_title`; `backTarget` general forms → `AllLandsDetail`, detail → `LandList`. The card and the detail mount `viewedCampaign` from `land_profitability`; entering `LandList` re-reads the overview once, and every general-gasto write re-reads it.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{AllLandsState.kt,AllLandsController.kt}` — create: the detail state, the card projection, the controller.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/AllLandsDetailScreen.kt` — create: totals, breakdown, general section, primary action, previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{CuadernoTotals.kt,GastosState.kt,GastosController.kt}` — modify: `campaignBreakdown`, `landRecordCounts`; nullable land, `openGeneral`, `onChanged`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/GastosScreen.kt` — modify: general intro branch, `GastoRow` promoted to `internal` with narrow parameters.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/{LandListScreen.kt,PermanentlyDeleteLandState.kt,PermanentlyDeleteLandScreen.kt,RemoveLandScreen.kt}` — modify: the card; the counts in the state and screen; the removal hint.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/{App.kt,AppNavigation.kt}` — modify: the card read, three routes, the counts on opening the confirmation.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the keys in the copy table and nothing else.
- `shared/src/commonTest/.../cuaderno/{AllLandsControllerTest,CuadernoTotalsTest,GastosControllerTest}.kt`; `shared/src/jvmTest/.../{lands/PermanentlyDeleteLandWarningTest.kt,cuaderno/AllLandsScreenInteractionTest.kt,screenshots/AllLandsScreenshotsTest.kt}`; `shared/src/androidHostTest/.../screenshots/AllLandsAndroidScreenshotsTest.kt`; `AppNavigationTest` — create/extend as in the appendix.
- Not expected: `CuadernoScaffold.kt`, `CampaignSelector.kt`, the store format/codecs/adapters/models/drafts, `Entregas*`/`Ingresos*`, `Profitability*`, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. A new read-only card on `Mis terrenos`, one detail screen, the general gasto form (the existing one), and two sentences added to the removal and permanent-deletion screens. Components: `ManijeroScreen`, `CampaignSelector`, `ManijeroSectionHeader(heading = true)`, `ManijeroCard(Tonal/Outlined)`, `ManijeroCallout(Danger)`, `TextButton`s, 48 dp targets, nothing by colour alone ([DESIGN.md](../../DESIGN.md) "Shared component layer", "Layout and interaction", "Accessibility and validation"). Previews: card (both figures, absent sides, no campaña, 360 dp at 2× text), detail (populated, empty campaña, general only, unreadable, large text), deletion confirmation (counts, no records, count failure), removal hint. The card must not hide the land rows or the floating action on a phone at 2× text.

## Durable documentation impact (required)

- `DESIGN.md`: update — the Cuaderno bullet gains the all-lands card on `Mis terrenos`, its reading order and placement above the land summary, the `Por terreno` breakdown with `Terreno quitado`/`Otros terrenos`/`Sin apuntes en esta campaña.`, the general-expense section, and the deletion-warning and removal sentences.
- `docs/constraints/cuaderno.md`: update — MUST: the breakdown rows plus general gastos MUST equal the all-lands totals; a general gasto MUST belong to no land and MUST count only in the all-lands totals; MUST: a permanent deletion MUST state its record counts first and an ordinary removal MUST NOT delete them.
- `docs/domain-model.md`: update — one line: a gasto with no land is a general expense of the campaña and counts only in the all-lands totals.
- `ARCHITECTURE.md`: update — one clause: `Mis terrenos` renders a read-only all-lands cuaderno card, and the cuaderno detail routes of the accepted shape grow by three; no new boundary or dependency.
- `docs/risks-and-open-questions.md`: update — removed lands' records count until permanent deletion; a record naming a land the app no longer lists still counts (shown as `Otros terrenos`).
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — every populated, empty, search and recovery land-list capture re-recorded, plus +2 captures per host.
- `AGENTS.md`, `CONSTRAINTS.md`, `CONTEXT.md`, `docs/owner-guide/`: not needed — no workflow, startup, index row, glossary, or owner-command change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim; `cuaderno_line_*`, `cuaderno_rentabilidad_note` and `cuaderno_rentabilidad_missing_note` are declared in [`land_profitability`](land_profitability.md) and reused; `gastos_*`, `cuaderno_delete_*`, `campaigns_read_failed` and `campaigns_retry` are reused unchanged; every `%1$s` is a figure already formatted by `formatCents`, unit included, or a campaña label; the plural entries use `one`/`other` and `0` reads the `other` form)

| Key | Text |
|---|---|
| `all_lands_title` · `all_lands_scope` · `all_lands_open` | Cuaderno de todos tus terrenos · Campaña %1$s · Ver el desglose por terreno |
| `all_lands_empty` · `all_lands_breakdown_title` · `all_lands_breakdown_note` | Todavía no hay apuntes en la campaña %1$s. · Por terreno · Los gastos generales no son de un terreno: cuentan solo en el total de todos. |
| `all_lands_land_empty` · `all_lands_land_removed` · `all_lands_unknown_land` | Sin apuntes en esta campaña. · Terreno quitado · Otros terrenos |
| `all_lands_general_row` · `all_lands_general_title` · `all_lands_general_total` | Gastos generales (sin terreno) · Gastos generales · Total de gastos generales: %1$s |
| `all_lands_general_empty` · `all_lands_general_add` | Todavía no hay gastos generales en la campaña %1$s. · Añadir un gasto general |
| `general_gastos_intro` | Apunta un gasto que no es de un terreno concreto, como el seguro o la luz. |
| `general_gastos_add_title` · `general_gastos_edit_title` | Añadir un gasto general · Cambiar el gasto general |
| `permanently_delete_land_records` | Se borrarán también los apuntes de este terreno en el cuaderno: %1$s, %2$s y %3$s. |
| plurals `permanently_delete_land_gastos` | one `1 gasto` · other `%1$s gastos` |
| plurals `permanently_delete_land_entregas` | one `1 entrega` · other `%1$s entregas` |
| plurals `permanently_delete_land_ingresos` | one `1 ingreso` · other `%1$s ingresos` |
| `permanently_delete_land_no_records` · `permanently_delete_land_counts_failed` | Este terreno no tiene apuntes en el cuaderno. · No se han podido contar los apuntes de este terreno en el cuaderno. |
| `remove_land_records_hint` | Quitar no borra sus apuntes del cuaderno: si lo recuperas, seguirán ahí. |

## Appendix

See [`docs/archive/specs/all_lands_summary.appendix.md`](../archive/specs/all_lands_summary.appendix.md) on 2026-11-29 to keep this contract short.
