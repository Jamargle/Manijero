# Validation: `land_expenses`

**Verdict: revise** — 2026-11-29

Independent validation of commit `aff806f` ("feat(cuaderno): record a land's gastos by category,
products and jornales") on branch `feature/cuaderno-campana`, diffed against `2ae355c`, in the
`cuaderno-campana` worktree. Read the [contract](../specs/land_expenses.md), its
[appendix](../specs/land_expenses.appendix.md), `PROGRESS.md` current state, the changed sources, the
tests, `strings.xml`, `DESIGN.md`, `ARCHITECTURE.md`, `docs/constraints/cuaderno.md`,
`docs/domain-model.md`, `docs/risks-and-open-questions.md` and `docs/screenshot-regression.md`.
Everything was rerun; nothing below trusts the appendix. **No product code was modified**; the only
file written is this record. The feature is close, but two input paths let a correctly-typed form end
in a dead end with misleading copy, so it is not ready to accept as-is.

## What was checked

### Contract scenarios 1–8

1. **Land card opens the list, no tabs.** `LandListScreen` gains `onOpenGastos` and renders
   `LandCuadernoButtons` (a `FlowRow` of `CuadernoEntry.GASTOS`) only when the callback is present
   (`LandListScreen.kt`, `LandCuadernoButtons.kt`); `App.kt` wires `open(land.id, land.name)`.
   `LandCuadernoButtonsTest` (3) pins the label, the `Gastos de %s` description and the 48 dp target (the
   2×-text wrap is covered by the 360 dp renders below); `AppNavigationTest` (27) pins the three routes and back targets; no tab is added.
2. **Total first, newest first, campaña-scoped.** `GastosController.buildListState` filters
   `campaignId` **and** `landId` and `sortedByDescending { it.date }`
   (`GastosController.kt:335-344`); `totalCents` is `rows.takeIf { isNotEmpty }?.sumOf { it.gasto.totalCents }`
   (`:353`), so an empty campaña is `null`, never `0 €` (`GastosControllerTest` line 117). The pinned
   order and total are asserted in `GastosControllerTest.opening_reads_one_lands_viewed_campaign_newest_first_without_writing`.
3. **One gasto, three ways to have an amount.** Direct amount, product lines and jornales all build a
   `GastoDraft` with `amount` left unset when only parts exist (`GastosState.kt:300-323`). I ran a
   temporary end-to-end probe: two products plus jornales render `Importe total: 186,00 €`, store the
   same computed total, and the list recomputes `18 600`. The rounding reuses
   `(quantityMilli × price + 500) / 1 000` through `Gasto.totalCents` (`CuadernoModel.kt`), not a
   second formula — checked by reading and by a probe.
4. **Blank rows dropped, incomplete rows explained.** `ProductLineFormState.validation` returns
   `isBlank` for an all-blank row (`GastosState.kt:586-589`) and `toDraft` drops blanks
   (`:309`). A partly filled row sets `MISSING` problems and keeps every typed value. No amount, no
   complete product and no jornales set `missingAmount` → `gasto_missing_amount` (`:270-274`).
   `GastosStateTest` (11) and `GastosScreenInteractionTest` (7) pin these.
5. **Category create/rename, never delete.** A new category is written only with an otherwise valid
   save, before the gasto (`GastosController.kt:207-227`); a rename is its own write and never touches
   a gasto (`:259-301`); names are pre-checked case-insensitively against the store and
   `BUILT_IN_GASTO_CATEGORIES` (`GastosState.kt:128-137`). No delete path exists.
6. **Refused saves read in plain Spanish and never as saved.** Field problems are computed from typed
   text before any write (`GastosState.kt:253-294`); `Done` is the only result mapped to a "saved"
   notice (`GastosController.kt:238-254`); a thrown write becomes `storageFailed` → the fixed danger
   callout (`CuadernoScaffold.kt:133-137`); an unreadable store shows the read-failure callout with
   `Reintentar` (`:66-75`). See D1/D2 and observations for the exceptions.
7. **Every record changed/removed in any campaña.** `startEdit` re-reads the store, re-checks the
   record and keeps its id (`GastosController.kt:93-112`); `updateGasto` keeps the same id; a row moves
   by date. Delete is `ask → confirm`, writes only on `ConfirmDelete`, and a `Missing` result re-reads
   without an error (`:118-136`). A temporary probe confirmed cancel writes nothing and `Missing`
   re-reads; a mutation that wrote on cancel was caught by `GastosControllerTest`.
8. **Saving into a missing campaña.** Only a save creates a campaña, after the draft validates and
   `campaignFit == Fits`; the list passes no `includeNew`, the form passes the March draft
   (`GastosController.kt:168-206`, `GastosState.kt:325-343`). No campaña is created on open, read or a
   refused save (probe + `GastosControllerTest`).

### Scope, money correctness and data integrity

- **Scope respected.** The store (`Cuaderno*Model/Drafts/Numbers/Repository/Store/Totals`), the
  `campaigns_*` selector copy and the remove/delete cascades are untouched. No
  `backend/`, `contracts/`, `knowledge/`, Gradle, `PROGRESS.md`, `docs/progress/` or
  `feature_list.json` change (`git diff --name-only 2ae355c..aff806f`). Only `CuadernoEntry.GASTOS`
  exists; no `Resumen`, no general/no-land gasto, no `landId = null` row is ever surfaced (only the
  named land is filtered in). `feature_list.json` correctly stays `not_started` until the acceptance
  commit (repository convention; not a finding).
- **Never invent or lose money.** Displayed form total = stored `Gasto.totalCents` = list total in the
  probe; an empty campaña stays `null`; direct amount, products and jornales each round through the
  one formula. No write path mutates a neighbouring record (repository behavior unchanged).
- **Goldens.** Exactly two new captures per host (`gastos_list_light`, `gastos_form_large_text`) and
  the modified `land_list_*` goldens differ only from the inserted cuaderno block (x 90–809) — verified
  by pixel-diffing against the base and by opening the images; no bulk regeneration; Android
  `land_list_light` is byte-identical; counts in `docs/screenshot-regression.md` are 52 Desktop / 44
  Android, matching the new captures.
- **Accessibility/copy.** Temporary 360 dp renders at 1.4× (fields and buttons fit), 1.5× (actions
  stack full width) and 2× (land block wraps `Cuaderno de este\ntenreno`, `Gastos`, nothing clipped)
  all hold. The pinned copy table matches `strings.xml` verbatim for every `gastos_*`/`gasto_*` key.

### Commands rerun in this worktree

| Command | Result |
|---|---|
| `./scripts/init.sh --feature land_expenses` | exit 0, cached; every published static gate passed |
| `./gradlew --rerun-tasks :shared:jvmTest --tests '…cuaderno.*' --tests '…lands.*' --tests AppNavigationTest` | exit 0, **365 tests, 0 failures**; `GastosStateTest` 11, `GastosControllerTest` 15, `CuadernoFormatTest` 5, `GastosScreenInteractionTest` 7, `LandCuadernoButtonsTest` 3, `AppNavigationTest` 27 |
| `./scripts/init.sh --fast` | exit 0; 10/10 offline checks passed; backend 3526 passed, 137 skipped |
| `./scripts/init.sh --verify` | exit 0; quality gate passed; full tier (`:shared:testAndroidHostTest`, `:androidApp:assembleDebug`, `:desktopApp:build`) passed |
| `./gradlew :shared:verifyScreenshots` | exit 0; all Desktop and Android captures matched |
| `git status --short` | clean (temporary probes removed) |

Mutation probes (each applied, tested, then restored from `build/*.bak` confirmed identical to `HEAD`):
empty-campaña total `0` instead of `null` **caught**; delete writes on cancel **caught**; form total
omitting jornales **caught**; list total summing only `amountCents` **not caught** (see D3).

## Findings

### D1 — high: a 121-character description can never be saved, and the message says "try again"

`GastoFormState.validation()` never looks at `description` and `isValid` omits it
(`GastosState.kt:199-206`), while `Gasto` requires `description.length <= 120`
(`CuadernoModel.kt:135`). `toDraft` copies the trimmed description unchecked (`GastosState.kt:307`), so
a 121-character description passes validation, reaches `createGasto`, throws in the `Gasto`
constructor, and is swallowed by `caught` → `storageFailed = true`
(`GastosController.kt:230-240`). The person sees `No se ha podido guardar. Inténtalo otra vez.`
(`CuadernoScaffold.kt:133-137`), **no field is marked** (`showProblems && validation.hasFieldProblem`
is false because `isValid` is true), the form stays open, nothing is stored, and no amount of retrying
can succeed — the description field has no `maxLength` and no hint
(`GastosScreen.kt:407-412`). Probe: `formOpen=true storageFailed=true showProblems=true stored=0
notice=null`. This is the money-entry screen's main free-text field and is trivially reachable by
typing or pasting.

### D2 — medium: values the model rejects but the form does not mark are silent dead ends

`ProductLineFormState.validation` and `validateJornales` wrap the `ProductLine`/`Jornales`
constructors in `runCatching { … }.getOrNull()` (`GastosState.kt:600-611`, `:631-643`), so a value the
model refuses yields `line = null` / `jornales = null` **with empty `problems`**. `isValid` then fails
(`:204-205` `products.all { line != null && !problems.hasAny }`, `jornales != null`), so
`hasFieldProblem` is true and the person sees `Revisa los datos marcados.` — but **no field is
marked**. Verified cases, all reachable by normal typing:
- product name 61 characters (max 60) or unit 21 characters (max 20) → `problems` all null, `line`
  null, stored 0, `storageFailed = false`;
- sub-céntimo product `0,001 × 0,01` → `totalCents = 0` fails `require(totalCents >= 1)`, same silent
  dead end with `totalCents = null` in the totals;
- sub-céntimo jornales `0,001 × 0,01` → `jornales = null`, empty `JornalesProblems`.

The form tells the person to fix "the marked fields" when none is marked, and offers no clue what is
wrong. Either surface explicit field problems for these rejections or stop rejecting values the form
accepts (e.g. a `MAX_*_LENGTH` check with its own message, and a "too small" message for a zero total).

### D3 — medium (test quality): the list total is not pinned for products/jornales

Every gasto seeded in the total-asserting controller test uses a direct amount
(`GastosControllerTest.kt:47-61`), and no controller test anywhere seeds `productLines`/`jornales`
(`grep` finds none). Changing `GastosController.kt:353` to
`sumOf { it.gasto.amountCents ?: 0L }` **still passes the whole committed focused suite** (probe). The
golden fixtures assert a static `totalCents` (`GastosScreenshotFixtures.kt:84`), so they do not cover
the controller either. The code is correct today, but a regression that drops products/jornales from
the campaña total would ship unnoticed. Add one test that saves a products+jornales gasto through the
controller and asserts the list total (186,00 € = 18 600 céntimos, the scenario 3 shape).

### D4 — low/medium (golden honesty): the `gastos_list_light` goldens show oldest-first rows

`GastosScreenshotFixtures.list` lists rows 2/4/2026, 9/11/2026, 3/2/2027
(`GastosScreenshotFixtures.kt:32-75`) — ascending — while the production controller sorts newest-first
(`GastosController.kt:340`) and contract scenario 2 pins the order 3/2/2027, 9/11, 2/4. Both
`gastos_list_light` captures therefore show an order the app never renders, and the appendix's "over
newest-first rows" (appendix line 89) is false. Sort the fixture descending and re-record the two list
goldens (they will differ), or state the fixture order explicitly.

### Observations (low; not blocking on their own, worth fixing with the above)

- **O1 — unreadable store also claims "no campaigns".** `CuadernoListScaffold` renders
  `CampaignSelector` before checking `unreadable` (`CuadernoScaffold.kt:60-75`); with an empty
  `campaigns` list the selector prints `Todavía no hay campañas. …` above
  `No se ha podido abrir el cuaderno…`, inventing a state and promising a creation that `startAdd`
  refuses while unreadable.
- **O2 — a campaña-fit refusal reads as a retryable save failure.** In `save()`,
  `campaignFit != Fits` sets `storageFailed = true` (`GastosController.kt:169-179`), so the person sees
  `No se ha podido guardar. Inténtalo otra vez.` for a condition retry cannot fix (the fix is
  `Ajustes → Campañas`).
- **O3 — a category write that succeeds before a failed gasto write loops on retry.** If
  `createCategory` succeeds and `createGasto` fails, the retry re-submits the new category and hits the
  duplicate-name refusal (`No se ha podido guardar la categoría…`) until the person cancels and
  reopens. The appendix records the leftover category as "harmless" but not the retry loop.

### Positive results (independently confirmed)

Rounding matches the stored total; displayed total = stored total; empty campaña is `null`, not `0`;
delete confirm/cancel/`Missing` all behave and are mutation-protected; 1.4×/1.5×/2× at 360 dp fit; the
`land_list_*` goldens changed only by the block; the copy table matches `strings.xml` verbatim; the
store, selector and remove cascades are untouched; no `landId = null` record can be surfaced.

## Honest limits

- No interactive Desktop/emulator walkthrough, no screen-reader audit, no real-device 2× measurement,
  and no owner review: accessibility is the 360 dp host renders plus the interaction tests, and copy is
  the verbatim pin. Any focus-order or live-region nuance is code-reviewed only.
- The backend pytest tier ran via `--fast` (3526 passed, 137 skipped); no backend file changed.
- Android/Desktop evidence is host renders plus a debug APK build; no device, iOS or Desktop-OS matrix.
- `feature_list.json`, `PROGRESS.md` and `docs/progress/` were intentionally not modified (the owner
  flips the status at acceptance).

## Security

No finding: no new network call, permission, entry point, dependency or module; the new strings are
user text rendered through Compose `Text` and escaped by the unchanged store codec (`|`, `%`, newlines);
gastos stay in the one local store; `commonMain` reads no clock after open and logs nothing.

## Handoff / repair brief

`land_expenses` is **revise**, not accept. Minimum to accept: fix D1 (validate the description length
and mark the field, or cap the input) and D2 (never show "Revisa los datos marcados." with nothing
marked — surface explicit problems for over-length names/units and zero totals); add the D3 controller
test; correct D4 by ordering the fixture newest-first and re-recording the two list goldens (or state
its order). O1–O3 are small copy/flow fixes worth doing in the same pass. Re-run the focused block,
`:shared:verifyScreenshots`, `./scripts/init.sh --fast` and `./scripts/init.sh --verify` after the
fixes. No new module, dependency, store change or selector copy is needed for any of them.
