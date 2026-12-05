# Validation: cuaderno_amortized_expenses

Verdict: accept (no owner walkthrough; accept is final). Spec: [docs/specs/cuaderno_amortized_expenses.md](../specs/cuaderno_amortized_expenses.md). Evidence: [appendix](../specs/cuaderno_amortized_expenses.appendix.md).

## Checks rerun
- `./scripts/init.sh --feature cuaderno_amortized_expenses`: passed (4 command lines, jvm and Android host screenshot tests included; log `build/verify-logs/feature-cuaderno_amortized_expenses.log`).
- `./scripts/init.sh --fast`: all 10 offline checks passed (gradle-jvm-test ok, backend 3654 passed, harness 23 passed, contract examples, evaluators).
- `--verify` not rerun: the focused tier already runs the Android host and desktop screenshot tests for the touched surfaces.

## Production diff review (read directly)
- Derived parts never reach a write: `expandSpread` is called only from `CuadernoRepository.effectiveSnapshot()`, used by lists, totals, profitability and all-lands reads. `GastosController` opens the form from the raw `snapshot()`. A part is never encoded; the repository refuses an ending outside the series.
- Parts: `spreadParts` floors, gives leftover céntimos to the first campañas, and an ending part takes the later ones, so the sum is exact. `Gasto` refuses totals below the count (`spreadTooSmall`).
- Land presence: `LandPresence` uses inclusive edge days, closed absences (removal and recovery) plus the open removal, never-present for an unknown land. With no present land the part has no shares (sin terreno). A permanent delete drops the land's absences.
- Ending is stored by campaña label (`endedCampaign`, `endedPart`), so a changed count or first campaña keeps it. Future campañas count only when they exist (`byLabel`). Parts are dated on the campaña's first day. The outside-range warning counts only `spread == null` gastos.
- Migrations: the repository writes the v4 store after a same-device copy of the old one. `LandRepository.persistMigration` does the same for land store v2 to v3, and a refused copy or write propagates.
- Backup: version 5 adds `spread`. Older shapes reject `spread`, and version 1 to 4 files read as ordinary gastos.

## Findings
None blocking. Limits: I read the diff and key logic, not every test body. The Q1 to Q11 and E1 to E7 wording and the `Quitar el final` and E3 message copy were checked through the passing controller and interaction tests, not by reading every string. No behaviour the owner did not decide was found.
