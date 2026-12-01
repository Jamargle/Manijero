# Validation: chat_conversation_layout

Verdict: **accept** (re-validation after one repair; no owner walkthrough, accept is final).
Spec: [chat_conversation_layout.md](../specs/chat_conversation_layout.md) · Evidence: [appendix](../archive/specs/chat_conversation_layout.appendix.md) "Feature evidence".

## Earlier finding

The first validation returned REVISE: example cards had 4 dp inner padding. Repair restored 16 dp padding and the 12 dp icon gap, and omits the decorative `ic_chat` icon at fontScale >= 1.5 so questions wrap whole at 2x. Confirmed in `chat_home_idle_light_phone.png` (icon, comfortable padding, whole questions) and `chat_home_examples_phone_large_text_light.png` on Desktop and Android (no icon, whole questions, no truncation).

## Checks rerun

- `./scripts/init.sh --feature chat_conversation_layout`: passed (state, scroll, interaction, layout tests; both host compiles; Desktop and Android screenshot verification).
- `./scripts/init.sh --fast`: passed (10 offline checks).
- `--verify` not rerun: the repair touched only the example-card composable and its goldens, which the focused tier verifies on both hosts.
- Screenshot counts on disk: 77 Desktop / 68 Android, equal to the totals in `docs/screenshot-regression.md`.

## Scenarios

1 hero and examples only while empty, one heading; 2 example cards (64 dp or taller, whole question, button semantics, fill-only); 3 compact answered phone frame; 4 long answer from its start. Covered by `ChatConversationLayoutTest`, state and scroll tests, and the captures.

## Scope and docs

No change to strings, contracts, backend, Gradle or the non-goal surfaces. `DESIGN.md`, `docs/constraints/client-chat.md`, `docs/screenshot-regression.md` and known limitations are updated and match the behavior. No privacy or security impact.

## Remaining limits

The decorative icon is dropped at 1.5x text and up by design. Nothing needs an owner walkthrough.
