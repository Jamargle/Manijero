# Gastos and dinero recibido that apply to one or several lands

## Source metadata

- `id`: `cuaderno_shared_records` · `area`: `cuaderno` · `depends_on`: `cuaderno_screens_tidy`, `cuaderno_add_campaign`, `cuaderno_backup`, `cuaderno_income_categories`, `all_lands_summary` · `status` at planning: `not_started`
- User-visible behavior: every gasto and every dinero recibido names the lands it applies to. One land is an ordinary land record; several lands is a shared record, split equally or by tree count, and each land's share counts in that land's totals. The all-lands section of `Cuaderno` gains `Añadir gasto` and `Añadir dinero recibido` next to `Ver el desglose por terreno`, and the all-lands detail puts its add action in the top bar.
- Verification: focused shared tests for the split arithmetic (céntimo remainders, per-tree), totals and breakdown invariants, store and backup migration (old general gastos, old backup files), permanent land deletion re-split, list rows, and the forms' land checklist and defaults; screenshot captures of both forms and a land list with a shared row at 360 dp 2× text; both host compiles. The planner pins exact commands. This feature is large: the planner may split the implementation plan into ordered steps, but it stays one feature.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-02, listed below; do not ask the owner again. No owner walkthrough: validator accept is final.

## Owner decisions (2026-12-02)

### Model and totals

1. A gasto and an ingreso each carry one or more target lands (replacing today's `landId`, where a
   general gasto had `null`). Entregas are unchanged: one land each.
2. With several lands, the person chooses the split: `A partes iguales` or `Según el número de
   olivos`. The per-land shares are computed at save and **stored**, so a later tree-count edit never
   changes a saved record. Equal split hands leftover céntimos to lands in a stable order, so shares
   always sum to the amount (100 € over 3 → 33.34 + 33.33 + 33.33).
3. `Según el número de olivos` cannot be saved while any ticked land has no tree count: the form
   names the land and says its trees must be added first.
4. Each land's totals, rentabilidad, Resumen charts and comparison include its shares. The all-lands
   totals count each record once. The per-land breakdown rows sum to the all-lands totals, so the
   separate general-gastos row goes away. A land in `Terrenos eliminados` keeps its share (its row
   still reads `Terreno quitado`).
5. A land deleted permanently is dropped from every shared record and the full amount is re-split
   among the remaining lands (equal again, or by their stored tree counts); a record left with no
   land is deleted, as a single-land record is today.

### Migration

6. The store format and the backup format each gain one version. Every stored general gasto (no
   land) becomes a shared gasto over the lands whose creation date (`createdAtEpochMillis`) is on or
   before the gasto's date, split equally; when no land existed by that date, over every active
   land. Older backup files import with the same rule. Land totals will change for people who had
   general gastos; that is intended.

### Forms

7. One gasto form and one ingreso form, each with `¿A qué terrenos corresponde?`: every active land
   is listed with a checkbox.
   - Opened from a land's screen: that land is ticked.
   - Opened from the all-lands section or detail: the lands created on or before the record's date
     are ticked (the record's date, not the moment of saving); later-created lands are listed
     unticked and can be ticked. When that leaves none ticked, no land is pre-ticked by date: the
     person ticks them.
   - Changing the date re-applies the date pre-ticks only while the person has not touched a box.
   - The split choice appears only with two or more lands ticked, with a preview of each land's share.
8. Shared dinero recibido uses the same seven ingreso categories as single-land income.

### Lists and entry points

9. A land's `Gastos` and `Dinero recibido` lists show the shared records that include it, marked
   `General`, with that land's share; tapping one opens the same form with all its lands (editable
   from any list). A record with one land has no `General` mark.
10. The all-lands detail lists shared gastos and shared dinero recibido, and its add action
    (gasto or dinero recibido) moves from the bottom of the screen to the top bar.
11. The Cuaderno all-lands section gets `Añadir gasto` and `Añadir dinero recibido` next to
    `Ver el desglose por terreno`; both open the form with the all-lands defaults.
12. No extra add button on the per-land section: target lands are chosen in the form.

### Rules to rewrite

13. [`docs/constraints/cuaderno.md`](../../constraints/cuaderno.md): the MUSTs that keep general
    gastos out of land totals, the breakdown row and charts (store totals, all-lands breakdown,
    category charts, rentabilidad) are replaced by the shared-share rules above. Update
    [DESIGN.md](../../../DESIGN.md) all-lands, Resumen, Gastos and Dinero recibido sections to match.

## Non-goals

- No sharing for entregas; no split by hectares; no land "owned since" date.

## Owner revision (2026-12-02, after first acceptance)

These replace any earlier planner choice that disagrees. Do not invent fallbacks the owner has not
decided: when a case is not covered here, stop and ask.

14. The all-lands add actions (Cuaderno all-lands section and the all-lands detail top bar) read
    `Añadir ingreso` instead of `Añadir dinero recibido`. Other `dinero recibido` wording stays.
15. With no active land, adding a gasto or an ingreso is not allowed anywhere: the add actions say
    why (a land must be added or recovered first) instead of opening a form. Existing records whose
    lands are all in `Terrenos eliminados` can still be edited (keeping those lands) and removed.
16. Migration (store and backup import): an old general gasto goes to the lands created on or
    before its date, else to every active land. When there is **no active land**, it is **kept
    unassigned**, as today's general gasto: counted only in the all-lands totals (its own row in
    the breakdown, shown only when such gastos exist), never split among removed lands, never
    dropped. It gets lands when the person edits it once a land exists.
17. A land's creation day is the **device's local calendar day** of `createdAtEpochMillis`, not UTC.
18. `Según el número de olivos`: show the missing-tree-count problem as soon as it can be known —
    when that split is chosen or a land without trees is ticked while it is chosen — not only at
    `Guardar`.
19. Unassigned gastos (item 16) are listed in their own section `Gastos sin terreno` on the all-lands
    detail, shown only while such gastos exist, not in the shared list.
20. Editing an unassigned gasto while there is still no active land is allowed: the other fields
    can be changed and saved, and it stays unassigned until a land exists. Once a land exists,
    saving it needs at least one ticked land, as for any record.
