# Constraints: Cuaderno and local storage

Durable MUST/MUST NOT rules for the local cuaderno aggregate, its stored units and derived figures, and its part in permanent land deletion. Part of the index in [`CONSTRAINTS.md`](../../CONSTRAINTS.md); paths in backticks are relative to the repository root.

## Cuaderno units and rounding

- **MUST**: every stored money, weight, quantity, and percentage value MUST be parsed from exact decimal text (comma or dot) into a scaled `Long` and rounded half away from zero once, at that field's stored precision, before it is saved. Money MUST stay in whole céntimos, weight in gramos, quantities and person-days in thousandths, unit prices in céntimos, and the prueba in tenths of a percent; no `Double` may enter these paths. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md) fixed the stored units so totals never drift.
- **MUST NOT**: a stored field may be defaulted, inferred, or estimated. A blank optional value stays `null`; a blank required value is refused with no write. A gasto MUST carry at least one of a direct amount, a product line, or the jornales block. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md).

## Cuaderno derived totals

- **MUST**: every total, product-line céntimos, jornales céntimos, litres, and rentabilidad MUST be recomputed on read from the stored values, never stored. Each component rounds to whole céntimos before summing; land totals exclude general gastos and campaña totals include them. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md).
- **MUST**: an absent side MUST read as `null`, never `0`; the owning screen renders `Sin datos`. Rentabilidad exists only when both gastos and ingresos exist and MUST be labelled as an estimate. A pending prueba leaves litres `null` with no estimate. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md).
- **MUST**: the all-lands breakdown MUST list every active land, every removed land with records, `Otros terrenos` for an unknown land id and the general-gastos row, and its rows plus general gastos MUST equal `campaignTotals`; a general gasto (`landId` null) MUST belong to no land and MUST count only in the all-lands totals. Reason: [`all_lands_summary`](../specs/all_lands_summary.md).
- **MUST**: per-category chart rows MUST be derived on read and MUST add up to the figures of the same screen (a land's `Resumen`: no general gastos; the all-lands detail: with them); an absent side or category MUST NOT appear as a `0 €` row. Reason: [`cuaderno_category_charts`](../specs/cuaderno_category_charts.md).
- **MUST**: the campaña comparison MUST be derived on read from the previous-label campaña (`firstYear - 1`) with the screen's own scope filters and, for `Hasta la misma fecha`, the one-year-back cut-off; it MUST NOT be stored and MUST be omitted entirely when that campaña has no gasto or ingreso in scope. Reason: [`cuaderno_campaign_comparison`](../specs/cuaderno_campaign_comparison.md).
- **MUST**: a pending prueba MUST stay completable from the list card and from the record form, and MUST never render as `0`, as an estimated litre figure, or as a partial total that does not say how many pruebas are missing; money received MUST be entered as separate dated ingresos and MUST NOT be derived from entregas or from the litre figure. Reason: [`land_entregas_income`](../specs/land_entregas_income.md) keeps an absent cooperative prueba visible instead of inventing a yield.

## Cuaderno deletion cascade

- **MUST**: permanent land deletion MUST confirm the id is in the removed list, purge the cuaderno first, abort on `StorageFailed` without touching the land, then call `LandRepository.permanentlyDelete` and return its result unchanged. `Done` and `Pending` both proceed; a pending purge hides the records from every read until a later `purgeLand` retries. Ordinary removal and restore MUST NOT touch cuaderno records. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md) accepted the two stores have no shared transaction and fixed this order.
- **MUST**: before a permanent land deletion is confirmed, the screen MUST state the gastos, entregas and ingresos that go with the land across every campaña, or that there are none, or that they could not be read; it MUST read the counts once on opening and write nothing. Reason: [`all_lands_summary`](../specs/all_lands_summary.md).

## Cuaderno portable backup

- **MUST**: the whole cuaderno MUST travel in the same `manijero-land-backup` file as the lands (`version: 2`, a `cuaderno` section plus its own `cuadernoChecksum`), validated whole before any repository call; the file MUST NOT carry chat history, request logs, device identifiers, or service data, and no derived total is stored. Reason: [`cuaderno_backup`](../specs/cuaderno_backup.md).
- **MUST NOT**: a `version: 1` file (or any file without a `cuaderno` section) MUST leave the cuaderno and its purge marker completely untouched; the preview says the file carries lands only. Reason: [`cuaderno_backup`](../specs/cuaderno_backup.md).
- **MUST**: a confirmed restore MUST replace the cuaderno whole (no merge) through `CuadernoRepository.replaceAll` after the land write, keep one same-device pre-restore copy, and narrow the purge marker to the ids the file mentions nowhere before the primary write, following decision 2 of the [appendix](../specs/cuaderno_backup.appendix.md). An id the file does not mention MUST stay hidden from any later automatic-copy recovery. Reason: [`cuaderno_backup`](../specs/cuaderno_backup.md).
- **MUST NOT**: no screen or code may claim the land and cuaderno writes are one transaction. A cuaderno refusal after a successful land write MUST say the lands are the file's and the cuaderno is still the device's, and keep the preview so the same file completes the restore. Reason: [`cuaderno_backup`](../specs/cuaderno_backup.md).

## Campaña dates and creation

- **MUST**: a campaña's dates MUST be adjustable only in `Ajustes`, and a campaña MAY be created only by a record saved into its range or by the explicit `Guardar` of `Añadir una campaña` in `Ajustes → Campañas`. Opening, reading, retrying, changing a field, cancelling, or the device day changing MUST NOT create a campaña or write anything; the label is fixed once the campaña is created. Reason: [`cuaderno_campaign`](../specs/cuaderno_campaign.md) keeps an empty store empty, and [`cuaderno_add_campaign`](../specs/cuaderno_add_campaign.md) adds the explicit save by the 2026-12-02 owner decision.
- **MUST NOT**: a date change MUST NOT move, re-date, hide, or delete a record. Records dated outside the stored range MUST be counted and shown in `Ajustes`, never corrected automatically.
- **MUST**: a range whose end is not after its start, or that overlaps another campaña, MUST be refused with its plain message, the typed values kept, and no write. Adjacent ranges are allowed.
- **MUST NOT**: commonMain MUST NOT read a clock. Every date-dependent campaña rule takes `today` as a parameter, supplied by the host `CuadernoClock`. Reason: [`cuaderno_campaign`](../specs/cuaderno_campaign.md).

## Cuaderno screens

- **MUST**: every gasto, ingreso and entrega list MUST show the newest date first and, on the same date, the most recently entered first (the reverse of stored order: creating appends, editing keeps the slot); no creation timestamp is added. Reason: [`cuaderno_screens_tidy`](../specs/cuaderno_screens_tidy.md).
- **MUST**: a record MUST read as saved only after the repository returns `Done` and the store has been reread; a refused or thrown write MUST keep every typed value, show its fixed plain-Spanish message, and show no success notice. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST**: `Cambiar` MUST keep the same record id and update in place, and `Quitar` MUST have no undo and be written only after the in-row confirmation. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST NOT**: a category MUST NOT be created on opening, reading, or a refused save. It is written only with an otherwise valid record's save, and it is never deleted; a rename keeps every record pointing at its id. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST**: the viewed campaña MUST stay screen state and MUST NOT be written to the store; the selector only reports the choice. Reason: [`cuaderno_campaign`](../specs/cuaderno_campaign.md) and [`land_expenses`](../specs/land_expenses.md).
- **MUST NOT**: an absent total MUST NOT render as `0` or `0 €`; an empty record list shows its empty sentence and no total card, and a field with no value reads `Sin datos`. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST**: a value the store would refuse MUST be refused before the write, with that field marked and a sentence naming its limit or the change to make; a screen MUST NOT say `Revisa los datos marcados.` when no field is marked. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST**: a campaña or category a save has already created MUST become that screen's own selection, so a retry writes only the record. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST**: a store that could not be read MUST show only the read failure and its retry, never the "nothing yet" copy of a list it did not read. Reason: [`land_expenses`](../specs/land_expenses.md).
- **MUST**: a rentabilidad figure MUST be shown only beside both totals it subtracts and MUST be labelled an estimate; an absent side MUST read `Sin datos` with the sentence naming what is missing, general gastos MUST stay out, and a land `Resumen` MUST NOT show any litres figure. Reason: [`land_profitability`](../specs/land_profitability.md).

## Cuaderno logging and locality

- **MUST**: the cuaderno MUST stay on this device: no network call, account, telemetry, or operating-system backup destination. Amounts, product names, descriptions, land names, or the raw store MUST NOT reach logs, exceptions, or any request. Android keeps `manijero_cuaderno.xml` (aggregate, copies, and purge marker) out of cloud backup and device transfer; a new location holding cuaderno data MUST extend that exclusion in the same change. Reason: [`cuaderno_local_store`](../specs/cuaderno_local_store.md) and the privacy notice.
