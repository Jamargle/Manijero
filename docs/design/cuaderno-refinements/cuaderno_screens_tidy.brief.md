# Tidy Mis terrenos and Cuaderno, and keep every record list in date order

## Source metadata

- `id`: `cuaderno_screens_tidy` · `area`: `cuaderno` · `depends_on`: `lands_list_lands_first`, `cuaderno_home_tab`, `cuaderno_campaign_comparison` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: `Mis terrenos` loses its big heading and shows `Terrenos eliminados` after the last land card. `Cuaderno` loses its `Cuaderno de campaña` heading and reads top to bottom: campaña selector, the all-lands section, the per-land section; on a phone the two sections fold. Every gasto, ingreso and entrega list is in one stated date order.
- Verification: focused shared tests for the list order rule on every list, and for the fold state of the two Cuaderno sections; screenshot captures of both screens at 360 dp 2× text and wide; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-02, listed below; do not ask the owner again. No owner walkthrough: validator accept is final. Update [DESIGN.md](../../../DESIGN.md) "Mis terrenos" and the Cuaderno home rules where they describe the removed headings or the old order.

## Owner decisions (2026-12-02)

1. `Mis terrenos`: remove the big `Mis terrenos` text at the top of the content (the top bar already
   carries the title). The one-line description under it stays.
2. `Mis terrenos`: move the `Terrenos eliminados` link from above the lands to below the last land
   card, clear of the floating `Añadir terreno` at any text size. It stays outside the land search
   filter, as today.
3. `Cuaderno`: remove the `Cuaderno de campaña` heading. The description line stays.
4. `Cuaderno` order: the campaña selector and its scope line first (out of the all-lands card, still
   driving the all-lands figures), then the all-lands section (`Cuaderno de todos tus terrenos`
   figures and `Ver el desglose por terreno`), then the per-land section.
5. On phone width (below `WideWindowBreakpoint`) both sections fold and **both start open**
   (owner revision 2026-12-02; it replaced "per-land starts folded"). Each header is a 48 dp button that announces
   open/closed to screen readers. The fold state survives navigation while the app is open. On wide
   windows nothing folds. A focus request for a land (`focusLandId`) opens the per-land section first.
6. Sort order: the owner saw an order that looked wrong but could not say where. Audit every record
   list (a land's `Gastos`, `Aceituna entregada`, `Dinero recibido`, and the all-lands general
   gastos list) and apply one rule everywhere: newest date first; on the same date, the most
   recently entered first (stored order reversed, since records carry no creation time). Pin the
   rule with a test per list.

## Non-goals

- No change to totals, charts, comparison, forms, or record storage.
- The add actions on the all-lands section belong to `cuaderno_shared_records`, not here.
