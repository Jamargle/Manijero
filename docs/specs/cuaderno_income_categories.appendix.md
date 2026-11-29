# Appendix: cuaderno_income_categories

## Repository research

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoModel.kt` — the seven built-in gasto categories as code constants, `GastoCategory` (custom), `Ingreso` with no category, `CuadernoSnapshot`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoDrafts.kt` — `IngresoDraft`, `GastoDraft`; the draft boundary the new field crosses.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/IngresosState.kt`, `IngresosController.kt`, `cuaderno/ui/IngresosScreen.kt` — the form fields, the validation, and the row that must show the category.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/GastosScreen.kt` — `ManijeroDropdownField` over built-ins + custom + `Otra…`, plus the create/rename block; the reusable picker.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoStoreFormat.kt` — `cuaderno-store-v1`, `INGRESO_FIELDS = 5`, strict markers and per-line decoding, `requireEveryRecord`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoStorage.kt`, `CuadernoRepository.kt` — the primary store, the three rotating copies, the purge marker, `writeSnapshot`/`accepts`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoBackup.kt` — `PortableIngreso`, the strict five-key reader, `toSnapshotOrNull`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupFormat.kt`, `LandBackupController.kt` — `version: 1` (lands) and `version: 2` (lands + cuaderno), both checksums, the refusal message for an unknown version.
- `docs/specs/cuaderno_local_store.md`, `docs/specs/cuaderno_backup.md` — the accepted "v1" and "version 2" clauses this feature supersedes.
- `shared/src/commonTest/.../CuadernoStoreFormatTest.kt`, `CuadernoAutomaticCopiesTest.kt`, `CuadernoBackupFormatTest.kt`, `CuadernoRestoreTest.kt` — the migration and matrix tests to extend.

## Implementation plan

1. Extend the built-in gasto list to 18 and add the 7 ingreso categories plus the default constant; add `Ingreso.categoryId` with its init rule and update every construction site.
2. Add `IngresoDraft.categoryId` and the form field/action/validation; keep the amount required; update the controller and `CuadernoRepository.accepts`.
3. Bump the store to `cuaderno-store-v2` with the 6-field ingreso line; make `decode` accept v1 (default category) and v2 (strict), and prove both with round-trip and copy tests.
4. Add `categoryId` to `PortableIngreso` and the section reader; bump the land envelope to `version: 3` with the `1 ⇐ 2 ⇐ 3` reading matrix and the unchanged checksums.
5. Render the ingreso picker and the richer row; reuse `ManijeroDropdownField`; verify 2× text and screen-reader order.
6. Update the gasto picker expectations for the 18 labels; keep custom creation and rename untouched.
7. Add the dated notes to the two accepted specs; update `ARCHITECTURE.md`, `docs/domain-model.md`, `CONTEXT.md`, `DESIGN.md`; re-record only the owned frames; run the focused tier, then the full tier.

## Verification plan

- Store: v2 round-trip; a v1 fixture decodes with `venta_aceituna`; the next write is v2; a v1 and a v2 automatic copy both read; a bad line still refuses the whole copy with `requireEveryRecord`.
- Backup: v3 export carries the category; v2 import defaults it; v1 import is lands-only; unknown key still refused; both checksums still checked; preview counts unchanged.
- UI: picker order and default, missing-category refusal, row text, total unchanged, edit keeps the category.
- Screenshots: `ingresos_*` and the `gastos_*` form frames that show the picker.

## Evidence to capture

- `./scripts/init.sh --feature cuaderno_income_categories` output line per check.
- The v1 → v2 store fixture and the v2 → v3 backup fixture used, and their exact bytes in the test.
- The list of re-recorded frames and the ones proven identical.

## Feature evidence

- `./scripts/init.sh --feature cuaderno_income_categories`: passed (focused jvmTest block plus `:shared:verifyScreenshots`, no golden moved).
- `./gradlew :shared:jvmTest`: all pass (new `IngresoFormInteractionTest`, store/copy/backup/state/controller/repository/gasto-category cases added).
- `CI=true ./scripts/init.sh --fast`: passed, 10 offline checks (backend 3526 passed, 137 skipped; harness 23 passed).
- v1 -> v2 store fixture (`CuadernoStoreFormatTest`, `CuadernoAutomaticCopiesTest`): ingreso line `ingreso-0|campaign-0|land-1|2027-01-20|50000` reads as `venta_aceituna` and rewrites as `ingreso-0|campaign-0|land-1|2027-01-20|venta_aceituna|50000` under `cuaderno-store-v2`.
- v2 -> v3 backup (`CuadernoBackupFormatTest`, `LandBackupFormatTest`): a section without `categoryId` reads as v2 with the default, one with it as v3; the mixed shapes and unknown ids are refused; `VERSION == 3`, version 4 is `UNSUPPORTED_VERSION`.
- Goldens: no `ingresos_*` frames exist and the `gastos_*` frames show the closed picker, so none were re-recorded; verify proved all byte-identical. The open 18/7-option pickers are covered by tests, not by new frames. `--verify` (Android/Desktop packaging) was not run.
- Decision: `Ingreso` init only requires a non-blank category; `CuadernoRepository.accepts`, the store decoder and the backup reader reject an unknown id (a write returns `Missing`).

## Validator checklist

- [ ] The 18 gasto and 7 ingreso categories match the approved labels and order, and the seven old ids still resolve.
- [ ] A new ingreso starts on `Venta de aceituna`, cannot save without a category, and shows it in the row.
- [ ] Custom categories never appear for income and the expense amount rule is unchanged.
- [ ] A v1 store and every v1/v2 copy still read; new writes are v2 only.
- [ ] A v2 backup restores with the default category and a v1 backup still restores lands only; a v3 export is written.
- [ ] The two accepted specs carry only dated notes; the acceptance records are untouched.
