# cuaderno_amortized_expenses — appendix

## Repository research

### Files inspected

- `docs/design/cuaderno-refinements/cuaderno_amortized_expenses.brief.md` — owner decisions 1–21 (final); no behaviour beyond them is decided here.
- `docs/specs/cuaderno_shared_records.md` (+ appendix) — contract shape, ordered-step style, and a verify block that ran unchanged.
- `docs/constraints/cuaderno.md` — lines 14–16 (breakdown, charts, comparison), 26 (backup `version`), 34 (outside-range count), 40 (newest date first), 49 (rentabilidad) are the rules the feature touches.
- `cuaderno/CuadernoModel.kt` — `Gasto` (`shares`, `split`, derived `totalCents`, `campaignId` single, `date` not range-checked), `requireValidShares` (sum equals `totalCents`), `SharedRecord` helpers.
- `cuaderno/CuadernoTotals.kt`, `CuadernoCategoryTotals.kt`, `CampaignComparison.kt` — every figure filters `snapshot.gastos` by `campaignId`, `includes`, `shareOf`, `totalCents`, `isUnassigned`; the same-date cut filters on `date <= cutoff`. Unchanged functions can run over an expanded snapshot.
- `cuaderno/AllLandsController.kt`, `ProfitabilityController.kt` — the only two controllers that call the figure functions, each from `repository.snapshot()`; `GastosController.buildListState` builds rows and `startEdit` reads the raw gasto.
- `cuaderno/CuadernoRepository.kt` — `landsForMigration: () -> LandSnapshot` (lazy land source; both hosts pass `landRepository.snapshot()`), `withoutLands` re-split (idempotent), `persistMigration` (old store kept as a copy, then written back), `accepts` per share.
- `cuaderno/CuadernoStoreFormat.kt`, `CuadernoStorage.kt` — `cuaderno-store-v3` gasto line ends with `split|shareCount|shares`, `decodeShares` requires the exact end; `v1`/`v2` read via `older` and `isLegacy`; `CuadernoSnapshotFormat.unwrap` decodes copies.
- `cuaderno/CuadernoSplit.kt` — `splitCents`, `resplitWithout`, `LandCreationDay`/`LandCalendar`, `landCreatedOn`, `ShareLand`.
- `cuaderno/CuadernoBackup.kt`, `lands/LandBackupFormat.kt` — `PortableGasto`, `CuadernoBackupShape` (one per version), `decodeBoth`, `VERSION = 4`; `checksumOf(lands)` uses canonical JSON with `explicitNulls = false`, so a new optional `absences` key must be omitted when absent to keep `version: 1` checksums.
- `lands/LandSnapshot.kt`, `LandRepository.kt`, `LandStoreFormat.kt`, `LandAutomaticCopies.kt` — `RemovedLand(removedAtEpochMillis)`, `moveToRemoved`/`restore` (restore clears the date), `permanentlyDelete` (marker, copies), `replaceAll`, `land-store-v2`, the v1 migration precedent (`decodeLegacy`, write before the read returns), `LandSnapshotFormat.unwrap` for copies.
- `cuaderno/GastosController.kt`, `GastosState.kt`, `ui/GastosScreen.kt` — form keeps a campaña selector (`selected`, `includeNew` = today's March campaña) separate from the date; `save` creates a missing campaña before the record; rows built per gasto.
- `cuaderno/CampaignsState.kt` — `recordsOutsideRange` counts stored gastos whose date is outside their campaña (Q10); `cuaderno/CuadernoCampaigns.kt`, `CampaignAdd.kt` — selector and creation rules, label helpers.
- `lands/Land.kt` — `createdAtEpochMillis`, `treeCount`. `App.kt` line ~1326 — `landRecordCounts` for the deletion warning (raw snapshot, unchanged).
- Tests: about 20 lands test files and the cuaderno store and backup tests construct `LandSnapshot`, `RemovedLand` or stored headers; they gain defaults or updated header strings. `jvmTest/.../screenshots/GastosScreenshotsTest.kt` shows the capture shape.
- Not inspected: `GastoRow` internals in `GastosScreen.kt`, `AllLandsDetailScreen` section code, exact `docs/domain-model.md` and `ARCHITECTURE.md` line numbers (the implementer greps for `cuaderno-store-v3`, `land-store-v2`, `version: 4`), the Android and Desktop `LandStorage` adapters (they store opaque strings).

### Decisions the planner made (technical only; no product choice)

- **Expanded snapshot, not new figure code.** A derived `Gasto` per campaña keeps `totalsOf`, charts, comparison, breakdown and the same-date cut untouched; its `date` is the campaña start so the whole part counts from the first day (decision 9). The risk is a derived gasto reaching a write: only the raw `snapshot()` feeds `create`/`update`/`delete`/`purge`.
- **Series by label** (first label + i − 1 years); a campaña that does not exist yields no part (decision 7). A first label near the last representable year simply has no later campañas.
- **Land presence** uses days through `LandCreationDay` (created, removed, recovered), compared with the stored campaña dates; boundary inclusion waits for Q2.
- **Land history** stores closed periods only (`LandAbsence`); the open one is `RemovedLand.removedAtEpochMillis`, so no field is duplicated. Whether that open date counts for lands removed before this feature is Q3.
- **Store versions** follow the repo habit (header bump, old read through the legacy path, written back before the read returns, old store kept as a copy): `cuaderno-store-v4`, `land-store-v3`, backup `version: 5`.
- **Unreadable land source with a spread gasto** makes `effectiveSnapshot()` throw like any unreadable read; with no spread gasto the land source is never called.
- **A stored unassigned gasto** (no shares) may be spread; every part is then unassigned. A one-land or one-present-land part is an ordinary row; `General` follows the part's own shares.
- **Deletion warning** counts a spread gasto once; `LandRecordCounts` is unchanged.

## Implementation plan

Green means the named test classes pass and both hosts compile; goldens are recorded once, in step 9. The default per-step check is `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*'` plus `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin`; after steps 2, 3 and 6 also run `./gradlew --quiet :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.CampaignsAndroidScreenshotsTest'` so `androidHostTest` sources still compile. Steps tagged `[Qn]` must not start until that question is `DECIDED` in the contract.

1. **Pure arithmetic (additive).** `CuadernoSpread.kt`: `SpreadPlan` (count 2..30, `endedPart` 1..count), `spreadParts(total, count, endedPart)` (floor, leftovers to the first, remaining parts folded into the ending one), the label series; `CuadernoSpreadTest`. [Q7 for zero parts]
2. **Land history storage (additive).** `LandAbsence`, `LandSnapshot.absences` (default empty), `LandRepository.restore` closes a period, `permanentlyDelete` and `replaceAll` drop or carry them, `land-store-v3` with an `absences` section, `v2` store and copies read as empty and the store is written back as `v3`; update `LandStoreFormatTest`, `LandMigrationTest`, `LandLifecycleRepositoryTest`, new `LandAbsenceTest`. Default check + android-host compile.
3. **Model and cuaderno store v4.** `Gasto.spread` (default null) and derived `part` (invariants, never encoded), `GastoDraft.spread` (default null) into `toGasto`; `cuaderno-store-v4` writes the spread fields, `v3`, `v2`, `v1` and their copies read as not spread and are written back as `v4` with the old store kept as a copy; update the store tests; `SpreadModelTest`, `CuadernoStoreSpreadTest`. Default check + android-host compile.
4. **Presence and expansion (not wired).** `LandPresence` over `LandSnapshot` + `absences` + `LandCreationDay` (a generalized `landDayOf`), `expandSpread`, `CuadernoRepository.effectiveSnapshot()` through the existing land source; `SpreadFiguresTest` runs totals, charts, comparison, breakdown over an expanded snapshot, including the no-land (unassigned) part. [Q2, Q3]
5. **Wire figures and counts.** `AllLandsController` and `ProfitabilityController` read `effectiveSnapshot()` (an unreadable land source reads unreadable); purge re-split test in every campaña; `recordsOutsideRange` per Q10 [Q10]; `SpreadFiguresTest` extended. Default check.
6. **Backup `version: 5`.** `PortableGasto.spread` and `PortableLands.absences` optional (omitted when null, so `version: 1` checksums hold), a `CuadernoBackupShape` for the new shape, older shapes handed on as not spread, mixed shapes refused, restore carries `absences` through `replaceAll`; `LandBackupFormat.VERSION = 5`; `CuadernoBackupSpreadTest` plus the existing backup, restore and `LandBackupFormatTest`. Default check + android-host compile.
7. **Gasto form and controller.** `SpreadSection` (option, count, first campaña, `Terminar`), `GastoFormState` fields and validation, `toDraft`, `fromGasto` prefill, turn on and off, `Terminar` action and its refusals; `GastosController` reads raw for edits and effective for rows; `SpreadControllerTest`. [Q1, Q5, Q6, Q9, Q11] Default check.
8. **Rows and lists.** `GastoRowState` carries the part; part row text, land and all-lands lists, `Gastos sin terreno` placement, delete note; `SpreadInteractionTest` on `App` with a fixed clock and calendar. [Q4, Q8, Q9] Default check.
9. **Previews, copy, captures, docs, gate.** Previews (option on, error, `Terminar`, part row, 360 dp 2× text), `AmortizedExpenses(Android)ScreenshotsTest`; record goldens with the documented record tasks (never by hand) for new and drifted captures (`gastos_*`, `shared_gastos_list_large_text`); docs listed in the contract; run the focused block, then `./scripts/init.sh --feature cuaderno_amortized_expenses`.

## Verification plan

- `./scripts/init.sh --feature cuaderno_amortized_expenses` runs the four contract commands unchanged (modelled on the `cuaderno_shared_records` block, which ran as written; not run by the planner, no shell).
- `CuadernoSpreadTest`: 30 000 € over 10, 100 € over 3, 0,01 € over 2 and 30, count 2 and 30, `MAX_CENTS`, parts always sum, `Terminar` first, middle and last campaña, count refused at 1 and 31.
- `LandAbsenceTest` and lands tests: closed period on restore, repeated removal and recovery, permanent deletion drops them, `v2` store and copy read and written back as `v3`, refused write reads as a failed read, v1 migration still works.
- `SpreadModelTest`, `CuadernoStoreSpreadTest`: invariants (count, ending), derived part never encoded, `v4` round trip, `v3`/`v2`/`v1` and copies read as not spread, old store kept, refused write unreadable, second read identical.
- `SpreadFiguresTest`: parts only in existing campañas, first campaña earlier and later than the date, land added mid-campaña, removed before and after a start, removed then recovered, none present (unassigned, all-lands only), trees split by stored counts, rows sum to totals, `Sin datos` kept, same-date comparison counts the whole part, purge re-split in every campaña, record emptied is gone, unreadable land source.
- `CuadernoBackupSpreadTest`: `version: 5` round trip with `absences`, `version: 4` and older import as not spread, mixed shapes refused, `version: 1` checksum unchanged.
- `SpreadControllerTest` and `SpreadInteractionTest`: option off by default, validation refusals keep values and write nothing, save creates only the first campaña, turn on and off through `Cambiar`, `Terminar` accepted and refused dates, rows in land and all-lands lists, `Quitar` acts on the whole purchase, no write until `Guardar`.
- E2E: no persistent E2E command covers Compose screens; the `App`-level interaction tests cover the flow. Manual: none; no owner walkthrough. The validator reads the 360 dp 2× captures.

## Evidence to capture

- Test names per scenario 1–10, one line each; the answered owner questions (`DECIDED Qn`) as written in the contract.
- Golden names recorded or re-recorded per host and the updated golden count.
- The constraint text as rewritten and the final `init.sh --feature` line.

## Feature evidence

- Owner answers Q1-Q11 are `DECIDED` in the contract ("Owner answers"); code follows them.
- `./scripts/init.sh --feature cuaderno_amortized_expenses`: passed (jvmTest cuaderno/lands/AppLaunch, host compiles, desktop and Android screenshot verify, run unchanged; the verify block needed no fix).
- `./scripts/init.sh --fast`: 10 offline checks passed (backend 3654 passed, 9 skipped).
- Tests added: `CuadernoSpreadTest` (scenario 1), `SpreadModelTest`, `CuadernoStoreSpreadTest` (9), `SpreadFiguresTest` (2-4, 8), `CuadernoBackupSpreadTest` (9), `LandAbsenceTest` (9), `SpreadControllerTest` (1, 6, 7), `SpreadInteractionTest` (1, jvm App).
- Goldens recorded per host: `spread_form_large_text`, `spread_terminate_form_large_text`, `spread_list_large_text`; re-recorded `gastos_form_large_text`, `shared_gasto_form_large_text`. PNG files now 88 Desktop / 79 Android.
- Owner answers E1-E7 (2026-12-03) implemented: `SpreadPlan(count, endedCampaign)` stores the ending by campaña label (store field `spreadEndedCampaign`, backup `spread.endedCampaign`); an ending in the last campaña is recorded; a kept ending outside the series refuses `Guardar` (form and repository write guard); form note `Terminado en la campaña %1$s.`; unknown land id never present; single spread+shared delete note. Tests: `CuadernoSpreadTest`, `SpreadFiguresTest`, `SpreadControllerTest` extended; `spread_terminate_form_large_text` re-recorded per host (shows the note).
- The `AllLandsDetailScreen` list reuses `GastoRow` unchanged.
