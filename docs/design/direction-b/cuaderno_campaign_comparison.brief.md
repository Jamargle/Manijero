# Compare a campaña with the previous one, up to the same date or whole

## Source metadata

- `id`: `cuaderno_campaign_comparison` · `area`: `cuaderno` · `depends_on`: `cuaderno_category_charts`, `cuaderno_campaign` (the latter accepted) · `status` at planning: `not_started`
- User-visible behavior: on a land's `Resumen` and the all-lands detail, a `Comparar con <label>` selector compares the viewed campaña with the one before it: `Hasta la misma fecha` (default while the campaña is `En curso`), `Campaña entera`, or `No comparar`. The figures and every chart then show the earlier amounts beside the current ones. When the earlier campaña has no records for that scope, nothing about the comparison appears.
- Verification: focused shared tests for picking the earlier campaña, the same-date cut-off (including 29 February and edited campaña dates), omission when the earlier side is empty, and the difference sentence; screenshot captures with and without a comparison on both hosts at 360 dp 2× text; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-01: compare the current campaña with the previous one; default to the same point in time and let the person choose; omit everything when there is no earlier data; campaña dates stay configurable by the person (already true in `Ajustes` → `Campañas`). Visual rules: [DESIGN.md](../../../DESIGN.md) "Campaign comparison". The planner adds Technical approach, Expected file changes, Focused verification, the copy table and the appendix. No owner walkthrough: validator accept is final.

## Goal

Answer "am I doing better or worse than last year?" honestly, without comparing two months of this
campaña with twelve months of the last one.

## Non-goals

- No comparison with any campaña other than the immediately earlier one, and no multi-year trend.
- No percentage changes, forecasts, or "good/bad" colouring; amounts and one plain sentence only.
- No stored preference: the choice is screen state, like the campaña choice.
- No change to campaña storage or date editing.

## Acceptance Scenarios

### 1. Which campaña is "the previous one"

Given the viewed campaña `2026/2027` · Then the earlier one is the stored campaña labelled
`2025/2026` · Given none is stored, or it has no record for this scope · Then the selector, legend,
second bars, `antes` amounts and difference sentence are all absent, and the screen is exactly
`cuaderno_category_charts`'s.

### 2. Same date by default while a campaña runs

Given the viewed campaña is `En curso` · Then the selector reads `Hasta la misma fecha` and the earlier
amounts count only records dated on or before the same day and month one year before today (29
February maps to 28 February), and no later than the earlier campaña's own end date.

### 3. Whole campaña and no comparison

Given `Campaña entera` · Then the earlier amounts count every record of that campaña · Given `No
comparar` · Then the screen shows no comparison at all · Given the viewed campaña is `Terminada` or
`Todavía no ha empezado` · Then `Hasta la misma fecha` is not offered and `Campaña entera` is the default.

### 4. How a comparison reads

Given a comparison · Then each figure gains `· antes <amount>`, each chart row gains a second, thinner
bar directly below in `outline` with a legend naming both campaña labels, and the estimate gains
one sentence such as `500,00 € más que en 2025/2026 a estas alturas` (`… en toda la campaña
2025/2026` for the whole option) with an up or down arrow icon that is never the only cue · And a
category present on only one side shows `Sin datos` for the other side, never `0 €`.

### 5. Scope

The same scope rules as `cuaderno_category_charts` apply to the earlier campaña: one land without
general gastos on `Resumen`, everything on the all-lands detail.

## Visual design impact

UI involved: yes. Rules: [DESIGN.md](../../../DESIGN.md) "Campaign comparison". Reuses the bar-row
component from `cuaderno_category_charts`, `CampaignSelector`'s outlined dropdown style, and the
figures card.
