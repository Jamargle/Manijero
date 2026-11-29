# Feature spec: cuaderno_income_categories

## Source metadata

- `id`: `cuaderno_income_categories` · `area`: `cuaderno` · `depends_on`: `land_expenses`, `land_entregas_income`, `cuaderno_backup` (accepted) · `status` at planning: `not_started`
- User-visible behavior: `Gastos` offers 18 built-in categories in a fixed order and `Dinero recibido` gains its own category picker with 7 built-in categories, starting on `Venta de aceituna`; each stored ingreso shows its category next to its date. Existing gastos, ingresos, automatic copies and `version: 2` backups keep working; new writes carry the income category.
- Verification: store and copy migration suites, the portable-backup reading matrix, income state/controller and form interaction tests, the gasto category suite and the re-recorded form and list screenshots; commands in Focused verification.
- Notes — owner decisions 2026-11-29: the two category lists are approved as written below; custom categories stay expense-only; the expense amount rule is unchanged. This feature **supersedes** the "v1 only" store clause of `cuaderno_local_store` and the "version 2" clause of `cuaderno_backup`; both accepted contracts get a dated note, never a rewrite.

## Goal

Let a person say what the money came from and pick the real expense they made, without losing a single stored apunte or the backup file they already keep.

## Non-goals

- No custom income category, rename, or delete; no per-category totals, chart, or filter; no change to the ingresos total or to profitability.
- No gasto amount rule change: a gasto still needs at least one of direct amount, product line, or jornales, and the direct `Importe` field is never required on its own.
- No new income field beyond its category, no new record kind, no backend or chat change, no cloud or account.
- No reordering of stored records, no rewrite of a `version: 1`/`2` file on disk, no silent loss of an unknown category.

## Job story

When the cooperative pays me for oil or a subsidy arrives, I want to say what that money was, so the cuaderno tells me later where the season's income really came from.

## Acceptance Scenarios

### 1. The 18 expense categories, in the approved order

Given `Gastos` is opened · When the category picker is opened · Then it lists, in this order and with these visible labels: Recolección, Riegos, Fitosanitarios, Abonos, Poda, Combustible, Transporte, Maquinaria y reparaciones, Mantenimiento del terreno, Seguros, Impuestos y tasas, Cuotas (cooperativa, almazara, asociación), Asesoría y servicios profesionales, Energía y electricidad, Materiales y herramientas, Análisis (suelo y aceite), Alquiler de tierras, Otros — each a built-in code constant, then any custom categories, then `Otra…`; a stored gasto of any of the seven previous ids still shows its old label.

### 2. A new ingreso starts on `Venta de aceituna`

Given `Apuntar dinero recibido` · Then it shows a `Categoría` picker listing Venta de aceituna, Venta de aceite, Subvenciones y ayudas, Indemnizaciones y seguros, Alquiler de tierras, Venta de otros productos, Otros ingresos, with `Venta de aceituna` already selected, and a save without touching it stores that category.

### 3. The category is required and honest on the list

Given an amount with no category chosen · Then saving is refused with the existing missing-field treatment and nothing is stored. Given a stored ingreso · Then its row reads its date, its category and its amount, and the campaña total still adds exactly the same amounts as before.

### 4. Custom categories stay expense-only

Given `Dinero recibido` · Then it offers no `Otra…`, no rename, and no create action, and a custom gasto category never appears in its picker.

### 5. The local store upgrades without losing anything

Given a `cuaderno-store-v1` value with gastos, entregas and ingresos · When it is read · Then every record is returned and each ingreso carries `venta_aceituna`; the next write produces a `cuaderno-store-v2` value whose ingreso lines carry the category, and no v1 value is written again. Given the three automatic copies of a v1 store · Then all three are still readable after the upgrade, and a v2 copy is readable in the same way; a copy with a skipped record is still refused as a whole by `requireEveryRecord`.

### 6. The portable backup carries the category and still reads older files

Given a `version: 3` export · Then each `ingresos[]` entry carries its category id, the section checksum still covers those bytes, and the document is otherwise the `version: 2` shape. Given a `version: 2` file · Then its cuaderno restores with `venta_aceituna` on every ingreso; given a `version: 1` file · Then lands restore and the cuaderno is untouched, exactly as today. Given an older app opening a `version: 3` file · Then it refuses it with the existing plain "newer version" message, and this app never writes a version it cannot read again.

### 7. Larger pickers stay usable

Given 2× text and a screen reader · When the 18-option expense picker or the 7-option income picker is opened · Then each option is one labelled row with a 48 dp target, the field announces its label, its current value and its error, the reading order follows the approved list, and the form still scrolls without clipping.

## Technical approach

- `cuaderno/CuadernoModel.kt`: extend `BUILT_IN_GASTO_CATEGORIES` to the 18 ids in order (`recoleccion`, `riegos`, `fitosanitarios`, `abonos`, `poda`, `combustible`, `transporte`, `maquinaria_reparaciones`, `mantenimiento_terreno`, `seguros`, `impuestos_tasas`, `cuotas`, `asesoria_servicios`, `energia_electricidad`, `materiales_herramientas`, `analisis`, `alquiler_tierras`, `otros`); add `BuiltInIngresoCategory`, `BUILT_IN_INGRESO_CATEGORIES` (7 ids: `venta_aceituna`, `venta_aceite`, `subvenciones_ayudas`, `indemnizaciones_seguros`, `alquiler_tierras`, `venta_otros_productos`, `otros_ingresos`), `DEFAULT_INGRESO_CATEGORY_ID = "venta_aceituna"`, and `Ingreso.categoryId` (required, non-blank, one of the seven) placed after `date`.
- `cuaderno/CuadernoDrafts.kt` and `cuaderno/IngresosState.kt`: `IngresoDraft.categoryId` and `IngresoFormState.category` (default `venta_aceituna`), a `CategorySelected` action, and `toDraft`/`toIngreso` passing it through; the amount stays required.
- `cuaderno/IngresosController.kt`: keep the field on edit and pass it on create; `CuadernoRepository.accepts(ingreso)` also requires a known ingreso category.
- `cuaderno/CuadernoStoreFormat.kt`: `HEADER = "cuaderno-store-v2"`, `INGRESO_FIELDS = 6`; `decode` accepts a v1 header with 5 ingreso fields (category defaults) and a v2 header with 6, and refuses a mixed shape; `encode` always writes v2. The purge marker, the section markers and every other line shape are untouched.
- `cuaderno/CuadernoBackup.kt`: `PortableIngreso.categoryId` with the default above and the `toSnapshotOrNull` rule; `CuadernoBackupFormat` keeps refusing unknown keys, so a file without the key is v2-shaped and a file with it is v3-shaped.
- `lands/LandBackupFormat.kt` and its controller/files: accept `version` 1, 2 and 3; write 3; keep both checksums and the canonical compact JSON; the preview counts stay campaigns/gastos/entregas/ingresos.
- `cuaderno/ui/IngresosScreen.kt`: one `ManijeroDropdownField` for the category between the date and the amount, reusing the existing field and dropdown components; the row text becomes `date · category` above the amount.
- `cuaderno/ui/GastosScreen.kt`: no code change beyond the longer list; verify the picker at 2× text.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoModel.kt`, `CuadernoDrafts.kt`, `IngresosState.kt`, `IngresosController.kt`, `CuadernoRepository.kt`, `CuadernoStoreFormat.kt`, `CuadernoBackup.kt` — model, form state, store and backup.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/lands/LandBackupFormat.kt`, `LandBackupController.kt` — `version: 3` reading and writing.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/IngresosScreen.kt` — picker and row.
- `shared/src/commonMain/composeResources/values/strings.xml` — `Categoría`, the missing-category message and the row format; category labels stay code constants.
- `docs/specs/cuaderno_local_store.md`, `docs/specs/cuaderno_backup.md` — dated superseded note only.
- `shared/src/commonTest/.../CuadernoStoreFormatTest.kt`, `CuadernoFormatTest.kt`, `CuadernoAutomaticCopiesTest.kt`, `CuadernoRepositoryTest.kt`, `CuadernoBackupFormatTest.kt`, `CuadernoRestoreTest.kt`, `IngresosStateTest.kt`, `IngresosControllerTest.kt`, `GastosStateTest.kt`, the land backup format suite and the jvmTest ingreso/gasto interaction and screenshot suites — update and extend.

## Visual design impact

One new field on the ingreso form, one longer picker on the gasto form, one richer row. It reuses `ManijeroDropdownField`, `ManijeroMeasureField` conventions and the existing form frame; no new component or token. `DESIGN.md` records the two category lists' role and the ingreso picker.

## Durable documentation impact (required)

- `docs/specs/cuaderno_local_store.md`: update — dated note that the store is now `cuaderno-store-v2` with v1 reading.
- `docs/specs/cuaderno_backup.md`: update — dated note that the portable file is now `version: 3`.
- `ARCHITECTURE.md`: update — the cuaderno store/backup version matrix.
- `docs/domain-model.md`: update — an ingreso has a category; custom categories are expense-only.
- `CONTEXT.md`: update — the ingreso and category glossary entries.
- `DESIGN.md`: update — the ingreso picker and the row.
- `AGENTS.md`, `docs/constraints/`, `docs/risks-and-open-questions.md`, `backend/README.md`: not needed — no workflow, rule, owner command, or risk change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --console=plain :shared:jvmTest --tests 'CuadernoStoreFormatTest' --tests 'CuadernoFormatTest' --tests 'CuadernoAutomaticCopiesTest' --tests 'CuadernoBackupFormatTest' --tests 'CuadernoRestoreTest' --tests 'IngresosStateTest' --tests 'IngresosControllerTest' --tests 'IngresoFormInteractionTest'
./gradlew --console=plain :shared:verifyScreenshots
```
<!-- verify:end -->

Goldens this feature owns: `ingresos_*` (new picker and richer row), `gastos_*` form frames with the longer picker, and the backup preview frames if a count or label moves. Every other frame must stay byte-identical; the re-record states which moved.

## Appendix

See [`cuaderno_income_categories.appendix.md`](cuaderno_income_categories.appendix.md) for research, the plan, evidence and the validator checklist.
