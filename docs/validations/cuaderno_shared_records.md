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
