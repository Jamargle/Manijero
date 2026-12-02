# Add a campaña from Ajustes → Campañas

## Source metadata

- `id`: `cuaderno_add_campaign` · `area`: `cuaderno` · `depends_on`: `cuaderno_campaign`, `cuaderno_screens_tidy` · `status` at planning: `not_started`
- User-visible behavior: `Ajustes → Campañas` offers `Añadir una campaña`. The person picks a label not yet stored, sees the 1 March – end of February dates prefilled, may adjust them, and saves. A label already stored or dates that overlap another campaña cannot be saved, with a plain-Spanish reason.
- Verification: focused shared tests for the controller (label choices exclude stored labels, defaults, overlap and duplicate refusals, nothing written until `Guardar`, store failure), the repository write, and the screen states; screenshot captures at 360 dp 2× text; both host compiles. The planner pins exact commands.
- Notes — this is a design brief, not the contract: the planner writes `docs/specs/<id>.md` from it. Owner decisions 2026-12-02, listed below; do not ask the owner again. No owner walkthrough: validator accept is final.

## Owner decisions (2026-12-02)

1. The person can add **any** label `YYYY/YYYY` that is not stored yet, past or future (for example
   `2024/2025` or `2027/2028`), not only the next one.
2. The March default dates for that label are prefilled and editable before saving, with the same
   date fields and validation as the existing date editor on this screen.
3. Existing rules still hold: labels are unique, campañas never overlap
   (`CuadernoRepository.requireCampaignFits`), the label is fixed once created.
4. This is a deliberate scope change to [`docs/constraints/cuaderno.md`](../../constraints/cuaderno.md)
   (the rule that only a saved record may create a campaña). Rewrite that MUST so that a campaña is
   created either by a saved record or by this explicit `Guardar` in `Ajustes → Campañas`; opening,
   reading, retrying, changing a field, or the device day changing still never creates one. Update
   [DESIGN.md](../../../DESIGN.md) "Campañas" to match.

## Non-goals

- No campaña deletion or label change.
- No change to how forms suggest a campaña.
