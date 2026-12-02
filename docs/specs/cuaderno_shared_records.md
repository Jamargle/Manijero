# Gastos and dinero recibido that apply to one or several lands

## Source metadata

- `id`: `cuaderno_shared_records` · `area`: `cuaderno` · `depends_on`: `cuaderno_screens_tidy`, `cuaderno_add_campaign`, `cuaderno_backup`, `cuaderno_income_categories`, `all_lands_summary` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: every gasto and every dinero recibido names the lands it applies to. One land is an ordinary record; several lands is a shared record, split equally or by tree count, and each land's share counts in that land's totals. The all-lands section of `Cuaderno` gains `Añadir gasto` and `Añadir ingreso` next to `Ver el desglose por terreno`, and the all-lands detail puts its add action in the top bar.
- Verification: commands are in Focused verification; the ordered steps and what each step runs are in the appendix.
- Notes — source: the owner-approved brief [`docs/design/cuaderno-refinements/cuaderno_shared_records.brief.md`](../design/cuaderno-refinements/cuaderno_shared_records.brief.md); its "Owner decisions (2026-12-02)" are final and are not reopened. **No owner walkthrough: validator accept is final.** Large feature kept as one: data model, store and backup versions, figures, deletion re-split, two forms, lists and entry points; the appendix splits the work into ordered steps that each leave the build green.

## Goal

A person records a gasto or dinero recibido once for the lands it belongs to and every land's figures carry its fair share, replacing the "general gasto" that counted in no land.

## Non-goals

- No sharing for entregas; no split by hectares; no land "owned since" date; no per-record manual shares; no new route family, tab, dependency or Gradle change.
- Shared code reads no clock: a land's creation day is the device's local calendar day of `createdAtEpochMillis`, through an injected `LandCalendar` (hosts install `DeviceLandCalendar`; the default and tests are deterministic; owner revision 17).
- No change to campaña rules, categories, entregas, the chat, or the land stores.

## Job story

When one expense or payment covers several of my lands (insurance, electricity, a cooperative sale), I want to enter it once and see each land carry its part, so each land's figures are honest without typing it several times.

## Acceptance Scenarios

### 1. The split arithmetic

Given an amount and the ticked lands in checklist order · When `A partes iguales` · Then each share is the floor of amount ÷ lands and the leftover céntimos go one each to the first lands (100 € over 3 → 33,34 + 33,33 + 33,33; 0,01 € over 2 → 0,01 + 0,00) · When `Según el número de olivos` · Then shares are proportional to each land's tree count, floored, leftover céntimos go one each to the largest fractional remainders (ties: earlier land) · In every case the shares sum exactly to the amount, one land gets the whole amount, and the shares are **stored** with the tree counts used, so a later tree-count edit never changes a saved record (re-saving an edit recomputes).

### 2. Both forms: the land checklist

Given the gasto form or the dinero recibido form (same seven categories as today) · Then `¿A qué terrenos corresponde?` lists every active land with a checkbox; a record's land that is no longer active is listed ticked as `Terreno quitado` · Opened from a land's screen · Then that land is ticked · Opened from the all-lands section or detail · Then the lands created on or before the **record's date** are ticked and later-created lands are listed unticked; when none qualifies, none is ticked · Changing the date re-applies the date ticks only while no box was touched · With two or more lands ticked · Then `¿Cómo se reparte?` offers `A partes iguales` (default) and `Según el número de olivos`, with a preview line per land (`Nombre: importe`) once the amount is valid · Refusals keep every typed value and write nothing: no land ticked → `Elige al menos un terreno.`; `Según el número de olivos` with a ticked land lacking a tree count → the message names every such land and says its trees must be added first, and it shows as soon as that split is chosen with such a land ticked, not only at `Guardar`.

### 3. Save, edit, delete

Given a valid form · When `Guardar` returns `Done` · Then exactly one record with its shares is stored and the list rereads · Tapping a shared row from any of its lands' lists opens the same form with all its lands, split and date ticks as stored; `Cambiar` keeps the id; `Quitar` (after the in-row confirmation, which says it leaves all its terrenos) removes the whole record · A failed or thrown write keeps the form and values, shows the fixed failure and never reads as saved · An unreadable store or land list offers no form, only the read failure and `Reintentar`.

### 4. Totals, breakdown, charts, comparison, rentabilidad

Given shared and ordinary records · Then a land's totals, `Resumen` charts, comparison and rentabilidad include exactly its shares; the all-lands totals, charts and comparison count each record once at its full amount; the per-land breakdown rows (lands, removed lands, `Otros terrenos`) sum exactly to the all-lands totals and there is no general-gastos row; a removed land keeps its share and its row still reads `Terreno quitado` · An absent side stays `Sin datos`, never `0 €`.

### 5. Lists and entry points

Given a land's `Gastos` and `Dinero recibido` · Then they show every record that includes the land, a shared one marked `General` with that land's share as its amount and its total and land count in a line; a one-land record has no mark; list totals are that land's shares · The all-lands detail lists the shared (two or more lands) gastos and the shared dinero recibido of the viewed campaña, each with its own total and honest empty line, and its add actions (`Añadir gasto`, `Añadir ingreso`) are in the top bar and no longer at the bottom · The Cuaderno all-lands section shows `Añadir gasto` and `Añadir ingreso` beside `Ver el desglose por terreno`, 48 dp, hidden when the store is unreadable · With no active land, adding a gasto or an ingreso is not allowed anywhere: these actions (and the top-bar ones) explain that a land must be added in `Mis terrenos` or recovered in `Terrenos eliminados` first and open no form; records whose lands are all removed can still be edited (keeping those lands) and removed · Unassigned old gastos are listed in their own section `Gastos sin terreno` on the all-lands detail (with its own total), shown only while such gastos exist in the viewed campaña, and they are not in `Gastos de varios terrenos`; while no active land exists such a gasto can be changed and saved and stays unassigned, and once a land exists saving it needs at least one ticked land, as for any record · Otherwise both open the form with the all-lands ticks, and saving returns to the screen the form was opened from · The per-land section gets no extra add button.

### 6. Permanent land deletion re-splits

Given a land deleted for good · When the purge runs · Then the land is dropped from every shared record and the full amount is re-split among the remaining lands (equal again, or by their stored tree counts, same arithmetic), a record left with no land is deleted as today, and every read, automatic copy and later purge retry gives the same result · The deletion warning also says that what the land shares with others is re-split, only when such records exist.

### 7. Migration of the store and of backups

Given a stored cuaderno from before this feature (store `v1` or `v2`) · When it is first read · Then it is rewritten as the new store version before the read returns; each general gasto becomes a shared gasto split equally over the active lands created on or before its date, else over every active land; with no active land it stays unassigned (no lands), counted only in the all-lands totals with its own `Gastos generales (sin terreno)` breakdown row shown only while such gastos exist, never split among removed lands and never dropped, and it gets lands when the person edits it once a land exists; lists, totals and copies then agree · A refused rewrite or an unreadable land list reads as an unreadable cuaderno (nothing written, `Reintentar`), never as an empty one · Automatic copies in the old version migrate the same way when recovered · Given a backup file of the two older versions · When previewed and restored · Then it imports with the same rule over the file's own lands · A file written now carries the new backup version, round-trips every share and split, and a file mixing old and new shapes is refused as damaged.

### 8. Large text and narrow screens

Given 360 dp at 2× text · Then both forms (checklist, split choice, preview), a land list with a shared row, the all-lands section buttons and the top-bar actions wrap by word, keep 48 dp targets, and nothing overlaps or clips; every checkbox row names its land to a screen reader.

## Technical approach

- **Model.** New `LandShare(landId, cents, trees?)` and `SplitMode { EQUAL, TREES }`. `Gasto` and `Ingreso` replace `landId` by `shares` and `split`: at least one share, unique land ids, `cents >= 0`, the sum equals `totalCents` / `amountCents`, `trees` present and positive exactly when `TREES`. `Entrega` is unchanged. `landIds` and `shareOf(landId)` are the read helpers.
- **Pure rules** in `CuadernoSplit.kt` (no clock, no store): `splitCents`, `resplitWithout(shares, removedIds)`, `landCreatedOn(epochMillis)` (the injected `LandCalendar`'s day), the date tick rule, general-gasto migration (`ShareLand`: id, creation day, trees, active). Drafts carry `LandTarget(landId, trees?)` plus `split`; the repository computes and stores shares at write.
- **Figures.** `landTotals`, `landCategoryTotals`, `landComparison` sum `shareOf(land)`; `campaignTotals`, `campaignCategoryTotals` use full amounts; `campaignBreakdown` loses its `GENERAL` row and `generalGastosCents`/`generalCents` disappear. `landRecordCounts` counts records that go with the land and adds how many are shared.
- **Repository.** `accepts` and `isLandWritable` check every share's land against the purge marker; `withoutLands` re-splits (idempotent, so marker filtering on every read and copy sanitizing agree).
- **Store** `cuaderno-store-v3` writes shares and split; `v1`/`v2` read through a lazily-called land source (`CuadernoRepository(landsForMigration = …)`, default empty, wired by `MainActivity` and `main.kt` from the land repository) and are written back as `v3` before the read returns, as the land store did for its own migration.
- **Backup** `version: 4`: gastos and ingresos carry `shares` and `split` and no `landId`; the two older shapes (no category, no shares) are read through `CuadernoBackupFormat.fromJson`, migrated by the file's own lands, and handed on already in the new shape, so nothing downstream sees an old record. Checksums and the `version: 1` rules are unchanged.
- **Controllers and forms.** `GastosController`/`IngresosController` receive `landsProvider` (from `landListState.lands`); a shared `LandPickerState` (options, ticks, touched, split, pure reducer and validation) is embedded in both form states and rendered by one `LandPickerSection`; `openGeneral` becomes `openShared(selected)` (records with two or more lands) and a `startSharedAdd` opens the form from the all-lands section. The old general form routes are reused for the all-lands forms, with an App-level return target (`CuadernoHome` or `AllLandsDetail`); `AppShell` `menuItems` carries the two top-bar actions on `AllLandsDetail`.

## Expected file changes

- Create: `cuaderno/{CuadernoSplit.kt,LandPicker.kt}`, `cuaderno/ui/LandPickerSection.kt`.
- Modify: `cuaderno/{CuadernoModel,CuadernoDrafts,CuadernoTotals,CuadernoCategoryTotals,CampaignComparison,CuadernoRepository,CuadernoStoreFormat,CuadernoStorage,CuadernoBackup,GastosState,GastosController,IngresosState,IngresosController,AllLandsState,AllLandsController}.kt`; `cuaderno/ui/{GastosScreen,IngresosScreen,AllLandsDetailScreen,CuadernoHomeScreen,ResumenScreen}.kt`; `lands/{LandBackupFormat,LandBackupController,PermanentlyDeleteLandState,PermanentlyDeleteLandScreen}.kt`; `App.kt`, `AppNavigation.kt`; `composeResources/values/strings.xml`; `androidApp/.../MainActivity.kt`, `desktopApp/.../main.kt` (land source only).
- Tests: new `commonTest/.../cuaderno/{CuadernoSplitTest,LandPickerTest,SharedRecordsModelTest,CuadernoStoreMigrationTest,CuadernoBackupSharesTest,SharedFiguresTest,SharedRecordsControllerTest}.kt`, `jvmTest/.../cuaderno/SharedRecordsInteractionTest.kt`, `jvmTest/.../screenshots/SharedRecordsScreenshotsTest.kt`, `androidHostTest/.../screenshots/SharedRecordsAndroidScreenshotsTest.kt`; existing cuaderno and lands tests and fixtures updated for the new model; goldens as named in the appendix.
- Not expected: `Entrega*`, `CampaignsController`, campaña code, `contracts/`, `backend/`, `knowledge/`, Gradle, drawables.

## Visual design impact

UI involved: yes. [DESIGN.md](../../DESIGN.md) "Accessibility and validation" (48 dp, errors beside their field, no colour-only meaning). The checklist is one checkbox per row with the land name as the whole row's label; the split choice is two radio-style rows; the `General` mark is text, not colour. Previews and captures: both forms at 360 dp 2× text, a land list with a shared row, the all-lands detail and Cuaderno section at the wide viewport.

## Durable documentation impact (required)

- `docs/constraints/cuaderno.md`: update — line 12 ("land totals exclude general gastos"), 14 (breakdown/general row), 15 (charts "no general gastos"), 22 (deletion warning also names shared records), 26 (backup `version`), 49 in the rentabilidad MUST ("general gastos MUST stay out") rewritten as: every gasto and ingreso names one or more lands; each land counts exactly its stored share, all-lands counts each record once, breakdown rows sum to the all-lands totals; shares are computed at save, stored, and re-split only by permanent land deletion; the store and backup migration rule. Reason lines cite `cuaderno_shared_records` and the 2026-12-02 owner decision. A new MUST: no general (no-land) record can exist.
- `DESIGN.md` (lines ~473, 517–528) all-lands, Resumen, Gastos and Dinero recibido sections: update — the checklist, split, `General` mark, top-bar and section actions, the shared sections; remove every "general gastos count only in the all-lands" sentence.
- `docs/domain-model.md` (the `General Gasto ── belongs to no Land` line and the cuaderno store paragraph) and `ARCHITECTURE.md` (cuaderno store and backup lines that name `cuaderno-store-v2`, `version: 3` or general gastos): update — wording only.
- `docs/screenshot-regression.md` and the golden count in `docs/progress/known-limitations.md`: update — new captures and re-recorded ones.
- `AGENTS.md`, `CONSTRAINTS.md` (the index names the area, not the rule), `CONTEXT.md`, `docs/owner-guide/`, `docs/risks-and-open-questions.md`: not needed — no workflow, term, owner command or risk changes. Accepted specs (`cuaderno_backup`, `all_lands_summary`, …) are history and are not edited.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests 'com.jamarglex.manijero.AppLaunchTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.SharedRecordsScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.GastosScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ResumenScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.SharedRecordsAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.GastosAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AllLandsAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.CuadernoHomeAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ResumenAndroidScreenshotsTest'
```
<!-- verify:end -->

## Copy table (new and changed keys; pinned verbatim)

| Key | Text |
|---|---|
| `shared_lands_question` | ¿A qué terrenos corresponde? |
| `shared_split_title` / `_equal` / `_trees` | ¿Cómo se reparte? / A partes iguales / Según el número de olivos |
| `shared_share_line` | %1$s: %2$s |
| `shared_error_no_land` | Elige al menos un terreno. |
| `shared_error_trees` | Para repartir según los olivos, añade primero el número de olivos de: %1$s. |
| `shared_mark` · `shared_row_total` | General · Total %1$s, entre %2$d terrenos |
| `shared_delete_note` | Se quitará de todos sus terrenos. |
| `gastos_shared_intro` / `ingresos_shared_intro` | Apunta un gasto de uno o de varios de tus terrenos. / Apunta dinero recibido por uno o por varios de tus terrenos. |
| `all_lands_add_gasto` / `all_lands_add_ingreso` | Añadir gasto / Añadir ingreso |
| `all_lands_shared_gastos_title` / `_empty` / `_total` | Gastos de varios terrenos / Todavía no hay gastos de varios terrenos en la campaña %1$s. / Total de gastos de varios terrenos: %1$s |
| `all_lands_shared_ingresos_title` / `_empty` / `_total` | Dinero recibido de varios terrenos / Todavía no hay dinero recibido de varios terrenos en la campaña %1$s. / Total de dinero recibido de varios terrenos: %1$s |
| `all_lands_breakdown_note` (changed) | Lo que es de varios terrenos se reparte entre ellos: las partes de cada terreno suman el total de todos. |
| `resumen_shared_note` (replaces `resumen_general_note`) | Si un gasto o un dinero recibido es de varios terrenos, aquí cuenta la parte de este terreno. |
| `permanently_delete_land_shared` | Lo que este terreno comparte con otros se repartirá entre los demás terrenos. |

Removed: `all_lands_general_*`, `general_gastos_*`, `resumen_general_note`. `Terreno quitado`, `Guardar`, `Cancelar`, `Quitar`, `Cambiar` and every date, amount and category message reuse existing keys.

## Appendix

See [`cuaderno_shared_records.appendix.md`](cuaderno_shared_records.appendix.md) for research, the ordered steps, evidence, and the validator checklist.
