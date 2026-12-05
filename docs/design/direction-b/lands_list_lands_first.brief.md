# Show lands first in Mis terrenos with a one-line summary and an ask action

## Source metadata

- `id`: `lands_list_lands_first` · `area`: `lands` · `depends_on`: `land_search_and_summary`, `lands_screens_refresh` (both accepted), `chat_land_context_bar` · `status` at planning: `not_started`
- User-visible behavior: `Mis terrenos` opens on the lands themselves. The three summary stat cards become one line of text above the list, and each land card gains `Preguntar sobre este terreno`, which opens `Asistente` with that land already chosen in the land context bar.
- Verification: focused shared tests for the one-line summary text (all known, some unknown, none known, one land) and the ask action's navigation and chosen land; screenshot captures of the list on both hosts at 360 dp 2× text with the floating `Añadir terreno` clear of the last card; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-01 (direction B): what the person came for goes above the fold. The summary keeps its meaning from [`land_search_and_summary`](../../specs/land_search_and_summary.md): totals count only lands where a value was noted, an unknown value is never `0`, and the line says how many lands carry it. The all-lands Cuaderno card, the `Cuaderno` link per land, search, the DAT pill and the floating action stay. Rules: [DESIGN.md](../../../DESIGN.md) "Mis terrenos". The planner adds Technical approach, Expected file changes, Focused verification, the copy table and the appendix. No owner walkthrough: validator accept is final.

## Goal

Show the person's lands on the first screen of `Mis terrenos`, and make asking about one of them a
single tap.

## Non-goals

- No change to land fields, the add/edit forms, removal, recovery, backup or search behaviour.
- No change to the all-lands Cuaderno card's content.

## Acceptance Scenarios

### 1. Lands above the fold

Given two or more lands on a 360×800 dp phone · Then the first land card's name and zone are visible
without scrolling, under one summary line such as `2 terrenos · 1,5 ha (en 1 de 2) · 85 olivos (en 1
de 2)`; the planner pins the exact wording and every unknown case in the copy table.

### 2. Unknown values stay unknown

Given no land has a surface · Then the line omits the surface part or says `superficie sin datos`,
never `0 ha`; the same applies to olive trees.

### 3. Ask about this land

Given a land card · Then it offers `Preguntar sobre este terreno` as its own 48 dp control named
with the land (`Preguntar sobre Los Olivos`) · And activating it switches to the `Asistente` tab with
that land chosen in the context bar and the field focused, sending nothing.

### 4. Nothing hidden

Given the floating `Añadir terreno` · Then the list keeps enough end clearance that it never covers
the last card's actions, at 2× text too.
