# Choose which lands a question is about from a bar above the chat

## Source metadata

- `id`: `chat_land_context_bar` · `area`: `lands-chat` · `depends_on`: `land_clarification`, `minimal_land_context`, `chat_screen_refresh` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: under the `Asistente` top bar, a full-width `Pregunto sobre: Todos mis terrenos (N) · Cambiar` bar lets the person choose all lands or one land before asking. The next question sends only that choice's minimal land context, and each answer opens with one line naming its scope (`Sobre Los Olivos`).
- Verification: focused shared tests for the choice state (default, picking, a removed land falling back to all), the request's `land_context` for each choice, the scope line, and the sheet's accessibility (radio semantics, names, 48 dp targets); screenshot captures of the bar and the sheet on both hosts at 360 dp 2× text and from 840 dp; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-01 (direction B): the chat behaves like a messaging app and the lands become the subject of a question instead of a separate place. The backend contract is unchanged: "all lands" is today's default, and one land uses the accepted `land_context.mode: selected` over that land's id. Land clarification still runs when the choice is all lands. Rules: [DESIGN.md](../../../DESIGN.md) "Land context bar (chat)". The planner adds Technical approach, Expected file changes, Focused verification, the copy table and the appendix. No owner walkthrough: validator accept is final.

## Goal

Make it obvious, before asking, which lands the answer will be about, and let the person change it in
one tap, without visiting another tab.

## Non-goals

- No multi-land subset in the bar (one land or all); the clarification chooser still handles
  "these two of my three".
- No change to `/ask`, the contract, the minimal attributes sent, or the privacy notice wording
  beyond naming the bar if the planner finds a line that must mention it.
- No stored choice across app restarts.

## Acceptance Scenarios

### 1. Default and absence

Given at least one active land · Then the bar shows `Todos mis terrenos (N)` · Given no lands, or no
local land store · Then there is no bar and the chat works as today.

### 2. Choosing

Given the bar is tapped · Then a bottom sheet (a side panel from 840 dp) lists `Todos mis terrenos`
then every active land in `Mis terrenos` order as radio choice cards with zone and municipality, plus
`Añadir terreno` and `Editar terrenos`, which open the existing land screens · And choosing closes the
sheet and updates the bar without sending anything.

### 3. What a question sends

Given one land chosen · Then the next question sends only that land's minimal context with mode
`selected` · Given all lands · Then it sends exactly what is sent today, and clarification can still
appear.

### 4. Scope line on each answer

Given an answered or abstained entry · Then its first line names the scope it was asked with (`Sobre
Los Olivos` or `Sobre tus 2 terrenos`), kept with that entry even if the bar changes later.

### 5. Lands change underneath

Given the chosen land is removed or renamed · Then the bar falls back to all lands or shows the new
name the next time the chat is shown, and never sends a removed land.

## Visual design impact

UI involved: yes. Components: `ManijeroChoiceCard` (radio), a tonal full-width button for the bar,
Material bottom sheet / side panel. 48 dp targets, the selection stated in text, never colour alone.
