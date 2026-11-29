# Validation: `all_lands_summary`

**Verdict: accept** — 2026-11-29. Round 1 on `ab54911` (base `262929b`) found F1–F4. The repair
`930a93b` + `ba64a27` closed F1, F2 and F4; `925525f` closes F3 and is docs-only. No product code
changed by the validator; every probe was applied, run and reverted.
[Contract](../specs/all_lands_summary.md) · [appendix](../specs/all_lands_summary.appendix.md)

## Findings and closure

- **F1 (medium, closed)** — the no-campaña card and a general-gastos-only breakdown were asserted
  nowhere. `930a93b` adds one `jvmTest` and one `CuadernoTotalsTest` case; both mutations fail.
- **F2 (medium, closed)** — scenario 5 was unpinned through `App`. `930a93b`/`ba64a27` add the
  two-campaña card → detail → land `Resumen` journey; all three mutations fail it.
- **F3 (low, closed by `925525f`)** — the screenshot doc overstated the 360 dp 2× capture. The doc
  now says the 900×1000 pair carries `Por terreno` with its note and rows; in the 360×800 2× pair the
  rows stay below the fold on both hosts, only the Android frame reaches the `Por terreno` heading and
  the first lines of its note; the general section is below the fold of both. Reopened both goldens:
  Desktop ends at the estimate sentence, Android shows `Por terreno` and three note lines at the
  bottom edge — the sentences match the PNGs. The appendix F3 line says the same.
- **F4 (nit, closed)** — the general section ignored its own `GastosApiState.UNREADABLE`; it now
  renders `campaigns_read_failed` + `Reintentar` (`GastosAction.Retry`), with a preview.

Round 1 also independently confirmed (still valid; product logic untouched by the repairs): the
breakdown invariant over six states, `landTotals`/`campaignTotals` agreement, the purge/count
agreement, general-gasto isolation, merged semantics with a 48 dp control, and store/format/
repository untouched. The 18 changed land-list pairs are the card's shift with the fixed FAB band.

## Mutation probes (`930a93b`, `ba64a27`; applied, run, reverted)

- **F1a** — card guard `if (state.isEmpty)` + `campaignLabel.orEmpty()`: the no-campaña test fails
  with the invented `Todavía no hay apuntes en la campaña .`. It pins the three `Sin datos`,
  `Todavía no hay campañas.`, no `Campaña …` label, no empty sentence, and the 48 dp button opening.
- **F1b** — `campaignBreakdown` dropping the general row fails with `[LAND, LAND]`; promoting it
  first fails with `[GENERAL, LAND, LAND]`. The test asserts `Σ row gastos = campaignTotals.gastos`,
  every active row empty, and the general row last.
- **F2** — (a) the detail's `onAction` not forwarding `SelectCampaign` to the general controller:
  fails at `2/4/2026 · Abonos`; (b) `readAllLands(selected = null)`: fails at `Campaña 2025/2026`;
  (c) card→detail open with `selected = null`: fails at `2025/2026`. The journey ends on the older
  campaña (card 150/600/450, `Resumen` 100/600/500, general row 50,00 €, `2/5/2025 · Abonos`), so the
  advised fallback cannot pass it, and it checks the unchanged snapshot.
- **F4** — deleting the `UNREADABLE` branch fails the retry test on the missing
  `No se ha podido abrir el cuaderno. Inténtalo otra vez.`; no empty campaña, total or add button can
  render there.

## Checks rerun (last behaviour run; still valid, no code changed since)

- Focused `:shared:jvmTest --rerun`: 59 suites, 496 tests, 0 failures (4 new tests).
- `:androidApp:compileDebugKotlin :desktopApp:compileKotlin`: both passed.
- `verifyDesktopScreenshots` + `verifyAndroidScreenshots`: 108/108 (58 Desktop / 50 Android), matching
  the three docs; none of the three repair commits touches a PNG, so every golden is unchanged.
- `./scripts/init.sh --feature all_lands_summary`: passed. `--fast`: 10/10. `--verify`: fast tier,
  quality gate and full tier (Android host tests, both builds) passed.
- `925525f` changes 2 files / 2 lines, both docs; no behaviour rerun was needed. `ab54911..HEAD`
  touches only the detail screen, two tests, the screenshot doc, the appendix and this record.

## Final assessment and limits

- Accept. Recommended status: `accepted` (the coordinator persists it in `feature_list.json`; this
  validator did not modify it).
- Host-rendered evidence only: no device, TalkBack, keyboard, touch or 1.4×/1.5× golden. The spec's
  manual screen-reader walkthrough at 2× (card, breakdown, deletion warning) has not been run.
- **Security:** no new input, network, logging, permission or persistence path; reads are local,
  failures collapse into shared copy, no land or personal data is logged. No finding.
