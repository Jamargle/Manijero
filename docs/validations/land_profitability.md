# Validation: `land_profitability`

**Verdict: accept** — 2026-11-29, independent re-validation of the repair `262929b` (base
`0b49f21`), superseding this record's earlier `revise`. No product code changed by this validation;
every probe was applied, run and reverted.
[Contract](../specs/land_profitability.md) · [appendix](../specs/land_profitability.appendix.md)

## Repairs verified

- **F1 (was medium)** — scenario 5 is pinned at the real `App`:
  `ResumenScreenInteractionTest.theChosenCampaignTravelsFromOneLandsResumenToAnother` chooses
  `2025/2026` in `El Llano` (100/600/500 €), goes back, and reads `2025/2026` plus 250/300/50 € on
  `La Loma`. Forced runs: `controller.open(land.id, land.name, null)` and `onCampaignChosen = { }`
  each fail exactly that test at the `2025/2026` assertion; the other 9 Resumen tests pass both times.
- **F3 (was low)** — recorded in `docs/progress/known-limitations.md`: at 2× a grouped amount wraps
  inside the number (Desktop splits `Ingresos: 1` / `450,00 €`), the `€` can orphan at 1.4×/1.5×,
  because `formatCents` groups with a plain space; `ManijeroScreen` scrolls and both figures are
  complete in the committed 2× captures, so nothing is clipped. Residual nit (non-blocking): the
  Android 2× capture already orphans the `€` while the line names 1.4×/1.5× for it; no false claim,
  since 2× wrapping is stated generally and `docs/screenshot-regression.md` names that case.
- **F4 (was low)** — first line `Aquí ves lo que has gastado y lo que has ingresado en El Llano.`, in
  the same `bodyLarge`/`onSurfaceVariant` slot before `CampaignSelector` as the record screens' intros;
  plain, natural Spanish. It renders only in the `READY` branch, so the failure state names no land.
- **F5 (was nit)** — with no stored campaña `campaignLabel` is `null` and the callout reads
  `Todavía no hay apuntes de este terreno.`; the selector's pre-existing hint (`La campaña 2026/2027
  se creará al guardar…`) is future-framed, so no contradiction. Forcing `if (false)` on the guard
  fails `with_no_stored_campaign_there_is_no_label_to_name` and
  `withNoStoredCampaignTheEmptySentenceNamesNone`.

## Re-checked

- Scope: only the intro, the nullable label and their copy changed; figures, the `Sin datos` rules,
  the merged `Gastos` → `Ingresos` → `Rentabilidad estimada` node, the store, `formatCents` and the
  record screens are untouched (`git diff 0b49f21..262929b`).
- Goldens: only the 4 `resumen_*` PNGs changed; no land-list capture moved. Against `0b49f21`, both
  light captures differ only by the 13-row intro band (947/960 rows identical at a +40 px shift) and
  the 2× captures match below the shifted top, so the card wrapping is unchanged. Disk 56 Desktop +
  48 Android = 104, matching the three docs.
- Docs: `DESIGN.md`, `docs/screenshot-regression.md`, appendix evidence and copy table match the code.

## Checks rerun (this session)

- `:shared:jvmTest` focused selection `--rerun-tasks` — 56 suites, 465 tests, 0 failures.
- `:shared:testAndroidHostTest --rerun-tasks` — 66 suites, 611 tests, 0 failures.
- `./scripts/init.sh --feature land_profitability` — passed; the 4 published lines are accurate.
- `./scripts/init.sh --fast` — 10/10 (backend 3526 passed / 137 skipped, harness 23, MRR 0.857).
- `:shared:verifyScreenshots --rerun-tasks` — 104 captures (56 + 48), 0 failed.
- Probes applied, run, reverted: `null` viewedCampaign, no-op `onCampaignChosen`, label guard.

## Open handoff (orchestrator)

`feature_list.json:151` still says `not_started`, so `./scripts/select-feature.sh --next` answers
`NEXT_ROLE=implementer` for a finished feature. Set `accepted` with this verdict before any selection
run (this validator is barred from editing the file).

## Limits

- Host-rendered only: no device, TalkBack, keyboard or touch evidence; the 1.4×/1.5× wording rests on
  throwaway renders. The callout's `Reintentar` measures 40 dp, like the accepted read failures.
- `onAllNodesWithText("0 €")` matches a whole node and can never fire; the exact-line assertions
  carry scenario 3.

## Security

No new input, network, logging or persistence path; failures stay collapsed into the shared
read-failure copy and no land or personal data enters a message. No finding.
