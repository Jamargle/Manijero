# Group the cuaderno's records into a March-to-March campaña

## Source metadata

- `id`: `cuaderno_campaign` · `area`: `cuaderno` · `depends_on`: `cuaderno_local_store` (accepted) · `status` at planning: `not_started`
- User-visible behavior: `Ajustes` gains `Campañas`, which lists every campaña with its dates, its plain state and any of its records dated outside it, and lets the person change those dates. Every screen that shows cuaderno figures offers the same campaña selector, preselected on the campaña advised for today.
- Verification: focused shared clock, policy, state and Compose interaction tests, compile checks, and two new host screenshot captures (commands in Focused verification).
- Notes — owner decisions 2026-11-28: a campaña is the agricultural year, 1 March → end of February, labelled `2025/2026`, auto-advised from today; its dates are adjustable per campaña and only in `Ajustes`; past campañas stay readable and nothing is deleted; the selector is shared by the Terrenos summary card and each land's cuaderno, its choice is screen state, never persisted. This contract changes nothing in [`cuaderno_local_store`](cuaderno_local_store.md): same store format, model, units, totals and write results.
- Planning decisions the owner did not give are in the appendix, "Decisions taken while planning", each with the risk it leaves for the next features.

## Goal

A person who writes down what a campaña cost and earned never meets a date question they cannot answer: the campaña of today is already the one created and chosen, its dates can be corrected later in `Ajustes`, and a new campaña appears only when a record is saved into it — never as an empty row and never moved under a record behind their back.

## Non-goals

- No expense, entrega or ingreso form, list, total or Terrenos summary card; this feature fixes the selector those later screens mount.
- No campaign deletion, merge, relabel, copy, or moving a record between campañas; a date change never re-dates a record.
- No change to `cuaderno-store-v1`, its codec, adapters, model, validation or totals; no new repository method, module or dependency.
- No persistence of the viewed campaña, no scheduled or background job, no clock read from `commonMain`, no iOS host wiring.
- No farming, aid or legal calendar claim: the March boundary is Manijero's own default, never a statement about an official year.

## Job story

When I write down this campaña's expenses and deliveries, I want the app to already be on the right campaña and to let me fix its dates once, so a record never lands in the wrong year and I never have to work out a farming calendar.

## Acceptance Scenarios

### 1. The first record creates its campaña, and only that

Given an empty cuaderno and today 29/11/2026 · When the advised choice is saved through `createCampaign` · Then exactly one campaña exists, labelled `2026/2027`, from 1/3/2026 to 28/2/2027, with `datesAdjusted` false. Given the app merely opens, a total is read, or the device day changes · Then no campaña and no record is written.

### 2. `Ajustes` lists every campaña plainly

Given three campañas (one ended, one running, one starting later) · When the person opens `Ajustes` → `Campañas` · Then each card shows its label, `En curso` / `Terminada` / `Todavía no ha empezado`, `Del 1/3/2026 al 28/2/2027` and `Fechas cambiadas` only when the stored dates are not the March defaults, newest first, and a campaña with records dated outside its range adds the counted line. With no campañas the screen shows `Todavía no hay campañas…` and offers no editor and no create action.

### 3. Changing dates keeps every record where it is

Given a campaña with two gastos inside its range and one entrega outside it · When the person shortens the range in `Campañas` and saves · Then the store holds the new dates, `Fechas cambiadas` shows, all three records keep their campaña and their own date, and the card reads `Hay 1 apunte con fecha fuera de estas fechas. Se queda como está.`

### 4. A refused range explains itself and writes nothing

Given a range that overlaps `2027/2028`, an end on or before the start, a blank day, and 31/2 · When each is saved · Then the matching plain message appears, the typed values stay, the editor stays open, and the store is unchanged byte for byte. A device that refuses the write shows `No se han podido guardar las fechas…`, never `Fechas guardadas.`

### 5. The label is read-only and nothing is removed

Given any campaña · Then `Campañas` offers no field for the label, no rename and no delete action; an ended campaña stays listed and selectable, and its figures remain readable in later screens.

### 6. The selector: labels, states, and no campañas yet

Given three campañas and no stored choice · When a screen mounts the selector · Then the advised campaña is preselected, the list offers every stored campaña by its label, newest first, and below the field one line reads `Del 1/3/2026 al 28/2/2027 · Terminada`. Choosing another option writes nothing and the choice is gone when the screen closes. With no campañas the dropdown is replaced by `Todavía no hay campañas.`

### 7. A new campaña is offered only where a record can be saved

Given no campaña contains today and none carries today's March label · When a record form mounts the selector · Then one extra first option shows today's March label and `Se creará al guardar`; a read-only surface never shows it and falls back to the newest stored campaña. Saving that choice validates the range first: a fitting range is created and then used, a colliding one is refused with the overlap message and neither write happens.

### 8. Today comes from the host, never from shared code

Given the shared module · Then no `commonMain` file reads a clock; every date-dependent rule takes `today` as a parameter, the Android and Desktop hosts read the device's local day with `java.time`, and every test injects a fixed date.

### 9. An unreadable store is named, not silently empty

Given the cuaderno cannot be read · When `Campañas` opens · Then it shows `No se ha podido abrir el cuaderno. Inténtalo otra vez.` with `Reintentar`, no editor, and no campaña is created.

## Technical approach

- **Clock.** `fun interface CuadernoClock { fun today(): CuadernoDate }` in `cuaderno/`. `AndroidCuadernoClock` and `DesktopCuadernoClock` live in `androidMain`/`jvmMain` and map `java.time.LocalDate.now()` (device zone; `minSdk` 29 has `java.time`). No `expect`/`actual`, so no unverifiable iOS actual. `App(…, cuadernoClock: CuadernoClock? = null)` mounts `Campañas` only when both it and `cuadernoRepository` are injected, the `onOpenBackup` pattern; both hosts pass one.
- **Pure campaña policy** in `cuaderno/CuadernoCampaigns.kt`: `CampaignChoice` (`Stored(campaign)` / `New(label, start, end)`), `advisedChoice(campaigns, today)` mapping `CampaignAdvice` (`Suggested` → `New`), `storedChoicesNewestFirst(campaigns)`, `campaignState(campaign, today)` → `RUNNING` / `ENDED` / `UPCOMING`, and `campaignFit(campaigns, label, start, end, excludeId): CampaignFit` → `Fits` / `LabelTaken` / `Overlaps(label)` mirroring `CuadernoRepository.requireCampaignFits`, adjacency allowed. Callers pre-check: the repository throws on a colliding draft instead of returning `Missing`.
- **Creation rule (binding on the later record features).** Only saving a record creates a campaña, after the whole draft validates and `campaignFit` says `Fits`; the form names the campaña and its dates with `Se creará al guardar` before the person saves. Nothing creates a campaña on open, on read, on a day change, or from a record's own date.
- **Date entry** in `cuaderno/CampaignDates.kt`: `parseCampaignDate(day, month, year)` → `Parsed` / `Incomplete` / `Impossible` / `YearOutOfRange` (four-digit year, 1000–9999), and `CuadernoDate.dayMonthYearText()` producing `1/3/2026` — one format for every surface, no month names.
- **State.** `CampaignsState` is a pure data class (campaigns, `apiState`, `editingId`, six entry fields, field errors, notice); `CampaignsController(repository, clock, scope)` follows `LandBackupController`: one guarded `snapshot()` per refresh, `saveDates` checks `campaignFit` on the current snapshot, calls `updateCampaign`, maps `Done`/`Missing`/`StorageFailed` and maps a thrown refusal to the generic save failure without logging. Records outside the edited range are counted by a pure `recordsOutsideRange(snapshot, campaign)` over its gastos, entregas and ingresos.
- **Screen and route.** `cuaderno/ui/CampaignsScreen.kt` renders `CampaignsState`; one `ManijeroScreen`, no large title (the top bar carries `Campañas`). `AppDestination.Campaigns` is a detail route under `Ajustes`: up arrow and system back to `Settings`, section `Settings`, title `settings_campaigns_title`. `SettingsScreen(…, onOpenCampaigns: (() -> Unit)? = null)` adds the row after `Copia en un archivo`.
- **Selector.** `cuaderno/ui/CampaignSelector.kt`, `internal` and preview-backed: `ManijeroDropdownField` with the labels as options, `campaign_selector_detail` beneath, `includeNew: CampaignChoice.New? = null` so a read-only surface cannot offer a creation. It owns the labels and states later features mount; it persists nothing.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoClock.kt`, `CuadernoCampaigns.kt`, `CampaignDates.kt`, `CampaignsState.kt`, `CampaignsController.kt` — create: clock interface, pure policy, date parsing/formatting, state and controller.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CampaignsScreen.kt`, `CampaignSelector.kt` — create: the screen and the shared selector.
- `shared/src/androidMain/.../cuaderno/AndroidCuadernoClock.kt`, `shared/src/jvmMain/.../cuaderno/DesktopCuadernoClock.kt` — create: the two host clocks.
- `shared/src/commonMain/.../App.kt`, `AppNavigation.kt`, `settings/SettingsScreen.kt` — modify: clock parameter, the `Campaigns` route, the `Campañas` row and its previews.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify: the new `campaign*` / `settings_campaigns_*` keys and nothing else.
- `androidApp/.../MainActivity.kt`, `desktopApp/.../main.kt` — modify: pass the platform clock.
- Tests: `commonTest/.../cuaderno/{CampaignDatesTest,CampaignFitTest,CampaignChoicesTest,CampaignsStateTest}`; `jvmTest/.../cuaderno/{CampaignsScreenInteractionTest,DesktopCuadernoClockTest}`; `androidHostTest/.../cuaderno/AndroidCuadernoClockTest`; new `screenshots/CampaignsScreenshotsTest` and `screenshots/CampaignsAndroidScreenshotsTest`.
- Not expected: `cuaderno_local_store` files, `Land*`, backup rule XML, backend, contracts, knowledge, Gradle.
- Durable docs: `DESIGN.md`, `ARCHITECTURE.md`, `docs/constraints/cuaderno.md`, `docs/domain-model.md`, `docs/risks-and-open-questions.md`, `docs/screenshot-regression.md`, `docs/progress/known-limitations.md` (golden count) — see below.

## Visual design impact

UI involved: yes. Two surfaces: the `Campañas` detail screen and the shared selector. They use `ManijeroScreen`, `ManijeroCard(Outlined)`, `ManijeroCallout(Info/Confirmation/Danger)`, `ManijeroDropdownField` and `ManijeroMeasureField` per [DESIGN.md](../../DESIGN.md) "Shared component layer"; one primary action per state, 48 dp targets, values preserved after a refusal, nothing shown by colour alone, and the states above in text. `DESIGN.md` "Layout and interaction" governs the plain labels. No second large heading: the route title is the screen's one heading. Preview the screen and the selector at light, dark, and 360 dp with 2× text.

## Durable documentation impact (required)

- `DESIGN.md`: update — the `Ajustes` row list gains `Campañas`, and one bullet fixes the campaña selector's states (`En curso` / `Terminada` / `Todavía no ha empezado`), its `Del … al …` line, and that the choice is screen state and never persisted.
- `ARCHITECTURE.md`: update — one clause in "Data and platform boundaries": the host clock lives in the platform source sets and every campaign rule takes `today` as a parameter.
- `docs/constraints/cuaderno.md`: update — a "Campaña dates and creation" rule: dates adjustable only in `Ajustes`, no creation on open/read/day-change, a date change never moves a record, a collision is refused with no write, the label is immutable.
- `docs/domain-model.md`: update the Campaña row — label fixed when created, only its dates adjustable, created with the first record into it.
- `docs/risks-and-open-questions.md`: update — the two-write creation window and the overlap-blocks-a-new-campaña limit.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update for the new captures.
- `AGENTS.md`: not needed — no workflow, startup or repo-wide rule change. `CONTEXT.md`: not needed — its Campaña row already says March to March with dates adjustable per campaña. `docs/owner-guide/`: not needed — no owner command and no backend change; this is end-user UI.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests AppNavigationTest
./gradlew --quiet :shared:testAndroidHostTest --tests 'com.jamarglex.manijero.cuaderno.*'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.CampaignsScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.CampaignsAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new keys in `strings.xml`; pinned verbatim)

| Key | Text |
|---|---|
| `settings_campaigns_title` · `settings_campaigns_description` | Campañas · Mira las campañas del cuaderno y cambia sus fechas. |
| `campaigns_intro` | Cada campaña va de marzo a febrero. Puedes cambiar sus fechas cuando quieras. |
| `campaigns_empty` | Todavía no hay campañas. La primera se crea al guardar el primer gasto, entrega o ingreso. |
| `campaigns_read_failed` · `campaigns_retry` | No se ha podido abrir el cuaderno. Inténtalo otra vez. · Reintentar |
| `campaign_state_running` · `campaign_state_ended` · `campaign_state_upcoming` | En curso · Terminada · Todavía no ha empezado |
| `campaign_dates_line` · `campaign_dates_adjusted` | Del %1$s al %2$s · Fechas cambiadas |
| `campaign_edit_action` · `campaign_edit_saved` · `campaign_edit_failed` | Cambiar las fechas · Fechas guardadas. · No se han podido guardar las fechas. Inténtalo otra vez. |
| `campaign_edit_start` · `campaign_edit_end` | Empieza el · Termina el |
| `campaign_edit_day` · `campaign_edit_month` · `campaign_edit_year` | Día · Mes · Año |
| `campaign_edit_save` · `campaign_edit_cancel` | Guardar · Cancelar |
| `campaign_error_incomplete` · `campaign_error_impossible` · `campaign_error_year` | Escribe el día, el mes y el año. · Ese día no existe. · Escribe un año de cuatro cifras. |
| `campaign_error_order` | La fecha de fin tiene que ser posterior a la de inicio. |
| `campaign_error_overlap` | Estas fechas se solapan con la campaña %1$s. Elige otras fechas. |
| `campaign_records_outside_one` | Hay 1 apunte con fecha fuera de estas fechas. Se queda como está. |
| `campaign_records_outside_many` | Hay %1$s apuntes con fecha fuera de estas fechas. Se quedan como están. |
| `campaign_selector_label` · `campaign_selector_none` | Campaña · Todavía no hay campañas. |
| `campaign_selector_none_hint` | La campaña %1$s se creará al guardar el primer gasto, entrega o ingreso. |
| `campaign_selector_detail` · `campaign_selector_new` | Del %1$s al %2$s · %3$s · Se creará al guardar |

## Appendix

See [`cuaderno_campaign.appendix.md`](cuaderno_campaign.appendix.md) for repository research, the implementation plan, decisions taken while planning, evidence, and the validator checklist.
