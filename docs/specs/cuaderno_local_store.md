# Feature spec: cuaderno_local_store

## Source metadata

- `id`: `cuaderno_local_store` · `area`: `cuaderno` · `depends_on`: `local_land_store`, `recover_removed_lands` · `status` at planning: `not_started`
- User-visible behavior: expenses, olive deliveries, money received, and campañas are kept only on this device and survive a restart; permanently deleting a land also deletes its records, while ordinary removal keeps them. No screen ships in this feature.
- Verification: focused shared-store and adapter tests; commands are in Focused verification.
- Notes: owner decisions 2026-11-28 for the eight-feature cuaderno batch. This store is the data contract for the next seven features: no UI, backend, account, sync, network, telemetry, or OS backup. It follows the current model in [`docs/domain-model.md`](../domain-model.md#cuaderno-de-campaña).

> Superseded in part 2026-11-29 by [cuaderno_income_categories](cuaderno_income_categories.md): the store is now `cuaderno-store-v2` (ingresos carry a category); `cuaderno-store-v1` is still read and never written again.

## Goal

Provide one versioned, device-local cuaderno aggregate grouped by campaña, exposed through a `commonMain` repository, with exact whole-unit storage, totals derived on every read, and a durable cascade when a land is deleted for good.

## Non-goals

- No screens, forms, campaign selector/adjustment UI, totals UI, or copy changes.
- No campaign or category deletion, record reordering, portable backup/restore, or counting of records before deletion (later features).
- No backend, account, multi-device sync, network, telemetry, or OS cloud/device-transfer destination; no amounts, products, descriptions, or land names in logs.
- No change to `Land`, `LandDraft`, `land-store-v2`, its codec, its adapters, or its accepted behavior. No new Gradle module, framework, or dependency.
- The viewed campaña, record filter, and sort order are screen state, never stored here.

## Job story

When I write down what a campaña cost and earned, I want it saved on my own phone and grouped by campaña, so I can see each land's numbers later without a signal or an account.

## Acceptance Scenarios

### 1. Round-trip across a restart

Given a campaign `2026/2027`, a land expense with two product lines and jornales, a general expense, entregas with and without prueba, and two ingresos · When they are saved through the repository and a new repository reads the same fake storage · Then every field is identical, campaigns and custom categories are present, and every derived figure matches the formulas below.

### 2. Campaña and land scoping

Given records on two lands and a general expense in one campaña · When totals are computed · Then a land's totals contain only that land's gastos and ingresos, the general expense counts only in campaign totals, and no other land or campaña leaks in.

### 3. Prueba pending, never zero

Given an entrega without rendimiento · When it is read · Then `litresTenths` is `null` (`Sin datos`) and no surface may show 0 or an estimate; when a prueba of 21,5 % is saved later · Then litres are derived at one decimal and the stored record changes in place.

### 4. Exact units and rounding

Given entries with comma or dot and more decimals than stored — money `2,345`, weight `1,2345`, prueba `21,55` · When parsed and saved · Then money is 235 céntimos, weight 1235 gramos, percentage 216 décimas, rounded half away from zero; totals over the stored whole units never drift.

### 5. Derived totals and absent sides

Given a campaña with gastos only · When totals are read · Then gastos is a number while ingresos and rentabilidad are `null` (`Sin datos`); with both sides rentabilidad is ingresos − gastos and may be negative; no absent side is ever 0.

### 6. Permanent deletion cascade

Given a removed land with records, a general expense, and another land's records · When the permanent-deletion action runs · Then only the target land's gastos, entregas, and ingresos disappear from every read and every retained copy, the general and other records stay, and the land store still reports `Done`. Ordinary removal and restore never touch the records.

### 7. Refused or damaged storage

Given a refused primary write or copy, a damaged primary with a valid copy, or no readable store · When the repository reads or writes · Then a refused save is reported without claiming success, the newest fully valid copy is restored once and announced, and no readable store throws instead of opening an empty cuaderno. A cuaderno that cannot be read blocks permanent land deletion rather than orphaning records.

### 8. Validation refuses, never guesses

Given a missing campaña or category, overlapping campañas, a blank name, an expense with no direct amount, no product line, and no jornales, a component amount below one céntimo, an out-of-range weight or percentage, or a record for a blank land · When a save is attempted · Then it is refused with no write, and no stored field is defaulted or inferred.

## Technical approach

- Add a new `com.jamarglex.manijero.cuaderno` package in `commonMain`; keep the land model and store code untouched.
- `cuaderno-store-v1` is one aggregate with five always-written sections — `campaigns`, `categories`, `gastos`, `entregas`, `ingresos` — using the land codec's `%`-escaping convention. A missing or repeated section marker or a wrong field count makes the value unreadable; a record whose campaña or category reference is missing is skipped whole; copy decoding is strict. The exact line layout is in the appendix.
- `CuadernoStorage` (`read`/`write`) and `CuadernoSnapshotStorage` (three rotating whole-aggregate copies inside a `manijero-cuaderno-snapshot-1` checksum envelope, plus a durable purge marker). Adapters: `SharedPreferencesCuadernoStorage` (private file `manijero_cuaderno`, own keys) and `FileCuadernoStorage` (atomic replace, sibling `.snapshot-1..3` and `.purge`). Neither logs, calls a network, nor targets an OS backup destination.
- Read order: primary → newest fully valid copy → `CuadernoStoreUnreadableException` (message carries no stored value). `snapshot()` returns campaigns, custom categories, gastos, entregas, and ingresos in stored order; pure helpers derive totals. `consumeRecovery()` reports a restore once. A refused copy never fails a completed save. Every aggregate write physically drops land ids held by the purge marker.
- Writes return `Done`/`Missing`/`StorageFailed` for each create, update, and delete; invalid drafts throw before any write, referential checks read the current snapshot first, and no success is claimed for a refused write.
- API used by the later features: `snapshot()`, `consumeRecovery()`, `createCampaign`/`updateCampaign`, `createCategory`/`renameCategory`, `createGasto`/`updateGasto`/`deleteGasto` (the same three for `Entrega` and `Ingreso`), `purgeLand`, plus the pure `adviseCampaign`, `landTotals`, `campaignTotals`, and `generalGastosCents` helpers.
- No clock or timezone in this layer: callers pass a `CuadernoDate`. `adviseCampaign(today)` is pure over the stored campaigns and never creates one.

### Model (stored units)

| Type | Fields and rules |
|---|---|
| `Campaña` | `id`, `label` `YYYY/YYYY` (second year = first + 1), `start`, `end` inclusive; unique label; ranges never overlap; `start < end`. `datesAdjusted` is derived by comparing the stored dates with the March defaults for the label, never stored. |
| `GastoCategory` | Built-ins `Recolección`, `Riegos`, `Fitosanitarios`, `Abonos`, `Poda`, `Combustible`, `Otros` with stable ids; custom `id` plus a trimmed unique name (1–40 chars, case-insensitive), never equal to a built-in; built-ins cannot be renamed. |
| `Gasto` | `id`, `campaignId`, `landId?` (`null` = general), `date`, `categoryId`, optional `description` (trimmed, ≤ 120), optional direct amount in céntimos, zero or more product lines, optional jornales; at least one of the direct amount, a product line, or jornales is present |
| `ProductLine` | Trimmed name (1–60), quantity in thousandths (1–999 999 999), trimmed unit (1–20), price per unit in céntimos (1–99 999 999); its rounded total is at least 1 céntimo. |
| `Jornales` | Person-days in thousandths (1–999 999 999), price per jornal in céntimos (1–99 999 999); its rounded total is at least 1 céntimo. |
| `Entrega` | `id`, `campaignId`, `landId` (required), `date`, `origin` `VUELO`/`SUELO`, weight in gramos (1–999 999 999), optional `rendimientoTenths` (0–1000). |
| `Ingreso` | `id`, `campaignId`, `landId` (required), `date`, amount in céntimos (1–9 999 999 999); several per campaña are ordinary. |

- `CuadernoDate` is a validated calendar date with a four-digit year (1000–9999), no time or timezone; ISO `YYYY-MM-DD` is stored. A campaña label's first year is at most 9998.
- Membership is explicit: every record stores its `campaignId`, and a date is not required to fall inside that campaña's range. Adjusting dates never moves a record. `adviseCampaign` returns the stored campaign containing today, else the stored campaign with the March label for today, else the suggested March draft.
- Records keep stored creation order; updates keep position and ids. Ids are generated, prefixed (`campaign-`, `gasto-`, `entrega-`, `ingreso-`, `cat-`), and never derived from content.
- Numeric entry accepts comma or dot and is parsed from the exact decimal text into scaled `Long` with half-away-from-zero rounding; no `Double` in money, quantity, weight, or percentage math. Blank is absent for an optional field and invalid for a required one.

### Derived values

- Product line céntimos = `(quantityMilli × pricePerUnitCents + 500) / 1000`; jornales céntimos = `(personDaysMilli × pricePerJornalCents + 500) / 1000`; gasto total = the direct amount (absent counts as nothing) plus the sum of the whole-cent component totals.
- Entrega litres in décimas = `null` when the prueba is absent, else `(weightGrams × rendimientoTenths + 50_000) / 100_000`.
- `CuadernoTotals(gastosCents?, ingresosCents?)` exposes `rentabilidadCents = ingresos − gastos` only when both sides exist. `null` means `Sin datos`; a side with no records is `null`, never `0`.
- Land totals exclude general gastos; campaña totals include them; `generalGastosCents` exposes the general share alone and is `null` when there is none. Nothing above is stored.

### Land deletion cascade

- `purgeLand(landId)`: no records and no pending marker → `Done` without a write. Otherwise write the durable marker first, rewrite the primary without every marked land's `gastos`, `entregas`, and `ingresos`, sanitize every retained copy, then clear the marker only when all are clean. `Done` is complete; `Pending` means the marker is durable and the records are already invisible but physical cleanup is incomplete; `StorageFailed` means the store could not be read or the marker could not be written, so nothing is hidden. Repeated calls retry every marked id. A new record for a land id still held by the marker returns `Missing` instead of being written and immediately dropped.
- The permanent-deletion action confirms the id is in the removed list, calls `purgeLand` first, aborts on `StorageFailed`, proceeds on `Done`/`Pending`, then calls `LandRepository.permanentlyDelete`. A new commonMain `PermanentLandDeletion` orchestrator owns that order; `App` uses it, and `LandRepository` is unchanged.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/` — new model/date/number/store/repository/totals/cascade files.
- `shared/src/androidMain/kotlin/com/jamarglex/manijero/cuaderno/AndroidCuadernoStorage.kt` — create; separate preferences file and keys.
- `shared/src/jvmMain/kotlin/com/jamarglex/manijero/cuaderno/FileCuadernoStorage.kt` — create; atomic file store and `cuadernoStorePath`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — add an optional `cuadernoRepository` parameter and route permanent deletion through the orchestrator.
- `androidApp/src/main/kotlin/com/jamarglex/manijero/MainActivity.kt`, `desktopApp/src/main/kotlin/com/jamarglex/manijero/main.kt` — construct and pass the repository.
- `androidApp/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml` — exclude `manijero_cuaderno.xml`.
- `shared/src/commonTest/.../cuaderno/`, `shared/src/androidHostTest/.../cuaderno/`, `shared/src/jvmTest/.../cuaderno/` — tests named in the appendix; extend `AndroidBackupExclusionGuardTest`.
- `docs/constraints/cuaderno.md`, `CONSTRAINTS.md`, `ARCHITECTURE.md`, `CONTEXT.md`, `docs/risks-and-open-questions.md` — see below.

## Visual design impact

UI involved: no. No new composable, screen, navigation, or copy is added; `App` only routes the existing permanent-deletion confirmation through the new orchestrator. Later features own the display rules already fixed here: `Sin datos` for absent sides or a pending prueba, one decimal for litres, and rentabilidad always labelled as an estimate. `DESIGN.md` requires each owning feature to implement its own validation, formatting, and totals.

## Durable documentation impact (required)

- `ARCHITECTURE.md`: update — record the separate `cuaderno-store-v1` aggregate, its adapters, copies, and no-network/no-OS-backup boundary in "Data and platform boundaries".
- `docs/constraints/cuaderno.md`: create + add the row to `CONSTRAINTS.md` — local storage, whole-unit rounding, derived totals, `Sin datos`, cascade, and logging rules.
- `AGENTS.md`: not needed — no workflow, startup, or repo-wide rule change.
- `CONTEXT.md`: update the Gasto row to say a saved expense carries at least one of product lines or jornales.
- `docs/domain-model.md`: not needed — it already carries the reviewed cuaderno model, which this contract follows.
- `docs/owner-guide/`: not needed — no screen or owner command ships here.
- `docs/risks-and-open-questions.md`: update — the cross-store cascade window and the explicit-campaña-membership rule the later features must respect.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --console=plain :shared:jvmTest --tests 'Cuaderno*' --tests 'PermanentLandDeletion*' --tests 'AndroidBackupExclusionGuardTest'
./gradlew --console=plain :shared:testAndroidHostTest --tests 'AndroidCuadernoStorageTest'
```
<!-- verify:end -->

## Appendix

See [`docs/archive/specs/cuaderno_local_store.appendix.md`](../archive/specs/cuaderno_local_store.appendix.md) on 2026-11-29 to keep this contract short.
