# Spread a large gasto over several campañas

## Source metadata

- `id`: `cuaderno_amortized_expenses` · `area`: `cuaderno` · `depends_on`: `cuaderno_shared_records`, `cuaderno_add_campaign`, `recover_removed_lands`, `cuaderno_campaign_comparison`, `cuaderno_category_charts` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: a gasto such as a 30 000 € truck can be spread over 2–30 campañas. Each campaña's totals, charts, comparison and rentabilidad count only its yearly part, split among the gasto's lands as usual; each campaña's `Gastos` list shows the part (`parte 3 de 10`). `Terminar` moves the remaining parts into the campaña where it ended.
- Verification: commands are in Focused verification; ordered steps are in the appendix.
- Notes — source: the owner-approved brief [`docs/design/cuaderno-refinements/cuaderno_amortized_expenses.brief.md`](../design/cuaderno-refinements/cuaderno_amortized_expenses.brief.md); its "Owner decisions (2026-12-02)" 1–21 are final. **No owner walkthrough: validator accept is final.** **The owner wants no invented behaviour:** every case the brief does not settle was an open question Q1-Q11 below; all are now `DECIDED` (see Owner answers).

## Goal

A person records a big purchase once and each campaña carries only its yearly part, so yearly figures are honest instead of showing the whole payment in the purchase campaña.

## Non-goals

- No residual value, no depreciation other than equal parts, no tax treatment; ingresos and entregas are never spread; no new route family, tab, dependency or Gradle change.
- Shared code reads no clock: land days come from the injected `LandCalendar` (`LandCreationDay`), as in `cuaderno_shared_records`.
- No change to campaña dates/labels rules, categories, the chat, or `Entrega*`.

## Job story

When I buy something that lasts years (a truck, a tractor), I want to enter it once and see a part in each campaña, so each year's figures and my rentabilidad are fair.

## Acceptance Scenarios

### 1. The form option and the yearly parts

Given the gasto form (new or `Cambiar`) · Then `Repartir en varias campañas` (off by default) asks the number of campañas, 2 to 30 (anything else is refused beside the field, every typed value kept, nothing written; field and messages DECIDED Q9 (see Owner answers)), and the first campaña (DECIDED Q1 (see Owner answers)); lands, split choice and categories work as for any gasto · What is spread is the gasto's whole total (direct amount, product lines and jornales) · Each part is the floor of total ÷ number, leftover céntimos one each to the first campañas, so parts always sum to the total (30 000,00 € over 10 → 10 × 3 000,00; 100,00 € over 3 → 33,34 + 33,33 + 33,33; total below the number of céntimos: DECIDED Q7 (see Owner answers)) · The stored gasto belongs to its **first** campaña, which saving creates if missing as any record save does; saving never creates a later campaña · Ingresos and entregas offer no such option.

### 2. Which campañas carry a part

Given a spread gasto · Then campaña number i is the stored campaña whose label is the first label plus i − 1 years (by label, not by dates) · A part counts only while that campaña exists (created by a saved record or in `Ajustes → Campañas`); a missing one counts nowhere until it exists; the full payment is never a cost of the purchase campaña · A first campaña earlier or later than the gasto's date is allowed.

### 3. Which lands share a campaña's part

Given the lands ticked on the gasto · Then a campaña's part is split (equal, or by the tree counts stored at save for `Según el número de olivos`; no tree-count history) among only the ticked lands that were in the app at any time during that campaña: added before its end and not removed before its start, per removed period (day boundaries DECIDED Q2 (see Owner answers)) · A land moved to `Terrenos eliminados` stops sharing the campañas that start after its removal, and one recovered shares again from its recovery; the remaining ticked lands take the full part · A land already in `Terrenos eliminados` before this feature (DECIDED Q3 (see Owner answers)) · With no ticked land present in a campaña, that campaña's part counts only in the all-lands totals as an unassigned (`sin terreno`) gasto (where it is listed: DECIDED Q8 (see Owner answers)) · Shares use the same split arithmetic as `cuaderno_shared_records`, applied to the part over the present lands in checklist order.

### 4. Totals, charts, comparison, rentabilidad

Given spread and ordinary records · Then each campaña's land totals, `Resumen` charts, comparison and rentabilidad, and its all-lands totals, charts and breakdown rows count exactly the yearly parts (rows still sum to the all-lands totals; an absent side stays `Sin datos`) · `Comparar hasta la misma fecha` counts the whole yearly part of the earlier campaña from its first day · Figures that cannot read the land history never guess: the screen reads as unreadable with `Reintentar`.

### 5. Lists

Given a spread gasto · Then every campaña that carries a part shows its own row in the land lists and in the all-lands lists, e.g. `Camión · parte 3 de 10 · 3 000 € (total 30 000 €)`; the amount is that land's share of the part in a land's list; list totals are the shown parts · How the row reads when also shared among lands, its date and its order: DECIDED Q4, Q9 (see Owner answers) · `Cambiar` and `Quitar` from any part row act on the whole purchase; `Quitar` still needs the in-row confirmation and says it removes every campaña's part.

### 6. Terminar

Given a spread gasto · When the person enters an end date inside one of the gasto's own stored campañas (the last one included) · Then the ending is stored as that campaña (by label), it takes all remaining parts (its part becomes its own plus every later one; in the last campaña nothing moves but the ending is recorded) and later campañas carry none; earlier parts do not change · Changing the number of campañas or the first campaña keeps the ending campaña (its part number may change); if it then falls outside the gasto's campañas, `Guardar` is refused with `La campaña en la que terminó ya no forma parte de este gasto. Quita el final o cambia los datos.` (E3) · An entered date outside the own campañas, in a campaña that does not exist, or invalid is refused beside its field with `spread_end_date_error`, nothing written (DECIDED Q11) · `Terminar` lives in the edit form, saved with `Guardar`; rows read as DECIDED Q6/E1 say and the form shows `Terminado en la campaña %1$s.` above the date (E4); `Cambiar` can clear the ending with the 48 dp button `Quitar el final`, shown only while an ending exists, which also clears the note and any E3 refusal and is saved with `Guardar` (all parts return).

### 7. Cambiar: turning it on and off

Given an ordinary gasto · When `Cambiar` turns the option on · Then it becomes spread from the chosen first campaña · Given a spread gasto · When `Cambiar` turns it off · Then the full total is back in the gasto's own campaña (DECIDED Q1 (see Owner answers)) and no part rows remain · `Cambiar` keeps the id.

### 8. Permanent land deletion

Given a land deleted for good · When the purge runs · Then the gasto's shares are re-split exactly like any shared gasto (stored shares re-split, a gasto left with no land is deleted whole) and every campaña's part follows from the new shares; every read, copy and purge retry agrees; the deletion warning counts a spread gasto once.

### 9. Store, backups, land history

Given the land store · Then it keeps each land's removal and recovery dates (closed periods are stored; the current one is the land's removal date in `Terrenos eliminados`); a permanent deletion drops them; older land data without history reads as today (DECIDED Q3 (see Owner answers)) · Given the stored cuaderno or a backup file from before this feature · Then it reads as ordinary (not spread) gastos, migrated on first read with the old store kept as a same-device copy, like earlier migrations; a file written now carries the new backup version, round-trips every spread gasto and the land history, and a file mixing old and new shapes is refused as damaged; `version: 1` rules and checksums are unchanged · `Ajustes → Campañas` records-outside-range count for a spread gasto: DECIDED Q10 (see Owner answers).

### 10. Large text and narrow screens

Given 360 dp at 2× text · Then the form (option, number, first campaña, `Terminar`) and a part row wrap by word with 48 dp targets and no overlap or clip; the option and every field are named to a screen reader.

## Technical approach

- **Model.** `Gasto.spread: SpreadPlan?` (`count` 2..30, `endedCampaign?` = label of the ending campaña), default null, stored; derived-only `Gasto.part: SpreadPart?` (number, count, whole total), never stored or encoded, whose `totalCents`/`shares` describe that campaña's part. Stored `shares` stay the whole gasto's (re-split by purge as today).
- **Pure rules** in `CuadernoSpread.kt`: `spreadParts(total, count, endedPart)`, label series, `LandPresence`, and `expandSpread(snapshot, lands)`, which replaces each spread gasto by one derived `Gasto` per existing series campaña (part cents, shares over present lands, `date` = campaña start). Every existing figure function runs unchanged over the expanded snapshot.
- **Repository.** `effectiveSnapshot()` = `snapshot()` + `expandSpread` over the land source already passed as `landsForMigration` (both hosts already pass `landRepository.snapshot()`); read only when a spread gasto exists. Writes, `accepts`, `withoutLands`, `purgeLand` stay on the raw snapshot.
- **Lands.** `LandSnapshot.absences` (`LandAbsence(landId, removedAt, recoveredAt)`, closed periods); `restore` closes one, `permanentlyDelete` and `replaceAll` carry or drop them; `land-store-v3` adds an `absences` section (`v2` and its copies read as empty, written back as `v3`); days via `LandCreationDay`.
- **Store** `cuaderno-store-v4` (spread fields on the gasto line; `v3` and older read as not spread, written back as `v4` before the read returns). **Backup** `version: 5` (`gastos[].spread`, `lands.absences`, both omitted when absent so `version: 1` checksums hold; older shapes handed on already current).
- **UI.** `GastoFormState`/`GastosController` gain the option, count, first campaña and `Terminar`; lists build rows from `effectiveSnapshot()`, edits read the raw gasto; `ProfitabilityController`, `AllLandsController` read `effectiveSnapshot()`.

## Expected file changes

- Create: `cuaderno/CuadernoSpread.kt`, `lands/LandAbsence.kt`, `cuaderno/ui/SpreadSection.kt`.
- Modify: `cuaderno/{CuadernoModel,CuadernoDrafts,CuadernoSplit,CuadernoRepository,CuadernoStoreFormat,CuadernoStorage,CuadernoBackup,CampaignsState,GastosState,GastosController,AllLandsController,ProfitabilityController}.kt`; `cuaderno/ui/{GastosScreen,AllLandsDetailScreen}.kt`; `lands/{LandSnapshot,LandRepository,LandStoreFormat,LandAutomaticCopies,LandBackupFormat}.kt`; `composeResources/values/strings.xml`.
- Tests: new `commonTest/.../cuaderno/{CuadernoSpreadTest,SpreadModelTest,CuadernoStoreSpreadTest,SpreadFiguresTest,CuadernoBackupSpreadTest,SpreadControllerTest}.kt`, `commonTest/.../lands/LandAbsenceTest.kt`, `jvmTest/.../cuaderno/SpreadInteractionTest.kt`, `jvmTest/.../screenshots/AmortizedExpensesScreenshotsTest.kt`, `androidHostTest/.../screenshots/AmortizedExpensesAndroidScreenshotsTest.kt`; existing store, backup and land tests updated for the new headers and versions.
- Not expected: `Entrega*`, campaña rules, `contracts/`, `backend/`, `knowledge/`, Gradle, hosts (`MainActivity`, `main.kt`), drawables.

## Visual design impact

UI involved: yes. [DESIGN.md](../../DESIGN.md) "Accessibility and validation" (48 dp, errors beside their field, no colour-only meaning). One checkbox row, one number field, the existing campaña selector and a `Terminar` action; part rows are text only. Captures: form with the option on, a part row, both at 360 dp 2× text.

## Durable documentation impact (required)

- `docs/constraints/cuaderno.md`: update — add MUSTs: a spread gasto counts only its yearly part in each campaña; part, land-presence and `Terminar` rules; land removal and recovery history; store/backup versions (line 26); rewrite lines 14–16 only where they say "each record once"; lines 34 and 40 per Q10 and Q4. Reasons cite this spec and the 2026-12-02 decisions.
- `DESIGN.md` Gastos form and list sections: update (option, count, `Terminar`, part row). `docs/domain-model.md` (gasto, land store, store names) and `ARCHITECTURE.md` (store and backup versions): update, wording only.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update.
- `AGENTS.md`, `CONSTRAINTS.md`, `CONTEXT.md`, `docs/owner-guide/`, `docs/risks-and-open-questions.md`: not needed — no workflow, owner command or risk change.

## Open owner questions (all now `DECIDED`; options and recommendation)

- **Q1 first campaña field.** (a) reuse the form's campaña selector (stored campañas plus today's new one), default the date's campaña when stored; turning off keeps the selected one; (b) as (a) but also offer to create the date's campaña; (c) a separate year field. Rec: (b).
- **Q2 day boundaries.** Land created on the campaña's last day / removed on its first day / recovered on a day: (a) all inclusive (any day within start–end counts); (b) strictly before the end and not on or before the start. Rec: (a).
- **Q3 older land data.** A land already in `Terrenos eliminados` when the update installs: (a) use its stored removal date; (b) treat as present throughout. Lands removed and recovered earlier are present throughout. Rec: (a).
- **Q4 part-row date and order.** (a) campaña's first day (as the comparison uses); (b) the purchase date. Rec: (a), purchase date only in the form.
- **Q5 where `Terminar` lives.** (a) in the edit form with a date field and `Guardar`-style confirm; (b) on each row beside `Cambiar`/`Quitar` with an in-row confirm. Rec: (a).
- **Q6 after `Terminar`.** Row wording in the ending campaña and whether `Cambiar` may undo it: (a) `parte 3 de 10` plus a line saying it includes the remaining parts; `Cambiar` can set a new count and clears the ending; (b) the count becomes the ending number; no undo. Rec: (a).
- **Q7 zero parts.** Total below the number of céntimos: (a) allow, later parts are `0,00 €` rows; (b) refuse with a message. Rec: (a).
- **Q8 part with no land.** (a) listed in the all-lands `Gastos sin terreno` section; (b) in `Gastos de varios terrenos` with the `General` mark. Rec: (a).
- **Q9 copy approval.** Approve or change the PROPOSED strings below; includes the field starting empty and how a part row reads when also shared (`General` + `Total X, entre N terrenos` + `parte k de n` + `(total …)`).
- **Q10 outside-range count.** (a) a spread gasto is not counted in the `Ajustes` outside-range count; (b) counted by its purchase date as today. Rec: (a).
- **Q11 `Terminar` target.** A date inside a series campaña that does not exist, or in a gap between campañas: (a) refuse; (b) accept by the label's default dates. Rec: (a).

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests 'com.jamarglex.manijero.AppLaunchTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.AmortizedExpensesScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.GastosScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.SharedRecordsScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.AmortizedExpensesAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.GastosAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.SharedRecordsAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (approved, Q9)

| Key | Text |
|---|---|
| `spread_option` (pinned) · `spread_terminate` (pinned) | Repartir en varias campañas · Terminar |
| `spread_row` (format pinned) | %1$s · parte %2$d de %3$d · %4$s (total %5$s) |
| `spread_count_label` / `_error` | ¿En cuántas campañas? / Escribe un número de 2 a 30. |
| `spread_first_label` | ¿Desde qué campaña? |
| `spread_end_date_error` | Elige una fecha dentro de las campañas de este gasto. |
| `spread_delete_note` | Se quitará de todas sus campañas. |
| `spread_clear_end` | Quitar el final |
| `spread_ended_note` | Terminado en la campaña %1$s. |
| `spread_end_outside_error` | La campaña en la que terminó ya no forma parte de este gasto. Quita el final o cambia los datos. |
| `spread_delete_shared_note` | Se quitará de todas sus campañas y de todos sus terrenos. |
| `spread_includes_remaining` | Incluye las partes que faltaban. |
| unassigned part mark | sin terreno (pinned wording) |

## Owner answers to the open questions (2026-12-02)

Every former open question Qn is `DECIDED Qn` as follows.

- Q1: (b) the form's campaña selector, defaulting to the date's campaña, which may be created on save if not stored.
- Q2: (a) inclusive edge days.
- Q3: (a) a land already removed at install uses its stored removal date.
- Q4: (a) a part row shows, and sorts by, its campaña's first day.
- Q5: (a) `Terminar` lives in the edit form, with the end date, saved with `Guardar`.
- Q6: (a) keep `parte k de N`, add a line saying it includes the remaining parts; `Cambiar` can clear the ending.
- Q7: (b) refuse when any part would be 0,00 €: `El importe es demasiado pequeño para repartirlo en tantas campañas.`
- Q8: (a) a part with no present land is listed in `Gastos sin terreno`.
- Q9: the proposed copy table is approved as written.
- Q10: (a) a spread gasto never counts in the `Ajustes → Campañas` outside-range warning.
- Q11: (a) refuse an end date in a missing campaña or a gap (`spread_end_date_error`).

## Owner answers after implementation (2026-12-03)

- E1. `Terminar` with an end date in the last campaña is recorded as ended in that last part, with
  the ended note on its row.
- E2. The ending stays tied to the campaña of the end date. Changing the number of campañas or the
  first campaña keeps it there (its part number may change, e.g. part 4 becomes part 3).
- E3. If after such a change the ending campaña is no longer one of the gasto's campañas, `Guardar`
  is refused: `La campaña en la que terminó ya no forma parte de este gasto. Quita el final o cambia los datos.`
- E4. When editing a gasto that has an ending, the form shows `Terminado en la campaña %1$s.`
  above the `Terminar` date field.
- E5. A ticked land the land store does not know is never present: its part goes to the other
  present ticked lands, or to `sin terreno` when none is present.
- E6. Removing a gasto that is both spread and shared shows one note:
  `Se quitará de todas sus campañas y de todos sus terrenos.`
- E7. Part rows (description, else category, as the first text) and `Incluye las partes que faltaban.` are approved as built.

## Appendix

See [`cuaderno_amortized_expenses.appendix.md`](cuaderno_amortized_expenses.appendix.md) for research, the ordered steps, evidence, and the validator checklist.
