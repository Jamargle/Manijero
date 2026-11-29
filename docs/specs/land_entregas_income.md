# Record olive deliveries with la prueba and the money received

## Source metadata

- `id`: `land_entregas_income` · `area`: `cuaderno` · `depends_on`: `cuaderno_campaign` (accepted), `land_measurement_fields` (accepted) · `status` at planning: `not_started`
- User-visible behavior: each land in `Mis terrenos` offers `Aceituna entregada`, which lists the viewed campaña's deliveries with their kilos and litres, records one with date, vuelo/suelo, kilos and the cooperative's prueba (or leaves it pending and completes it later), and `Dinero recibido`, which lists and records the money paid, separately from the deliveries.
- Verification: focused shared state/controller tests for deliveries, pending pruebas and money, land-card and navigation tests, both host compiles, and two new screenshot captures per host; commands are in Focused verification.
- Notes — owner decisions 2026-11-28: records live inside their land, reached by plain buttons on the land card that open separate screens (never tabs); a pending prueba reads `Prueba pendiente` and its litres `Sin datos`, never 0 or an estimate, and must be easy to complete later; money received is its own record, never derived from entregas; the viewed campaña is screen state. Sibling `land_expenses` owns `Gastos` in the same land block; `Resumen` is added later by `land_profitability` and is not a dependency of either.
- The store (model, units, `litresTenths`, totals, write results) is unchanged: [`cuaderno_local_store`](cuaderno_local_store.md). The selector and campaña creation rule are unchanged: [`cuaderno_campaign`](cuaderno_campaign.md).

## Goal

A person who takes olives to the cooperative can write down the kilos and whether they were picked from the tree or the ground, keep the delivery readable while the cooperative's prueba has not arrived, put that prueba in later without hunting for it, and record each payment separately so the money side is never invented by the app.

## Non-goals

- No `Resumen` button, rentabilidad, or per-land totals screen (`land_profitability`); no general expenses or all-lands totals (`all_lands_summary`).
- No litre or money figure derived from the other: entregas never create an ingreso and an ingreso never changes an entrega; no price per kilo, no cooperative, buyer, albarán number, or invoice field.
- No estimate, average, or default prueba; no partial-sum figure presented as a total without saying what is missing; no 0 for an absent value.
- No delivery search, filter, month grouping, paging, bulk edit, or undo; no category, product or jornales behavior here.
- No change to `cuaderno-store-v1`, its codec, adapters, models, drafts, totals, or write results; no new repository method, Gradle module, or dependency.
- No chat, backup, export, sync, backend, account, notification, or scheduled job; no clock read in `commonMain`; no DAT integration (`dat_link`).

## Job story

When I take a load of olives to the cooperative, I want to write down the kilos, where they were picked from and the prueba when it arrives, and keep the payments apart, so at the end of the campaña I know what I delivered and what I was paid without doing sums on paper.

## Acceptance Scenarios

### 1. Two more entries on the land card, no tabs

Given a land `El Llano` and a cuaderno store and clock injected · When `Mis terrenos` renders its card · Then the cuaderno block shows `Aceituna entregada` and `Dinero recibido` (and `Gastos`, once `land_expenses` has shipped), each a 48 dp `TextButton` whose accessible name is `Aceituna entregada de El Llano` / `Dinero recibido de El Llano`, wrapping at 2× text; each opens its own detail route with an up arrow back to `Mis terrenos`. Given no cuaderno store is injected · Then the block and its buttons are absent.

### 2. The delivery list reads kilos first, litres honestly

Given the viewed campaña `2026/2027` with two entregas — 1 000 kg with prueba 21,5 % and 2 000 kg without — · When the list opens · Then the first card reads `Has entregado 3 000 kg.`, `2 entregas` and `De aceite: 215,0 l. Falta 1 prueba.`, the rows follow newest first, and no other campaña's or land's entrega appears. Given every entrega has its prueba at 21,5 % · Then the line reads `De aceite: 645,0 l.` with no missing clause. Given none has a prueba · Then no litres line shows and the card offers `Completar la prueba`. Given no entregas · Then no total card is shown and `Todavía no hay entregas en la campaña 2026/2027.` appears above the one primary action `Apuntar una entrega`.

### 3. A pending prueba is never zero and never a guess

Given the `Apuntar una entrega` form with date 3/12/2026, `Vuelo` chosen, `1 234,5` kg and the prueba field blank · When it is saved · Then one entrega with no rendimiento is stored, `Entrega guardada.` shows, the row reads `3/12/2026 · Vuelo · 1 234,5 kg · Prueba pendiente` and its litres read `Sin datos`. Given the same form with prueba `21,5` · Then the form shows `Litros de aceite: 265,4 l` before saving, the row shows `Prueba 21,5 %` and `265,4 l`, and one decimal is shown with no second figure. Given a typed prueba of `0` · Then it is a real value and the litres read `0,0 l`.

### 4. Completing a pending prueba later is one tap from the list

Given two entregas with the prueba pending · When the total card's `Completar la prueba` is used · Then the form for the oldest pending entrega opens with its stored date, origin and kilos prefilled, the prueba empty; saving `20` shows `Entrega cambiada.`, adds the litres line and leaves `Falta 1 prueba` under it. Given a row shows `Prueba pendiente` · Then its own `Poner la prueba` opens the same form for that entrega. Given the last pending prueba is filled · Then `Completar la prueba` disappears from the card.

### 5. Money received is its own record

Given the viewed campaña with two ingresos of 500,00 € and 1 200,00 € and one entrega · When `Dinero recibido` opens · Then the header reads `Dinero recibido: 1 700,00 €` and `2 apuntes`, the info line reads `No se calcula solo: apunta lo que te hayan pagado.`, and neither adding nor editing an entrega changes either ingreso or the money total; adding an ingreso changes no entrega and no litres figure. Given no ingresos · Then `Todavía no hay dinero apuntado en la campaña 2026/2027.` appears above `Apuntar dinero recibido`.

### 6. A refused save names the field in plain Spanish

Given an entrega form · When all three date fields are blank, only some are filled, the date is impossible or its year is not four digits, no origin is chosen, kilos are blank, a number contains letters, or the prueba is above 100 · Then the matching field shows `Falta la fecha.` / `Escribe el día, el mes y el año.` / `Ese día no existe.` / `Escribe un año de cuatro cifras.` / `Elige si es del vuelo o del suelo.` / `Falta el peso en kilos.` / `Escribe solo números, con coma para los decimales.` / `La prueba va de 0 a 100.`, one `ManijeroCallout(Caution)` reads `Revisa los datos marcados.`, every typed value stays, and nothing is written. Given an ingreso form with a blank amount · Then `Falta el importe.` shows and nothing is written. Given the device refuses the write · Then `No se ha podido guardar. Inténtalo otra vez.` shows, no confirmation appears, and the list total is unchanged.

### 7. Every entrega and ingreso can be changed or removed in any campaña

Given a stored entrega in an ended campaña · When `Cambiar` opens it · Then date, origin, kilos and the prueba (when stored) are prefilled exactly; saving keeps the same id, shows `Entrega cambiada.`, and recomputes kilos, litres and the pending count. Given `Quitar` on an entrega row · Then one `ManijeroCallout(Danger)` inside that row reads `¿Quitar esta entrega?` and `Se borrará de este móvil y no se puede deshacer.` with `Sí, quitar` / `No, dejarlo`; confirming removes it, shows `Entrega quitada.` and recomputes. Given a money row · Then its question reads `¿Quitar este dinero recibido?` and confirming shows `Dinero quitado.`. Given a refused delete · Then `No se ha podido quitar. Inténtalo otra vez.` shows and the row and totals stay.

### 8. The selector: same campaña, never persisted

Given the list showing `2025/2026` · When `Apuntar una entrega` opens · Then the form starts with `2025/2026` selected even though today belongs to `2026/2027`, and choosing another option writes nothing. Given no campaña exists · Then the list's selector reads `Todavía no hay campañas.` and the form's offers `2026/2027 · Se creará al guardar`; a valid save creates the campaña first and then the entrega, and no campaña is created on open, on read, or on a refused save. Given the cuaderno cannot be read · Then the list shows `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar`.

## Technical approach

- **Pure state, one controller per record type.** `cuaderno/EntregasState.kt` and `cuaderno/EntregasController.kt` follow `GastosState`/`GastosController` from [`land_expenses`](land_expenses.md): list state (land, `today`, campaña choice, rows, `kgTotalGrams`, `litresTenthsOfKnown`, `pendingPruebas`, `apiState`, notice, open delete confirmation) and form state (campaña choice, three date fields, origin, kilos, prueba, field problems, a preview `litresTenths: Long?` from the typed values with the store's formula, notice).
- **Same for money.** `cuaderno/IngresosState.kt` and `cuaderno/IngresosController.kt`: list rows newest first, `ingresosCents` from `landTotals`, form with campaña, date and amount; nothing reads an entrega.
- **Shared screen layer, reused not copied.** `cuaderno/ui/CuadernoScaffold.kt`, `CuadernoFormat.kt` and `DateFieldsRow.kt` come from `land_expenses` and keep the parameter lists published there; this feature only adds `CuadernoEntry.ENTREGAS`/`INGRESOS` (with their title resources) and its two screens. If this feature ships first it creates those three files with only its entries and formats and no gasto code, and `land_expenses` appends `GASTOS`; either order compiles.
- **Litres and prueba.** `Entrega.litresTenths` is the only litre figure; the list total sums the tenths of entregas whose prueba exists and always states, beside that figure, `Falta 1 prueba` or `Faltan %1$s pruebas`, and shows no litres line at all when no prueba is known. A blank prueba field stores `null`; clearing a stored prueba deliberately returns the entrega to pending (a wrong cooperative figure must be correctable) and is not an error.
- **Pending completion.** One pure selector picks the oldest pending entrega (earliest date, then earliest stored order) for the total card's single `Completar la prueba` button, which is absent when nothing is pending; each such row passes its own id. Both open `EditEntrega` with the same form and controller action.
- **Origin and dates.** `ManijeroChoiceCard` × 2 (`Vuelo` / `Suelo`) inside one `selectableGroup`, with no preselection on a new entrega so an origin is never assumed; the record date uses `DateFieldsRow` and `parseCampaignDate` with all three fields blank → `cuaderno_missing_date`, partly blank → reused `campaign_error_incomplete`, impossible → `campaign_error_impossible`, year out of range → `campaign_error_year`. A record's date is never required to fall inside the campaña.
- **Routes.** `AppDestination.Entregas`, `AddEntrega`, `EditEntrega`, `Ingresos`, `AddIngreso`, `EditIngreso`; `tabForDestination` → `Lands`; titles `entregas_title`, `entregas_add_title`, `entregas_edit_title`, `ingresos_title`, `ingresos_add_title`, `ingresos_edit_title`; `backTarget` form → its list, list → `LandList`. `LandListScreen` gains `onOpenEntregas` and `onOpenIngresos` (nullable, same pattern as `onOpenGastos`).

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{EntregasState.kt,EntregasController.kt,IngresosState.kt,IngresosController.kt}` — create: pure states, pending selection, controllers.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/{EntregasScreen.kt,IngresosScreen.kt}` — create: the two list/form screens.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/LandCuadernoButtons.kt` — modify (or create, if this feature ships first): append `ENTREGAS` and `INGRESOS`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt` — modify: two callbacks and the block's entries in previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/{App.kt,AppNavigation.kt}` — modify: six routes, controller lifetimes, land-card wiring.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the `entregas_*` and `ingresos_*` keys below, plus whichever shared `cuaderno_*` keys of [`land_expenses`](land_expenses.md) do not exist yet if this ships first; nothing else.
- `shared/src/commonTest/.../cuaderno/{EntregasStateTest,EntregasControllerTest,IngresosStateTest,IngresosControllerTest}.kt`; `shared/src/jvmTest/.../{cuaderno/EntregasScreenInteractionTest.kt,screenshots/EntregasScreenshotsTest.kt}`; `shared/src/androidHostTest/.../screenshots/EntregasAndroidScreenshotsTest.kt`; `AppNavigationTest` — create/extend as in the appendix.
- Not expected: `cuaderno-store-v1` files, models, drafts, totals, `Gastos*`, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. `Aceituna entregada` and `Dinero recibido` lists and their add/edit forms, plus two more entries in the land card's cuaderno block. Components: `ManijeroScreen`, `ManijeroCard(Tonal/Outlined)`, `ManijeroCallout(Info/Caution/Danger/Confirmation)`, `ManijeroChoiceCard` (origin), `ManijeroMeasureField` (kilos, prueba, amount), `DateFieldsRow`, one primary `Button` per screen, 48 dp targets, nothing by colour alone ([DESIGN.md](../../DESIGN.md) "Shared component layer", "Layout and interaction", "Accessibility and validation"). `DESIGN.md` "MVP surface intent" extends the Cuaderno bullet with these routes, the `Prueba pendiente`/`Sin datos` rules, and the format of kilos, litres and money. Preview both lists (light/dark, empty, pending and complete), both forms (new, editing, refused, pending prueba), and the land card block at 360 dp with 2× text.

## Durable documentation impact (required)

- `DESIGN.md`: update — the Cuaderno bullet gains `Aceituna entregada` and `Dinero recibido`, the kilos-first header with its partial-litres wording, `Prueba pendiente` / `Sin datos`, and the `Poner la prueba` / `Completar la prueba` actions.
- `docs/constraints/cuaderno.md`: update — one MUST: a pending prueba MUST stay completable from the list and MUST never render as 0, an estimate, or a partial total without saying what is missing; money received MUST be entered separately and MUST NOT be derived from entregas.
- `docs/domain-model.md`: update — one line: an ingreso is recorded on its own, several per campaña, and is never computed from entregas.
- `docs/risks-and-open-questions.md`: update — the litre figure is the cooperative's prueba applied to the person's kilos, not a measured yield; clearing a prueba returns the record to pending.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — +2 Desktop and +2 Android captures.
- `ARCHITECTURE.md`: not needed — the `cuaderno/ui` layer and its detail routes are recorded by `land_expenses`; this feature adds routes and controllers of the same shape and no boundary.
- `AGENTS.md`, `CONTEXT.md`, `docs/owner-guide/`: not needed — no workflow, startup, glossary, or owner-command change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.EntregasScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.EntregasAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim; `campaigns_read_failed`, `campaigns_retry`, `campaign_selector_*` and `campaign_error_*` are reused; `cuaderno_*` shared keys are declared in [`land_expenses`](land_expenses.md) and reused with the same text; every `%1$s` receives a figure already formatted by `CuadernoFormat`, unit included, so no string repeats `kg`, `l` or `€`)

| Key | Text |
|---|---|
| `cuaderno_entry_entregas` · `cuaderno_entry_ingresos` | Aceituna entregada · Dinero recibido |
| `entregas_title` · `entregas_add_title` · `entregas_edit_title` | Aceituna entregada · Apuntar una entrega · Cambiar la entrega |
| `entregas_intro` · `entregas_add_action` | Apunta la aceituna que llevas a la cooperativa desde %1$s. · Apuntar una entrega |
| `entregas_kg_total` · `entregas_count` (plural: one/other) | Has entregado %1$s. · 1 entrega / %1$s entregas |
| `entregas_litres_total` · `entregas_litres_partial_many` · `entregas_litres_partial_one` | De aceite: %1$s. · De aceite: %1$s. Faltan %2$s pruebas. · De aceite: %1$s. Falta 1 prueba. |
| `entregas_empty` · `entregas_delete_question` | Todavía no hay entregas en la campaña %1$s. · ¿Quitar esta entrega? |
| `entregas_saved` · `entregas_changed` · `entregas_removed` | Entrega guardada. · Entrega cambiada. · Entrega quitada. |
| `entregas_row_change_description` · `entregas_row_remove_description` | Cambiar la entrega del %1$s · Quitar la entrega del %1$s |
| `entregas_prueba_pending` · `entregas_set_prueba` · `entregas_set_prueba_description` | Prueba pendiente · Poner la prueba · Poner la prueba de la entrega del %1$s |
| `entregas_pending_action` · `entregas_pending_action_description` | Completar la prueba · Completar la prueba de la entrega del %1$s |
| `entregas_origin` · `entregas_origin_vuelo` · `entregas_origin_vuelo_detail` · `entregas_origin_suelo` · `entregas_origin_suelo_detail` | ¿De dónde es la aceituna? · Vuelo · Cogida del árbol · Suelo · Cogida del suelo |
| `entregas_weight` · `entregas_prueba` · `entregas_prueba_hint` | Kilos · Prueba (de 0 a 100) · Es el rendimiento que te da la cooperativa. Puedes ponerlo más tarde. |
| `entregas_litres_line` · `entregas_prueba_value` | Litros de aceite: %1$s · Prueba %1$s |
| `entregas_missing_origin` · `entregas_missing_weight` · `entregas_prueba_range` | Elige si es del vuelo o del suelo. · Falta el peso en kilos. · La prueba va de 0 a 100. |
| `ingresos_title` · `ingresos_add_title` · `ingresos_edit_title` | Dinero recibido · Apuntar dinero recibido · Cambiar el dinero recibido |
| `ingresos_intro` · `ingresos_note` · `ingresos_add_action` | Apunta el dinero que te han pagado por la aceituna de %1$s. · No se calcula solo: apunta lo que te hayan pagado. · Apuntar dinero recibido |
| `ingresos_total` · `ingresos_count` (plural: one/other) | Dinero recibido: %1$s · 1 apunte / %1$s apuntes |
| `ingresos_empty` · `ingresos_delete_question` | Todavía no hay dinero apuntado en la campaña %1$s. · ¿Quitar este dinero recibido? |
| `ingresos_saved` · `ingresos_changed` · `ingresos_removed` | Dinero apuntado. · Dinero cambiado. · Dinero quitado. |
| `ingresos_row_change_description` · `ingresos_row_remove_description` | Cambiar el dinero del %1$s · Quitar el dinero del %1$s |
| `ingresos_field_amount` · `ingresos_missing_amount` | Importe · Falta el importe. |

## Appendix

See [`docs/archive/specs/land_entregas_income.appendix.md`](../archive/specs/land_entregas_income.appendix.md) on 2026-11-29 to keep this contract short.
