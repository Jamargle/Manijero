# Validation: `land_expenses`

**Verdict: revise** — 2026-11-29, revalidation of repair `f98cea5` (base `aff806f`), worktree
`cuaderno-campana`. Every first-pass finding (D1–D4, O1–O3) is closed and every gate passes; one
durable count the contract requires is still stale (D5). No product code changed; this record is the
only file written. [Contract](../specs/land_expenses.md) ·
[appendix](../specs/land_expenses.appendix.md) `Feature evidence`.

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

## Checks rerun (this session)

- `--rerun-tasks :shared:jvmTest` (cuaderno, lands, `AppNavigationTest`) — 376 tests, 0 failures
  (GastosStateTest 14, GastosControllerTest 18, GastosScreenInteractionTest 12).
- `./scripts/init.sh --feature land_expenses` — passed.
- `--rerun-tasks :shared:verifyScreenshots` — 46 tasks executed, all captures matched; 52 Desktop /
  44 Android PNGs on disk, matching `docs/screenshot-regression.md`.
- `./scripts/init.sh --fast` — 10/10 offline checks; backend 3526 passed, 137 skipped (no backend change).
- `./scripts/init.sh --verify` — fast tier, quality gate (MRR 0.8571; reviewed sample 0.8333;
  abstention 5/5) and the full Android/Desktop tier passed.
- No store, model, format, codec, selector copy, Gradle, backend or contract file changed;
  `PROGRESS.md`, `docs/progress/` and `feature_list.json` untouched.

## D5 — low: the durable baseline count still says 92 (50 Desktop, 42 Android)

`docs/progress/known-limitations.md:39` and the `PROGRESS.md:133` digest say 92 (50/42), while the
disk and `docs/screenshot-regression.md` say 52 Desktop + 44 Android. The contract's Durable
Documentation Impact required this count to gain the four new captures, and `known-limitations.md`
asks for the item and its digest to be updated when a limit changes; the owner is told to trust this
text before any evidence claim. **Required change:** `known-limitations.md:39` →
`The 96 screenshot baselines (52 Desktop, 44 Android)`; `PROGRESS.md:133` → `The 96 screenshot
baselines`; nothing else. **Verification:** those two greps; no rebuild.

## Honest limits

- No interactive Desktop/emulator walkthrough, screen-reader audit or real-device 2× measurement;
  accessibility evidence is the 360 dp renders, the 2× goldens and the interaction tests.
- `GastoCampaignProblem.LabelTaken` has no rendered test; the `Overlaps` path and `when` mapping are
  code-reviewed. Host renders plus a debug build only; no device, iOS or Desktop-OS matrix.

## Security

No finding: no new network call, permission, entry point, dependency or module; new strings render
user text through Compose `Text`, gastos stay in the one local store, and the code logs nothing.
