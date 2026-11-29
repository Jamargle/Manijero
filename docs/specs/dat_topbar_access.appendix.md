# Appendix: dat_topbar_access

## Repository research

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/dat/DatLink.kt` — `DAT_TOOL_URL`, the reviewed 2026-11-28 address, and the stateless card that stays on `Ayuda`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/design/navigation/ManijeroTopAppBar.kt` — the row order (back, brand/title, search, menu, privacy), the 48 dp targets, and the preview frames this change extends.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/AppShell.kt` — renders the bar over `surfaceContainerLowest`, owns the insets, and is the only place that can put a notice under the bar.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CuadernoScaffold.kt` — the `footer` slot exists only for the entregas card.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/EntregasScreen.kt` — owns the `failed` flag and passes the card as the footer.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/coverage/CoverageScreen.kt` — the accepted `Ayuda` placement; untouched.
- `docs/specs/dat_link.md` and `docs/archive/specs/dat_link.appendix.md` — the clauses being superseded.
- `docs/constraints/ui-shell.md` `## Official external links` — the rule that already covers failure and honesty.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/dat/DatLinkInteractionTest.kt`, `cuaderno/EntregasScreenInteractionTest.kt`, `screenshots/EntregasScreenshotsTest.kt` — today's pinning tests.

## Implementation plan

1. Add `ManijeroTopBarAction` and its slot to the bar, with light/dark/2× previews and a contrast check.
2. Add `topBarAction`/`topBarNotice` to `AppShell` and render the notice under the divider as a polite callout.
3. Add `datTopBarAction(...)` next to `DAT_TOOL_URL`; wire `App.kt`'s one failure flag on `LandList` and `CuadernoHome`.
4. Remove the `footer` parameter from `CuadernoListScaffold` and the card wiring from `EntregasScreen`.
5. Add the dated superseded note to `docs/specs/dat_link.md`; leave the record and the archived appendix untouched.
6. Update the interaction and navigation tests, re-record only the owned goldens, open each frame.
7. Update `DESIGN.md`, `docs/constraints/ui-shell.md`, `ARCHITECTURE.md` and the DAT risk row; run the focused tier, then the full tier.

## Verification plan

- Interaction: badge on the two tab screens and on no detail route; one tap hands `DAT_TOOL_URL` to a fake handler; a throwing handler shows the notice, keeps the badge usable, and a later success clears it.
- Accessibility: one focusable control, accessible name without the visible word `DAT` repeated, 48 dp target, notice announced politely without moving focus.
- Entregas: the screen ends with its own actions and carries no DAT block.
- Screenshots: `entregas_*` shrink; `land_list_*`/cuaderno frames gain the badge; every `coverage_*` frame is identical.

## Evidence to capture

- `./scripts/init.sh --feature dat_topbar_access` output line per check.
- The exact rendered contrast of the badge label and background in both themes.
- The list of re-recorded goldens, with the `coverage_*` frames proven unchanged.

## Feature evidence

## Validator checklist

- [ ] Badge appears only on `Mis Terrenos` and `Cuaderno`, opens exactly `DAT_TOOL_URL`, and stores/sends nothing.
- [ ] Failure notice is plain Spanish, polite, non-blocking, and clears on a later success.
- [ ] The entregas screen no longer carries the card and `Ayuda` still does, unchanged.
- [ ] `docs/specs/dat_link.md` carries only a dated superseded note; the acceptance record and archived appendix are untouched; `dat_link` stays `accepted`.
- [ ] Contrast, 48 dp target and 2× text hold in light and dark.
- [ ] No sibling feature's behavior was changed.
