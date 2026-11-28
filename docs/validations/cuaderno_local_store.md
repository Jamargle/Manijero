# `cuaderno_local_store` acceptance

## Verdict

**Accept** — 2026-11-29, repair round. Revalidation of `30f69d9` on top of `92843b1` against
[`docs/specs/cuaderno_local_store.md`](../specs/cuaderno_local_store.md) and the batch base `326a176`.
All six round-1 findings are closed in code and tests; one Low appendix sentence is still inaccurate
(non-blocking, doc-only). Recommended state update: `accepted`.

Round 1 returned **Revise** on `92843b1` for two untested paths (entrega/ingreso delete-update, the
refused purge marker) and four Low issues; both cardinal gaps are now exercised and mutation-proven.

## Review target

Round 1: 38 files / 3687 insertions — the `…manijero.cuaderno` commonMain package, both adapters,
twelve test files, `docs/constraints/cuaderno.md`; wiring only in `App`, both composition roots and
both Android backup rule files. `Land`, `LandDraft`, `land-store-v2`, its codec, `LandRepository`, the
land adapters, Gradle files, `strings.xml` and screens are unchanged.

Repair `30f69d9`: 9 files / +178 −13 — `CuadernoRepository.kt` (marker-read failure mapping),
`CuadernoStoreFormat.kt` (duplicate custom category marks `skipped`), three test files plus
`CuadernoTestFixtures.kt`, the appendix and `docs/domain-model.md`. No land, Gradle, string, screen,
backup-rule or adapter file changed; no product surface beyond the contract.

## Independent checks (repair round, forced)

- `:shared:jvmTest --tests 'Cuaderno*' 'PermanentLandDeletion*' 'AndroidBackupExclusionGuardTest' --rerun` — **64 tests / 10 classes, 0 failures, 0 skipped** (round 1: 58).
- `:shared:testAndroidHostTest --tests 'AndroidCuadernoStorageTest' --rerun` — 3 tests, 0 failures.
- `./scripts/init.sh --feature cuaderno_local_store` — focused tier passed; the published block is still accurate.
- `./scripts/init.sh --fast` — 10/10 offline checks passed.
- `./scripts/init.sh --verify` — passed (the repair touched `shared/` main code): fast tier 10/10, quality gate green, full tier (Android host tests, Android debug APK, Desktop build) passed.
- Mutation spot-checks, each reverted and restored, `git status` clean afterwards: entrega update switched to append → the new in-place test fails; `updateIngreso` guard switched back to `Missing` → the refused-marker-read test fails; `purgeLand`'s marker-read `try` removed → the same test fails; category duplicates back to `distinctBy` → the new format test fails.
- `git diff --check` clean; no new dependency, network, log or copy; no land-adapter or backup-rule change in the repair.

## Repair round: brief items

1. **Entrega in place** — `a_pending_entrega_is_completed_in_place_by_its_prueba`: `null` before, `Done` after, one record, same id, `rendimientoTenths` 215, `litresTenths` 2 654.
2. **Delete/update coverage** — `a_successful_delete_entrega_and_update_ingreso_change_only_their_target`; all fourteen repository operations are now called from tests.
3. **Refused marker in both files** — `CuadernoPurgeTest` proves no pending marker, no primary write, records readable; `PermanentLandDeletionTest` proves the land is not removed and every gasto survives. The refused read covers `purgeLand` and the write guard.
4. **Appendix** — the layout bullet now matches the codec (the `Gasto` invariant skips a gasto with neither direct amount, line nor jornales); the duplicate `Last reviewed` is gone; the `CONTEXT.md` sentence is still wrong (finding below).
5. **Marker reads map to `StorageFailed`** — `purgeLand` guards `purgedIds()`; a new `writeGuard` wraps the six `accepts` calls, which read the marker through `isLandWritable`. Desktop `readPurgeMarker` uses `Files.readString`, so the fake models a real path.
6. **Duplicate custom-category ids** — a dropped duplicate sets `skipped`, so a retained copy that lost one fails strict decoding; the first entry is kept for primary decoding, like campaigns.

## Remaining finding (Low, non-blocking)

`docs/specs/cuaderno_local_store.appendix.md:132` says CONTEXT.md "needed no edit in `fc37bd8`" and that
its row, "added in `bf0eb80`", "already says 'at least one of those must exist'". `git show fc37bd8 --
CONTEXT.md` shows that commit widening the row to "a direct amount …; at least one of those must exist";
at `bf0eb80` it read "optionally carrying product lines and jornales"; `92843b1` and `30f69d9` touch no
CONTEXT.md. Replace it with: "`CONTEXT.md` needed no edit in `92843b1`: `bf0eb80` added its Gasto row and
`fc37bd8` widened it to 'a direct amount, product lines, and jornales; at least one of those must exist',
which is what the spec's durable-documentation item asked for; no built-in or category wording changed."
Doc-only; no code, test or re-validation needed.

## Scope, architecture, security, limits

No screen, copy, selector, export, network or new dependency; the layer split and the untouched land
store hold. Security: no secret, request, telemetry or log call; the new error paths return a result
instead of leaking content; the Android rules still exclude `manijero_cuaderno.xml`; plaintext at rest,
as documented.

Limits: `consumeRecovery()` is unconsumed, so a restore is silent; no cross-store transaction, so a
crash between purge and land write leaves records purged; `purgeLand` writes nothing for a land with no
current records, so an older copy is not scrubbed; an unclearable marker keeps refusing writes; the
Desktop replace does not fsync; a plain `snapshot()` still lets a marker-read failure escape as the
adapter's exception rather than `CuadernoStoreUnreadableException` (scenario 7 allows a read to throw,
but feature 2 must treat any throw as unreadable).

`feature_list.json` still says `not_started`; `PROGRESS.md`, `docs/progress/` and `feature_list.json`
were not edited by the validator. The [appendix](../specs/cuaderno_local_store.appendix.md) holds
layout, decisions and evidence.
