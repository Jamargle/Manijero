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

## Owner answers to the open questions (2026-12-02)

Every `OPEN Qn` in the spec is decided as follows; treat it as `DECIDED Qn`.

- Q1: (b) the form's campaña selector, defaulting to the date's campaña, which may be created on save if not stored.
- Q2: (a) inclusive edge days.
- Q3: (a) a land already removed at install uses its stored removal date.
- Q4: (a) a part row shows, and sorts by, its campaña's first day.
- Q5: (a) `Terminar` lives in the edit form, with the end date, saved with `Guardar`.
- Q6: (a) keep `parte k de N`, add a line saying it includes the remaining parts; `Cambiar` can clear the ending.
- Q7: (b) refuse when any part would be 0,00 €: `El importe es demasiado pequeño para repartirlo en tantas campañas.`
- Q8: (a) a part with no present land is listed in `Gastos sin terreno`.
- Q9: the proposed copy table is approved as written.
- Q10: (a) a spread gasto never counts in the `Ajustes → Campañas` outside-range warning.
- Q11: (a) refuse an end date in a missing campaña or a gap (`spread_end_date_error`).

## Owner answers after implementation (2026-12-03)

- E1. `Terminar` with an end date in the last campaña is recorded as ended in that last part, with
  the ended note on its row.
- E2. The ending stays tied to the campaña of the end date. Changing the number of campañas or the
  first campaña keeps it there (its part number may change, e.g. part 4 becomes part 3).
- E3. If after such a change the ending campaña is no longer one of the gasto's campañas, `Guardar`
  is refused: `La campaña en la que terminó ya no forma parte de este gasto. Quita el final o cambia los datos.`
- E4. When editing a gasto that has an ending, the form shows `Terminado en la campaña %1$s.`
  above the `Terminar` date field.
- E5. A ticked land the land store does not know is never present: its part goes to the other
  present ticked lands, or to `sin terreno` when none is present.
- E6. Removing a gasto that is both spread and shared shows one note:
  `Se quitará de todas sus campañas y de todos sus terrenos.`
- E7. Part rows (description, else category, as the first text) and `Incluye las partes que faltaban.` are approved as built.
