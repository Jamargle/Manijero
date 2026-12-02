# cuaderno_shared_records — appendix

## Repository research

### Files inspected

- `docs/design/cuaderno-refinements/cuaderno_shared_records.brief.md` — the 13 final owner decisions; no owner questions remain.
- `docs/specs/cuaderno_add_campaign.md` (+ appendix) — spec shape and a focused verify block that ran correctly unchanged.
- `docs/constraints/cuaderno.md` — lines 12, 14, 15, 22, 26 and the rentabilidad MUST (line ~49 in the profitability area) are the rules to rewrite; line 36 (no clock in commonMain) binds the creation-day rule.
- `cuaderno/CuadernoModel.kt` — `Gasto.landId: String?` (`null` = general), `Ingreso.landId`, `totalCents` derived, `Entrega` untouched; invariants live in `init`.
- `cuaderno/CuadernoTotals.kt` — `landTotals` (excludes general), `campaignTotals`, `generalGastosCents`, `BreakdownRowKind.GENERAL`, `campaignBreakdown`, `landRecordCounts`; `sumOrNull` keeps an absent side `null`.
- `cuaderno/CuadernoCategoryTotals.kt`, `cuaderno/CampaignComparison.kt` — land and all-lands scopes filter on `landId` (`inScope`); `ProfitabilityController` only calls `landTotals`/`landCategoryTotals`/`landComparison`, so it needs no edit.
- `cuaderno/CuadernoRepository.kt` — `accepts` and `isLandWritable(landId?)`, `withoutLands` (purge filter applied on every read, copy sanitize and write), `purgeLand`, `replaceAll`, `readSnapshot` (legacy decode has no lands, write-through precedent in `restoreFromAutomaticCopies`).
- `cuaderno/CuadernoStoreFormat.kt` — `cuaderno-store-v2` line format, `v1` legacy ingreso branch, `requireEveryRecord` for copies; `landId` empty means general. `CuadernoStorage.kt` holds `CuadernoSnapshotFormat.unwrap` (copies).
- `cuaderno/CuadernoBackup.kt` — `PortableGasto.landId?`, `PortableIngreso.landId`, `landIds()`, `toSnapshotOrNull`, `CuadernoBackupFormat.fromJson(withIngresoCategory)` shape check by JSON keys; `lands/LandBackupFormat.kt` (`VERSION=3`, `decodeBoth`, checksum over the opaque cuaderno element) and `lands/LandBackupController.kt` (`toSnapshotOrNull` at restore, `fileLandIds`).
- `cuaderno/CuadernoDrafts.kt` — `GastoDraft.landId?`, `IngresoDraft.landId`, `toGasto`/`toIngreso`; `cuaderno/PermanentLandDeletion.kt` — purge order; `lands/PermanentlyDeleteLandScreen.kt` and `PermanentlyDeleteLandState.kt` — the counts warning.
- `cuaderno/GastosController.kt`, `GastosState.kt` — `open`, `openGeneral`, `startAdd`/`startEdit` (belongs-to-list check), `save`, `buildListState` (filters on `landId`), `GastoFormState(landId, landName)`, `toDraft`, `fromGasto`, `GastoRowState`, `GastosListState.general`. `IngresosController.kt`, `IngresosState.kt` — same shape, land-only.
- `cuaderno/AllLandsController.kt`, `AllLandsState.kt` — `generalCents`, `refresh()` after writes. `cuaderno/CuadernoRecordOrder.kt` — `newestFirst` still sorts rows.
- `cuaderno/ui/{GastosScreen,IngresosScreen,AllLandsDetailScreen,CuadernoHomeScreen}.kt` — form frame with `landId == null` intro, `AllLandsGeneralSection`, `AllLandsCard` with the one `onOpen` button, previews to update.
- `App.kt`, `AppNavigation.kt` — `allLands`/`gastos`/`ingresos` controllers, `AddGeneralGasto`/`EditGeneralGasto`, `onOpenAllLands` (`gastos.openGeneral`), `landListState.lands` (fresh on entering `CuadernoHome`), `menuItems` on `AppShell`, `ic_add`.
- `lands/Land.kt` — `treeCount: Int?`, `createdAtEpochMillis`. `CuadernoClock.kt` — one method, left unchanged.
- `androidApp/.../MainActivity.kt`, `desktopApp/.../main.kt` — both construct `LandRepository` and `CuadernoRepository` side by side, so the land source for migration is a one-line wiring.
- `docs/domain-model.md` line ~59 — the land store's v1→v2 migration (write before the read returns, a refused write is a failed read): the precedent for the store migration.
- Tests: `commonTest/.../cuaderno/CuadernoTestFixtures.kt` (`gastoDraft`, `ingresoDraft`, `testCuadernoRepository`) and about 46 test files construct `Gasto`/`Ingreso`/drafts; `jvmTest/.../screenshots/GastosScreenshotsTest.kt` shows the capture shape.
- Not inspected: `IngresosScreen` list-row internals, `ResumenScreen` note placement, the exact `AppShell` `menuItems` rendering on detail routes (the implementer confirms the two top-bar items show and are 48 dp; if `menuItems` is hidden there, use the existing `ManijeroTopBarAction` path).

### Decisions the planner made (within the brief)

- **Shares and tree counts are stored on the record.** Decision 5 re-splits "by their stored tree counts", so each `LandShare` keeps the `trees` used; re-split and every later read are deterministic and idempotent.
- **`landId` stays a constructor parameter until step 6** (`null` for general or shared; `shares` defaults from it), so steps 2–5 keep every existing test compiling and green; step 6 deletes it and the compiler finds every consumer.
- **Creation day is the device's local calendar day of `createdAtEpochMillis`** (owner revision 17, replacing the planner's UTC choice): `LandCreationDay.calendar` (a `LandCalendar`) is installed by the Android and Desktop entry points as `DeviceLandCalendar`; the default is UTC so tests and a host without one are deterministic, and tests inject a fixed calendar.
- **Zero active lands during migration:** the brief covers "no land by that date" but not "no active land". A silent drop would lose a person's gasto, so the removed lands take it; with no land at all the gasto is dropped (the same end as a single-land record whose land is purged).
- **A migrated or shared record over one land is an ordinary record**, listed only in that land's list; the all-lands detail lists records with two or more lands.
- **The deletion warning gains one sentence** (only when shared records exist) because the destructive action now changes other lands' figures; counts of what goes with the land are unchanged and `LandRecordCounts` gains a `shared` count.
- **A shared record whose land is no longer active** stays editable: the checklist keeps it ticked as `Terreno quitado`; re-saving an edit recomputes shares with current tree counts.
- **Top-bar add actions use the existing `menuItems` (`⋮`) mechanism** with `ic_add`; no new top-bar component.

## Implementation plan

Green means the named test classes pass and both hosts compile; goldens are recorded once, in step 10. After steps 3 and 6, also run `./gradlew --quiet :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.CampaignsAndroidScreenshotsTest'` (an unaffected capture) so `androidHostTest` sources still compile. The default per-step check is `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*'` plus `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin`.

1. **Pure arithmetic and picker rules (additive).** `CuadernoSplit.kt` (`LandShare`, `SplitMode`, `LandTarget`, `splitCents`, `resplitWithout`, `landCreatedOn`, `ShareLand`, `migrateGeneralShares`) and `LandPicker.kt` (`LandPickerState` with options, ticks, touched, split, `reduce`, date ticks, validation, preview); tests `CuadernoSplitTest`, `LandPickerTest`. Check: `:shared:jvmTest --tests '*CuadernoSplitTest' --tests '*LandPickerTest'`.
2. **Retire the general path (deletion only).** Remove `AllLandsGeneralSection`, `GastosController.openGeneral`, `GastosListState.general`, the `AddGeneralGasto`/`EditGeneralGasto` branches in `App.kt`/`AppNavigation.kt` (keep the enum entries for step 9), the `general_gastos_*` and `all_lands_general_*` strings and their tests; nothing can create a `landId = null` record afterwards. Default check.
3. **Model gains shares (additive).** `Gasto`/`Ingreso` get `shares` and `split` (defaults from `landId`), invariants in `init`; drafts gain `lands: List<LandTarget>` and `split` (null `lands` keeps the `landId` path); `toGasto`/`toIngreso` compute stored shares through `splitCents`; `SharedRecordsModelTest`. Default check + android-host compile.
4. **Store `v3` and migration.** `CuadernoStoreFormat` writes `cuaderno-store-v3` with shares and split; `v1`/`v2` decode through a lazily-called `ShareLand` source and are written back before the read returns (refused write or unreadable land source = unreadable read); same in `CuadernoSnapshotFormat.unwrap` (a copy whose lands cannot be read is skipped, never partly migrated); `CuadernoRepository(landsForMigration)` default empty; wire both hosts from `LandRepository.list()`/`listRemoved()`. Tests that stored a no-land gasto store a two-land shared one instead (a `v3` store cannot hold an empty share list; old figure code still reads `landId == null` as "not one land", so they stay green). `CuadernoStoreMigrationTest`. Default check.
5. **Backup `version: 4`.** `PortableGasto`/`PortableIngreso` carry `shares` and `split` (no defaults, so a `v4` file always names them); `fromJson` takes a shape (no category / no shares / current), refuses mixed shapes, and migrates the two older shapes with the file's own lands (`LandBackupFormat.decodeBoth` passes them) so `Valid.cuaderno` is always current; `landIds()` unions share lands; `LandBackupFormat.VERSION = 4`. `CuadernoBackupSharesTest` plus the existing backup and restore tests. Default check.
6. **Figures, purge, counts; remove `landId`.** `landTotals`/`landCategoryTotals`/`landComparison` use `shareOf`; campaña scopes use full amounts; drop `GENERAL` row, `generalGastosCents`, `AllLandsState.generalCents`; repository `accepts`/`isLandWritable` over every share and `withoutLands` re-splits; `LandRecordCounts.shared`, the warning sentence and `permanently_delete_land_shared`; `resumen_shared_note`, `all_lands_breakdown_note`; delete the transitional `landId` and `shares` default, adapt list filters (`landIds`, row amount = share) and the single-land forms; update fixtures (keep single-land `gastoDraft`/`ingresoDraft` overloads) and tests; `SharedFiguresTest`. Default check + android-host compile.
7. **Gasto form, controller, list rows.** `LandPickerSection` (checklist, split, preview, errors); `GastoFormState` embeds `LandPickerState`; `GastosController(landsProvider)`, `startAdd` per-land vs all-lands defaults, `startSharedAdd`, `openShared` (records with two or more lands); row `General` mark, share amount, `shared_row_total`, delete note; `gastos_shared_intro`; controller and state tests in `SharedRecordsControllerTest`. Default check.
8. **Dinero recibido form, controller, list rows.** The same for `IngresoFormState`/`IngresosController`/`IngresosScreen` with the seven ingreso categories. Default check.
9. **All-lands surfaces and navigation.** `AllLandsDetailScreen` gets two shared sections (gastos, dinero recibido) fed by `openShared` of both controllers; `AppShell` `menuItems` on `AllLandsDetail` with `Añadir gasto`/`Añadir dinero recibido`; `AllLandsCard`/`CuadernoHomeScreen` gain the two buttons (hidden with no active land or unreadable store); `App.kt` restores the all-lands form routes (gasto and ingreso) with a return target (`CuadernoHome` or `AllLandsDetail`), `goBack` cancels either form; `SharedRecordsInteractionTest`. Default check.
10. **Previews, copy, captures, docs, gate.** Previews per state (both forms, checklist, refusals, shared row, large text); `SharedRecords(Android)ScreenshotsTest`; record goldens with the documented record tasks (never by hand) for the new captures and the drifted ones (`all_lands_*`, `cuaderno_home_*`, `gastos_*`, `resumen_*`); docs listed in the contract; run the focused block, then `./scripts/init.sh --feature cuaderno_shared_records`.

## Verification plan

- `./scripts/init.sh --feature cuaderno_shared_records` runs the four contract commands unchanged.
- `CuadernoSplitTest`: 100 € over 3, 0,01 € over 2, one land, equal with `MAX_CENTS`, by trees with ties and a single tree-less land (null), shares always sum, `resplitWithout` equal and by trees, idempotence across two removals, record emptied, date ticks (on/before, later land unticked, none qualifies), migration cases (by date, none by date, no active, no land), `landCreatedOn` around midnight.
- `LandPickerTest`: ticks per entry (land screen, all-lands by date), touched stops re-apply, untouched date change re-applies, invalid date keeps ticks, split offered only with two, no-land and missing-trees refusals name the lands, removed land listed.
- `SharedRecordsModelTest` and `SharedFiguresTest`: invariants refused (empty, duplicate land, wrong sum, trees mismatch); land totals/charts/comparison/rentabilidad include shares; all-lands counts once; breakdown rows (lands, removed, unknown) sum to totals with shared and ordinary mixed; absent side `null`; purge re-split via marker on read, on copies and after a retry; record emptied is gone; counts and `shared`.
- `CuadernoStoreMigrationTest`: `v1` and `v2` stores with general gastos (by date, none by date, no active, only removed, no land), without general gastos, copies in `v2`, refused write, unreadable land source (nothing written), second read identical, `v3` round trip.
- `CuadernoBackupSharesTest`: export `v4` round trip, `v2`/`v3` files import with migration, mixed shapes refused, checksum unchanged, `version: 1` untouched.
- `SharedRecordsControllerTest` (gasto and ingreso): per-land default tick, all-lands default by the record's date, date change before/after a touch, equal and by-trees save store the previewed shares, edit opens all lands, edit from another land's list, delete removes the whole record, failed write and unreadable store, no write until `Guardar`.
- `SharedRecordsInteractionTest` (on `App`, fixed clock): Cuaderno section buttons at 48 dp and hidden with no lands, top-bar items on the detail, form opened from each entry with the right ticks, save returns to its origin, shared row `General` with share on both lands' lists, detail sections, `Terreno quitado` row.
- E2E: no persistent E2E command covers Compose screens; the `App`-level interaction tests cover the flow. Manual: none required; no owner walkthrough. The validator reads the 360 dp 2× captures.

## Evidence to capture

- Test names for scenarios 1–8, one line each; the migration cases run and their results.
- Golden names recorded or re-recorded per host and the updated golden count.
- The constraint text as rewritten, the `DESIGN.md` sentences, and the final `init.sh --feature` line.

## Feature evidence

Commands (all passed, 2026-12-02):
- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests 'com.jamarglex.manijero.AppLaunchTest'` (also AppNavigationTest): green.
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin`: green.
- Screenshot verify block (Desktop and Android, five classes each): green after recording; `./gradlew :shared:verifyScreenshots`: green.
- `./scripts/init.sh --feature cuaderno_shared_records`: focused tier passed. `./scripts/init.sh --fast`: all 10 checks passed.

Verify block: the planner could not run it. The multi-`--tests` form works as written (one task, 20 desktop tests across the five classes); no change was needed.

Scenario coverage (test classes under `shared/src/commonTest/.../cuaderno/` unless noted):
- 1 split arithmetic: `CuadernoSplitTest`. 2 checklist: `LandPickerTest`, `SharedRecordsControllerTest`, `SharedRecordsInteractionTest` (jvmTest).
- 3 save/edit/delete, refusals, unreadable store or lands: `SharedRecordsControllerTest`, `SharedRecordsModelTest`.
- 4 figures and 6 purge re-split (marker, retry, trees, emptied record): `SharedFiguresTest`, `CuadernoPurgeTest`, `PermanentLandDeletion*Test`.
- 5 lists and entry points: `SharedRecordsInteractionTest`, `AllLandsScreenInteractionTest` (jvmTest).
- 7 migration: `CuadernoStoreMigrationTest` (by date, none by date, no active, removed only, no land, copies in v2, refused write and copy, unreadable lands, second read identical); backups: `CuadernoBackupSharesTest`, `LandBackupFormatTest`, `LandBackupRestoreTest`.
- 8 large text: new goldens `shared_gasto_form_large_text`, `shared_ingreso_form_large_text`, `shared_gastos_list_large_text` on both hosts (3 + 3). The row first put the amount beside the title, which broke words at 2x text; the amount now sits under the title (`GastoRow`, `IngresoRow`).
- Re-recorded with the documented record tasks: `all_lands_charts_*`, `all_lands_compare_*`, `cuaderno_home_light`, `cuaderno_home_both_open_large_text`, `gastos_form_large_text`, `gastos_list_light`, `resumen_*` (Desktop and Android). Golden count: 85 Desktop + 76 Android = 161 PNG files.

Owner revision, items 14-18 (2026-12-02, repair; all of the above reran green, goldens 85 + 76 = 161 PNG files; `cuaderno_home_light` and `cuaderno_home_both_open_large_text` re-recorded on both hosts for `Añadir ingreso`):
- 14 `Añadir ingreso` on the section and the detail menu; 15 no active land: the three add entries show an `AlertDialog` explanation and open no form (controllers also refuse), edits of records on removed lands untouched; `SharedRecordsInteractionTest`.
- 16 no active land: an old general gasto stays unassigned (empty shares, Gasto only), `BreakdownRowKind.GENERAL` row only while such gastos exist, purge leaves it; `CuadernoStoreMigrationTest`, `CuadernoBackupSharesTest`, `SharedFiguresTest`, `CuadernoSplitTest`.
- 17 `LandCalendar` injection; `CuadernoSplitTest.theLandCreationDayFollowsTheInstalledCalendar`. 18 missing-tree problem shown immediately: `SharedRecordsInteractionTest`.
- Not covered by the brief, left as natural behaviour and reported: where an unassigned gasto is listed (it appears in the all-lands detail's `Gastos de varios terrenos` list with the `General` mark, so it can be edited or removed); editing it while no active land exists (the form has nothing to tick, so saving is refused with `Elige al menos un terreno.`).

Owner revision, items 19-20: unassigned gastos have their own `Gastos sin terreno` section (`AllLandsDetailScreen`, shown only while they exist; removed from `Gastos de varios terrenos`); an unassigned gasto edited with no active land saves unassigned (`LandPickerState.allowNone`, `updateGasto` accepts empty lands only for an already unassigned gasto), and with a land it needs a tick. Tests: `SharedRecordsControllerTest` (two), `SharedRecordsInteractionTest.unassigned_gastos_have_their_own_section_only_while_they_exist`. No golden changed; count stays 85 + 76 = 161 PNG files. The earlier "not covered" note is now answered.

Store migration data safety: the repository already kept up to 3 same-device automatic copies written after each primary write, but nothing kept the pre-migration store. `persistMigration` now writes the old raw store as an automatic copy first; a refused copy, a refused rewrite or an unreadable land list reads as an unreadable cuaderno and writes nothing.

Rendering risks: the top bar renders `menuItems` on every route, so the two add actions use it on the detail; the `LandBackupController` restore path compiled unchanged (the file is migrated in `decodeBoth`).

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no entrega, campaña, clock or host-clock change; no Gradle change).
- [ ] Scenario 1: pinned examples exact; shares sum to the amount; stored shares and trees survive a tree-count edit.
- [ ] Scenarios 2–3: checklist defaults per entry, date re-apply stops after a touch, split only with two lands, both refusals pinned, both forms identical in behavior, edit opens all lands, no write before `Guardar`.
- [ ] Scenario 4: land figures, charts, comparison and rentabilidad include shares; all-lands counts once; breakdown rows sum to the totals; no general row or `generalCents` left.
- [ ] Scenario 5: `General` mark and share on every land's list; detail lists shared records only; add actions in the top bar and the Cuaderno section; no per-land add button.
- [ ] Scenario 6: purge re-split equal and by trees, idempotent, emptied record deleted, warning sentence only when shared records exist.
- [ ] Scenario 7: store `v1`/`v2` and old backups migrate by the pinned rule; refused rewrite or unreadable lands never reads as empty; `v4` round trip; mixed shapes refused.
- [ ] Scenario 8: 360 dp 2× captures show no overlap or clipping and 48 dp targets; goldens recorded with the task.
- [ ] `docs/constraints/cuaderno.md`, `DESIGN.md`, `domain-model.md`, `ARCHITECTURE.md`, screenshot docs updated; no restated text across files; removed strings gone.
- [ ] Each plan step was verified green in order (evidence lines); transitional `landId` and defaults are gone.
- [ ] Focused block runs unchanged through `./scripts/init.sh --feature cuaderno_shared_records`; `feature_list.json` and `PROGRESS.md` updated correctly.
