# Validation: `all_lands_summary`

**Verdict: revise** — 2026-11-29, independent validation of `ab54911` (base `262929b`). No product
code changed; every probe was applied, run and reverted.
[Contract](../specs/all_lands_summary.md) · [appendix](../specs/all_lands_summary.appendix.md)

## Required repairs

**F1 (medium) — two pinned rendering rules are asserted nowhere; both mutations survive.** Changing
the card guard to `if (state.isEmpty)` + `campaignLabel.orEmpty()` (a store with no campaña invents
`Todavía no hay apuntes en la campaña .`) leaves all 492 focused tests green, and no test renders a
breakdown whose only records are general gastos (previews alone cover it). Both are scenario-2 text.
Change: one `jvmTest` for the no-campaña card (three `Sin datos`, `Todavía no hay campañas.`, no
`all_lands_empty` line, the button still opens) and one `CuadernoTotalsTest` case with general gastos
only (`rows + general = campaignTotals`, every active row empty, general row last).

**F2 (medium) — scenario 5 is unpinned through `App`.** Forcing `readAllLands`/`controller.open(...,
selected = null)` and deleting the detail's `gastosController.onAction(SelectCampaign(...))` each
leave all 492 focused tests passing; only the controller callback is tested. Change: one
`AllLandsScreenInteractionTest` journey with two campañas — pick `2025/2026` on the card, open the
detail (`Campaña 2025/2026` + its figures), choose `2026/2027`, go back (card reads `2026/2027`),
open a land's `Resumen` (reads `2026/2027`), assert the general rows followed and no store write.

**F3 (low) — `docs/screenshot-regression.md` overstates the 360 dp 2× capture.** It says both new
captures show `Por terreno` and the rows; in `all_lands_detail_large_text` the breakdown is below the
fold. Reword so only the 900×1000 pair carries the rows, with the general section below the fold of both.

**F4 (nit) — the general section ignores `GastosApiState.UNREADABLE`.** If its own read fails while
the detail's succeeded it prints `Todavía no hay gastos generales en la campaña …`, a claim it did not
read; render the shared `gastos_read_failed` + `Reintentar` there instead.

## Independently confirmed

- Invariant recomputed by a throwaway test over six states (land with records, land with none, removed
  land with records, orphan id, general only, nothing): rows plus general equal `campaignTotals`,
  `null` sides stay `null`, each land/removed/orphan row equals `landTotals`, order LAND → REMOVED →
  UNKNOWN → GENERAL, a removed land with no record adds no row. Four mutations each fail the suite
  (dropped removed rows, general gastos in `landTotals`, in `landRecordCounts`, `0 €` for `Sin datos`).
- The warning count equals what the purge removes (2 campañas: 2/2/1; `purgeLand` clears that land and
  keeps the other land's and general records). A general gasto saves with `landId = null`, edits keep
  its id and null, deletes, never enters a land total or list, and grows only the all-lands gastos.
- Goldens: the 18 changed pairs are identical above the card and below it at a pure +380 px shift
  (recovery +380; 360 dp +428 Android / +456 Desktop) except the fixed FAB band and ~93 antialiased
  empty-illustration pixels; the two 360 dp recovery pairs leave no below-region in view. The 4 new
  captures are honest; disk 58 Desktop + 50 Android = 108 matches the three docs.
- Accessibility and copy: heading not clickable, three figures one merged node, 48 dp open button,
  `Terreno quitado`/`Otros terrenos`/`Sin apuntes en esta campaña.`, `1 gasto, 12 entregas y 2
  ingresos`, `2 gastos, 0 entregas y 0 ingresos`. A 360 dp 1.4×/1.5×/2× throwaway render stays
  readable and scrollable; grouped money splits inside the number at 1.5×/2×, the documented limit.
  Scope: store, codec, `formatCents`, `CuadernoRepository` and `CuadernoScaffold` untouched; no chat,
  backup, Billing or permission change.

## Checks rerun (this session)

- `--feature all_lands_summary` passed (the four published lines are accurate); focused
  `:shared:jvmTest --rerun` 59 suites / 492 tests / 0 failures; both host compiles passed.
- `:shared:verifyScreenshots` passed (108 captures); `init.sh --fast` 10/10 (backend 3526 passed /
  137 skipped, harness 23, MRR 0.857); `init.sh --verify` passed (fast, quality gate, full tier).
- Scratch invariant/purge/general probes: 3 tests passed, file removed; mutations reverted.

## Open handoff and limits

- Keep the feature `passing` until F1–F2 are repaired. The spec's manual check (card, breakdown and
  deletion warning with a screen reader at 2×, and an app with no campaña) has not been run.
- Host-rendered evidence only: no device, TalkBack, keyboard, touch or 1.4×/1.5× golden; those rest on
  throwaway renders. At 360 dp the FAB covers card text, as it already covered other content.
- The scratch probes are not committed, so F1's second case stays unpinned until the repair lands.

**Security:** no new input, network, logging, permission or persistence path; reads are local,
failures collapse into shared copy, no land or personal data is logged. No finding.
