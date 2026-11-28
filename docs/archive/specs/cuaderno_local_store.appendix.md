# cuaderno_local_store — appendix

## Repository research

### Files inspected

- `AGENTS.md`, `PROGRESS.md` "Current state" — routing, current status, verification tiers.
- `docs/specs/local_land_store.md` — accepted local-store contract and focused-test shape.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandStoreFormat.kt` — versioned aggregate, section markers, `%` escaping, skipped-record policy, legacy decoding.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandRepository.kt` — one-snapshot writes, full-aggregate replace, result types, recovery, marker-first permanent deletion, `require`-based validation.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandAutomaticCopies.kt` — `MAX_AUTOMATIC_LAND_SNAPSHOTS`, checksum envelope, strict copies, purge-marker format, unreadable-store exception.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandSnapshot.kt` — active/removed aggregate and `LandLifecycleResult` semantics.
- `shared/src/androidMain/.../lands/AndroidLandStorage.kt`, `shared/src/jvmMain/.../lands/FileLandStorage.kt` — preference keys, synchronous `commit`, atomic Desktop replace, sibling copy/purge files.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — optional repositories, composition, permanent-deletion branch (`onDelete`) at lines ~662–692.
- `androidApp/src/main/kotlin/com/jamarglex/manijero/MainActivity.kt`, `desktopApp/src/main/kotlin/com/jamarglex/manijero/main.kt` — composition roots and Desktop `landStorePath`.
- `androidApp/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`, `shared/src/jvmTest/.../platform/AndroidBackupExclusionGuardTest.kt` — the OS-backup promise and its guard, currently land-only.
- `docs/domain-model.md` "Cuaderno de campaña" (reviewed 2026-11-28) — conceptual fields: campaña with adjusted flag, gasto with description and amount, entrega, ingreso with date, derived totals, stated deletion cascade.
- `CONTEXT.md` lines 19–29 — owner glossary for campaña, gasto, gasto general, jornal, entrega, prueba, ingreso, rentabilidad.
- `DESIGN.md` "Shared component layer" — `ManijeroMeasureField` has no parser; "validation, formatting and totals stay in the owning feature".
- `docs/constraints/lands.md` — local-store, automatic-copy, purge, backup-exclusion, and removal rules to mirror.
- `shared/build.gradle.kts`, `gradle/libs.versions.toml` — no `kotlinx-datetime`; coroutines/serialization only.
- `scripts/lib/tiers.sh` `feature_commands`/`run_feature` — the verify block is extracted and run with `bash -euo pipefail`.
- `shared/src/commonTest/.../lands/LandRepositoryTest.kt`, `shared/src/jvmTest/.../lands/*DesktopStoreTest.kt` — fake-storage reopen tests and Desktop persistence tests to copy.

### Existing patterns to follow

- One aggregate, one versioned codec, whole-snapshot writes; records keep stored order.
- Every write path either returns `Done`/`Missing`/`StorageFailed` or throws before touching storage; no false success.
- Copies are written only after the primary succeeds, are bounded to three, carry a checksum, and are read in strict mode.
- A permanent deletion writes a durable marker first and clears it only after the primary and all copies are clean.
- Thin platform adapters: Android `commit()`; Desktop temp file + atomic move; no logging of stored content.
- Tests use an in-memory fake storage, reopen a new repository over the same storage, and assert failure outcomes with fakes.

### Current gaps

- The shared module has no date/calendar library. `CuadernoDate` must be a small, dependency-free value type with leap-year validation, ISO round-trip, and March-default helpers; callers supply "today", so tests need no clock.
- `LandStorage`/`LandSnapshotStorage` are land-specific. Do not generalize them; add parallel cuaderno interfaces and adapters so accepted land code and `land-store-v2` stay untouched.
- `App` has no cuaderno repository and no seam for a two-store cascade. Add an optional parameter at the end (positional callers keep working) and a commonMain orchestrator.
- `AndroidBackupExclusionGuardTest` reads only the land adapter's preference name. Extend it to assert both `manijero_lands.xml` and `manijero_cuaderno.xml` in all three rule sections.
- No screen reads the store yet, so there is no manual walkthrough; later features consume `snapshot()` and the pure derivation helpers.

## Planning decisions the owner did not specify

1. **Explicit campaña membership.** Every record stores its `campaignId`; a date is not required to lie inside the campaña's range, and adjusting dates never moves records. This follows `docs/domain-model.md` and the owner's campaign-level ingreso, and it avoids hidden regrouping. Recording screens must default the campaña.
2. **`datesAdjusted` is derived.** Compare stored dates with the March defaults for the label; storing a flag would let it go stale. This satisfies the domain model's "adjusted flag" without persisted UI state.
3. **A gasto needs an amount source.** At least one product line or the jornales block is required. "Optional" is read per block, so every saved gasto has a known total instead of an unknown one that would poison totals. A component rounding to 0 céntimos is refused.
4. **Fields taken from the current domain model.** Gasto carries an optional description; Ingreso carries a receipt date. The owner's batch summary omitted them, but the reviewed domain model lists both, and adding them now avoids a later store-version bump. Both are validated calendar dates/text.
5. **Campaña invariants.** The label must be `YYYY/YYYY` with the second year = first + 1; ranges are unique and non-overlapping; `start < end`. Advice falls back to an existing campaign with the March label for today before suggesting a new one.
6. **No record timestamps.** Order is the stored order; editing keeps position and id. This is enough for the next features and avoids unused fields.
7. **Numeric entry.** Exact decimal text → scaled `Long`; comma or dot; half away from zero at the stored precision; caps keep `quantity × price` and all sums inside `Long` (quantity and days ≤ 999 999.999, unit price ≤ 999 999.99 €, ingreso ≤ 99 999 999.99 €, weight ≤ 999 999.999 kg, percentage 0–100,0 %). No `Double` anywhere in these paths. Text caps: product 60, unit 20, category 40, description 120 characters after trimming.
8. **Rounding order.** Each product line and the jornales block are rounded to whole céntimos before summing, so a displayed line total always matches its contribution.
9. **Purge result and order.** `purgeLand` has `Done`/`Pending`/`StorageFailed`; `Pending` means the marker is durable and reads already hide the records but a copy rewrite failed. The cascade purges before the land write and aborts only on `StorageFailed`; an unreadable cuaderno blocks land deletion.
10. **Categories.** Custom categories are stored entities with create and rename; rename affects every record that references the id. Built-ins are code constants. Deletion is deferred because it needs a dangling-reference rule.

## Exact store layout

```text
cuaderno-store-v1
campaigns
id|label|startIso|endIso
categories
id|name
gastos
id|campaignId|landId|dateIso|categoryId|description|amountCents|jornalDaysMilli|jornalPriceCents|lineCount|lineName|lineQuantityMilli|lineUnit|linePriceCents|…
entregas
id|campaignId|landId|dateIso|weightGrams|rendimientoTenths|origin
ingresos
id|campaignId|landId|dateIso|amountCents
```

- All five markers are always written, even empty; the empty store is six lines. Marker order is fixed; a missing/repeated marker is not a `cuaderno-store-v1` value.
- `landId`, `description`, `amountCents`, jornal fields, and `rendimientoTenths` are empty when absent; `landId` empty means general. `lineCount` is followed by exactly four fields per line. `origin` is last so a pending prueba never leaves a trailing empty field.
- Fields use the land codec's `%25`/`%7C`/`%0A`/`%0D` escaping. A line with a wrong field count, invalid date/number, blank required id/name, a gasto with neither a direct amount nor lines nor jornales, or a missing campaña/category reference is skipped whole; strict copy decoding rejects any skipped line.
- Built-in category ids are the stable ASCII `recoleccion`, `riegos`, `fitosanitarios`, `abonos`, `poda`, `combustible`, `otros`, in that order; the Spanish labels are UI copy. Only custom categories appear in the `categories` section.
- Copies: `manijero-cuaderno-snapshot-1`, `checksum=<FNV-1a 64 hex of the body>`, then the aggregate. Keep the checksum helper private to cuaderno; do not couple to the land package.
- Purge marker: escaped land ids, one per line, sorted; empty means nothing pending. Android keys `cuaderno_store`, `cuaderno_store_snapshot_1..3`, `cuaderno_store_purge` in `manijero_cuaderno.xml`; Desktop `~/.manijero/cuaderno-v1.txt` with the same sibling suffixes.

## Implementation plan

1. `CuadernoDate` + March/label/advice helpers; `CuadernoNumbers` exact parsers and half-away rounding; tests first.
2. Model, drafts, built-in categories, ids, validation, derived per-record properties.
3. `CuadernoStoreFormat` encode/decode, empty/malformed/strict cases.
4. Storage interfaces, copy envelope, checksum, purge marker, fake storage for tests.
5. `CuadernoRepository`: read/recovery, campaign/category/record writes, `purgeLand`, `consumeRecovery`.
6. Totals helpers (`landTotals`, `campaignTotals`, `generalGastosCents`, `litresTenths`).
7. Android + Desktop adapters, `cuadernoStorePath`, host test; extend backup rules and guard test.
8. `PermanentLandDeletion` orchestrator; `App` parameter and permanent-delete branch; composition roots.
9. Durable docs + focused/full verification, then hand to validation.

## Verification plan

- `./scripts/init.sh --feature cuaderno_local_store` — the two Gradle commands pass unchanged.
- `CuadernoDateTest` — leap year, ISO round-trip, March defaults, label/advice around 1 March and end of February.
- `CuadernoNumbersTest` — comma/dot, half-away examples (`2,345`→235; `1,2345` kg→1235 g; `21,55`→216), rejection of letters/signs/multiple separators/overflow, blank optional vs required.
- `CuadernoStoreFormatTest` — empty/full round-trip, escaping, section-marker failures, skipped records, strict mode, absent prueba not trailing, general expense and custom category.
- `CuadernoRepositoryTest` — create/update/delete all types, missing ids, storage failure, validation, derived `datesAdjusted`, no id reuse, reopen over the same fake storage.
- `CuadernoTotalsTest` — land vs campaign scoping, general only in all-lands, absent sides null, negative rentabilidad, line/jornal rounding, litres pending vs computed.
- `CuadernoAutomaticCopiesTest` — copy after primary, refused copy does not fail save, recovery once, all-unreadable throws.
- `CuadernoPurgeTest` — all three record types purged, general/other land kept, marker filters when the primary rewrite fails, copies sanitized, pending retried, unreadable store refuses.
- `PermanentLandDeletionTest` — purge before land write, abort on purge failure, `Missing` does not purge, ordinary removal/restore leaves records.
- `PermanentLandDeletionCascadeTest` — drives the existing confirmation through `App` with both repositories, reopens both stores, and proves the target records and copies are gone while the general expense survives.
- `AndroidCuadernoStorageTest`, `FileCuadernoStorageTest` — separate keys/file, rotation, purge marker, reopen.
- `AndroidBackupExclusionGuardTest` — both preference files excluded from cloud backup and device transfer.
- E2E: no persistent E2E is added because the feature ships no screen and no network flow; the cascade is covered by the common orchestrator test and a Compose interaction test through the existing confirmation, and the full `./scripts/init.sh --verify` still builds both hosts.

## Evidence to capture

- Focused command output: each test class green, no skipped tests.
- Full `--verify` result after implementation, including the land tests that exercise the unchanged store.
- One-line proof that `land-store-v2` files are unchanged in the diff and that neither adapter logs content.
- Android backup guard result for both preference files.

## Risks the later seven features must know

- **Explicit membership.** The recording screens must preselect the viewed campaña and must not silently move a record when its date falls outside the range. Feature 2 owns whether an out-of-range date is warned about or refused.
- **Non-overlap.** An adjusted range or a suggested March campaign can collide with an existing campaign; creation/update is refused, so feature 2 must offer a way to resolve it. Empty gaps are allowed.
- **Cascade window.** Purge happens before the land write. A storage failure or crash between them can leave a land with its records already purged; a land write failure after a successful purge has the same effect. Do not reorder without re-planning; the two stores have no shared transaction.
- **Pending purge.** `Pending` leaves old bytes in a copy until a later `purgeLand` retry; every read filters them, so any export (feature 8) must go through the read path and never serialize the raw store.
- **Portable restore.** A portable land backup can bring back a purged land id. Feature 8 must either restore its records explicitly or keep/clear the purge marker coherently.
- **No campaign/category deletion.** Features 2–4 must define referential behavior (refuse when used, or migrate records) before adding either action.
- **Privacy copy.** The existing notice speaks about lands; the first cuaderno screen must extend it to say the cuaderno also stays on this device, with no cloud or other-device copy.
- **No common clock.** `CuadernoDate` is passed in; feature 2 must read today's calendar date in the platform source set (Android/Desktop `java.time`) and never add a common date dependency just for this.
- **The store trusts the land id.** It cannot check that a land exists; recording screens must offer only lands read from the land store, or an orphan record would survive every cascade.
- **Silent cascade until the counting confirmation ships.** The existing `Borrar para siempre` screen does not yet say how many records go with the land; do not treat this feature alone as pilot-ready for that flow.

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

- 2026-11-29 — implemented on `feature/cuaderno-campana`; committed locally, not pushed.
- Deviation (store layout): the contract's Gasto model carries an optional direct amount, but this appendix's first layout line omitted it. `amountCents` is written after `description`, so a gasto line is 10 fixed fields plus 4 per product line. Planning decision 3's wording ("at least one product line or the jornales block") was narrower than the contract table; code and tests follow the contract: a direct amount, a product line, or jornales.
- `CONTEXT.md` was edited in `bf0eb80` (glossary row) and again in `fc37bd8`, which widened the Gasto row to "optionally carrying a direct amount, product lines, and jornales; at least one of those must exist"; no built-in or category wording changed.
- `./scripts/init.sh --feature cuaderno_local_store` — focused tier passed (both Gradle lines; log in `build/verify-logs/feature-cuaderno_local_store.log`).
- `./scripts/init.sh --fast` — all 10 offline checks passed (log in `build/verify-logs/`).
- Inspection: `git diff --stat` touches no `land-store-v2`, `Land`, `LandDraft`, or land adapter file; the cuaderno sources and adapters contain no logging call; `AndroidBackupExclusionGuardTest` derives both preference file names and checks both rule files.
- 2026-11-29 repair after validator `revise` on `92843b1`: pending→`21,5` entrega update, successful `deleteEntrega`/`updateIngreso`, refused marker write and refused marker read cases, duplicate custom-category `skipped`; the store-layout skip rule and the `CONTEXT.md` note in this appendix corrected.
- Repair verification: `:shared:jvmTest --rerun` focused — 64 tests / 10 classes, 0 failures, 0 skipped; `AndroidCuadernoStorageTest` — 3 tests, 0 failures; `./scripts/init.sh --fast` — 10/10 checks passed.

## Validator checklist

- [ ] Scope matches the contract; no screen, backend, network, or new dependency was added.
- [ ] `land-store-v2`, `Land`, `LandDraft`, and the land adapters are unchanged.
- [ ] Acceptance scenarios pass with evidence, including restart, pending prueba, rounding, totals, and cascade.
- [ ] No `Double` in money/weight/percentage math; every rounding direction test is present.
- [ ] Totals are recomputed, never stored; absent sides are `null`/`Sin datos`; general gastos are only in campaign totals.
- [ ] Purge marker, copy sanitation, `Pending`, ordinary-removal preservation, and unreadable-store refusal are covered.
- [ ] Android backup rules exclude `manijero_cuaderno.xml` and the guard covers both files.
- [ ] No amount, product, description, or land name reaches logs, exceptions, or a network.
- [ ] Focused verification runs unchanged through `./scripts/init.sh --feature cuaderno_local_store`.
- [ ] Durable documentation impact is followed; `feature_list.json` and `PROGRESS.md` are updated by the validation flow, not by the planner.
