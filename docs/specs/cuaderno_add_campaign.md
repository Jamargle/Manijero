# Add a campaña from Ajustes, Campañas

## Source metadata

- `id`: `cuaderno_add_campaign` · `area`: `cuaderno` · `depends_on`: `cuaderno_campaign`, `cuaderno_screens_tidy` (both accepted) · `status` at planning: `not_started`
- User-visible behavior: `Ajustes → Campañas` offers `Añadir una campaña`. The person types the first year of a label not stored yet (past or future), sees the 1 March – end of February dates prefilled, may adjust them, and saves with `Guardar`. A label already stored or dates that overlap another campaña cannot be saved, with a plain-Spanish reason.
- Verification: focused shared tests for the pure label and state rules, the controller (suggested label skips stored ones, defaults, duplicate, overlap, field and order refusals, nothing written until `Guardar`, store failure), the repository write and the screen on the real composition root; screenshot captures at 360 dp 2× text; both host compiles. Commands are in Focused verification.
- Notes — source: the owner-approved brief [`docs/design/cuaderno-refinements/cuaderno_add_campaign.brief.md`](../design/cuaderno-refinements/cuaderno_add_campaign.brief.md); its "Owner decisions (2026-12-02)" are final and are not reopened. **No owner walkthrough: validator accept is final.** This is a deliberate scope change to the creation rule in [`docs/constraints/cuaderno.md`](../constraints/cuaderno.md) (see Durable documentation impact).

## Goal

Let a person create a campaña ahead of, or behind, the records that would otherwise create it, from the one screen that already owns campaña dates, with the same date fields and validation as the existing editor.

## Non-goals

- No campaña deletion, no label change after creation, no change to how forms suggest or create a campaña (`CampaignSelector`, `advisedChoice`, `Se creará al guardar` stay as accepted).
- No new route, tab, icon, dependency, Gradle change, store format or backup change, and no clock read in shared code: `today` comes from the controller's existing `CuadernoClock` read at open.
- No change to `CuadernoRepository` (`createCampaign` and `requireCampaignFits` already enforce uniqueness and no overlap), to the date editor's behavior on a stored campaña, or to any record.
- No label picker over a bounded list and no label typed as `YYYY/YYYY`: only the first year is typed (decision in the appendix).

## Job story

When I want a campaña that has no records yet (the one that just ended, or the next one), I want to add it myself in `Ajustes` and see its dates, so my cuaderno matches the way I think about my years.

## Acceptance Scenarios

### 1. The add action

Given `Campañas` was read (empty store or any stored campañas) · Then a full-width button `Añadir una campaña`, at least 48 dp tall, sits after the intro and any notice and before the campaña cards · When the store could not be read · Then no add action shows (only the read failure and `Reintentar`) · While the add form or a campaña's date editor is open · Then the add button and the other cards' edit actions are absent, so typed values are never replaced · When the person taps it · Then the form opens and nothing is written.

### 2. The form opens prefilled

Given today `29/11/2026` and `2026/2027` stored · When the form opens · Then it shows a card `Nueva campaña` with one numeric field `Primer año de la campaña` holding `2027` (today's label year, moved forward past every stored label), the line `Campaña 2027/2028`, the sentence explaining the dates are prefilled and editable, and the same `Empieza el` / `Termina el` day-month-year fields prefilled `1/3/2027` and `28/2/2028` (`29/2` in a leap end year) · When the first year is changed to another valid year · Then the line and all six date fields follow it (typed dates are replaced, so the year is set first) · When the year is not four digits in range · Then the year field shows `Escribe un año de cuatro cifras.`, the label line is absent and the dates are left as typed · `Guardar` and `Cancelar` are 48 dp, stacked at 2× text exactly like the editor.

### 3. Any label can be added

Given `2026/2027` stored · When the person saves `2024` (`2024/2025`, `1/3/2024` to `28/2/2025`) or `2027` · Then exactly one campaña with that label and those dates is stored, the form closes, `Campaña añadida.` shows, and the list shows it among the others newest label first, with `Fechas cambiadas` only when the saved dates differ from the March defaults · Given an empty store · Then the same save creates the store's first campaña and the empty note no longer shows · Adjusted dates that are valid, in order and not overlapping are stored as typed.

### 4. Refusals write nothing and keep what was typed

Given the form is open · When `Guardar` is pressed with a label already stored · Then the year field shows `Esa campaña ya existe. Elige otro año.` · With a real date that does not exist, a blank date field, or an end not after the start · Then the same field messages and order message as the editor show · With dates sharing a day with another campaña · Then `Estas fechas se solapan con la campaña 2026/2027. Elige otras fechas.` names it (adjacent ranges are allowed) · In every case the store is unchanged, the form stays open with every typed value, and no saved notice shows; a label and a range problem can show together.

### 5. Failure never reads as saved

Given a valid form · When the write returns anything but `Done` or throws · Then `No se ha podido guardar la campaña. Inténtalo otra vez.` shows, the form stays open with the typed values, nothing is stored, and a retry with `Guardar` writes only if it fits · Given the store was written but cannot be reread · Then the screen shows the read failure with `Reintentar` and the saved notice, never a stale list.

### 6. Nothing is created without `Guardar`

Given any state · Then opening `Campañas`, reading, `Reintentar`, opening the form, changing any field, `Cancelar` (which discards the typed values), leaving the screen, and the device day changing leave the stored campañas and every record exactly as they were · And a campaña's date change still never moves, re-dates, hides or deletes a record.

### 7. Large text and narrow screens

Given 360 dp at 2× text · Then the add button, the form fields, the label line, the messages and the buttons wrap by word, keep 48 dp targets, and nothing overlaps or is clipped; the form is announced by the heading `Nueva campaña`.

## Technical approach

- **Pure rules.** New `cuaderno/CampaignAdd.kt`: `suggestedNewCampaignYear(campaigns, today): Int?` (start at `CampaignLabel.forDate(today).firstYear`, step forward past stored labels, `null` past `CampaignLabel.MAX_FIRST_YEAR`); `enum NewCampaignLabelProblem { YEAR, TAKEN }`; `parseNewCampaignYear(text, campaigns)` returning the `CampaignLabel` or the problem (blank, not four digits or out of `CampaignLabel` range is `YEAR`; a stored label is `TAKEN`).
- **State.** `CampaignsState` gains `adding: Boolean = false`, `newYear: String = ""`, `labelProblem: NewCampaignLabelProblem? = null`. `CampaignsAction` gains `StartAdd` and `NewYearChanged(value)`; the reducer opens the form only when `READY` and no editor or form is open (prefilling the six fields from `CampaignLabel.defaultStart/defaultEnd`), re-prefills them when the year parses to a valid label, ignores `StartEdit` while adding, and `CancelEdit` also clears the form. `CampaignsNotice` gains `ADDED` and `ADD_FAILED`.
- **Controller.** `Save` branches on `state.adding`. The add path validates the label and `validateCampaignRange` together, refuses with the problems set and no write, calls `campaignFit(campaigns, label.text, start, end)` (`Overlaps` becomes the range error, a stale `LabelTaken` becomes `TAKEN`), then `repository.createCampaign(CampaignDraft(...))` inside `scope.launch` with the same try/catch (`CancellationException` rethrown, any other throwable is `StorageFailed`) as `saveDates`. `Done` rereads through `savedState`, generalised to take the notice and to clear the form fields.
- **Screen.** `CampaignsScreen` renders the add button, then a `NewCampaignCard` that reuses `CampaignDatesEditor` and `DateFieldsRow` (the year field is a `ManijeroMeasureField`, number keyboard, as `DateFieldsRow` builds its own). No `App.kt` change: the screen and controller signatures are unchanged.
- **Copy.** New keys, pinned verbatim in the table below; `campaigns_empty` is reworded because the first campaña no longer comes only from a record.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CampaignAdd.kt` — create; `cuaderno/{CampaignsState.kt,CampaignsController.kt}` — modify.
- `cuaderno/ui/CampaignsScreen.kt` — modify (add button, `NewCampaignCard`, previews: form, refused label, large text); `composeResources/values/strings.xml` — copy keys only.
- Tests: `commonTest/.../cuaderno/CampaignAddTest.kt` (create), `{CampaignsStateTest,CampaignsControllerTest}.kt` (extend); `jvmTest/.../cuaderno/CampaignsScreenInteractionTest.kt` (extend); `jvmTest/.../screenshots/CampaignsScreenshotsTest.kt` and `androidHostTest/.../screenshots/CampaignsAndroidScreenshotsTest.kt` (extend); goldens as named in the appendix.
- Not expected: `CuadernoRepository.kt`, `CuadernoModel.kt`, `CuadernoCampaigns.kt`, `CampaignDates.kt`, `CampaignSelector.kt`, `App.kt`, store, backup, record screens, navigation table, drawables, backend, contracts, knowledge, Gradle.

## Visual design impact

UI involved: yes. Rules: [DESIGN.md](../../DESIGN.md) "Campañas" paragraph and "Accessibility and validation" (48 dp targets, errors attached to their field, no colour-only meaning). The new card is an outlined `ManijeroCard` like the campaña cards; the button is the filled full-width button the editor already uses. Previews and captures: add form at 360 dp 2× text, and the list (with the add button) wide.

## Durable documentation impact (required)

- `docs/constraints/cuaderno.md` (line ~33, "Campaña dates and creation"): update — rewrite the first MUST so a campaña is created either by a record saved into its range or by the explicit `Guardar` of `Añadir una campaña` in `Ajustes → Campañas`; opening, reading, retrying, changing a field, cancelling, or the device day changing still never create one and write nothing; the label stays fixed once created. Reason line cites `cuaderno_add_campaign` and the 2026-12-02 owner decision. Other bullets stay.
- `DESIGN.md` "Campañas" (line ~500): update — `Añadir una campaña`, the first-year field with prefilled editable dates, the refusals, and that a campaña can now also come from this explicit save; remove "there is no create action" wording if present.
- `docs/screenshot-regression.md` (line ~28) and the golden count in `docs/progress/known-limitations.md`: update — the new capture and the re-recorded `campaigns_light` per host.
- `ARCHITECTURE.md`, `AGENTS.md`, `CONSTRAINTS.md` (index row names the area, not the rule), `CONTEXT.md`, `docs/domain-model.md`, `docs/owner-guide/`, `docs/risks-and-open-questions.md`: not needed — no boundary, workflow, term, owner command or risk changes. The accepted `docs/specs/cuaderno_campaign.md` is history and is not edited.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.AppLaunchTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.CampaignsScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.CampaignsAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new and changed keys; pinned verbatim)

| Key | Text |
|---|---|
| `campaign_add_action` | Añadir una campaña |
| `campaign_add_title` | Nueva campaña |
| `campaign_add_intro` | Escribe el año en que empieza la campaña. Las fechas se rellenan solas y puedes cambiarlas. |
| `campaign_add_year` | Primer año de la campaña |
| `campaign_add_label_line` | Campaña %1$s |
| `campaign_add_error_taken` | Esa campaña ya existe. Elige otro año. |
| `campaign_add_saved` | Campaña añadida. |
| `campaign_add_failed` | No se ha podido guardar la campaña. Inténtalo otra vez. |
| `campaigns_empty` (changed) | Todavía no hay campañas. Añade una aquí o se creará al guardar el primer gasto, entrega o ingreso. |

`Guardar`, `Cancelar`, `Empieza el`, `Termina el`, the date-field labels and every date and overlap message reuse the existing `campaign_edit_*` and `campaign_error_*` keys.

## Appendix

See [`cuaderno_add_campaign.appendix.md`](cuaderno_add_campaign.appendix.md) for research, plan, evidence, and the validator checklist.
