# Validation: cuaderno_add_campaign

- Verdict: accept (no owner walkthrough; accept is final).
- Spec: [docs/specs/cuaderno_add_campaign.md](../specs/cuaderno_add_campaign.md); evidence in its appendix.

## Checks rerun
- `./scripts/init.sh --feature cuaderno_add_campaign`: passed (4 command lines, Android screenshot test included).
- `./scripts/init.sh --fast`: passed (10 offline checks).
- `--verify` not rerun: the diff touches only shared commonMain/tests/goldens, covered by the focused tier and host compiles.

## Source review against the spec
- Nothing written before Guardar: `StartAdd`, `NewYearChanged`, `CancelEdit` only reduce state; the only write is `repository.createCampaign` in `addCampaign` after label, range and `campaignFit` checks.
- Refusals: bad year or taken label, field and order problems, overlap and stale `LabelTaken` all return before any write and keep typed values; label and range problems can show together.
- Failure: non-Done or thrown becomes `ADD_FAILED` with the form kept; cancellation is rethrown; a failed reread shows the read failure with the notice.
- Leap years: end dates come from `CampaignLabel.defaultEnd`.
- Editors exclusive: `StartAdd` needs READY with no editor or form open; `StartEdit` is ignored while adding; add and edit buttons are hidden while either editor is open.
- Unreadable store: add button renders only in the READY branch.
- Constraint `docs/constraints/cuaderno.md` rewritten to match; no repository, store or Gradle change.

## Findings
- Minor, no action: `CampaignsScreen.kt` has an import-order and indentation slip (the empty-note callout inside the new block). Cosmetic.

## Limits
- Screenshot goldens are compared per host; none rerun beyond the focused tier.
