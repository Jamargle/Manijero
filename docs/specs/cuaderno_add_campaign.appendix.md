# cuaderno_add_campaign — appendix

## Repository research

### Files inspected

- `docs/design/cuaderno-refinements/cuaderno_add_campaign.brief.md` — the four final owner decisions.
- `docs/constraints/cuaderno.md` — "Campaña dates and creation": the first MUST (line 33) says only a saved record may create a campaña; it is the rule to rewrite. The overlap MUST (line 35) and the no-clock MUST already cover the new path.
- `shared/.../cuaderno/CampaignsController.kt` — `saveDates` is the model: validate the six fields, `campaignFit` against the state's snapshot, then `scope.launch` with the `CancellationException` rethrow and `StorageFailed` mapping; `savedState()` rereads and clears the editor fields; `read()` guards a null snapshot.
- `shared/.../cuaderno/CampaignsState.kt` — `CampaignsState`, `CampaignsAction`, the pure `reduce`, `CampaignsNotice {SAVED, SAVE_FAILED}`, `CampaignRangeError`. Field edits already clear their own problem and notice.
- `shared/.../cuaderno/CampaignDates.kt` — `validateCampaignRange` (field problem wins over order), `parseCampaignDate`, `dayMonthYearText`; reused as is.
- `shared/.../cuaderno/CuadernoCampaigns.kt` — `campaignFit(campaigns, label, start, end, excludeId)` returns `Fits`/`LabelTaken`/`Overlaps(label)` and mirrors the repository; callers must check it first because the repository throws.
- `shared/.../cuaderno/CuadernoDate.kt` — `CampaignLabel(firstYear)` (`text`, `defaultStart`, `defaultEnd` with leap-year February, `forDate`, `MAX_FIRST_YEAR = 9998`, range `MIN_YEAR..9998`).
- `shared/.../cuaderno/CuadernoRepository.kt` — `createCampaign(draft)` (line ~100) reads for write, appends, calls `requireCampaignFits` (throws `IllegalArgumentException` on a duplicate label or overlap; adjacent allowed); unchanged.
- `shared/.../cuaderno/CuadernoModel.kt` and `CuadernoDrafts.kt` — `Campaña.datesAdjusted` is derived from the label, so a saved non-default range shows `Fechas cambiadas` with no new field.
- `shared/.../cuaderno/ui/CampaignsScreen.kt` — list, `CampaignCard` (edit action only while no editor is open), `CampaignDatesEditor` (reusable for the form), previews; its KDoc says "There is no create action", which must change.
- `shared/.../cuaderno/ui/DateFieldsRow.kt` — three-field row, stacked at `usesLargeText()` (>= 1.5×), `campaignDateProblemText`; `DateField` is private, so the year field is built with `ManijeroMeasureField` directly.
- `shared/.../App.kt` — `AppDestination.Campaigns` calls `controller.open()` then `CampaignsScreen(state, onAction)`; nothing to change.
- `shared/.../composeResources/values/strings.xml` — `campaigns_*` and `campaign_*` keys (lines ~155–185); `campaigns_empty` still says the first campaña comes only from a record.
- `DESIGN.md` line ~500 — the `Campañas` sentence to update. `docs/screenshot-regression.md` line ~28 and `docs/progress/known-limitations.md` — capture and golden count.
- Tests: `commonTest/.../cuaderno/{CampaignsControllerTest,CampaignsStateTest}.kt` (fake clock `{ today }`, `MemoryCuadernoStorage`, `testCuadernoRepository`); `jvmTest/.../cuaderno/CampaignsScreenInteractionTest.kt` (`runDesktopComposeUiTest` on `App` with an injected `CuadernoClock` of 29/11/2026); `{jvmTest,androidHostTest}/.../screenshots/Campaigns{,Android}ScreenshotsTest.kt` (`campaigns_light`, 900×1000).
- Not inspected: whether any other caller builds a `CampaignsState` positionally (the new fields have defaults, so none should break); the implementer confirms by compiling.

### Existing patterns to follow

- Pure transitions in `reduce`, store actions in the controller, screen only renders state and reports `CampaignsAction`.
- Every date-dependent rule takes `today` from the state read once at open; no clock read in composition or in `save`.
- Failure maps to one payload-free notice; no label, date or land name is logged.
- Screens show a notice callout above the list and keep typed values after any refusal.

### Decisions the planner made (within the brief)

- **Typed first year, not a pick list.** Owner decision 1 allows any label past or future; a finite list cannot be "any", and a typed four-digit year with a derived `Campaña 2027/2028` line is the simplest control for a person with little computer experience. "Label choices exclude stored labels" is met by the suggestion skipping stored labels and a stored label being refused with its own message.
- **Changing the year re-prefills the six dates**, so the defaults always match the label; the form copy says the dates are editable, and the year comes first on screen. The alternative (keep typed dates) leaves a `2027` label with 2026 dates, the worse failure.
- **Stored label is refused at `Guardar`**, like every other validation here, not live.
- **No add action when the store could not be read**, because the stored labels are unknown and a duplicate could not be refused.
- **New notices rather than reusing `Fechas guardadas.`**, which would misdescribe the add.

## Implementation plan

1. Add `CampaignAdd.kt` (`suggestedNewCampaignYear`, `NewCampaignLabelProblem`, `parseNewCampaignYear`) and `CampaignAddTest`.
2. Extend `CampaignsState` (fields, `StartAdd`, `NewYearChanged`, notices) and its `reduce`; extend `CampaignsStateTest`.
3. Extend `CampaignsController`: `Save` branch, `addCampaign()`, `savedState(notice)`; extend `CampaignsControllerTest`.
4. Add the copy keys and reword `campaigns_empty`.
5. `CampaignsScreen.kt`: add button after intro and notice (READY only, hidden while an editor or form is open), `NewCampaignCard`, hide `CampaignCard` edit action while adding, notice callouts for `ADDED`/`ADD_FAILED`, update the KDoc, add previews (form, refused label, large text).
6. Extend `CampaignsScreenInteractionTest` through `App` (see Verification plan).
7. Screenshots on both hosts: re-record `campaigns_light`; add `campaigns_add_form_large_text` (360 dp, 2×, form open with a refused label). Record goldens with the documented record task, never by hand.
8. Docs: constraint rewrite, `DESIGN.md`, `docs/screenshot-regression.md`, golden count in `known-limitations.md`.
9. Run the focused block, then `./scripts/init.sh --feature cuaderno_add_campaign`.

## Verification plan

- `./scripts/init.sh --feature cuaderno_add_campaign` runs the four contract commands unchanged.
- `CampaignAddTest`: suggestion with no stored campaña, today's label stored, a run of stored labels, `MAX_FIRST_YEAR`; parse of blank, three or five digits, letters, `999`, `9999`, a stored label, a valid past and future year.
- `CampaignsStateTest`: `StartAdd` prefills a leap and a non-leap end, is ignored when unreadable, while editing or while adding; `NewYearChanged` re-prefills only for a valid year; `CancelEdit` clears the form; `StartEdit` ignored while adding.
- `CampaignsControllerTest`: open, `StartAdd`, field changes, cancel and a day change write nothing (storage snapshot equal); saving `2024` and `2027` stores one campaña each with the typed dates; adjusted dates stored as typed; first campaña in an empty store; stored label refused; overlap names the other label; adjacent range accepted; blank, impossible and order refusals keep every field; a failing storage and a throwing repository give `ADD_FAILED` with the form and values kept; a retry after the failure creates exactly one campaña; unreadable store offers no form; existing records and date edits untouched.
- `CampaignsScreenInteractionTest` (on `App`, 29/11/2026): button present at 48 dp for an empty and a populated store, absent when unreadable and while an editor is open; open form shows `2027`, `Campaña 2027/2028`, `1`/`3`/`2027` and `28`/`2`/`2028`; change the year to `2024` and save, then the list shows `2024/2025` after `2026/2027`; stored year shows the taken message; overlap message; `Cancelar` leaves the list as it was.
- E2E: no persistent E2E command covers Compose screens; the `App`-level interaction tests cover the flow.
- Manual: none required; no owner walkthrough. The validator reads the large-text capture and the wide list capture.

## Evidence to capture

- Test names for scenarios 1–7, one line each.
- The golden names recorded or re-recorded per host and the updated golden count.
- The constraint text as rewritten, and the `DESIGN.md` sentence.

## Feature evidence

- Implementer 2026-12-02. The planner's untested verify block ran unchanged and was correct (no fix needed).
- `./scripts/init.sh --feature cuaderno_add_campaign`: passed (jvmTest cuaderno.* + AppLaunchTest, both host compiles, both screenshot verifies).
- `./scripts/init.sh --fast`: all 10 offline checks passed (3654 backend passed, 9 skipped).
- Tests by scenario: 1/6 `CampaignsScreenInteractionTest` (button 48 dp, hidden when unreadable or editing, Cancelar leaves store identical) and controller `opening_the_add_form_and_changing_fields_write_nothing`; 2 `CampaignsStateTest` (prefill leap and non-leap, year re-prefill) and interaction prefill; 3 controller past/future/first/adjusted saves; 4 controller stored label, overlap, adjacent, field and order refusals; 5 controller failed write then single retry; 7 captures. Pure rules in `CampaignAddTest`.
- Goldens: re-recorded `campaigns_light` and added `campaigns_add_form_large_text` (360 dp, 2x, 2300 tall) on both hosts with the record tasks; opened both. Counts: 82 Desktop, 73 Android PNGs (155).
- Docs: `docs/constraints/cuaderno.md` first MUST rewritten; `DESIGN.md` Campañas sentence extended; `docs/screenshot-regression.md` and `known-limitations.md` counts updated.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no repository, store, backup, selector or record change; no clock read in shared code).
- [ ] Acceptance scenarios 1–7 pass, with evidence; nothing is written before `Guardar` (open, retry, field change, `Cancelar` leave the store identical).
- [ ] A past and a future label can each be added; a stored label and an overlapping range are refused with the pinned messages, values kept; a failed write never reads as saved.
- [ ] No add action when the store is unreadable; no second editor or form can replace typed values.
- [ ] The 360 dp 2× capture shows no overlap or clipping and 48 dp targets; goldens recorded with the task, not by hand.
- [ ] `docs/constraints/cuaderno.md` first MUST rewritten as specified and `DESIGN.md` updated; nothing restated across files.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature cuaderno_add_campaign`.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
