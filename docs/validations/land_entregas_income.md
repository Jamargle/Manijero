# Validation: `land_entregas_income`

**Verdict: accept** — 2026-11-29, second independent validation, after repair `52db7a8` (first pass
validated `23a7db2`, base `f98cea5`). All five findings of the first pass are closed by tests that
fail when the fix or the rule is reverted. No product code changed by this validation.
[Contract](../specs/land_entregas_income.md) · [appendix](../specs/land_entregas_income.appendix.md)
`Feature evidence`.

## Findings closed (each proven by a forced run)

- **F1 (was high) — fixed and pinned at the real `App`.** `App.kt` routes
  `EntregasAction.StartOldestPending` to `AppDestination.EditEntrega` behind the same
  `formState != null` guard as `StartEdit`. With that branch deleted,
  `theCardActionOpensThePendingEntregaFormFromTheRealApp` (real `App`, seeded pending entrega, card →
  `Completar la prueba`) fails at `Cambiar la entrega` (`EntregasScreenInteractionTest.kt:282`);
  restored → passes. Scenario 4 holds in the app now.
- **F2 (was medium) — both wording branches pinned.** Replacing the `pendingPruebas == 1` branch
  with the clause-free `entregas_litres_total` fails on `De aceite: 315,0 l. Falta 1 prueba.`;
  replacing the `else` branch fails on `De aceite: 215,0 l. Faltan 2 pruebas.`
  (`theTotalNamesTwoMissingPruebasAndThenOne`, 2 pending → 1 pending; 500 kg @20 % = 100,0 l,
  215,0 + 100,0 = 315,0 l).
- **F3 (was medium) — money never derived, at state, totals and render.** `landTotals` mutated to
  fall back to the land's entrega litres fails
  `aLandWithDeliveriesAndNoMoneyReadsSinDatosAndNeverADerivedFigure` (`expected null, but was
  215000`). Render guard live: forcing the total card to render a figure for the empty list fails
  the `€` count assertion (`Dinero recibido: 2 150,00 €` found).
- **F4 (was low) — refused delete inside the shared confirmation.**
  `aRefusedDeleteNamesTheFailureInsideTheConfirmation` drives `refusePrimaryWrite` and asserts the
  message, the still-open `¿Quitar esta entrega?`, the intact row and record; `failed = false` in
  `EntregasScreen` fails it. The callout is the shared `CuadernoDeleteConfirmation`, so ingresos
  gets it from the same component.
- **F5 (was low, docs) — corrected.** `DESIGN.md` reads `De aceite: 260,0 l.`, matching
  `formatLitres`; the appendix `Manual screen check` no longer claims the real-app card path, and the
  repair entry records the gap and its pinning test.

## Re-verified (unchanged by the repair)

- Litres formula, `null` prueba → `Prueba pendiente`/`Sin datos`, no clause-free partial total,
  money entered separately, refusals before any write, `Sin datos` never `0 €`.
- Scope: `52db7a8` touches only `App.kt`, one JVM test file, `DESIGN.md` and the appendix; no store,
  codec, model, repository, totals signature, `strings.xml` or Gradle change.
- Goldens on disk: 54 Desktop / 46 Android PNGs, matching `docs/screenshot-regression.md`,
  `docs/progress/known-limitations.md` and `PROGRESS.md`; the repair changed no golden.
- Appendix evidence matches the runs (`442` focused JVM tests, `--fast` numbers, no golden change).

## Checks rerun (this session)

- `./scripts/init.sh --feature land_entregas_income` — passed; published block accurate.
- Focused host selection `--rerun-tasks` — 54 suites, 442 tests, 0 failures
  (`EntregasScreenInteractionTest` 15, +4).
- `./scripts/init.sh --fast` — all 10 offline checks passed (backend 3526/137 skipped, harness 23,
  MRR 0.857).
- `./scripts/init.sh --verify` — fast, quality gate (MRR 0.8571) and full tier passed.
- `./gradlew :shared:verifyScreenshots --rerun-tasks` — 54 Desktop + 46 Android, 0 failures.
- Probes applied, run, reverted (`git status` clean): removed App branch, many-clause → total,
  one-clause → total, entrega-derived money, delete failure not rendered, derived figure injected at
  the total card — all caught.

## Limits

- Host-rendered Compose only (Desktop JVM, Robolectric): no device, screen reader, or 1.4×/1.5×
  evidence; goldens are 1× desktop plus one 2×/360 dp form.
- `N entregas` is pinned only by the two list goldens, not by a text assertion.
- With no ingresos the total card is absent, so `Sin datos` is asserted at state/totals
  (`ingresosCents == null`) and the screen is asserted to show no `€` figure.

## Security

No new input surface, network call, log or crash text with land/personal data, clock or persistence
change; the repair adds one route branch and its tests. No security finding.
