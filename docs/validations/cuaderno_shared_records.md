# Validation: cuaderno_shared_records

Verdict: accept (2026-12-02, independent validator; no owner walkthrough, accept is final).
Spec: [docs/specs/cuaderno_shared_records.md](../specs/cuaderno_shared_records.md) · Brief: [owner brief](../design/cuaderno-refinements/cuaderno_shared_records.brief.md)

## Checks rerun
- `./scripts/init.sh --feature cuaderno_shared_records`: passed (focused tests, both host compiles, screenshots).
- `./scripts/init.sh --fast`: passed (10 offline checks).
- `--verify` not rerun: the implementer reported it, and the focused tier already compiles shared and both hosts.

## Production diff review (against the brief's owner decisions)
- Split (`CuadernoSplit.kt`): equal gives floor plus one céntimo to the first lands; per-tree uses overflow-safe largest-remainder, so shares always sum to the amount. Shares store `trees`. Per-tree returns null (form refuses, names lands) when a ticked land has no count.
- Migration: store v3 and backup v4 read v1/v2/v3 and rewrite. A general gasto is split equally over active lands created on or before its date, else active lands, else removed lands. It is dropped only when no land exists. `persistMigration` writes the old store as an automatic copy before the v3 write, and a failure of either is an unreadable cuaderno. An unreadable land list throws before any write, so an old store is never read as empty.
- Permanent deletion: `withoutLands` calls `resplitWithout`, which re-splits the full former amount among the remaining lands (equal, or by stored trees), deletes a record left with no land, and is idempotent.
- Totals: `landTotals` and the category totals use `shareOf`. `campaignTotals` counts each record once. The breakdown has no GENERAL row, and its rows are `landTotals`, so they sum to the all-lands totals.
- Forms (`LandPicker.kt`): single-land entry ticks that land. The all-lands entry ticks by record date, and `withDate` re-applies only while untouched. The split choice appears only with two or more lands. Removed lands stay listed when editing.

## Limits that remain
- `landCreatedOn` uses the UTC day, so a land created just after local midnight can count as the day before. Date ticks are only defaults.

## Re-validation after owner revision (brief items 14-20), 2026-12-02
Verdict: accept (final, no owner walkthrough). Rerun: `--feature cuaderno_shared_records` passed; `--fast` passed (10 offline checks); `--verify` not rerun (focused tier compiles shared and both hosts).
- 14: `all_lands_add_ingreso` reads `Añadir ingreso`; other `dinero recibido` copy unchanged.
- 15: `App.kt` shows a dialog (no form) from all three all-lands add actions when no active land; both controllers' `StartAdd` also return early. Edit/remove untouched.
- 16: `migrateGeneralShares` returns empty (never removed lands, never dropped) in store and backup paths; `Gasto` allows empty shares only when EQUAL; own `GENERAL` breakdown row only when such gastos exist.
- 17: `LandCreationDay.calendar` injected; `DeviceLandCalendar` (android, jvm) installed in `MainActivity` and `main.kt`; default UTC for tests.
- 18: missing-trees problem shows without `Guardar` in `LandPickerSection`.
- 19: `Gastos sin terreno` section, shown only when present; filtered out of the shared list.
- 20: picker `allowNone` only when the record is unassigned and no active land; repository passes `allowUnassigned` only for an already unassigned gasto, so removing lands from an assigned gasto is refused.
- Copy chosen by the implementer (not owner-specified): dialog `Para añadir esto, primero añade un terreno en Mis terrenos o recupera uno en Terrenos eliminados.` + `Entendido`; row `Gastos generales (sin terreno)`; total line `Total de gastos sin terreno: %1$s`.
- Note: the repository itself does not force a land on an unassigned gasto once lands exist (the picker does); acceptable.
- The earlier limit "UTC day" no longer holds (item 17).
