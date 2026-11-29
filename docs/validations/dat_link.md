# Validation: `dat_link`

**Verdict: accept** — 2026-11-29 (round 2). Round 1 on `94e43e7` returned `revise` on F1 and F2; repair `17b88c0`
(on top of `09b35d8`) closes both and was re-probed here. Recommended status: **accepted**. No product code changed by
the validator (every mutation applied, run and reverted; `git status` shows only this record).
[Contract](../specs/dat_link.md) · [Appendix](../specs/dat_link.appendix.md) · `feature/cuaderno-campana` @ `17b88c0`
(feature `94e43e7` vs base `d49e6ab`, 22 files, +465/−6).

## Findings and closure

- **F1 (medium, closed)** — the `Ayuda` failure line and its clearing were asserted nowhere; a flag that is never set in
  `CoverageScreen` left every test green. `17b88c0` adds
  `DatLinkInteractionTest.ayudaShowsTheManualWayWhenTheBrowserRefusesAndClearsItOnALaterOpen` (refusing handler → exact
  sentence displayed with `LiveRegionMode.Polite`, described button still displayed, nothing reaches the platform;
  success → sentence gone and `opened == [DAT_TOOL_URL]`). Re-probed both ways: flag never set → the test fails at
  `assertIsDisplayed`; flag never cleared → it fails at `assertDoesNotExist`; each reverted, `git status` clean.
- **F2 (low, closed)** — the contract and one KDoc named `Añadir una entrega`, which does not exist. The spec
  acceptance 4, appendix decision 4 and verification line, and the `EntregasListScreen` KDoc now say
  `Apuntar una entrega` (`entregas_add_action`). `grep` finds no other occurrence outside this record.

## Repair diff (`09b35d8..17b88c0`)

Exactly four files: the new test, one KDoc comment line, the spec label, and the appendix (decision 4, the verification
line and the repair evidence block). No golden, string, resource, address, placement, store or scope change — the
comment and docs are behaviour-free.

## Checks rerun (round 2)

- `DatLinkInteractionTest` 10 tests / 0 failed (the new one included), `EntregasScreenInteractionTest` 15 / 0,
  `CoverageContentTest` 1 / 0; `./scripts/init.sh --feature dat_link` passed with `:shared:verifyScreenshots` executed,
  so no golden moved.
- `./scripts/init.sh --fast` — 10/10 (backend 3526 passed, 137 skipped).
- `./scripts/init.sh --verify` was not rerun by me: the repair is one test, one comment and documentation only, the
  product code is otherwise identical to the round-1 tree that passed all tiers, and the coordinator's post-repair run
  is recorded in the appendix.

## Round-1 evidence (still valid; product code unchanged apart from a comment)

- `--feature`, `--fast` and `--verify` passed; pixel diff of the seven changed goldens showed every changed row inside
  the card band — Desktop entregas y 684–907, Desktop coverage y 932–1155, `coverage_welcome_link_light` 932–1155 +
  1191–1202 (the `Ver bienvenida` label moved from 951–962), Android entregas 684–907, Android coverage 908–1131 — with
  every content row above byte-identical, the 360×800 frames and both `app_shell_help_compact_up_light` untouched, and
  58 Desktop / 50 Android goldens matching `docs/screenshot-regression.md`.
- `DAT_TOOL_URL` (`DatLink.kt:40`) is the only external address in app code; both screens hand it to `LocalUriHandler`
  through one `runCatching`, the fake handler receives exactly `[DAT_TOOL_URL]` per tap, no Ktor/`HttpClient`/`java.net`
  import is in that path, and fetching the pinned URL returned the Junta's DAT access page (the cited info page is 200).
- Copy is the contract's verbatim with no obligation, deadline or penalty and names the person as the one who acts;
  the card is the last block in both states, after `Dónde pedir ayuda` and before `Ver bienvenida`, carries no figure,
  date, count or success state, stays outside `COVERAGE_SECTIONS` (three sections), and adds no tab, destination,
  settings row or menu item; `footer` defaults to `null` and the unreadable branch never invokes it.
- Accessibility: real heading, one merged two-sentence paragraph, one 48 dp `Button` with the visible label and the
  description, and the failure line's politeness proven against the shared `ManijeroCallout`.
- Mutations (each reverted): address repointed → only the pinned-literal test fails; entregas flag never set / never
  cleared → refusal and clearing tests fail; footer above the primary action → both last-block tests fail; `Ayuda` card
  before the help card → the ordering test fails; callout `Polite`→`Assertive`, merge off, and heading off → the refusal,
  paragraph and heading/up-nav tests fail respectively.

## Notes, security, limits

- `UpNavigationInteractionTest` 3 → 4 is the right shape: the exact count still rejects a duplicate or missing heading,
  and the DAT heading's `heading()` is pinned separately by the card test.
- Two filled `Button`s share `Aceituna entregada`; the accepted chat source card already does this, so no `DESIGN.md`
  rule is broken — an owner preference, not a defect. The appendix's live-region deviation from the spec's literal
  wrapper is equivalent and better, and the test proves it.
- **Security:** no secrets, tokens or personal data; a static public URL in shared code; no network, storage, logging or
  telemetry added. The checklist found no relevant issue.
- **Limits:** host renders and JVM interaction only — no device, browser, screen-reader or keyboard walkthrough, which
  stays the acceptance check the appendix names; the card is never captured at 360 dp or 2× text; a moved Junta page
  breaks the button until the constant is re-pinned.
