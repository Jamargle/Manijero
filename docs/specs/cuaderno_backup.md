# Feature spec: cuaderno_backup

## Source metadata

- `id`: `cuaderno_backup` · `area`: `cuaderno` · `depends_on`: `all_lands_summary`, `portable_land_backup` · `status` at planning: `not_started`
- User-visible behavior: `Ajustes` → `Copia en un archivo` saves the lands **and** the whole cuaderno in one plaintext file, and restoring it replaces both, with a preview that counts every record. A file saved before this feature still restores its lands and leaves the cuaderno untouched, and the preview says so.
- Verification: focused shared backup, cuaderno-repository, and backup-interaction tests; commands are in Focused verification.
- Notes: owner decisions 2026-11-28 (one file = lands + cuaderno, v1 files still import, replace-all with an explicit counting preview, no merge/encryption/cloud/automatic transfer). The six decisions the owner left open are settled in [the appendix](../archive/specs/cuaderno_backup.appendix.md#planning-decisions) with the risk each leaves.

> Superseded in part 2026-11-29 by [cuaderno_income_categories](cuaderno_income_categories.md): the portable file is now `version: 3` (ingresos carry a category); `version: 2` and `version: 1` still read.

## Goal

A person who exports once can carry their whole cuaderno — campañas, custom categories, gastos, aceituna entregada, dinero recibido — to another device in the same file as their lands, and restore it there, without an account, cloud, or merge.

## Non-goals

- No merge, encryption, passphrase, cloud/account transfer, automatic export, or deleting copies the person already keeps.
- No new tab, screen, or settings entry: the accepted `Copia en un archivo` screen gains the counts, labels, and warnings this needs.
- No change to `Land`, `land-store-v2`, `cuaderno-store-v1`, the automatic copies, the purge algorithm of either store, or the permanent-deletion cascade.
- No campaign or category deletion, no record re-dating, and no new derived figure on the backup screen.
- The file still carries no chat history, request log, answer, device identifier, or service data.

## Job story

When I move to another phone or computer, I want one file to bring back both my lands and everything my cuaderno holds, so I do not have to type a whole campaña again and I do not need an account.

## Acceptance Scenarios

### 1. One file carries both stores

Given lands plus a cuaderno with campañas, a custom category, gastos (one general), entregas (one with a pending prueba) and ingresos · When the person exports · Then the saved file has `version: 2` and both a `lands` and a `cuaderno` section, and importing it back on either host restores every record with identical ids, values, and order, pending pruebas still pending.

### 2. A file from before this feature still imports

Given a `version: 1` file saved by the accepted exporter · When it is chosen · Then its lands are validated and restored exactly as today, the cuaderno on the device is left completely untouched (no records replaced, no purge marker narrowed), the preview says `Este archivo no trae el cuaderno…`, and the confirm action still reads `Sustituir todos mis terrenos`.

### 3. Preview counts what is replaced

Given a valid `version: 2` file and a non-empty device · When the file is chosen · Then the preview lists the file's terrenos, terrenos eliminados, campañas, gastos, aceituna entregada and dinero recibido counts, and states how many terrenos, terrenos eliminados, campañas and apuntes the device holds now, that nothing is merged, and that an older file can bring back records deleted after it was saved. Nothing is written until the person confirms.

### 4. A confirmed restore replaces both stores

Given the preview above · When the person confirms · Then the lands and then the cuaderno are replaced (no merge), both keep a same-device pre-restore copy, and the notice says the lands and the cuaderno were recovered.

### 5. The two stores are not one transaction

Given a restore whose land write succeeded and whose cuaderno write the device refused · When the restore ends · Then the lands are the file's, the cuaderno is still the device's previous one, the notice says exactly that and that choosing the same file again completes it, and no store reports success it did not have.

### 6. A refused file changes nothing in either store

Given a file that is too large, not a Manijero backup, of an unsupported version, damaged in either section, or internally inconsistent · When import is attempted · Then the app explains the problem and neither store nor any automatic copy is read for writing or changed.

### 7. A permanently deleted land comes back only if the file has it

Given a land deleted for good on this device and a file that mentions it · When the restore confirms · Then the file's records for it are written and visible (as `Otros terrenos` if the file's land lists omit the land), the purge marker no longer hides them, and no later automatic-copy recovery can produce a record for a land the file does not mention.

### 8. An unreadable cuaderno refuses the whole restore

Given a cuaderno store whose primary and automatic copies cannot be read · When a file is chosen or confirmed · Then the app says the cuaderno could not be read and nothing is written — not even the lands — and the same happens to an export, which refuses to write a file claiming an empty cuaderno.

## Technical approach

- `LandBackupFormat` becomes `version = 2`. The file keeps `format`, `version`, `checksum` (FNV-1a 64 over `lands`, byte-for-byte the v1 definition) and adds `cuaderno` plus `cuadernoChecksum` (FNV-1a 64 over the canonical JSON of `cuaderno`). `LandBackupDecodeResult.Valid` carries the cuaderno (`CuadernoBackup?`); `version: 1` decodes through today's path with that value `null`, which the preview renders as the no-cuaderno line.
- The cuaderno part is owned by `com.jamarglex.manijero.cuaderno` (`CuadernoBackup`: portable DTO, strict decode, encode, `CuadernoBackupCounts`, and the land ids its records name). `lands` imports only that seam: it never inspects a `Gasto`, `Entrega`, `Campaña`, or category field. Record rules mirror `PortableLand`: unknown keys, missing keys, bad enum names, bad dates, out-of-range amounts, repeat ids (globally unique across all five lists), clashing campaña labels or ranges, custom ids equal to a built-in, and text over its cap all refuse the file as `INVALID_CONTENT`. A date outside its campaña's range is **not** a reason to refuse: the store allows it and it imports unchanged.
- `decode` still validates the **whole** file before anything else looks at it; a refused file never reaches a repository.
- `CuadernoRepository.replaceAll(snapshot, fileLandIds)` mirrors `LandRepository.replaceAll`: refuse when the current aggregate or the purge marker cannot be read; keep one same-device pre-restore copy; write the whole aggregate; rewrite every retained copy; narrow the marker to the ids that are marked and that the file mentions nowhere (its land lists or its records). Order and failure rules are in the appendix decision 2.
- Restore order is lands, then cuaderno; the cuaderno and its marker are read before the land write so an unreadable cuaderno costs nothing. Full copies are in the appendix decision 3.
- `MAX_LAND_BACKUP_BYTES` becomes `MAX_BACKUP_BYTES = 8 * 1024 * 1024`, and the suggested name `manijero-copia.json`; the exporter still refuses to write what the reader would refuse.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupFormat.kt` — modify; v2 envelope, `cuaderno`/`cuadernoChecksum`, v1 branch, size cap, suggested name.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupState.kt` — modify; `LandBackupPreview` gains `cuaderno: CuadernoBackup?` (`null` = a v1 file) and `currentCuaderno: CuadernoBackupCounts?`, and `LandBackupNotice` gains `RESTORED_LANDS_ONLY`, `CUADERNO_RESTORE_FAILED`, `CUADERNO_UNREADABLE` beside a reworded `RESTORED`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupController.kt` — modify; optional `cuadernoRepository`, both-store export (the cuaderno is read through its own read path first, so a refused read never writes an empty section), ordered restore.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupScreen.kt` — modify; cuaderno count lines, the file-has-no-cuaderno line, two confirm labels, new notices.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoBackup.kt` — create; `CuadernoBackup`, portable DTOs, encode/decode/validation, land ids used by the marker.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoRepository.kt` — modify; `replaceAll` and `CuadernoReplaceResult`, no change to any existing path.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — modify; pass `cuadernoRepository` into `LandBackupController`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupFiles.kt`, `.../jvmMain/.../DesktopLandBackupFiles.kt`, `.../androidMain/.../AndroidLandBackupFiles.kt` — modify; rename the constant only (`MAX_LAND_BACKUP_BYTES` → `MAX_BACKUP_BYTES`, new value), no other behavior change.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify; the copy in Visual design impact.
- Tests: extend `shared/src/commonTest/.../lands/LandBackupFormatTest.kt` and `LandBackupRestoreTest.kt`, `shared/src/jvmTest/.../lands/LandBackupFlowInteractionTest.kt` and `DesktopLandBackupFilesTest.kt`, `shared/src/androidHostTest/.../lands/AndroidLandBackupFilesTest.kt`; add `shared/src/commonTest/.../cuaderno/CuadernoBackupFormatTest.kt` and `CuadernoRestoreTest.kt`.

## Visual design impact

UI involved: yes — only `Ajustes` → `Copia en un archivo`, with the accepted `ManijeroScreen`, `ManijeroCard(Outlined)`, `ManijeroCallout` and full-width buttons; no new component, token, or icon. One heading per card stays; every message stays a polite live region and carries words, never colour alone. New and changed copy (plain Spanish, `tú`, no jargon):

- `land_backup_description`: also names the cuaderno and its four kinds of apunte.
- `land_backup_warning_body`: adds that the file also holds money amounts and olive kilos.
- File counts, under `land_backup_preview_title`: `Campañas: %1$d`, `Gastos: %1$d`, `Aceituna entregada: %1$d`, `Dinero recibido: %1$d` beside the two existing land lines; `Ninguno.` is reused.
- `land_backup_preview_no_cuaderno`: `Este archivo no trae el cuaderno: solo tiene terrenos. Los apuntes de este dispositivo no se tocan.`
- `land_backup_preview_replace_body` (with cuaderno): the device's terrenos, eliminados, campañas and apuntes; nothing is merged; a pre-restore copy is kept. A second body keeps today's wording for a file without the cuaderno and adds that the cuaderno is not touched.
- `land_backup_preview_old_copy`: also says the file can bring back apuntes deleted for good after it was saved.
- Confirm label: `Sustituir mis terrenos y mi cuaderno` when the file has the cuaderno, `Sustituir todos mis terrenos` when it does not.
- Notices: `land_backup_restored` (lands and cuaderno), `land_backup_restored_lands_only` — both `Confirmation`; `land_backup_cuaderno_restore_failed`, `land_backup_cuaderno_unreadable` — both `Danger`, as every other refusal on that screen.

## Durable documentation impact (required)

- `ARCHITECTURE.md`: update — the portable file now carries the cuaderno and is the one document both stores are exported to; record the one-way `lands` → `cuaderno` portable seam.
- `docs/constraints/lands.md`: update — the accepted row that says the portable file "MUST contain only land data" becomes "land and cuaderno data, never chat history, request logs, device identifiers, or service data".
- `docs/constraints/cuaderno.md`: update — new section `## Cuaderno portable backup`: the whole cuaderno travels in the land file; a v1 file restores lands only and MUST NOT touch the cuaderno; a restore replaces the cuaderno whole and narrows the purge marker as the appendix fixes; MUST NOT claim the two stores are one transaction.
- `AGENTS.md`: not needed — no workflow, startup, or repo-wide rule change.
- `docs/risks-and-open-questions.md`: update — the "Cuaderno records are lost with the device" mitigation names the file as the only path off the device, and one row records that a restored file can show apuntes whose land it does not include (as `Otros terrenos`).
- `docs/owner-guide/`, `DESIGN.md`, `CONTEXT.md`, `docs/domain-model.md`: not needed — no owner command, no new visual rule, no domain concept.
- Android backup rules: not needed — the file is written where the person chooses, never inside the app data area.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --console=plain :shared:jvmTest --tests 'LandBackupFormatTest' --tests 'LandBackupRestoreTest' --tests 'LandBackupFlowInteractionTest' --tests 'DesktopLandBackupFilesTest' --tests 'CuadernoBackupFormatTest' --tests 'CuadernoRestoreTest' --tests 'CuadernoPurgeTest'
./gradlew --console=plain :shared:testAndroidHostTest --tests 'AndroidLandBackupFilesTest'
```
<!-- verify:end -->

No captured surface changes, so this feature owns no screenshot golden and does not run the suite: `Copia en un archivo` has no capture, and `Ajustes` keeps its one unchanged entry, so `app_shell_settings_rail_light` does not move.

## Appendix

See [`docs/archive/specs/cuaderno_backup.appendix.md`](../archive/specs/cuaderno_backup.appendix.md) for research, the six settled decisions with their risks, the plan, evidence, and the validator checklist.
