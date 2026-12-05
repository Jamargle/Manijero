# Validation: chat_land_context_bar

- Verdict: **accept** (final, no owner walkthrough). Spec: [chat_land_context_bar.md](../specs/chat_land_context_bar.md); evidence: [appendix](../archive/specs/chat_land_context_bar.appendix.md).
- Validator: independent rerun on the uncommitted diff, branch `feature/direction-b-implementation`.

## Checks rerun

- `./scripts/init.sh --feature chat_land_context_bar`: passed (reducer, request, scope-line tests, privacy, smoke guard, both compiles, desktop and Android screenshot verification).
- `./scripts/init.sh --fast`: passed (10 offline checks). `--verify` not rerun: `--feature` already ran both host compiles and both screenshot suites, and no Gradle/platform files changed.
- Scope: `contracts/`, `backend/`, `knowledge/`, Gradle files, `scripts/` untouched; business logic and UI are in `commonMain`.
- Privacy: one land sends `selected` with only that land (`selectedAskRequest`); all lands sends `askRequestFor` unchanged; missing chosen id falls back to all lands; `retentionAllowedFor` still runs over every active land; the choice is in-memory only; no logging added in the bar.
- Scenarios 1-7 covered by `ChatHomeStateTest`, `ChatConversationTest`, `LandContextBarStateTest`, `LandContextBarInteractionTest` (merged button with click label and 48 dp, radio semantics and one selectable group, close/Cerrar/Escape, shortcuts, hidden content behind the chooser, scope line on the entry).
- Durable docs updated: DESIGN.md, `docs/constraints/client-chat.md`, `docs/pilot-privacy.md`, `docs/screenshot-regression.md`. ARCHITECTURE.md and the in-app privacy notice correctly unchanged.

## Judged points

1. 360 dp at 2x text: the bar takes about 290 of 800 px (about 36 percent, under the half-screen cap DESIGN.md "Compact layout" allows). The field, send button and `Ayúdanos a mejorar` row stay on screen; the transcript keeps about 230 px and scrolls. The spec accepted this cost explicitly. Usable, not elegant.
2. The sheet test (`sheetIsUsedBelowTheWideBreakpoint`, 360x800) clicks the bar, finds the title and chooses a land, so it opens the sheet and covers choosing. The popup window is not in host screenshots; its content is captured in a 360 dp frame.

## Limits that remain

- At 2x text the bar wraps to four lines on a 360 dp phone. Optional later polish: a compact one-line bar (choice plus `Cambiar`) at large text.
- Sheet popup chrome (scrim, drag handle) is not pixel-verified on hosts.
