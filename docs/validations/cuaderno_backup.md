# Validation: cuaderno_backup

- Verdict: **accept** (independent validator, 2026-11-29, second pass). Pass 1 returned `revise` on F1 (the exporter could save a file its own reader refuses); F1 is closed by `dc7168c` and re-probed here. Recommended status: `accepted` (implementation and acceptance record complete; merge is the coordinator's step).
- Spec: [cuaderno_backup.md](../specs/cuaderno_backup.md) · Appendix: [cuaderno_backup.appendix.md](../specs/cuaderno_backup.appendix.md) · Review target: `feature/cuaderno-campana` @ `dc7168c` (feature `d4e4d41` vs base `8cd4df3`, 25 files, +2140/−126; repair +3 files, +43/−1).

## Checks rerun
- Focused block `./gradlew :shared:jvmTest --rerun` over the seven suites, after the repair: **77 passed, 0 failed, 0 skipped** (Format 14, Purge 8, Restore 8, Desktop files 5, Flow 4, LandBackupFormat 19, LandBackupRestore 19 — one more than before, the new guard test).
- `:shared:testAndroidHostTest --tests AndroidLandBackupFilesTest --rerun`: **6 passed** (pass 1; the repair does not touch an adapter).
- `./scripts/init.sh --fast` after the repair: 10/10 offline checks passed (backend 3526 passed, 137 skipped).
- `./scripts/init.sh --verify` after the repair: passed (quality gate; full tier: Android host 665 tests, jvm 906, both 0 failed, 0 skipped; Android and Desktop builds).
- `:shared:verifyScreenshots`: exit 0, no golden moved and none added; no `land_backup_*` golden exists, so no copy is frozen by an image.

## Behaviour probes (written outside the product tree, then deleted)
- **v2 round trip** into an independent repository from a v2 file: every campaña, custom category, gasto (including a general one), entrega (including a pending prueba) and ingreso restored with identical ids, values and order.
- **Damage**: one changed character in `lands` → `DAMAGED`; one in `cuaderno` → `DAMAGED`; `cuaderno`, `lands` or `cuadernoChecksum` swapped alone between two files → `DAMAGED`. A section swapped **together with its own checksum** is accepted; that is a checksum (damage detection), not an authenticity, limit — recorded under limits.
- **v1 real file**: the pinned `CROSS_PLATFORM_FIXTURE` (unchanged by the diff and asserted equal to today's encoder) decodes with `cuaderno == null` and re-encodes byte-identically; against a file-backed host the imported lands are the file's, and the primary cuaderno string, the copies list and the purge marker string are byte-identical before and after; notice is `RESTORED_LANDS_ONLY`.
- **Decision 2, by fault injection**: event order is `marker-write` → `primary` → `copy` → `copies` → `marker-clear`. A land named in the file's lists or its cuaderno records is visible; an unmentioned marked land stays marked when `refuseCopyRewrite` (a copy that cannot be sanitized hides nothing new); the later automatic-copy recovery hides it again. With marker read or write refused: `StorageFailed`, primary and marker untouched, only the pre-restore copy added.
- **Mixed failure**: with the cuaderno write refused after the land write succeeded — lands are the file's, cuaderno is the device's previous one, marker `null`, notice `CUADERNO_RESTORE_FAILED`; choosing the same file again ends `RESTORED` with no duplicated record and the old marker restored.
- **Refusal matrix (12 files)**: too large (picker `TooLarge`), not a backup, unsupported version, damaged `lands`, damaged `cuaderno`, repeated ids across the five lists, clashing campaña labels and ranges, custom id equal to a built-in, missing section key, unknown key, unlisted campaña/category — each writes nothing to either store, adds no copy, leaves the marker untouched, and shows the plain-Spanish refusal.
- **Unreadable cuaderno**: export ends `CUADERNO_UNREADABLE` with zero save calls; choosing a v2 file refuses without writing lands; a host without a cuaderno repository exports version 1 with no `cuaderno` key — no file ever claims an empty cuaderno.
- **Dates and land ids**: a regulated 2029-07-04 ingreso inside a 2026/2027 campaña restores unchanged; a record naming a land absent from every list is kept and stays visible (contract decision 4 / acceptance 7).
- **Mutation probes (each reverted, each caught)**: marker narrowing removed → 4 tests fail; land write moved before the cuaderno read → the unreadable-store test fails; v1 branch touching the cuaderno → 3 v1 tests fail; `cuadernoChecksum` check removed → 3 tests fail; file mention of `preview.cuaderno?.landIds()` dropped → the permanently-deleted-land test fails; export guard deleted → the new test fails (`expected EXPORT_FAILED but was EXPORTED`); export guard inverted to `is Valid` → 5 export tests fail.
- **Copy at 360 dp, 1×/1.5×/2×**: every new string exists; the widest line ends at ≤361 px; the mixed-failure notice is a `LiveRegionMode.Polite` live region; the v1 label, the no-cuaderno line and the unreadable notice fit with no clipping and no ellipsis.

## Findings
- **F1 (low, pass 1) — the exporter could write a file the reader refuses** — **closed in `dc7168c`.** The contract line is "the exporter still refuses to write what the reader would refuse" (spec "Technical approach", `LandBackupFormat` bullet, line 67); a readable primary holding a gasto and an ingreso with one id reached `files.save` and showed `Copia guardada.`, while that same file decoded `Invalid(INVALID_CONTENT)`.
  - Repair diff: `LandBackupController.export` decodes the contents it built and returns `EXPORT_FAILED` before `files.save` when the result is not `Valid`; `LandBackupRestoreTest` gains ``a readable store the reader would refuse is not exported as a copy``; one appendix repair block. Nothing else in `dc7168c` (checked with `git diff --stat`), no golden, no resource, no adapter, no doc beyond the appendix line.
  - Independent re-probe of the same store (gasto and ingreso sharing `same-id`): `NOTICE: EXPORT_FAILED`, `SAVE CALLS: 0`, `SAVED: null`; the file the old exporter would have built, constructed by hand from the same two reads, still decodes `Invalid(problem=INVALID_CONTENT)` — the guard stops it, not a change in the reader.
  - Guard mutation: deleting it makes the new test fail (`expected EXPORT_FAILED but was EXPORTED`); inverting it to `is Valid` fails 5 export tests. Both reverted; `git status` shows no product change.

## Scope, security, docs
- Product diff is the new `CuadernoBackup.kt`, an additive `CuadernoRepository.replaceAll`/`restoreMarker`, the v2 envelope in `LandBackupFormat.kt`, the controller, state, screen and strings, and `App.kt` passing `cuadernoRepository`; the three file adapters change only the renamed size constant. `Land`, `land-store-v2`, `cuaderno-store-v1`, automatic copies and the deletion cascade are untouched. No new screen, tab or settings entry; `lands` never imports a cuaderno model, so the one-way seam holds.
- No logging, network or telemetry added; nothing writes an amount, date, land name or path to a log. Notices reuse the existing Danger/Confirmation split.
- ARCHITECTURE, `docs/constraints/lands.md`, `docs/constraints/cuaderno.md` and `docs/risks-and-open-questions.md` match the code; the appendix makes no device, user or transaction claim, and its figures reproduce (76 pre-repair, 77 after).

## Limits that remain
- A section swapped together with its own checksum is accepted: the checksums detect damage, not tampering.
- The preview collapses an all-empty cuaderno to `Ninguno.` instead of an explicit zero list.
- The 8 MiB decode cap counts characters while pickers enforce bytes; a file near the cap can differ between hosts, and the discrepancy is only ever a refusal, never a partial write.
- The parent checklist listed "a record naming an unlisted land" among the refusals; the contract deliberately keeps it (decision 4, acceptance 7), and that is what the code does — the checklist line, not the code, is wrong.
- No device, screen-reader or real-user backup evidence.
