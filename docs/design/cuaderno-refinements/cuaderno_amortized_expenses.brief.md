# Spread a large gasto over several campañas

## Source metadata

- `id`: `cuaderno_amortized_expenses` · `area`: `cuaderno` · `depends_on`: `cuaderno_shared_records`, `cuaderno_add_campaign`, `recover_removed_lands`, `cuaderno_campaign_comparison`, `cuaderno_category_charts` · `status` at planning: `not_started`
- User-visible behavior: a gasto such as a 30 000 € truck can be spread over 2–30 campañas. Each campaña's totals, charts, comparison and rentabilidad count only its yearly part, split among the gasto's lands as usual; each campaña's `Gastos` list shows the part (`parte 3 de 10`). `Terminar` moves the remaining parts into the campaña where it ended.
- Verification: focused shared tests for the yearly-part arithmetic, the per-campaña land rules, totals and comparison, `Terminar`, permanent land deletion, store and backup round trips; screenshot captures of the form and a list row at 360 dp 2× text; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract. Owner decisions 2026-12-02 below are final. **The owner does not want invented behaviour:** every case these decisions do not settle (the open questions listed below and any others the planner finds) must be listed in the planner's report as an owner question, not decided in the spec. No owner walkthrough: validator accept is final.

## Owner decisions (2026-12-02)

1. Entry: an option in the normal gasto form, `Repartir en varias campañas`, with the number of
   campañas. Lands, split choice and categories work as for any gasto.
2. Number of campañas: 2 to 30.
3. The person chooses the first campaña: any campaña, earlier or later than the purchase date
   (e.g. a truck bought years ago and still being paid off). Default: the campaña of the gasto's date.
4. What is spread: the gasto's whole total (direct amount, product lines and jornales).
5. Division: equal per campaña; leftover céntimos go to the first campañas, so the parts always sum
   to the total.
6. Totals: each campaña's gastos, rentabilidad, charts and comparison include only its yearly part.
   The full payment is never shown as a cost of the purchase campaña.
7. Future campañas: a part counts only once that campaña exists (created by a saved record or in
   `Ajustes → Campañas`). Saving a spread gasto never creates future campañas.
8. Lists: every campaña's `Gastos` list (land lists and the all-lands lists) shows its own row, for
   example `Camión · parte 3 de 10 · 3 000 € (total 30 000 €)`. `Cambiar` and `Quitar` act on the
   whole purchase.
9. `Comparar hasta la misma fecha`: the whole yearly part counts from the first day of each campaña.
10. Ending early: a `Terminar` action puts all remaining parts into the campaña where it ended.
11. Lands per campaña: only the lands ticked on the gasto, limited in each campaña to those that
    existed in it (added before, not yet removed).
12. `Según el número de olivos`: every campaña uses the tree counts stored at save (no tree-count
    history exists).
13. Permanent land deletion: same re-split as other shared gastos, in every campaña.

14. `Terminar`: the person enters the end date; the campaña containing that date takes all
    remaining parts. The date must fall within the gasto's own campañas.
15. A land shares a campaña's part when it was in the app at any time during that campaña: added
    before the campaña's end and not removed before its start (a land added or removed mid-campaña
    still shares that campaña).
16. A land moved to `Terrenos eliminados` stops sharing the campañas that start after its removal;
    the remaining ticked lands take the full part. A permanent deletion re-splits (rule 13).
17. If none of the ticked lands was present in a campaña, that campaña's part counts only in its
    all-lands totals, as an unassigned (`sin terreno`) gasto.
18. An existing gasto can be turned into a spread one and back with `Cambiar`; turning it off puts
    the full total back in the gasto's own campaña.

19. The stored gasto belongs to its **first** campaña (not the purchase-date one); saving creates
    that campaña if needed, as any record save does.
20. Land history: start keeping each land's removal and recovery dates (a small addition to the
    land store and backup), so a land does not share the campañas it was in `Terrenos eliminados`
    (rules 15–16 apply per removed period). Older land data without history reads as today.
21. Older backup files and data saved before this feature read as ordinary (not spread) gastos.

## Open questions

None known. Any case the rules above do not settle goes in the planner's report as an owner
question; it is not decided in the spec.

## Non-goals

- No residual value, no depreciation methods other than equal parts, no tax treatment.
- Ingresos and entregas are never spread.
