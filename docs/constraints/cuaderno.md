# Constraints: Cuaderno and local storage

Durable MUST/MUST NOT rules for the local cuaderno aggregate, its stored units and derived figures, and its part in permanent land deletion. Part of the index in [`CONSTRAINTS.md`](../../CONSTRAINTS.md); paths in backticks are relative to the repository root.

## Cuaderno units and rounding

- **MUST**: every stored money, weight, quantity, and percentage value MUST be parsed from exact decimal text (comma or dot) into a scaled `Long` and rounded half away from zero once, at that field's stored precision, before it is saved. Money MUST stay in whole céntimos, weight in gramos, quantities and person-days in thousandths, unit prices in céntimos, and the prueba in tenths of a percent; no `Double` may enter these paths. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md) fixed the stored units so totals never drift.
- **MUST NOT**: a stored field may be defaulted, inferred, or estimated. A blank optional value stays `null`; a blank required value is refused with no write. A gasto MUST carry at least one of a direct amount, a product line, or the jornales block. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md).

## Cuaderno derived totals

- **MUST**: every total, product-line céntimos, jornales céntimos, litres, and rentabilidad MUST be recomputed on read from the stored values, never stored. Each component rounds to whole céntimos before summing; land totals exclude general gastos and campaña totals include them. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md).
- **MUST**: an absent side MUST read as `null`, never `0`; the owning screen renders `Sin datos`. Rentabilidad exists only when both gastos and ingresos exist and MUST be labelled as an estimate. A pending prueba leaves litres `null` with no estimate. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md).

## Cuaderno deletion cascade

- **MUST**: permanent land deletion MUST confirm the id is in the removed list, purge the cuaderno first, abort on `StorageFailed` without touching the land, then call `LandRepository.permanentlyDelete` and return its result unchanged. `Done` and `Pending` both proceed; a pending purge hides the records from every read until a later `purgeLand` retries. Ordinary removal and restore MUST NOT touch cuaderno records. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md) accepted the two stores have no shared transaction and fixed this order.

## Cuaderno logging and locality

- **MUST**: the cuaderno MUST stay on this device: no network call, account, telemetry, or operating-system backup destination. Amounts, product names, descriptions, land names, or the raw store MUST NOT reach logs, exceptions, or any request. Android keeps `manijero_cuaderno.xml` (aggregate, copies, and purge marker) out of cloud backup and device transfer; a new location holding cuaderno data MUST extend that exclusion in the same change. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md) and the privacy notice.
