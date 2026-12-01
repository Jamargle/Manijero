# Validation: cuaderno_campaign_comparison

- Verdict: accept (no owner walkthrough; final).
- Spec: [cuaderno_campaign_comparison.md](../specs/cuaderno_campaign_comparison.md); evidence: [appendix](../archive/specs/cuaderno_campaign_comparison.appendix.md).
- Validator: independent rerun, 2026-12-01.

## Checks rerun

- `./scripts/init.sh --feature cuaderno_campaign_comparison` - passed (jvm cuaderno/theme tests, both host compiles, desktop and Android screenshot verification).
- `./scripts/init.sh --fast` - passed (10 offline checks).
- `./scripts/init.sh --verify` - passed (full tier, Android host tests, builds).

## Review

- Scenarios 1-7: pure model in `CampaignComparison.kt` (previous label, cut-off clamp, omission, filtered-snapshot reuse of the unchanged totals), controllers/state, union chart rows with shared scale, `ManijeroBarRow` comparison bar, legend, difference line, scope per screen: match the spec; covered by common, jvm interaction and screenshot tests (4 new goldens per host plus re-recorded gallery and brand-board frames).
- Architecture: all in `commonMain`; `CuadernoTotals.kt`, `CuadernoCategoryTotals.kt`, `CampaignSelector.kt`, store, navigation, Gradle untouched.
- Docs: DESIGN.md, constraints/cuaderno.md MUST, screenshot-regression and known-limitations updated.
- 360 dp at 2x capture reviewed: figure lines, `antes` rows and the difference sentence wrap without ellipsis; no overlap.

## Remaining limits

- At 360 dp with 2x text the single-line `ManijeroDropdownField` clips the selected `Hasta la misma fecha` to `Hasta la misma`. Not a blocker: scenario 7 requires only 48 dp target and no overlap; the three modes stay distinguishable and the supporting line `Cuenta los apuntes hasta el ...` restates the choice; the full text is read by screen readers and shown in the open menu. The shared field's `singleLine` behaviour is the campaña selector's and is out of this feature's scope (follow-up: let the shared dropdown wrap its value).
