# Validation: lands_list_lands_first

- Verdict: **accept** (final, no owner walkthrough). Spec: [lands_list_lands_first.md](../specs/lands_list_lands_first.md); evidence: [appendix](../archive/specs/lands_list_lands_first.appendix.md).
- Validator: independent rerun on the uncommitted diff, branch `feature/direction-b-implementation`.

## Checks rerun

- `./scripts/init.sh --feature lands_list_lands_first`: passed (lands, chat and land-bar jvm tests, both host compiles, Desktop and Android screenshot verification, string and stat-card grep gates).
- `./scripts/init.sh --fast`: passed (10 offline checks, backend 3654 passed).
- `./scripts/init.sh --verify`: passed once as the branch's final gate (App.kt changed).
- Scope: `ChatHomeState`, land context bar, `LandSummary`/`LandSearch`/`LandListState`, `design/`, `cuaderno/`, contracts, backend, Gradle untouched; logic in `commonMain`.
- Scenarios 1-5 covered by `LandSummaryLineTest`, `LandsFirstLayoutTest` (fold at 360x800, end clearance at 1x/2x), `AskAboutLandFlowTest`, `LandScreenInteractionTest`, `ChatHomeInteractionTest`. Copy keys match the table, agreement `anotada(s)`/`anotado(s)` kept, unknown never zero, no line over zero lands.
- Ask wiring: `LandContextChosen` plus one-shot focus flag plus `openSection(Assistant)`; nothing sent or written.
- Docs: ARCHITECTURE, lands constraints, DESIGN, screenshot doc updated; risks row keeps `anotado` and the `x de y` denominator. On-disk images 79 Desktop / 70 Android PNG, matching docs (the extra file per folder is README).

## Limits that remain

- At 2x text the summary line wraps over four to five lines; reviewed in the large-text capture, not hidden.
- Host-rendered screenshots only; no device, screen-reader or user test of the wording (see the risks row).
