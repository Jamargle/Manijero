# Show a land's gastos, ingresos, and estimated rentabilidad for a campaña

## Source metadata

- `id`: `land_profitability` · `area`: `cuaderno` · `depends_on`: `land_expenses`, `land_entregas_income` (both accepted) · `status` at planning: `not_started`
- User-visible behavior: each land in `Mis terrenos` gains the `Resumen` entry the two shipped record features left out. It shows one land's gastos, ingresos and the estimated rentabilidad of the chosen campaña, with the rentabilidad always under the two figures it subtracts and always named as an estimate.
- Verification: focused shared state/controller/format and land-block tests, navigation tests, both host compiles, and two new screenshot captures per host; commands are in Focused verification.
- Notes — owner decisions 2026-11-29: rentabilidad is `ingresos − gastos` in euros, shown only when both sides exist, always labelled an estimate and always beside the two totals; an absent side reads `Sin datos`, never `0 €`; general (no-land) gastos never enter it; no partial litres figure is ever shown as a total, so this screen shows money only. This feature also owns the one shared campaña choice the Terrenos card and the all-lands detail reuse later; it is screen state, never persisted.
- Store, units and derived totals are unchanged: [`cuaderno_local_store`](cuaderno_local_store.md). Selector and campaña rules are unchanged: [`cuaderno_campaign`](cuaderno_campaign.md). The list scaffold, format helpers and land-block entries are [`land_expenses`](land_expenses.md)'s.

## Goal

A person who wrote down what one land cost and what its olives earned can open one short screen for the campaña and read the two figures plus what is left, without doing the subtraction on paper and without the screen pretending to know a figure it does not have.

## Non-goals

- No all-lands card, breakdown, general-gasto entry, deletion warning, or `Mis terrenos` change (`all_lands_summary`).
- No kilos, litres, pruebas, price per kilo, averages, per-hectare or per-tree figures; no litres figure of any kind, partial or complete.
- No new totals helper, stored field, repository method, store format, or change to `landTotals`/`campaignTotals`/`CuadernoTotals`.
- No record editing or deleting from the Resumen, no shortcut buttons into `Gastos`/`Dinero recibido`, no chart, no export, no comparison between campañas or lands.
- No clock read in `commonMain`, no network, backend, account, telemetry, or OS backup.
- No change to the three record screens, their forms, the campaña editor, or the selector component.

## Job story

When a campaña ends and I want to know whether one of my lands left me money, I want to see what I spent and what I was paid in one place, with the difference worked out for me, so I do not have to add up on paper or trust a figure the app invented.

## Acceptance Scenarios

### 1. `Resumen` is the first entry of the land block

Given a land `El Llano` with a cuaderno store and clock injected · When `Mis terrenos` renders its card · Then after `Editar` and `Quitar` the block reads `Cuaderno de este terreno` and offers `Resumen` first, then `Aceituna entregada`, `Dinero recibido` and `Gastos`, each a 48 dp button with the accessible name `Resumen de El Llano` (`cuaderno_entry_description`), wrapping at 2× text · And `Resumen` opens the `Resumen` route whose top bar reads `Resumen` with an up arrow back to `Mis terrenos`. Given no cuaderno store · Then the whole block is absent and `Resumen` is never shown alone.

### 2. Both figures and the estimate, in that order

Given the campaña `2026/2027` with 900,00 € of gastos and 1 450,00 € of ingresos on `El Llano` · When the Resumen opens · Then its first line names the land, `Aquí ves lo que has gastado y lo que has ingresado en El Llano.`, and under it it reads, top to bottom, `Gastos: 900,00 €`, `Ingresos: 1 450,00 €`, `Rentabilidad estimada: 550,00 €`, and under that last line one short sentence: `Es una estimación: el dinero que has ingresado menos el que has gastado.` · And opening it writes nothing. Given 2 000,00 € of gastos and 500,00 € of ingresos · Then the third line reads `Rentabilidad estimada: -1 500,00 €` with the same sentence.

### 3. An absent side is `Sin datos`, never `0 €`

Given the campaña has no apunte of this land · Then the three lines read `Gastos: Sin datos`, `Ingresos: Sin datos`, `Rentabilidad estimada: Sin datos`, the sentence under it is `Para calcularla hacen falta gastos e ingresos de esta campaña.`, and one `ManijeroCallout(Info)` reads `Todavía no hay apuntes de este terreno en la campaña 2026/2027.` Given only gastos · Then `Ingresos: Sin datos` and the rentabilidad line is `Sin datos` with the same missing sentence, plus one Info callout `Todavía no has apuntado dinero recibido de este terreno en esta campaña.` Given only ingresos · Then the mirror: `Gastos: Sin datos`, and the callout reads `Todavía no has apuntado gastos de este terreno en esta campaña.` No line anywhere on this screen reads `0 €` or `0,00 €`. Given the store holds no campaña at all · Then the selector reads `Todavía no hay campañas.` and the callout reads `Todavía no hay apuntes de este terreno.`, naming no campaña.

### 4. General gastos, other lands, and litres stay out

Given the same campaña also holds a general gasto of 100,00 €, another land's gasto of 700,00 € and another land's ingreso of 5 000,00 € · When this land's Resumen opens · Then it still reads exactly this land's three figures, and one standing line reads `Los gastos generales, los que no son de un terreno, no entran aquí: cuentan solo en el resumen de todos tus terrenos.` Given the land has entregas, some with the prueba and some pending · Then the screen shows no kilos and no litres figure at all.

### 5. One campaña choice, in memory only

Given the Resumen was showing the campaña `2025/2026` · When it is left and reopened in the same session · Then its selector starts on `2025/2026` again, because the choice lives in one in-memory value in `App`; choosing `2026/2027` re-reads and re-renders the figures with no write. Given the app is restarted · Then the selector is back on the campaña advised for today, because the choice was never stored.

### 6. A store that cannot be read claims nothing

Given the cuaderno cannot be read · When the Resumen opens · Then it shows only `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar`, with no selector, no figure, no `Sin datos` line and no empty sentence · And a retry that succeeds renders the figures.

## Technical approach

- **Pure state and one controller.** `cuaderno/ProfitabilityState.kt` holds `ProfitabilityState(landId, landName, today, campaigns, selected, totals: CuadernoTotals, apiState)` with no store access; `cuaderno/ProfitabilityController.kt` follows `IngresosController`: `open(landId, landName, selected)` reads one guarded `snapshot()`, keeps the stored campaña the caller named, falls back to `selectorChoice(campaigns, today)` like the gasto list, and calls `landTotals(snapshot, campaignId, landId)`. Nothing is written; `Retry` re-reads.
- **The figure is never recomputed.** `rentabilidadCents` comes from `CuadernoTotals` (ingresos − gastos, `null` unless both exist). A missing side is `null` and renders `Sin datos`; the screen never substitutes zero and never subtracts a null.
- **Which nudge shows is derived, not stored.** `totals.gastosCents == null && totals.ingresosCents == null` → empty callout; only one side present → the callout naming the missing side; both present → no callout. With no stored campaña the empty callout drops the label (`resumen_empty_no_campaign`), so it never names one the selector beside it says does not exist. The rentabilidad sentence is `cuaderno_rentabilidad_note` when the figure exists and `cuaderno_rentabilidad_missing_note` when it does not.
- **Screen.** `cuaderno/ui/ResumenScreen.kt`: one `ManijeroScreen`, one intro sentence naming the land (as the record screens' intros do, since the top bar only says `Resumen`), the shared `CampaignSelector`, one `ManijeroCard(Tonal)` whose three lines are one merged semantics node (`Gastos`, `Ingresos`, `Rentabilidad estimada` read in that order, so the estimate is always heard with the figures it subtracts), the rentabilidad sentence as its own `bodyMedium`/`onSurfaceVariant` line, the standing general-gastos line, then the one callout. It has no primary action and no `Reintentar` except in the read-failure state, which reuses `campaigns_read_failed`/`campaigns_retry` and renders no selector, matching `CuadernoListScaffold`.
- **The shared campaña choice.** `App` gains `var viewedCampaign by remember { mutableStateOf<CampaignChoice?>(null) }`; the Resumen opens with it and writes a new choice back on every `SelectCampaign`. It is not `rememberSaveable`, not in the store, and every other surface resolves it again through `selectorChoice(campaigns, today)`, so a stale label can never become a stored campaña.
- **Land block and routes.** `CuadernoEntry` gains `RESUMEN(Res.string.cuaderno_entry_resumen)` as its first value; `LandListScreen` gains `onOpenResumen: ((Land) -> Unit)? = null` and adds `RESUMEN` only when it is wired, exactly like the other three entries. New `AppDestination.Resumen`, title `resumen_title`, `tabForDestination` → `Lands`, `backTarget` → `LandList`; `showsUpNavigation` already true. Entering the route reads the store once (`LaunchedEffect`), no clock read in `commonMain`.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{ProfitabilityState.kt,ProfitabilityController.kt}` — create: pure state, guarded read, selector write-back.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/ResumenScreen.kt` — create: the screen, its states and previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/LandCuadernoButtons.kt` — modify: `RESUMEN` first; preview order only.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt` — modify: the new nullable callback and its entry, previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/{App.kt,AppNavigation.kt}` — modify: `viewedCampaign`, the controller lifetime, one route.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the keys in the copy table and nothing else.
- `shared/src/commonTest/.../cuaderno/ProfitabilityControllerTest.kt`; `shared/src/jvmTest/.../{lands/LandCuadernoButtonsTest.kt,lands/LandScreenInteractionTest.kt,cuaderno/ResumenScreenInteractionTest.kt,screenshots/ResumenScreenshotsTest.kt}`; `shared/src/androidHostTest/.../screenshots/ResumenAndroidScreenshotsTest.kt`; `AppNavigationTest` — create/extend as in the appendix.
- Not expected: `CuadernoModel`/`Drafts`/`Numbers`/`Repository`/`Totals`/`StoreFormat`, the three record screens, `CuadernoScaffold.kt`, `CampaignSelector.kt`, `LandListState`, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. One read-only detail screen and `Resumen` as the first button of the existing land block. Components: `ManijeroScreen` (single scroll), `CampaignSelector`, `ManijeroCard(Tonal)`, `ManijeroCallout(Info/Danger)`, `TextButton` for `Reintentar`, 48 dp targets, nothing by colour alone ([DESIGN.md](../../DESIGN.md) "Shared component layer", "Layout and interaction", "Accessibility and validation"). Every state gets a preview — both figures, negative, only gastos, only ingresos, nothing, unreadable — plus light/dark, 360 dp at 2× text, and a wide frame. Preview the land block with four entries at 2× text so the `FlowRow` wrapping is visible.

## Durable documentation impact (required)

- `DESIGN.md`: update — the Cuaderno bullet gains the `Resumen` entry, the three-line reading order `Gastos` → `Ingresos` → `Rentabilidad estimada`, the estimate sentence, `Sin datos` for an absent side or missing figure, the one-line missing-side nudge, and the exclusion of general gastos and litres.
- `docs/constraints/cuaderno.md`: update — one MUST: rentabilidad MUST be shown only beside both totals, MUST be labelled an estimate, MUST be `Sin datos` when either side is absent, and MUST exclude general gastos; the Resumen MUST NOT show a litres figure.
- `docs/domain-model.md`: update — one line: rentabilidad is a derived cash difference for one land and one campaña, never stored, never net of taxes or aid.
- `docs/risks-and-open-questions.md`: update — rentabilidad is a cash difference, not profit; it ignores unpaid invoices and any aid.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — the re-recorded land-list captures and +2 captures per host.
- `ARCHITECTURE.md`: not needed — a controller, a screen and one detail route of the shape `land_expenses` already recorded; no boundary, adapter, or dependency.
- `AGENTS.md`, `CONSTRAINTS.md`, `CONTEXT.md`, `docs/owner-guide/`: not needed — no workflow, startup, index, glossary, or owner-command change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ResumenScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ResumenAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim; `campaigns_read_failed`, `campaigns_retry`, `cuaderno_entry_description` and `cuaderno_no_data` are reused; every `%1$s` is a figure already formatted by `formatCents`, unit included, or the land name; the `cuaderno_line_*` keys are declared here and reused by [`all_lands_summary`](all_lands_summary.md))

| Key | Text |
|---|---|
| `cuaderno_line_gastos` · `cuaderno_line_ingresos` · `cuaderno_line_rentabilidad` | Gastos: %1$s · Ingresos: %1$s · Rentabilidad estimada: %1$s |
| `cuaderno_rentabilidad_note` | Es una estimación: el dinero que has ingresado menos el que has gastado. |
| `cuaderno_rentabilidad_missing_note` | Para calcularla hacen falta gastos e ingresos de esta campaña. |
| `cuaderno_entry_resumen` · `resumen_title` | Resumen · Resumen |
| `resumen_intro` | Aquí ves lo que has gastado y lo que has ingresado en %1$s. |
| `resumen_general_note` | Los gastos generales, los que no son de un terreno, no entran aquí: cuentan solo en el resumen de todos tus terrenos. |
| `resumen_empty` | Todavía no hay apuntes de este terreno en la campaña %1$s. |
| `resumen_empty_no_campaign` | Todavía no hay apuntes de este terreno. |
| `resumen_missing_ingresos` | Todavía no has apuntado dinero recibido de este terreno en esta campaña. |
| `resumen_missing_gastos` | Todavía no has apuntado gastos de este terreno en esta campaña. |

## Appendix

See [`docs/archive/specs/land_profitability.appendix.md`](../archive/specs/land_profitability.appendix.md) on 2026-11-29 to keep this contract short.
