# Show gastos and ingresos as bar charts by category in Resumen and the all-lands detail

## Source metadata

- `id`: `cuaderno_category_charts` · `area`: `cuaderno` · `depends_on`: `land_profitability`, `all_lands_summary`, `cuaderno_income_categories` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: the read-only `Resumen` of a land and the `Cuaderno de todos tus terrenos` detail gain three bar charts under their figures card: `Gastos e ingresos`, `Gastos por categoría` and `Ingresos por categoría`, for the campaña already chosen in the shared selector.
- Verification: focused shared tests for the per-category totals and the chart row model (ordering, top five plus `Otras categorías (N)`, absent sides, scaling), screenshot captures of both screens on both hosts including 360 dp at 2× text, and both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-01 (design direction B): charts are horizontal bar lists, never pies; income and expenses are shown per category, per land and for all lands; general gastos count only in the all-lands view (unchanged rule); categories are the existing built-in lists plus the person's own gasto categories. The visual rules are in [DESIGN.md](../../../DESIGN.md) "Direction B: conversation first, Cuaderno charts". The planner adds Technical approach, Expected file changes, Focused verification, the copy table and the appendix. No owner walkthrough: validator accept is final.
- Store, units, categories and totals are unchanged: [`cuaderno_local_store`](../../specs/cuaderno_local_store.md), [`cuaderno_income_categories`](../../specs/cuaderno_income_categories.md). Figures card, selector and estimate wording are [`land_profitability`](../../specs/land_profitability.md)'s and [`all_lands_summary`](../../specs/all_lands_summary.md)'s.

## Goal

Let a grower see at a glance where the money of a campaña went and where it came from, for one land
or for all of them, without reading a list of records.

## Non-goals

- No comparison with another campaña; that is [`cuaderno_campaign_comparison`](cuaderno_campaign_comparison.brief.md).
- No kilos or litres in any chart (the `Resumen` rule that it shows money only stays).
- No pie, donut, line chart, or chart library; no new dependency.
- No change to how records are entered, stored, exported or totalled; no new category.
- No chart on the `Gastos`, `Aceituna entregada` or `Dinero recibido` lists.

## Job story

When I check how a campaña is going on one of my lands, or on all of them, I want to see which kinds
of expense and income weigh most, so I can decide where to save or what to ask my cooperative.

## Acceptance Scenarios

### 1. Three charts in a fixed place and order

Given a `Resumen` or the all-lands detail with records in the chosen campaña · Then under the figures
card (and on the all-lands detail, before `Por terreno`) come `Gastos e ingresos`, `Gastos por
categoría`, `Ingresos por categoría`, each with a real heading.

### 2. Each row reads as text first

Given any chart row · Then it shows the label and the amount in the `formatCents` style as text, with
the bar under it; the bar is scaled to the largest row of that chart, starts at the leading edge and
is hidden from screen readers · And the row is announced as label plus amount.

### 3. Largest first, top five plus the rest

Given more than five categories with records · Then the chart shows the five largest, largest first,
then one `Otras categorías (N)` row summing the rest, then a `Ver todas las categorías` button that
expands the full list in place · And ties keep the built-in category order, then custom categories by name.

### 4. Absent stays absent

Given a side with no records (no ingresos, for example) · Then `Gastos e ingresos` shows only the
side that exists, and that side's category chart is replaced by the existing `Sin datos` wording ·
And no row ever reads `0 €`.

### 5. Scope follows the screen

Given a land's `Resumen` · Then only that land's records count and general gastos stay out (the
standing line stays) · Given the all-lands detail · Then every land's records plus general gastos
count, matching its three figures exactly.

### 6. Category names

Given a gasto in a custom category · Then the row shows the person's name for it · Given an ingreso
restored from an older backup · Then it counts under `Venta de aceituna` as the store already says.

### 7. Large text and narrow screens

Given 360 dp at 2× text · Then labels wrap instead of clipping, amounts never truncate, and the charts
never hide the selector or the figures card.

## Visual design impact

UI involved: yes. Rules: [DESIGN.md](../../../DESIGN.md) "Direction B" (bars, order, top five, colour
`primary` on `surfaceContainerLowest`, 4 dp rounded data end, nothing by colour alone). Components:
`ManijeroCard(Outlined)`, `ManijeroSectionHeader(heading = true)`, `TextButton`; a new internal
presentational bar-row component in the shared component layer if the planner finds it reused by
[`cuaderno_campaign_comparison`](cuaderno_campaign_comparison.brief.md).

## Open for the planner

- Where the per-category totals are computed (likely beside `CuadernoTotals.kt`) and whether the
  all-lands chart reuses `AllLandsController`'s read.
- Whether `Ver todas las categorías` expands in place (preferred) or needs its own route.
