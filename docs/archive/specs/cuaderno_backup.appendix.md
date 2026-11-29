# cuaderno_backup — appendix

## Repository research

### Files inspected

- `docs/specs/portable_land_backup.md` — the accepted external-file contract this feature extends.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupFormat.kt` — v1 envelope, strict JSON, FNV-1a checksum over `lands`, per-record validation, 4 MiB cap.
- `.../lands/LandBackupController.kt` — one in-flight action, `decode` before any repository call, preview then confirm.
- `.../lands/LandBackupState.kt` — reducer, `LandBackupPreview`, one notice per outcome.
- `.../lands/LandBackupScreen.kt` — callouts, count lists, the Danger replace-all block.
- `.../lands/LandBackupFiles.kt` — picker boundary and the byte→text mapping that applies the size cap.
- `.../lands/LandRepository.kt` (`snapshot`, `replaceAll`) — pre-restore copy, `CurrentUnreadable`, marker completion for reintroduced ids.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoRepository.kt` — every read filters `purgedIds()`; `writeSnapshot` filters; `purgeLand` order; no restore path exists.
- `.../cuaderno/CuadernoStorage.kt`, `CuadernoStoreFormat.kt`, `CuadernoModel.kt` — snapshot shape, purge-marker format, per-type invariants a portable record must satisfy.
- `docs/specs/cuaderno_local_store.md` and its [archived appendix](../archive/specs/cuaderno_local_store.appendix.md) — the pre-agreed rule that any export must read through the read path, and that a portable restore "must either restore its records explicitly or keep/clear the purge marker coherently".
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` (`LandBackupController`, `cuadernoRepository`) — where both repositories are already in scope.
- `docs/constraints/lands.md` (portable-backup row), `docs/constraints/cuaderno.md`, `docs/risks-and-open-questions.md` — the rules and risk rows this feature changes.
- `shared/src/commonTest/.../cuaderno/CuadernoTestFixtures.kt` — `MemoryCuadernoStorage` already fakes the primary store, copies, and marker.

### Existing patterns to follow

- One portable DTO per stored type, kept as text for enums so an unknown value is `INVALID_CONTENT`, never a parser failure.
- `decode` validates the whole file and returns one sealed result; the controller calls the repository only after a `Valid`.
- Restore keeps a pre-restore same-device copy before the primary write, and refuses a store it cannot read.
- The purge marker is written before the store it protects and cleared only when the primary and every copy are clean.

### Current gaps

- `CuadernoRepository` has no `replaceAll`, and `purgedIds()` is private, so a restore cannot reconcile the marker yet.
- `LandBackupController` knows one repository; no copy says the file holds the cuaderno.
- The privacy notice still speaks only about lands; that gap opened with `cuaderno_local_store` and this feature does not own it (it extends the backup screen's own warning, which is the surface that names the file).

## Planning decisions

1. **Version and checksums.** `version: 2` adds `cuaderno` and `cuadernoChecksum`; `checksum` keeps its v1 meaning (FNV-1a 64 over `lands`), so a v2 file's land checksum equals what a v1 exporter would write for the same lands and a v1 file needs no special path beyond "no `cuaderno` key". The exporter always writes all five cuaderno sections, empty or not. *Risk:* two checksums are damage detection, not authenticity — a person who edits the file can write any internally valid record; the trade-off buys a v1-compatible `checksum` and a precise refusal per section. *Risk:* a hand-made v2 file whose `cuaderno` section is missing but whose `cuadernoChecksum` is present is refused as `DAMAGED`, which is stricter than v1 but never silently half-imports.
2. **Purge-marker reconciliation.** A restore is a deliberate act on a file the person chose. `fileIds` = the ids in the file's land lists **plus** the land ids named by its cuaderno records; `nextMarker` = `marked - fileIds`. Order: (a) read the current aggregate → `CurrentUnreadable`; (b) read the marker → `StorageFailed`; (c) keep one same-device copy of the current aggregate → `StorageFailed`; (d) write `nextMarker`, encoded even when empty rather than cleared, because clearing before the copies are rewritten would claim a cleanliness they do not have → on failure restore `marked` best-effort and report `StorageFailed`; (e) write the primary = the file's records, filtered by `nextMarker` (a no-op, since the file has no record for a remaining id) → on failure restore `marked` best-effort, report `StorageFailed`, and the primary still holds the previous cuaderno; (f) rewrite every retained copy with the restored content and clear the marker when all are clean, leaving `nextMarker` otherwise. Because the marker is narrowed by the write that precedes it, a read immediately after (e) can never hide a restored record, and because it stays in force for every id the file does not mention, no later automatic-copy recovery can surface one — not even from a copy that (f) failed to rewrite. Interpreted literally during implementation: step (f) first writes the restored aggregate as the newest retained copy (so a recovery opens the restored state, not the pre-restore one) and only then sanitizes every copy against `nextMarker`; the pre-restore copy from (c) survives, which is what acceptance 4 requires. *Risk:* (d) and (e) are two writes, not one. A crash or a second refused write between them leaves nothing lost but makes previously purged records for a land the file names visible again until the next restore or purge; the screen never claims that restore succeeded.
3. **Atomicity across the two stores.** Lands first, then cuaderno, and the cuaderno (and its marker) is read before the land write, so the two pre-write refusals — `CurrentUnreadable` on either store — cost nothing. On a land refusal the cuaderno is not touched. On a cuaderno refusal after a successful land write the notice says the terrenos are the file's and the cuaderno is still the device's, and re-choosing the same file completes it (both replaces are idempotent over the same content). Lands first because they are what every other screen resolves names from, because the established write path runs first while the newer one runs last, and because "the right terrenos without their numbers" is a state the notice can describe and the person can repair, whereas the reverse shows numbers for lands that are not there. A host with no cuaderno repository (previews, the iOS scaffold, tests) exports a `version: 1` file; choosing a `version: 2` file there is refused as `CUADERNO_UNREADABLE` rather than silently keeping the device cuaderno, which is unreachable in the two production hosts because `App` always passes the repository. *Risk:* a mixed outcome is reachable and is stated plainly instead of hidden; no claim of atomicity is made.
4. **Validation of an unknown land.** The record is **kept**, not refused: the app already renders an unknown `landId` as `Otros terrenos` in the all-lands breakdown, two stores are read at slightly different moments during an export, and refusing would throw away a whole valid file for a case the rest of the app tolerates. Records whose date falls outside their campaña also import unchanged and are then counted by `Ajustes` → `Campañas`, as that screen already does. *Risk:* a restored file can show apuntes whose land it does not include; the person sees `Otros terrenos` rather than an error, and a permanently purged land stays purged in the land store even when the file's cuaderno mentions it.
5. **Size cap and file name.** `MAX_BACKUP_BYTES = 8 MiB` (from 4 MiB): a cuaderno record is roughly land-sized, so 8 MiB still leaves room for tens of thousands of records while refusing a photo or video, and every file already exported stays under it. The suggested name becomes `manijero-copia.json` because `manijero-terrenos.json` no longer describes the content; the name never affects decoding. *Risk:* older instructions that name the old file are stale (no user-facing text names it), and a person with two exports gets two different default names.
6. **Documentation.** See the contract's durable-documentation list. Nothing is written to `docs/owner-guide/`: no owner command changes.

## Implementation plan

1. `CuadernoBackup` + portable DTOs + strict decode/validation + land ids + `CuadernoBackupCounts`; `CuadernoBackupFormatTest` first.
2. `CuadernoRepository.replaceAll` + `CuadernoReplaceResult`; `CuadernoRestoreTest` over `MemoryCuadernoStorage` (marker cases first).
3. `LandBackupFormat`: v2 envelope, v1 branch, cap, suggested name; extend `LandBackupFormatTest`, and rename the cap constant in the three file adapters plus their tests.
4. `LandBackupState`/`LandBackupController`: both stores in export, up-front reads, ordered restore, new notices.
5. `LandBackupScreen`: count lines, no-cuaderno line, two confirm labels, new notices; extend `LandBackupFlowInteractionTest`.
6. `App.kt` passes the cuaderno repository; one interaction test drives export→restore through `App` with both stores.
7. Strings, then the durable docs in the contract's list.

## Verification plan

- `./scripts/init.sh --feature cuaderno_backup` — the Gradle commands in the contract pass unchanged.
- `CuadernoBackupFormatTest` — full round-trip; every refusal (repeat id, unknown campaña/category, built-in id reused, overlapping campañas, blank text, over-cap text, bad enum, bad date, no amount source); out-of-range date accepted; unknown land id accepted.
- `CuadernoRestoreTest` — replaces the aggregate; keeps a pre-restore copy; refuses an unreadable store; narrows only the file's ids; an id in neither list stays filtered; a copy that cannot be rewritten keeps the marker so a recovery still hides it; a refused primary leaves the previous records.
- `LandBackupFormatTest` — v1 file decodes to lands with the cuaderno `null`; v2 round-trip both sections; each section's checksum catches its own damage; a v2 file with a bad `cuaderno` is `INVALID_CONTENT`, not a partial restore; the 8 MiB bound on both encode and read.
- `LandBackupFlowInteractionTest` — v1 file: preview shows the no-cuaderno line, confirm writes lands only and leaves the cuaderno's storage bytes unchanged; v2 file: preview counts, confirm replaces both; cuaderno write refused: the exact mixed notice, lands are the file's, cuaderno still the previous one.
- `LandBackupRestoreTest`, `DesktopLandBackupFilesTest`, `AndroidLandBackupFilesTest` — the mechanical constant rename keeps their cap and file-name assertions green; `LandBackupRestoreTest` reads the new suggested name.
- E2E: no persistent E2E exists for the picker; the picker adapters' own tests are the coverage.

## Evidence to capture

- Each new/updated test class green, no skipped tests.
- One interaction result per claim: v1 file leaves the cuaderno bytes identical; v2 file replaces both; refused cuaderno write shows the mixed notice.
- One line proving no golden changed (`:shared:verifyScreenshots` not required; the screen is not captured).

## Feature evidence

Implementer, 2026-11-29:

- `./gradlew :shared:jvmTest --tests …` (the contract's seven classes) — 76 passed, 0 skipped, 0 failed.
- `./gradlew :shared:testAndroidHostTest --tests 'AndroidLandBackupFilesTest'` — 6 passed, 0 skipped.
- `./scripts/init.sh --feature cuaderno_backup` — focused tier passed.
- `./scripts/init.sh --fast` — all 10 offline checks passed (backend 3526 passed, 137 skipped).
- `./scripts/init.sh --verify` — full tier passed.
- Interaction proof: a `version: 1` file leaves the cuaderno file's bytes identical and writes no `.purge`; a `version: 2` file exports and restores both stores; a refused cuaderno write shows the mixed notice with the lands already replaced.
- No captured surface changed: `Copia en un archivo` has no golden and `Ajustes` keeps its one entry, so `:shared:verifyScreenshots` was not run or re-recorded.
- Implementation interpretations recorded above: decision 2 step (f) and decision 3 host-without-cuaderno case.

Repair after the validator returned `revise` (F1), 2026-11-29:

- `LandBackupController.export` now decodes the file it just built and answers `EXPORT_FAILED` when the reader would refuse it, before any save.
- `LandBackupRestoreTest` gains ``a readable store the reader would refuse is not exported as a copy``: a readable primary holding a gasto and an ingreso with one id yields `EXPORT_FAILED`, no save call and no file; inversion probe confirmed the test fails without the guard.
- Re-ran the focused block (19 tests in `LandBackupRestoreTest`, all green) and `./scripts/init.sh --fast` (10/10); `./scripts/init.sh --verify` after the repair.

## Validator checklist

- [ ] Scope matches the contract; no merge, encryption, cloud, transfer, or new screen appeared.
- [ ] A v1 file restores lands only and provably does not touch the cuaderno or its marker.
- [ ] The preview counts both sides in plain Spanish and nothing is written before confirmation.
- [ ] The marker rule holds: no automatic-copy recovery can surface a record for a land the file does not mention; the mixed-outcome notice matches the real state.
- [ ] Unknown land ids are kept as `Otros terrenos`; out-of-range dates import unchanged.
- [ ] Focused verification runs unchanged through `./scripts/init.sh --feature cuaderno_backup`.
- [ ] Durable documentation impact followed; `docs/constraints/lands.md`'s "only land data" row is amended, not duplicated.
- [ ] No captured surface changed and no golden was re-recorded.
