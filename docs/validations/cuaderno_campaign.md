# `cuaderno_campaign` acceptance

## Verdict

**Accept** — 2026-11-29, revalidation after `6aabacf` on base `fe93457`. The three prior findings
(baseline count, editor 2× clipping, appendix selector/2× wording) are closed, the reflow leaves
normal text pixel-identical, and no other surface regressed. Recommended status: `accepted` (the
index still reads `not_started`; the orchestrator persists the change).

## Review target

Repair diff: 5 files, +126 −51 — `CampaignsScreen.kt` (editor reflow and a 360 dp/2× preview),
`known-limitations.md`, the `PROGRESS.md` digest, `DESIGN.md`, and the appendix. No store, model,
policy, copy, Gradle, contract, backend or golden change. The base review (35 files, +2656 −14,
listed in the appendix's `Feature evidence`) stands from the first pass.

## Independent checks (forced, this session)

1. **Baseline counts.** 50 Desktop + 42 Android = 92 PNGs on disk; `known-limitations.md:39` and
   `PROGRESS.md:133` now say 92 (50/42), matching `screenshot-regression.md`. Only the number
   changed in that sentence; the rest (host-rendered, not device/a11y/iOS) is unchanged.
2. **2× render.** Temporary offscreen capture of `CampaignsScreen` editing `c-running` at
   360×2600 dp, fontScale 2: six full-width fields, `Año` `2026` complete, `Cancelar`/`Guardar`
   one per row, no mid-word wrap. Inspected at native 360 px width.
3. **Threshold.** 1.4× keeps three fields per row and both actions side by side (year fits);
   1.5× stacks both. Order stays `Día`/`Mes`/`Año` per date, start then end, `Cancelar` then
   `Guardar`; no field dropped or reordered. Error text still attaches to day/year.
4. **Normal text unchanged.** Renders of the pre-repair `fe93457` file and of `6aabacf` at
   360 dp, 1× and 1.4×, are byte-identical PNGs.
5. **Mutation.** `LargeTextFontScale` 1.5 → 1.0 made the 1× render stack, proving the branch is
   live; restored, `git diff` empty, constant back at 1.5.
6. **Appendix honesty.** Reproduced the pre-repair 360/2× render from `fe93457`: `Año` displayed
   `202` and `Cancelar`/`Guardar` split as `Canc/elar`, `Guard/ar`, exactly as the evidence line
   says. The selector claim is accurate: four previews, `CampaignChoicesTest` (9 tests, incl.
   `selectorChoice`), and no selector in either screenshot suite — only `CampaignsScreen` is
   captured.
7. **Gates.** `./scripts/init.sh --feature cuaderno_campaign` passed. Forced `:shared:jvmTest`
   (cuaderno + `AppNavigationTest`) 137 tests/18 classes, 0 failures; forced
   `:shared:testAndroidHostTest` 104/15, 0 failures; forced `:androidApp:compileDebugKotlin` and
   `:desktopApp:compileKotlin` passed. `--fast` 10/10 (backend 3526 passed, 137 skipped; harness
   23). `:shared:verifyScreenshots --rerun-tasks` 50 Desktop + 42 Android, 0 failures.
   `--verify` passed (fast, quality gate, Android host tests, Android/Desktop builds).

## Findings

None blocking. Closed: the 92-baseline sentence; the editor clipping and its 2× preview; the
appendix selector wording. Non-blocking, unchanged from the first pass: no golden or rendering
test covers the editor 2× state (the appendix says so); the live-window manual check (appendix
step 70) remains open; both date groups read `Día`/`Mes`/`Año`, so a screen reader distinguishes
them only by order (the contract holds; fold the group name in when a record form reuses it).
The reflow is untested by an assertion, so a future edit can regress it silently.

## Security and docs

UI-only reflow: no network, log, telemetry, dependency, persistence, or copy change; no security
checklist item applies. Durable docs agree with the code (`DESIGN.md` 1.5× sentence, appendix,
known-limitations, `PROGRESS.md` digest). Limits and raw evidence: the
[appendix](../specs/cuaderno_campaign.appendix.md) "Feature evidence"; decisions and the product
limits stay in `docs/risks-and-open-questions.md`.
