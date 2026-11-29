# Record and edit a land's expenses by category, product lines, and jornales

## Source metadata

- `id`: `land_expenses` · `area`: `cuaderno` · `depends_on`: `cuaderno_campaign` (accepted), `land_measurement_fields` (accepted) · `status` at planning: `not_started`
- User-visible behavior: each land in `Mis terrenos` offers `Gastos`, a screen that lists the viewed campaña's expenses newest first with their total, records a new one with a category (built-in or created), an optional direct amount, repeatable product lines and jornales, and lets the person change or remove any of them.
- Verification: focused shared state/controller/format tests, land-card and navigation tests, both host compiles, and two new screenshot captures per host; commands are in Focused verification.
- Notes — owner decisions 2026-11-28: records live inside their land, reached by plain buttons that open separate screens (never tabs); the viewed campaña is the shared selector's choice, screen state only; every record is editable and deletable in any campaña; this batch keeps general expenses out. Sibling `land_entregas_income` mounts its own entries in the same land block; `Resumen` is added later by `land_profitability` and is not a dependency of either.
- The store (model, units, totals, write results) is unchanged: [`cuaderno_local_store`](cuaderno_local_store.md). The selector and campaña creation rule are unchanged: [`cuaderno_campaign`](cuaderno_campaign.md).

## Goal

A person who spent money on one land can write it down in one short screen — an amount, the products bought, or the jornales paid, or all three — see the amount the app worked out, and find, correct, or remove it later in any campaña, with the campaña total always recomputed from what is stored.

## Non-goals

- No `Resumen` button or per-land totals screen (`land_profitability`), no all-lands card or general (no-land) gasto entry (`all_lands_summary`).
- No category deletion, merge, reordering, or per-land categories: the store offers create and rename only.
- No record search, filter, month grouping, paging, bulk delete, or undo; no sorting other than newest first.
- No chat, backup, export, sync, backend, account, notification, or scheduled job; no clock read in `commonMain`.
- No change to `cuaderno-store-v1`, its codec, adapters, models, drafts, totals, or write results; no new repository method, Gradle module, or dependency.
- No permanent-deletion or removal behavior change: those cascades already cover gastos.
- No change to the campaña selector, campaign dates editor, or their copies.

## Job story

When I pay for something on one of my lands, I want to write it down right there with the products or the jornales I paid for, so I can see at the end of the campaña what that land cost me without keeping paper.

## Acceptance Scenarios

### 1. The land card opens the list, without tabs

Given a land `El Llano` and a cuaderno store and clock injected · When `Mis terrenos` renders its card · Then after `Editar` and `Quitar` the card shows `Cuaderno de este terreno` and a `Gastos` button whose accessible name is `Gastos de El Llano`, at least 48 dp tall and wrapping at 2× text; tapping it opens the `Gastos` detail route with the top bar `Gastos` and an up arrow back to `Mis terrenos`. Given no cuaderno store is injected · Then the block and its buttons are absent, and no tab is added.

### 2. The list reads total first, newest first, campaña-scoped

Given the viewed campaña `2026/2027` with three gastos dated 2/4, 9/11 and 3/2/2027 plus a gasto in `2025/2026` and one on another land · When the list opens · Then the first card reads `Total de gastos: 1 234,56 €` and `3 apuntes`, the rows follow in the order 3/2/2027, 9/11, 2/4, and no other campaña's or land's gasto appears; the selector shows `2026/2027` preselected and changing it to `2025/2026` re-renders that campaña's rows and total with no write. Given the viewed campaña has no gastos · Then no total card is shown and one `ManijeroCallout(Info)` reads `Todavía no hay gastos en la campaña 2026/2027.` above the one primary action `Añadir un gasto`.

### 3. One gasto, three ways to have an amount

Given the `Añadir un gasto` form with `2/4/2026` in the three date fields and `Recolección` chosen · When the person types only `Importe 250,50` and saves · Then one gasto with a 25 050-céntimo direct amount is stored, the list shows `Gasto guardado.`, the row reads `2/4/2026 · Recolección` and `250,50 €`, and the total recomputes. Given instead two product lines (`Aceite 2 l × 8,00` and `Filtro 1 ud × 12,50`) and jornales (`3,5 × 45,00`) with no direct amount · Then the form's `Importe total: 186,00 €` line equals what is stored and no direct amount is stored.

### 4. Blank optional rows are ignored, incomplete ones are explained

Given a form with two product rows where the second has all four fields blank · When it is saved · Then the blank row is dropped and one product line is stored. Given a row with `Aceite` and `2` but no unit or price · Then nothing is written, one `ManijeroCallout(Caution)` reads `Revisa los datos marcados.`, `Falta la unidad.` sits under the unit and `Falta el precio.` under the price, and every typed value stays. Given a form with no amount, no complete product line and no jornales · Then `Apunta un importe, un producto o los jornales.` appears and nothing is written.

### 5. A category is created with the save and can be renamed, never deleted

Given the category field showing the seven built-ins and `Otra categoría…` · When the person types `Vivero`, saves a valid gasto, and reopens the form · Then `Vivero` is listed and selected for that gasto and available to every land. Given `Vivero` selected · When `Cambiar el nombre` → `Plantones` is saved · Then the category is renamed once, every past gasto still points at it and shows `Plantones`, and `Nombre cambiado.` shows. Given a typed name that is blank, longer than 40 characters, matches a built-in (`abonos`) or an existing category in any case · Then `Escribe un nombre.`, `El nombre es demasiado largo.` or `Ya tienes una categoría con ese nombre.` shows, nothing is written, and no built-in offers a rename.

### 6. A refused save reads in plain Spanish and never as saved

Given a gasto form · When all three date fields are blank, only some of them are filled, the date is impossible, or its year is not four digits, when no category is chosen, a number contains letters, or a value is out of range · Then the matching field shows `Falta la fecha.` / `Escribe el día, el mes y el año.` / `Ese día no existe.` / `Escribe un año de cuatro cifras.` / `Falta la categoría.` / `Escribe solo números, con coma para los decimales.` / `Ese número es demasiado grande.` and nothing is written. Given a description longer than 120 characters, a product name longer than 60, a unit longer than 20, or a product/jornales pair whose quantity and price round to no céntimo · Then that field is marked with `La descripción es demasiado larga. El máximo son 120 caracteres.` / `El nombre del producto es demasiado largo. El máximo son 60 caracteres.` / `La unidad es demasiado larga. El máximo son 20 caracteres.` / `El producto no llega a un céntimo. Sube la cantidad o el precio.` / `Los jornales no llegan a un céntimo. Sube los días o el precio.`, the typed values stay, and nothing is written; the description field states `Máximo 120 caracteres.` before anything is typed. Given the device refuses the write · Then one `ManijeroCallout(Danger)` reads `No se ha podido guardar. Inténtalo otra vez.`, the values stay, no `Gasto guardado.` appears, and the list total is unchanged. Given the campaña the save would create does not fit · Then one `ManijeroCallout(Caution)` reads `Las fechas de esa campaña se solapan con la campaña %1$s. Elige otra campaña.` or `Esa campaña ya existe. Elígela arriba, en la lista de campañas.`, nothing is written, and no retryable failure is shown. Given the cuaderno cannot be read · Then the list shows `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar`, no total, and no campaña selector, so no `Todavía no hay campañas.` line is invented.

### 7. Every record can be changed or removed in any campaña

Given a stored gasto in an ended campaña · When `Cambiar` opens the form · Then every stored value is prefilled exactly (date, category, description, amount, each product line, jornales); saving keeps the same id, shows `Gasto cambiado.`, moves the row to its new date position, and recomputes the total. Given `Quitar` on that row · Then one `ManijeroCallout(Danger)` inside that row reads `¿Quitar este gasto?` and `Se borrará de este móvil y no se puede deshacer.` with `Sí, quitar` and `No, dejarlo`; `Sí, quitar` removes it, shows `Gasto quitado.`, and recomputes the total, while `No, dejarlo` keeps it and writes nothing. Given the delete write is refused · Then `No se ha podido quitar. Inténtalo otra vez.` shows and the row and total stay. Given the record is no longer stored (`Missing`) · Then the list re-reads, the row disappears and no error is shown.

### 8. Saving into a campaña that does not exist yet

Given no campaña and a gasto form whose selector offers `2026/2027 · Se creará al guardar` · When a valid gasto is saved · Then the campaña is created first and then the gasto, both in that order, the list shows them, and no campaña is created on open, on read, or on a refused save.

## Technical approach

- **Pure state, one controller per record type.** `cuaderno/GastosState.kt` holds `GastosListState` (land, `today`, campaigns, the selected `CampaignChoice`, rows, totals, `apiState`, notice, the one open delete confirmation) and `GastoFormState` (campaña choice, three date fields and `CampaignDateProblem`, category field, `newCategoryName`, rename state, description, amount, `List<ProductLineFormState>`, jornales fields, per-field problems, computed `totalCents: Long?`, notice), with a total `reduce` and no store access. `cuaderno/GastosController.kt` follows `CampaignsController`: one guarded `snapshot()` per refresh, one write per action, `Done`/`Missing`/`StorageFailed` mapped to the fixed notices, thrown refusals mapped to the storage failure, and nothing logged or read from a clock.
- **Validation stays in shared code.** Field problems are computed from the typed text with `CuadernoNumbers`, the stored `MAX_*_LENGTH` limits and `parseCampaignDate` before the repository is called, so a message can name the field; only a fully valid draft reaches `createGasto`/`updateGasto`. A blank optional product row is dropped; a partly filled one is refused. A value the model would reject is always reported on a field: an over-long description, product name or unit as `TOO_LONG` with the limit in the sentence, and a product/jornales pair that rounds to no céntimo as `NO_AMOUNT` on its price field, so `Revisa los datos marcados.` is never shown with nothing marked. The computed importe reuses `(quantityMilli × pricePerUnitCents + 500) / 1_000` through the stored `Gasto.totalCents`, never a second formula.
- **Category writes.** A new category is written with `createCategory` only on the save of an otherwise valid gasto, before the gasto; a failed category write refuses the gasto with `gasto_category_failed`. A category or campaña a save has already created becomes the form's own selection, so a retry after a later failure writes only the gasto and never re-submits a name the store now holds. A rename is its own `renameCategory` write from the form and never touches a gasto. Names are pre-checked case-insensitively against the stored categories and `BUILT_IN_GASTO_CATEGORIES` because the repository throws instead of reporting a duplicate.
- **Campaña creation.** Follow `cuaderno_campaign`: only a save creates a campaña, after the whole draft validates and `campaignFit` says `Fits`; a `LabelTaken` or `Overlaps` fit is a form refusal naming the campaña to choose, never the retryable storage failure. The list's selector passes no `includeNew`, the form's passes the March draft for `today`, and the form's preselection is the campaña the list was showing.
- **Dates.** Every record date uses the shared `DateFieldsRow` and `parseCampaignDate`: all three fields blank → `cuaderno_missing_date`, partly blank → reused `campaign_error_incomplete`, impossible → `campaign_error_impossible`, year out of range → `campaign_error_year`. A record's date is never required to fall inside the campaña.
- **Row layout and long lists.** One `ManijeroCard(Outlined)` per record: line 1 `<date> · <category>` on the left and the importe on the right (`titleMedium`), then the description when present, then `N productos · M jornales` when those parts exist. The text block is one merged semantics node; `Cambiar` and `Quitar` are its own 48 dp `TextButton`s named with the record's date. Rows sit newest first in a plain column inside `ManijeroScreen`'s single scroll, never paged or collapsed, and the header states the count so a long campaña stays measurable.
- **Shared screen layer (created here; `land_entregas_income` reuses it).** `cuaderno/ui/CuadernoScaffold.kt`: `CuadernoListScaffold(campaigns, today, selected, onSelect, notice: @Composable (() -> Unit)?, unreadable: Boolean, onRetry, header: @Composable (() -> Unit)?, primaryLabel, onPrimary, emptyText, rows: @Composable (() -> Unit)?)` where a `null` `rows` renders `emptyText` and no header (an absent total never becomes `0 €`), and an unreadable store renders only the read-failure callout and `Reintentar`: the selector has nothing to offer, so its `Todavía no hay campañas.` line is not invented; and `CuadernoFormScaffold(intro: String, campaigns, today, selected, includeNew: CampaignChoice.New?, onSelect, hasFieldProblem: Boolean, storageFailed: Boolean, totalLine: @Composable () -> Unit, onSave, onCancel, fields: @Composable () -> Unit)`; `intro` arrives already formatted because `gastos_intro` carries the land name, and the scaffold renders it above the selector. `cuaderno/ui/LandCuadernoButtons.kt`: `enum class CuadernoEntry(val title: StringResource) { GASTOS }` and `LandCuadernoButtons(landName, entries, onOpen)`, each button named by `cuaderno_entry_description` (`%1$s de %2$s`). `cuaderno/ui/DateFieldsRow.kt` moved unchanged from `CampaignsScreen` (`private` → `internal`). `cuaderno/CuadernoFormat.kt`: `formatCents` (`1 234,56 €`, space groups, decimal comma, exactly two decimals), `formatLitres` (`265,4 l`), `formatKilos` (`1 234,5 kg`, no trailing zeros), `formatPercent` (`21,5 %`), and the input helpers (`centsInputText`, `quantityInputText`, `priceInputText`); `Sin datos` stays the shared `cuaderno_no_data` string. Each feature supplies only its own intro, fields, rows and totals; this is what keeps the error vocabulary and number formats from drifting between three record types.
- **Routes.** `AppDestination.Gastos`, `AddGasto`, `EditGasto`; `tabForDestination` → `Lands`, `screenTitleResource` → `gastos_title` / `gastos_add_title` / `gastos_edit_title`, `backTarget` form → `Gastos`, `Gastos` → `LandList`. `LandListScreen` gains `onOpenGastos: ((Land) -> Unit)? = null` and shows the block only when it is given; `App` calls `open(land.id, land.name)` once per entry, so the intro and the block name the same land.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{CuadernoFormat.kt,GastosState.kt,GastosController.kt}` — create: formatting, pure list/form state, controller.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/{CuadernoScaffold.kt,LandCuadernoButtons.kt,DateFieldsRow.kt,GastosScreen.kt}` — create: shared scaffold and land entries, moved date row, the two screens.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CampaignsScreen.kt` — modify: drop the private `DateFieldsRow`, use the shared one; no other behavior change.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandListScreen.kt` — modify: the cuaderno block, its previews, the new callback.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/{App.kt,AppNavigation.kt}` — modify: three routes, controller lifetime, land-card wiring.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the `gastos_*`, `gasto_*`, `cuaderno_*` keys in the copy table below and nothing else.
- `shared/src/commonTest/.../cuaderno/{CuadernoFormatTest,GastosStateTest,GastosControllerTest}.kt`; `shared/src/jvmTest/.../{cuaderno/GastosScreenInteractionTest.kt,lands/LandCuadernoButtonsTest.kt,screenshots/GastosScreenshotsTest.kt}`; `shared/src/androidHostTest/.../screenshots/GastosAndroidScreenshotsTest.kt`; `AppNavigationTest` — create/extend as in the appendix.
- Not expected: `cuaderno-store-v1` files, `CuadernoModel`/`Drafts`/`Numbers`/`Repository`/`Totals`, `Campaigns*`, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. `Gastos` list and `Añadir/Cambiar el gasto` form, plus the cuaderno block on the land card. Components: `ManijeroScreen` (single scroll), `ManijeroCard(Tonal/Outlined/Danger)`, `ManijeroCallout(Info/Caution/Danger/Confirmation)`, `ManijeroDropdownField`, `ManijeroMeasureField`, `DateFieldsRow`, one primary `Button` per screen and `TextButton`s for row actions, 48 dp targets, nothing by colour alone ([DESIGN.md](../../DESIGN.md) "Shared component layer", "Layout and interaction", "Accessibility and validation"). `DESIGN.md` "MVP surface intent" gains the route list, the land-block rule, the list/form reading order, and the number formats above. Preview the list (light/dark, 360 dp with 2× text, empty), the form (new, editing, refusal), and the land card block.

## Durable documentation impact (required)

- `DESIGN.md`: update — the Cuaderno bullet gains `Gastos`, the cuaderno block on the land card (`FlowRow`, `Cuaderno de este terreno`), the list-first reading order, the form error vocabulary, and `formatCents`; `Resumen` is added by `land_profitability` later, not here.
- `ARCHITECTURE.md`: update — one clause in the client surfaces section: the `cuaderno/ui` screen layer, its controllers mounted from `App`, and the three new detail routes; no new adapter, boundary, or dependency.
- `docs/constraints/cuaderno.md`: update — a "Cuaderno screens" section: a record is shown as saved only on `Done`, an edit keeps its id, a delete has no undo, a category is created only with a record's save and is never deleted, the viewed campaña is screen state, and a pending/absent value never renders as `0`.
- `docs/domain-model.md`: update — one line: gastos are entered per land from `Mis terrenos`, categories are global to the cuaderno, and the viewed campaña is never stored.
- `docs/risks-and-open-questions.md`: update — long lists have no search or grouping; delete has no undo; categories cannot be removed.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — +2 Desktop and +2 Android captures.
- `AGENTS.md`, `CONTEXT.md`, `docs/owner-guide/`: not needed — no workflow, startup, glossary, or owner-command change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.GastosScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.LandListAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.GastosAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys; pinned verbatim; `campaigns_read_failed`, `campaigns_retry`, `campaign_selector_*` and `campaign_error_*` are reused; every `%1$s` is either a figure already formatted by `CuadernoFormat`, unit included, so no string repeats `kg`, `l` or `€`, or a campaña label taken from the selector)

| Key | Text |
|---|---|
| `cuaderno_section_caption` · `cuaderno_entry_gastos` · `cuaderno_entry_description` | Cuaderno de este terreno · Gastos · %1$s de %2$s |
| `cuaderno_no_data` · `cuaderno_change_action` · `cuaderno_remove_action` | Sin datos · Cambiar · Quitar |
| `cuaderno_save` · `cuaderno_cancel` · `cuaderno_check_fields` | Guardar · Cancelar · Revisa los datos marcados. |
| `cuaderno_number_invalid` · `cuaderno_number_too_big` | Escribe solo números, con coma para los decimales. · Ese número es demasiado grande. |
| `cuaderno_save_failed` · `cuaderno_delete_failed` | No se ha podido guardar. Inténtalo otra vez. · No se ha podido quitar. Inténtalo otra vez. |
| `cuaderno_delete_body` · `cuaderno_delete_confirm` · `cuaderno_delete_cancel` | Se borrará de este móvil y no se puede deshacer. · Sí, quitar · No, dejarlo |
| `gastos_title` · `gastos_add_title` · `gastos_edit_title` | Gastos · Añadir un gasto · Cambiar el gasto |
| `gastos_intro` · `gastos_add_action` | Apunta lo que gastas en %1$s. Puedes apuntar un importe, productos o jornales. · Añadir un gasto |
| `gastos_total` · `gastos_count` (plural: one/other) | Total de gastos: %1$s · 1 apunte / %1$s apuntes |
| `gastos_empty` · `gastos_delete_question` | Todavía no hay gastos en la campaña %1$s. · ¿Quitar este gasto? |
| `gastos_saved` · `gastos_changed` · `gastos_removed` | Gasto guardado. · Gasto cambiado. · Gasto quitado. |
| `gastos_row_products` (plural: one/other) · `gastos_row_jornales` (plural: one/other) | 1 producto / %1$s productos · 1 jornal / %1$s jornales |
| `gastos_row_change_description` · `gastos_row_remove_description` | Cambiar el gasto del %1$s · Quitar el gasto del %1$s |
| `gasto_field_category` · `gasto_field_description` · `gasto_field_description_hint` | Categoría · Para qué fue (opcional) · Máximo 120 caracteres. |
| `gasto_description_too_long` · `gasto_campaign_overlap` · `gasto_campaign_taken` | La descripción es demasiado larga. El máximo son 120 caracteres. · Las fechas de esa campaña se solapan con la campaña %1$s. Elige otra campaña. · Esa campaña ya existe. Elígela arriba, en la lista de campañas. |
| `cuaderno_field_date` · `cuaderno_missing_date` | Fecha · Falta la fecha. |
| `gasto_field_amount` · `gasto_field_amount_hint` · `gasto_total_line` | Importe (opcional) · Si lo prefieres, apunta solo el importe. · Importe total: %1$s |
| `gasto_category_other` · `gasto_category_new_name` · `gasto_category_create` | Otra categoría… · Nombre de la categoría · Crear categoría |
| `gasto_category_rename` · `gasto_category_rename_save` · `gasto_category_renamed` | Cambiar el nombre · Guardar nombre · Nombre cambiado. |
| `gasto_category_blank` · `gasto_category_taken` · `gasto_category_too_long` · `gasto_category_failed` | Escribe un nombre. · Ya tienes una categoría con ese nombre. · El nombre es demasiado largo. · No se ha podido guardar la categoría. Inténtalo otra vez. |
| `gasto_add_product` · `gasto_product_name` · `gasto_product_quantity` · `gasto_product_unit` · `gasto_product_price` · `gasto_product_total` | Añadir producto · Producto · Cantidad · Unidad · Precio por unidad · Total: %1$s |
| `gasto_product_remove` · `gasto_product_remove_description` | Quitar producto · Quitar el producto %1$s |
| `gasto_product_name_too_long` · `gasto_product_unit_too_long` · `gasto_product_no_amount` | El nombre del producto es demasiado largo. El máximo son 60 caracteres. · La unidad es demasiado larga. El máximo son 20 caracteres. · El producto no llega a un céntimo. Sube la cantidad o el precio. |
| `gasto_jornales_title` · `gasto_jornales_days` · `gasto_jornales_price` · `gasto_jornales_total` · `gasto_jornales_no_amount` | Jornales · Jornales (días) · Precio del jornal · Total de jornales: %1$s · Los jornales no llegan a un céntimo. Sube los días o el precio. |
| `gasto_missing_category` · `gasto_missing_amount` | Falta la categoría. · Apunta un importe, un producto o los jornales. |
| `gasto_missing_product_name` · `gasto_missing_quantity` · `gasto_missing_unit` · `gasto_missing_price` | Falta el nombre del producto. · Falta la cantidad. · Falta la unidad. · Falta el precio. |
| `gasto_missing_jornales` · `gasto_missing_jornal_price` | Falta el número de jornales. · Falta el precio del jornal. |

## Appendix

See [`docs/archive/specs/land_expenses.appendix.md`](../archive/specs/land_expenses.appendix.md) on 2026-11-29 to keep this contract short.
