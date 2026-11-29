# Appendix: cuaderno_form_defaults

## Repository research

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoModel.kt` — `CampaignAdvice` (Containing / SameLabel / Suggested), `adviseCampaign`, and the KDoc that states the old "same March label" rule in two places.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoCampaigns.kt` — `advisedChoice`, `selectorChoice`, `storedChoicesNewestFirst` (already label-descending), `campaignCreationChoice`.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CampaignSelector.kt` — the one selector every list and form uses; it only reports the choice.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/EntregasState.kt`, `GastosState.kt`, `IngresosState.kt` — `newFor` leaves the date empty (`EntregaFormState` also leaves `origin = null`) and `from*` prefills stored values.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/{Entregas,Gastos,Ingresos,AllLands,Profitability,Campaigns}Controller.kt` — every caller resolves `selected ?: selectorChoice(...)`, so one rule reaches every surface.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoRepository.kt` — `adviseCampaign(today)` over the stored list.
- `shared/src/commonTest/kotlin/com/jamarglex/manijero/cuaderno/{CampaignChoicesTest,CampaignDatesTest,EntregasStateTest,GastosStateTest,IngresosStateTest}.kt` — today's pinned rules, including `SameLabel` cases that must move.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/cuaderno/{Entregas,Gastos,Ingresos}ScreenInteractionTest.kt` — the form tests that assert empty dates today.

## Implementation plan

1. Change the advice model and `adviseCampaign`; update `advisedChoice`; delete `SameLabel` and its tests; add the containing-wins-over-newer-label and newest-over-insertion-order cases.
2. Fill the three date fields in the three `newFor` functions from `today`; set `origin = VUELO` for a new delivery; fix the KDoc.
3. Confirm `from*` is untouched and add one regression test per form for the stored value that a default could overwrite.
4. Update the form interaction tests and the selector assertions on the lists; re-record only the form frames whose visible default moves.
5. Update `docs/domain-model.md`, `CONTEXT.md` and `DESIGN.md`; run the focused tier, then the full tier.

## Verification plan

- Unit: containment wins; newest by label wins when nothing contains today; March draft only with an empty store; read-only surface with an empty store offers no choice; `CampaignLabel` ordering with two future labels.
- State: new entrega = today + `VUELO` + advised campaña; new gasto/ingreso = today; edit keeps every stored field.
- Interaction: the three forms on a real store; the list → form → list round-trip keeps the viewed campaña.
- Screenshots: only the frames whose visible default changes.

## Evidence to capture

- `./scripts/init.sh --feature cuaderno_form_defaults` output line per check.
- The label pair used for the newest-wins case and the pair used for the containing-wins case.
- The list of re-recorded frames and the ones proven identical.

## Feature evidence

- `./scripts/init.sh --feature cuaderno_form_defaults`: focused jvmTest block and `:shared:verifyScreenshots` passed.
- `./scripts/init.sh --fast`: all 10 checks passed.
- Label pairs: newest-wins `2025/2026` + `2027/2028` (none contains 29/11/2026, either insertion order); containing-wins `2026/2027` (contains today) + `2027/2028`.
- Goldens: no re-record needed; `verifyScreenshots` stays green, so no frame moved (screenshot tests fill their own values).
- Tests moved: `SameLabel` cases replaced by `Newest`; date-missing assertions now clear the prefilled date; the missing-origin interaction test now asserts `Vuelo` stays selected; new interaction test `aNewDeliveryOpensOnTodayAndVueloSoOnlyTheKilosAreTyped`.
- Not run: `--verify` (no Android/Desktop surface or packaging change beyond commonMain state defaults).

## Validator checklist

- [ ] No `SameLabel` branch survives in code, doc comment, or test.
- [ ] A new entrega opens on today, `Vuelo` and the advised campaña; gastos and ingresos open on today.
- [ ] An edit shows the stored date, origin and campaña, not a default.
- [ ] All nine selectors agree on the same campaña in the same store.
- [ ] Nothing is created on open; the March draft is still created only on save.
- [ ] No store, backup, category, or navigation change slipped in.
