# land_expenses — appendix

## Repository research

### Files inspected

- `docs/specs/cuaderno_local_store.md`, `docs/specs/cuaderno_campaign.md` — the store and selector contracts this feature must not re-open.
- `shared/.../cuaderno/CuadernoModel.kt` — `Gasto`, `ProductLine`, `Jornales`, the built-in categories, limits, and derived `totalCents`.
- `shared/.../cuaderno/CuadernoDrafts.kt` — `GastoDraft`, `ProductLineDraft`, `JornalesDraft`, `CategoryDraft`, and the throws an invalid draft raises.
- `shared/.../cuaderno/CuadernoNumbers.kt` — exact decimal parsing and the two refusal messages a form must surface per field.
- `shared/.../cuaderno/CuadernoRepository.kt` — `createGasto`/`updateGasto`/`deleteGasto`, `createCategory`/`renameCategory`, `Done`/`Missing`/`StorageFailed`, and the referential checks that throw.
- `shared/.../cuaderno/CuadernoTotals.kt` — `landTotals`, `campaignTotals`, `null` never `0`.
- `shared/.../cuaderno/CuadernoCampaigns.kt`, `CampaignDates.kt`, `CampaignsState.kt`, `CampaignsController.kt` — the selector, `advisedChoice`, `campaignFit`, `parseCampaignDate`, and the reducer/controller pattern copied here.
- `shared/.../cuaderno/ui/CampaignSelector.kt`, `CampaignsScreen.kt` — the shared selector's parameters, `DateFieldsRow`, callout and save/cancel layout, `usesLargeText()`.
- `shared/.../lands/LandListScreen.kt` — `LandRow` (name, `LandDetails`, `Editar`, `Quitar`), merged semantics, and preview fixtures; the card is the app's land surface.
- `shared/.../App.kt`, `AppNavigation.kt` — destination enum, title/back/section mappings, `remember`-scoped controllers, `onOpenBackup`/`onOpenCampaigns` injection pattern.
- `DESIGN.md` "Shared component layer", "Layout and interaction", "MVP surface intent", "Accessibility and validation".
- `.agents/skills/android-compose-components/SKILL.md` — parameter design, no local domain state, previews per state, string resources.
- `docs/constraints/cuaderno.md` — units, derived totals, `Sin datos`, campaña creation, locality.
- `shared/src/commonTest/.../cuaderno/CuadernoTestFixtures.kt` — `MemoryCuadernoStorage`, `testCuadernoRepository`, draft builders.
- `docs/screenshot-regression.md` — golden counts (Desktop 50, Android 42) and the record/verify commands.

### Existing patterns to follow

- One controller per screen, `mutableStateOf` state, pure `reduce`, guarded `snapshot()`, payload-free notices (`CampaignsController`).
- Refusals are validated before the repository when the message must name a field; the repository throws, so pre-checks are mandatory.
- Detail routes hide the tab bar, show an up arrow and the route title as the one heading; forms add `Cancelar`/`Guardar` full width from 1.5× text.
- Every screen is one `ManijeroScreen` scroll; empty and unreadable states are callouts, not blank screens.
- Compose interaction tests live in `jvmTest`, screenshots in `jvmTest`/`androidHostTest` with goldens recorded then verified.

### Current gaps

- No land detail route exists: the land surface is the `LandRow` card, so the owner's "land detail screen" is realised as a block on that card (decision 1).
- No money, litre, kilo, or percentage formatter exists anywhere; `formatHectares`/`formatTreeCount` set the style (decimal comma, space groups, no trailing zeros).
- `DateFieldsRow` is `private` in `CampaignsScreen.kt`; it must move to a shared file before three more forms use it.
- No screenshot suite, preview, or test covers a record list or form, and the land-card capture set has no cuaderno block.

## Decisions taken while planning

1. **The cuaderno buttons live on the land card, not a new hub.** A hub would add a tap and a screen the owner did not ask for; the card keeps one predictable place per land. Risk: a land card is now ~2 rows taller, and the entries need a `FlowRow` to survive 2× text.
2. **Shared scaffold, separate screens.** The frame, campaña choice, error vocabulary, and formatting are shared; each form keeps its own fields and reducer. A generic field engine would cost more code than it saves and would hide the per-field Spanish messages. Risk: both features must agree on the scaffold's parameter list and `CuadernoEntry` values; the sibling contract fixes them.
3. **The list header never shows a total for an empty list** (no `0 €`), matching `null` = `Sin datos` in the store.
4. **Delete is an inline danger callout inside the row**, not a dialog or a route: one open confirmation at a time, no navigation, and the question names the record. Risk: a 2× text card grows while the confirmation is open.
5. **A new category is written only with a valid gasto's save**, so a cancelled form leaves no orphan category; a failed gasto write after a successful category write leaves the new category, which is harmless and visible next time.
6. **No search, month grouping, or paging in this batch**; the header states the count so a long list is measurable. Risk recorded in `docs/risks-and-open-questions.md`.
7. **`Resumen` is not added here.** `land_profitability` appends `CuadernoEntry.RESUMEN` and owns the totals screen; reserving an unused enum value now would render nothing and only invite a dead button.
8. **Campaña total vs land total.** The header uses the land's gastos for the viewed campaña only (`landTotals`), excluding general gastos, which do not exist in this batch but will after `all_lands_summary`.

## Implementation plan

1. Add `CuadernoFormat.kt` with `formatCents`, `formatLitres`, `formatKilos`, `formatPercent`, and `CuadernoFormatTest` for grouping, decimals, and non-zero handling.
2. Add `GastosState.kt`: list state, form state, field problems, product-line add/remove, jornales toggle, computed `totalCents`, delete-confirmation state; test with `GastosStateTest`.
3. Add `GastosController.kt`: `open(landId, landName)`, `selectCampaign`, `startAdd`, `startEdit(id)`, `save`, `askDelete(id)`, `confirmDelete`, `cancelDelete`, `cancelForm`; notices are cleared by the next action instead of a dismiss action; test with `GastosControllerTest` over `MemoryCuadernoStorage`.
4. Move `DateFieldsRow` to `cuaderno/ui/DateFieldsRow.kt` unchanged; update `CampaignsScreen.kt` imports and re-run its tests and goldens.
5. Add `CuadernoScaffold.kt` (list and form frames) and `LandCuadernoButtons.kt` with `CuadernoEntry.GASTOS`.
6. Add `GastosScreen.kt`: list (header, rows, empty, unreadable, delete callout) and form (selector, date, category with create/rename, description, amount, product lines, jornales, importe line, notices).
7. Wire `LandListScreen` (`onOpenGastos`, block, previews) and `App.kt`/`AppNavigation.kt` (`Gastos`, `AddGasto`, `EditGasto`), extending `AppNavigationTest` and `LandCuadernoButtonsTest`.
8. Add the copy of the contract's table; keep `strings.xml` changes to those keys.
9. Add `GastosScreenInteractionTest` (blank row dropped, refusal keeps values, delete confirm/cancel) and the two screenshot classes; record goldens, then verify.
10. Update the durable docs listed in the contract and the golden counts.

## Verification plan

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*'` — new and existing cuaderno suites pass, including campaign goldens' interaction tests.
- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — land-card block and route/back mappings.
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — both hosts compile with the new routes.
- `./gradlew :shared:verifyDesktopScreenshots --tests '…LandListScreenshotsTest' --tests '…GastosScreenshotsTest'` and `…:shared:verifyAndroidScreenshots --tests '…LandListAndroidScreenshotsTest' --tests '…GastosAndroidScreenshotsTest'` — two new captures per host (list light at 900×1000 dp; form at 360 dp with 2× text on a tall viewport so every field and the stacked actions fit) and the land-list goldens re-recorded once to include the block; no other golden changed.
- Manual: 360×800 dp at 2× text — the land card block wraps, the form's `Guardar`/`Cancelar` stack, no field clips; keyboard-only Desktop pass over the form and the delete callout.
- E2E: none to add. The journey is local UI over an on-device store with no service call; there is no device E2E harness for local cuaderno screens, and the Compose interaction tests plus host goldens cover the same steps. Justify in evidence if the validator expects otherwise.

## Evidence to capture

- `CuadernoFormatTest`, `GastosStateTest`, `GastosControllerTest` results, with the refusal cases named.
- `GastosScreenInteractionTest` and `LandCuadernoButtonsTest` results.
- The two new golden names per host and confirmation that no other golden changed.
- One manual line for the 2× text compact pass and one for the keyboard pass.

## Feature evidence

### 2026-11-29 — implementation and self-verification

- `./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.cuaderno.*' --tests 'com.jamarglex.manijero.lands.*' --tests AppNavigationTest` — passed: `GastosStateTest` 11, `GastosControllerTest` 15, `CuadernoFormatTest` 5, `GastosScreenInteractionTest` 7, `LandCuadernoButtonsTest` 3, `AppNavigationTest` 27, plus the existing cuaderno and lands suites.
- `./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin` — passed.
- `./gradlew :shared:verifyDesktopScreenshots --tests '…LandListScreenshotsTest' --tests '…GastosScreenshotsTest'` — passed. New `gastos_list_light`, `gastos_form_large_text`; changed `land_list_light`, `land_list_search_filtered`, `land_list_recovery_light`, `land_list_recovery_dark` (the block on populated cards) and each opened after recording.
- `./gradlew :shared:verifyAndroidScreenshots --tests '…LandListAndroidScreenshotsTest' --tests '…GastosAndroidScreenshotsTest'` — passed. New `gastos_list_light` at 900×1000 dp and `gastos_form_large_text` at 360 dp with 2× text; changed `land_list_search_filtered`, `land_list_recovery_light`, `land_list_recovery_dark`; `land_list_light` ends above the block and stayed unchanged.
- `./scripts/init.sh --feature land_expenses` — focused tier passed (all four spec command lines).
- `./scripts/init.sh --fast` — 10/10 offline checks; shared host tests 735 passed, 0 failed; backend 3526 passed, 137 skipped.
- `./scripts/init.sh --verify` — fast tier, quality gate (fixtures MRR 0.8571, reviewed sample 0.8333, abstention 5/5) and full Android/Desktop tier passed.
- Rendered check: the 2× form golden on both hosts shows every field plus the stacked `Cancelar`/`Guardar`; the list golden shows `Total de gastos: 1 698,00 €` and `3 apuntes` over newest-first rows. The keyboard journey (form fields, category menu, in-row delete confirmation) is covered by the Desktop interaction tests; no real device, screen-reader, or owner review was run here.

### 2026-11-29 — repair after the validator's `revise`

- D1 — `descriptionProblem` (`TOO_LONG` over 120 trimmed characters) refuses before the write and marks the description field with `La descripción es demasiado larga. El máximo son 120 caracteres.`; the field shows `Máximo 120 caracteres.` as its supporting hint. `GastosStateTest` 14 and `GastosScreenInteractionTest` 12 (120 saved with the limit hint asserted, 121 refused with the hint, the caution and the field marked, `No se ha podido guardar.` absent, still zero gastos; then the same form at 120 saves).
- D2 — `MAX_PRODUCT_NAME_LENGTH`/`MAX_UNIT_LENGTH` become `TOO_LONG` problems with the limit in the sentence, and a product/jornales pair that rounds to no céntimo becomes `NO_AMOUNT` on the price field; `GastosStateTest` pins 60/61 and 20/21 plus both `0,001 × 0,01` cases, and two interaction tests assert the rendered sentence is present while nothing is stored.
- D3 — `GastosControllerTest.theListTotalIncludesProductLinesAndJornales` (products + jornales seeded, `totalCents == 18 600`) and `GastosScreenInteractionTest.productsAndJornalesShowTheirExactTotalInTheList` (saved through the form, rendered `Total de gastos: 186,00 €` and `1 apunte`, stored total 18 600). The `it.gasto.amountCents ?: 0L` mutation now fails both.
- D4 — `GastosScreenshotFixtures.list` is newest-first (3/2/2027, 9/11/2026, 2/4/2026); only the two `gastos_list_light` goldens were re-recorded for it, and the pixel diff changes only the row bands at y 257–602 (0.58 % Desktop, 0.52 % Android) — the total card above and the primary action below are byte-identical.
- D1 golden side effect: the new description hint reflows the `gastos_form_large_text` capture below y 1078 (Desktop) / 940 (Android), which is why that golden was re-recorded on both hosts too; nothing above the description field changed.
- O1 — an unreadable store renders only the read-failure callout and `Reintentar`; the selector is not mounted, so `Todavía no hay campañas.` can no longer appear. Pinned by `anUnreadableStoreSaysItCannotOpenInsteadOfClaimingThereAreNoCampaigns` (retry then shows the empty-campaña sentence).
- O2 — a `LabelTaken`/`Overlaps` campaña fit sets `GastoCampaignProblem` and a Caution callout naming the campaña to choose, never `storageFailed`; `aCampaignThatCannotBeCreatedNamesTheCampaignToChooseInsteadOfRetrying`.
- O3 — a campaña or category a save has already created becomes the form's own selection, so a retry writes only the gasto; `aRetryAfterACreatedCategoryAndAFailedGastoWriteSucceeds` fails the third write and then saves one gasto, leaving one campaign and one category.
- Docs — `DESIGN.md` "MVP surface intent" now names the two new refusal families (a length limit shown before typing and named when refusing; a product or jornales total below one céntimo saying which number to raise); the spec copy table, `docs/constraints/cuaderno.md` and `docs/screenshot-regression.md` carry the same rules once each.
- `./scripts/init.sh --feature land_expenses` — passed all four spec command lines; `GastosControllerTest` 18, `GastosStateTest` 14, `GastosScreenInteractionTest` 12.
- `./gradlew :shared:verifyScreenshots` — passed: every Desktop and Android capture matched; the only goldens that differ from `HEAD` are the four gasto ones above.
- `./scripts/init.sh --fast` — passed: 10/10 offline checks; shared host tests 746 passed, 0 failed; backend 3526 passed, 137 skipped.
- `./scripts/init.sh --verify` — passed: fast tier, quality gate (fixtures MRR 0.8571, reviewed sample 0.8333, abstention 5/5) and full Android/Desktop tier.

### Implementation deltas vs the plan

- `CuadernoFormScaffold` takes `intro: String` already formatted, because `gastos_intro` carries `%1$s`; `CuadernoListScaffold` models empty/absent with nullable `header`/`rows` so no total renders for an empty list.
- `GastosController.open(landId, landName)` names the land in the intro and in the empty sentence.
- `Apunta un importe, un producto o los jornales.` is rendered as the `Importe` field's error after a refused save; the plan listed the key but not its placement.
- `dismissNotice` was not needed: the next list action already clears the one notice.
- Repair: `CuadernoFieldProblem` gains `TOO_LONG` and `NO_AMOUNT`, and `GastoFormValidation` gains `descriptionProblem`; the campaña refusal lives in `GastoFormState.campaignProblem` and is rendered inside the caller's `fields`, below the selector, so the shared form scaffold keeps the parameter list the sibling spec pins.
- Repair: `CuadernoListScaffold` renders the selector only when the store was read, so its signature is unchanged while the unreadable state stops inventing `Todavía no hay campañas.`.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected, `Resumen` and general gastos absent.
- [ ] Acceptance scenarios pass, with evidence; every refusal keeps typed values and writes nothing.
- [ ] The shared scaffold and land-entry files exist with the parameter names the sibling spec expects.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature land_expenses`.
- [ ] Durable documentation impact followed; nothing restated across files.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly.
