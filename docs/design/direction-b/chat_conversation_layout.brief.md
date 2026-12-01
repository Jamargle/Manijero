# Hide the chat hero after the first question and show example questions as cards

## Source metadata

- `id`: `chat_conversation_layout` · `area`: `client` · `depends_on`: `chat_screen_refresh`, `chat_accessibility` (both accepted) · `status` at planning: `not_started`
- User-visible behavior: the `¿En qué puedo ayudarte?` hero shows only while the conversation is empty; once a question exists, the transcript starts at the top. The three example questions become full-width outlined cards instead of small pills.
- Verification: focused shared tests for hero visibility (empty, after the first question, after a failure), the example cards still filling the field without sending, and the single `heading()` rule; screenshot captures of the empty and answered states on both hosts at 360 dp 2× text; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-01 (direction B): screen space goes to the conversation, as in messaging apps. Kept as they are: the round icon-only send button named `Preguntar`, the `Ayúdanos a mejorar` row under the field, the welcome card, the `⋮` menu, the four tabs, and the fixed abstention wording. Rules: [DESIGN.md](../../../DESIGN.md) "Conversation layout". The planner adds Technical approach, Expected file changes, Focused verification, the copy table and the appendix. No owner walkthrough: validator accept is final.

## Goal

Give the answer, its source and its scope the space on a phone, instead of a hero that repeats
itself above every conversation.

## Non-goals

- No new copy for the hero or the examples; no change to the examples themselves.
- No change to the composer, transcript entries, sources, feedback row or abstention states.

## Acceptance Scenarios

### 1. Hero only while empty

Given an empty conversation · Then the hero shows as today with its one `heading()` · Given at least
one question was sent (answered, abstained, waiting or failed) · Then the hero is gone and the
transcript starts at the top, and the screen still exposes exactly one heading.

### 2. Example cards

Given the empty state · Then each example question is a full-width outlined card at least 64 dp tall
with the decorative chat icon and the whole question visible (wrapping, never truncated) · And
tapping one only fills the field, as today.

### 3. Compact phone

Given 360×800 dp with both shell bars · Then after one answered question the answer's first lines,
its scope line (when [`chat_land_context_bar`](chat_land_context_bar.brief.md) is in) and the composer are
visible without scrolling.

## Visual design impact

UI involved: yes. Components: `ManijeroCard(Outlined)` or an outlined button styled as a card; the
existing `ManijeroScreen` frame and pinned composer.
