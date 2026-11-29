# land_entregas_income — appendix

## Repository research

### Files inspected

- `docs/specs/cuaderno_local_store.md`, `docs/specs/cuaderno_campaign.md` — the store, `litresTenths`, `landTotals`, the selector, and the campaña creation rule.
- `shared/.../cuaderno/CuadernoModel.kt` — `Entrega` (`weightGrams`, `rendimientoTenths?`, `origin`, derived `litresTenths`), `Ingreso`, `MAX_RENDIMIENTO_TENTHS`.
- `shared/.../cuaderno/CuadernoDrafts.kt` — `EntregaDraft` (blank `rendimiento` → `null`), `IngresoDraft`, and what each refuses.
- `shared/.../cuaderno/CuadernoRepository.kt` — `createEntrega`/`updateEntrega`/`deleteEntrega` and the ingreso trio, `Done`/`Missing`/`StorageFailed`, referential checks that throw.
- `shared/.../cuaderno/CuadernoTotals.kt` — `landTotals(...).ingresosCents` is `null` when there is none.
- `shared/.../cuaderno/CuadernoNumbers.kt`, `CampaignDates.kt` — decimal parsing, `parseCampaignDate`, `CampaignDateProblem`.
- `shared/.../cuaderno/CuadernoCampaigns.kt`, `CampaignsController.kt` — selector choices, `campaignFit`, guarded read/write pattern.
- `shared/.../cuaderno/ui/CampaignSelector.kt`, `CampaignsScreen.kt` — selector parameters, `DateFieldsRow`, save/cancel layout, callouts.
- `shared/.../lands/LandListScreen.kt` — `LandRow` structure and previews, where the cuaderno block mounts.
- `shared/.../App.kt`, `AppNavigation.kt` — destination, title, section and back mappings; `remember`-scoped controllers.
- `DESIGN.md` "Shared component layer", "Layout and interaction", "MVP surface intent", "Accessibility and validation".
- `.agents/skills/android-compose-components/SKILL.md` — parameters, previews, string resources, visibility.
- `docs/constraints/cuaderno.md` — derived totals, `Sin datos`, locality.
- `shared/src/commonTest/.../cuaderno/CuadernoTestFixtures.kt` — `MemoryCuadernoStorage`, `testCuadernoRepository`, `entregaDraft`, `ingresoDraft`.
- `docs/screenshot-regression.md` — golden counts and the record/verify commands.

### Existing patterns to follow

- Pure state + one controller per screen (`Gastos*` from `land_expenses`, `CampaignsController` before it): guarded `snapshot()`, payload-free notices, no logging.
- Field-level refusal messages computed before the repository call, because the repository throws rather than reporting the field.
- Detail routes: up arrow, route title as the one heading, no tab bar, one primary action.
- Empty and unreadable states are callouts; absent values are omitted, never `0`.
- Compose interaction tests in `jvmTest`, goldens in `jvmTest`/`androidHostTest`.

### Current gaps

- No litre, kilogram, or percentage formatter: `CuadernoFormat.kt` is created by `land_expenses` (or here if this ships first).
- No list/form scaffold or land-entry block exists until `land_expenses` creates it; the parameter lists published there are the contract that makes either order compile.
- No screenshot, preview, or test covers an entrega, a pending prueba, or a money list.
- No app surface shows the pending-prueba count anywhere today.

## Decisions taken while planning

1. **The litres total is the sum of the known pruebas, and the line says what is missing.** Refusing a total until every prueba arrives would hide useful information; showing a bare partial sum would read as a total. Risk: the line is longer and must never drop the `Falta 1 prueba` / `Faltan %1$s pruebas` clause.
2. **Kilos first, litres second.** The person always has the kilos and may never get a prueba; the first number the list states is the one they can always check.
3. **Clearing a stored prueba returns the entrega to pending.** A cooperative figure entered wrongly must be correctable; the alternative (refusing a blank) traps the error. Risk: a person can lose a figure they had, so the form keeps the stored value until the field is emptied and saved.
4. **No preselected origin.** A silent default would write `Vuelo` onto a suelo load; the form asks and refuses with `Elige si es del vuelo o del suelo.`
5. **The oldest pending entrega is the header action's target.** It is deterministic (`date`, then stored order), testable, and never picks a random record.
6. **Money is a flat list with no link to entregas.** Any per-delivery price or cooperative settlement is out of scope; `ingresos_note` states the rule on screen.
7. **Lists are read-only campaña surfaces.** They pass no `includeNew`; only a form can create a campaña, so a browsed campaña can never be created empty.
8. **`Resumen` stays out.** `land_profitability` appends `CuadernoEntry.RESUMEN`; neither sibling depends on it.

## Implementation plan

1. If `CuadernoFormat.kt`, `CuadernoScaffold.kt`, `DateFieldsRow.kt` or `LandCuadernoButtons.kt` do not exist, create them with only this feature's entries (`ENTREGAS`, `INGRESOS`) and the shared formats; otherwise append the two entries and their title resources.
2. Add `CuadernoFormat.formatKilos`/`formatLitres`/`formatPercent` coverage here if this feature ships first (`CuadernoFormatTest`), otherwise rely on the sibling's test.
3. Add `EntregasState.kt`: list state (kg total, tenths of known pruebas, pending count, oldest pending id), form state (origin, kilos, prueba, field problems, `litresTenths`), delete confirmation; test with `EntregasStateTest`.
4. Add `EntregasController.kt`: `open(landId)`, `selectCampaign`, `startAdd`, `startEdit(id)`, `startOldestPending`, `save`, `askDelete`, `confirmDelete`, `cancelDelete`; test with `EntregasControllerTest` over `MemoryCuadernoStorage`.
5. Add `IngresosState.kt`/`IngresosController.kt` with the same shape and no entrega read; test with `IngresosStateTest`/`IngresosControllerTest`.
6. Add `EntregasScreen.kt`: header (kilos, count, litres with its missing clause, one `Completar la prueba` for the oldest pending), rows (`Prueba pendiente`, `Poner la prueba`, `Cambiar`, `Quitar`, delete callout), form (selector, date, origin choice cards, kilos, prueba, litres line, notices).
7. Add `IngresosScreen.kt`: header total and count, `ingresos_note`, rows, form (selector, date, amount), delete callout.
8. Wire `LandListScreen` (`onOpenEntregas`, `onOpenIngresos`, previews) and `App.kt`/`AppNavigation.kt` (six routes); extend `AppNavigationTest`.
9. Add the copy of the contract's table; keep `strings.xml` changes to those keys.
10. Add `EntregasScreenInteractionTest` (pending completion, origin refusal, delete confirm/cancel) and the two screenshot classes; record goldens, then verify.
11. Update the durable docs listed in the contract and the golden counts.

## Verification plan

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*'` — new entrega/ingreso suites plus the existing cuaderno suites.
- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — land-card entries and the six route/back mappings.
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both hosts compile.
- `./gradlew :shared:verifyDesktopScreenshots --tests '…LandListScreenshotsTest' --tests '…EntregasScreenshotsTest'` and `…:shared:verifyAndroidScreenshots --tests '…LandListAndroidScreenshotsTest' --tests '…EntregasAndroidScreenshotsTest'` — two new captures per host (entrega list with one pending at 900×1000 dp, money form or entrega form at 360 dp with 2× text) and the land-list goldens re-recorded once for the new entries; no other golden changed.
- Manual: 360×800 dp at 2× text — the kilos card and its `Completar la prueba` wrap, the two choice cards and the form buttons stack without clipping; keyboard-only Desktop pass over the origin choices and the delete callout.
- E2E: none to add. The journey is local UI over an on-device store with no service call and there is no device E2E harness for local cuaderno screens; Compose interaction tests plus host goldens cover it.

## Evidence to capture

- `EntregasStateTest`, `EntregasControllerTest`, `IngresosStateTest`, `IngresosControllerTest` results, with the pending-prueba and partial-litres cases named.
- `EntregasScreenInteractionTest` and `AppNavigationTest` results.
- The two new golden names per host and confirmation that no other golden changed.
- One manual line each for the 2× text compact pass and the keyboard pass.

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

2026-11-29 — implementer self-verification on `feature/cuaderno-campana`.

- `./scripts/init.sh --feature land_entregas_income` (the published 4-command block) — passed: JVM suites (47 tests across the four new state/controller suites, `EntregasScreenInteractionTest` 11, `AppNavigationTest` 28, `CuadernoFormatTest` 6, `LandCuadernoButtonsTest` 5), both Kotlin compiles, and `verifyDesktopScreenshots`/`verifyAndroidScreenshots` for the land-list and entregas fixtures.
- `./scripts/init.sh --fast` — all 10 offline checks passed; backend 3526 passed, 137 skipped; harness 23 passed; retrieval MRR 0.857.
- `./scripts/init.sh --verify` — fast tier green again, quality gate passed, full tier (`:shared:testAndroidHostTest :androidApp:assembleDebug :desktopApp:build`) passed.
- Goldens: Desktop 54 (52 + `entregas_list_light`, `entregas_form_large_text`), Android 46 (44 + the same two). The 900×1000 land-list captures changed only because the card gains `Aceituna entregada` and `Dinero recibido`; phone-height captures stay unchanged.
- Manual screen check (`EntregasScreenInteractionTest` plus the desktop previews): a pending prueba reads `Prueba pendiente`/`Sin datos`, is completed from its own row in the real app, and from both card and form in the screen harness, the litres total names the missing pruebas, `Dinero recibido` states it is not calculated and does not move when an entrega changes, deleting keeps no undo, and a refused field is marked before any write.
- Durable docs updated: `DESIGN.md` Cuaderno bullet, the pending-prueba/money MUST in `docs/constraints/cuaderno.md`, the ingreso line in `docs/domain-model.md`, the litre risk row, and the golden counts.

2026-11-29 — repair after validator `revise`.

- The rows above over-claimed the card completion path: `EntregasScreenInteractionTest` drove the harness, where the form opens on state alone; the real `App` route only handled `StartAdd`/`StartEdit`, so the card's `Completar la prueba` did not open the form. Fixed in `App.kt` (`StartOldestPending` → `EditEntrega`), pinned by `theCardActionOpensThePendingEntregaFormFromTheRealApp` (seeded pending entrega, card action, prueba field), which fails when the fix is reverted.
- Added `theTotalNamesTwoMissingPruebasAndThenOne` (`Faltan 2 pruebas`, then `Falta 1 prueba`, clause-free text absent), `aLandWithDeliveriesAndNoMoneyReadsSinDatosAndNeverADerivedFigure` (delivery with no ingreso: `ingresosCents` null/`Sin datos`, no `€` text), and `aRefusedDeleteNamesTheFailureInsideTheConfirmation` (shared delete callout renders `No se ha podido quitar. Inténtalo otra vez.`). `DESIGN.md` litres example now matches `formatLitres` (`260,0 l`).
- `./scripts/init.sh --feature land_entregas_income` — passed (442 JVM tests across the focused filters, both compiles, both screenshot verify tasks; no golden changed).
- `./scripts/init.sh --fast` — all 10 offline checks passed; backend 3526 passed, 137 skipped; harness 23 passed.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (`Resumen`, per-delivery price, derived money absent).
- [ ] A pending prueba never renders as 0 or an estimate, and is completable from the list in one tap.
- [ ] The shared `CuadernoEntry`/scaffold parameter names match [`land_expenses`](land_expenses.md) so either order compiles.
- [ ] Acceptance scenarios pass, with evidence; refusals keep values and write nothing.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature land_entregas_income`.
- [ ] Durable documentation impact followed; nothing restated across files; `feature_list.json`/`PROGRESS.md` updated correctly.
