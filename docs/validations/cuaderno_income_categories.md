# Validation — cuaderno_income_categories

- **Verdict:** accept
- **Date:** 2026-11-29
- **Spec:** [`cuaderno_income_categories.md`](../specs/cuaderno_income_categories.md)
- **Evidence:** [`Feature evidence`](../specs/cuaderno_income_categories.appendix.md#feature-evidence)

## Review

Expense categories are 18 built-ins in the approved order (the seven old ids kept); income categories are 7 built-ins with no `Otra…`, and a new ingreso starts on `Venta de aceituna`. `Ingreso.categoryId` is required; `CuadernoRepository.accepts`, the store decoder and the backup reader reject an unknown id. The local store writes `cuaderno-store-v2` (6 ingreso fields) and reads v1 (category defaults) and v2, refusing a mixed shape. The backup is `version: 3`, reads 1 and 2 (ingresos restore as `venta_aceituna`), refuses a mixed shape, and answers version 4 as unsupported. The expense amount rule is unchanged. `cuaderno_local_store.md` and `cuaderno_backup.md` carry dated notes only. No security or privacy issues.

Non-blocking notes: no golden frame covers the open pickers or the richer ingreso row (covered by `IngresoFormInteractionTest`); the spec lists `CuadernoFormatTest` and `CuadernoRestoreTest`, which match no file; two imports in `IngresosScreen.kt` are out of order.

## Verification

- `./scripts/init.sh --feature cuaderno_income_categories` — passed (implementer, rerun by the validator); screenshots byte-identical.
- `CI=true ./scripts/init.sh --fast` — passed, 10 of 10 (implementer, rerun by the validator).
- `--verify` not run: `shared/` only, no Gradle or packaging change.
