# Validation: `land_expenses`

**Verdict: accept** — 2026-11-29. Revalidation of repair `f98cea5` (base `aff806f`) found every
first-pass finding (D1–D4, O1–O3) closed and every gate passing; D5 was the only item left open and it
was corrected in `fb8b04e` (both durable counts now read 108 screenshot baselines, 58 Desktop / 50
Android, where that commit wrote the then-true 96 = 52/44). No product code changed in this pass; this
record is the only file written. Feature status is `accepted` in `feature_list.json`.
[Contract](../specs/land_expenses.md) ·
[appendix](../archive/specs/land_expenses.appendix.md) `Feature evidence`.

## Closed findings (independently re-checked)

- **D1 (was high).** `validation()` marks a trimmed description over `MAX_DESCRIPTION_LENGTH` as
  `TOO_LONG` and `isValid` includes it (`GastosState.kt`); the field shows `Máximo 120 caracteres.`
  before typing and names the limit when refusing (`GastosScreen.kt`). Rendered test: 121 → caution,
  field error semantics, sentence, typed value kept, no `No se ha podido guardar.`, zero gastos; 120
  then saves one gasto.
- **D2 (was medium).** Name 61 / unit 21 are `TOO_LONG` with the limit in the sentence; a
  product/jornales pair rounding to no céntimo is `NO_AMOUNT` on its price field, each rendered under
  its own field (`GastosState.kt`, `GastosScreen.kt`). Every remaining `isValid == false` reason has a
  visible mark, so `Revisa los datos marcados.` is unreachable unmarked. Pinned for 60/61, 20/21 and
  both sub-céntimo cases, plus the 61-char name and `0,001 × 0,01` renderings.
- **D3 (was medium).** `theListTotalIncludesProductLinesAndJornales` (18 600) and
  `productsAndJornalesShowTheirExactTotalInTheList` (186,00 € rendered, 18 600 stored). Applying
  `sumOf { it.gasto.amountCents ?: 0L }` failed both; restored, `git diff` empty.
- **D4 (was low).** Fixture is 3/2/2027, 9/11/2026, 2/4/2026; the new golden shows that order with
  `Total de gastos: 1 698,00 €`. Independent pixel diff old→new: 0.575 % Desktop / 0.524 % Android,
  bbox y 257–602 only (the two swapped rows), everything above and below byte-identical; the form
  golden changed only from y 1078 (Desktop) / 940 (Android) down, where the hint reflows. Four PNGs
  changed in the commit, no others, and the appendix states both honestly.
- **O1.** Unreadable store mounts no selector (`CuadernoScaffold.kt`); pinned by
  `anUnreadableStoreSaysItCannotOpenInsteadOfClaimingThereAreNoCampaigns` (retry shows the empty
  sentence). **O2.** `LabelTaken`/`Overlaps` set `GastoCampaignProblem` and a Caution callout naming
  the campaña with `storageFailed` false; pinned for `Overlaps`. **O3.** A campaña/category a save
  created becomes the form's own selection, so the retry writes one gasto, one campaña, one category
  (`aRetryAfterACreatedCategoryAndAFailedGastoWriteSucceeds`).
- **D5 (was low).** The durable baseline count is right: `docs/progress/known-limitations.md:39` and
  the `PROGRESS.md` digest both say `The 108 screenshot baselines (58 Desktop, 50 Android)`, and those
  totals match the PNGs on disk (58 `shared/src/jvmTest/screenshots`, 50
  `shared/src/androidHostTest/screenshots`) and both rows of `docs/screenshot-regression.md`. Fixed in
  `fb8b04e`; the later features that added captures kept the two texts in step.

## Checks rerun (this session)

- `--rerun-tasks :shared:jvmTest` (cuaderno, lands, `AppNavigationTest`) — 376 tests, 0 failures
  (GastosStateTest 14, GastosControllerTest 18, GastosScreenInteractionTest 12).
- `./scripts/init.sh --feature land_expenses` — passed.
- `--rerun-tasks :shared:verifyScreenshots` — 46 tasks executed, all captures matched; 52 Desktop /
  44 Android PNGs on disk (the count at that commit), matching `docs/screenshot-regression.md`.
- `./scripts/init.sh --fast` — 10/10 offline checks; backend 3526 passed, 137 skipped (no backend change).
- `./scripts/init.sh --verify` — fast tier, quality gate (MRR 0.8571; reviewed sample 0.8333;
  abstention 5/5) and the full Android/Desktop tier passed.
- No store, model, format, codec, selector copy, Gradle, backend or contract file changed;
  `PROGRESS.md`, `docs/progress/` and `feature_list.json` untouched.
- Docs-only recheck: `--rerun-tasks :shared:verifyDesktopScreenshots --tests GastosScreenshotsTest`
  and `:shared:verifyAndroidScreenshots --tests GastosAndroidScreenshotsTest` — all four
  `land_expenses` goldens PASSED on both hosts (no full `verifyScreenshots` run: no UI, layout or
  test input changed in this pass).

## Honest limits

- No interactive Desktop/emulator walkthrough, screen-reader audit or real-device 2× measurement;
  accessibility evidence is the 360 dp renders, the 2× goldens and the interaction tests.
- `GastoCampaignProblem.LabelTaken` has no rendered test; the `Overlaps` path and `when` mapping are
  code-reviewed. Host renders plus a debug build only; no device, iOS or Desktop-OS matrix.

## Security

No finding: no new network call, permission, entry point, dependency or module; new strings render
user text through Compose `Text`, gastos stay in the one local store, and the code logs nothing.
