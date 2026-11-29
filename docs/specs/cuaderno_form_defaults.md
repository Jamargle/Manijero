# Feature spec: cuaderno_form_defaults

## Source metadata

- `id`: `cuaderno_form_defaults` · `area`: `cuaderno` · `depends_on`: `cuaderno_campaign`, `cuaderno_home_tab` (accepted) · `status` at planning: `not_started`
- User-visible behavior: a new `Aceituna entregada` opens with today's date, origin `Vuelo` and the campaña the rule chooses; a new `Gastos` or `Dinero recibido` opens with today's date. Every cuaderno selector uses one campaña rule: the stored campaña whose dates contain today, otherwise the newest stored campaña by label, otherwise today's March campaña draft.
- Verification: focused state, controller and interaction tests for the three forms and for every selector, plus the form screenshots; commands in Focused verification.
- Notes — owner decisions 2026-11-29, settled after the owner rejected the old "same March label" rule: one rule for every selector so a list and its form can never disagree.

## Goal

Stop asking the person for facts the app already knows — the day, the usual origin, the season in progress — so recording a delivery takes fewer decisions and the default campaña is the one they expect.

## Non-goals

- No new record, field, category, store version, backup change, or campaign validation rule.
- No change to what makes a delivery, gasto, or ingreso valid once the person edits it, and no change to totals or the saved amounts.
- No automatic creation of a campaña: a draft is still created only when a record is saved.
- No new screen, route, tab, or top-bar control; `cuaderno_home_tab` owns navigation.
- No "remember last used" preference: defaults are derived from today and the stored campañas only.

## Job story

When I come back from the mill, I want the delivery form already on today, on `Vuelo` and on this season, so I only type the kilos and the prueba.

## Acceptance Scenarios

### 1. A new delivery starts on today, `Vuelo` and the right campaña

Given a stored campaña whose dates contain 29/11/2026 and the app's day is 29/11/2026 · When `Apuntar una entrega` opens · Then the three date fields already read `29`, `11`, `2026`, the `Vuelo` option is selected, and the selector shows that campaña; `Guardar` is enabled as soon as a valid weight is typed.

### 2. The new forms start on today

Given the app's day is 29/11/2026 · When `Añadir un gasto`, `Añadir un gasto general` or `Apuntar dinero recibido` opens · Then its three date fields read `29`, `11`, `2026` and the person can save without touching the date.

### 3. Editing never applies a default

Given a stored delivery dated 03/02/2025 with origin `Suelo` in `2025/2026` · When it is opened with `Cambiar` · Then every field holds exactly the stored value, including the date, the origin and the campaña, even though today is 29/11/2026 and a newer campaña exists.

### 4. The campaña rule, in this order

Given no stored campaña contains today and `2025/2026` and `2027/2028` are stored · Then every selector starts on `2027/2028` (newest by label), not on the March draft and not on insertion order. Given `2026/2027` and `2027/2028` are stored and today is 29/11/2026 · Then every selector starts on `2026/2027`, because it contains today even though `2027/2028` is newer. Given nothing is stored · Then a saving surface offers today's March campaña as the draft it will create on save, and a read-only surface offers no campaña rather than a label it cannot read.

### 5. One rule, everywhere

Given the same stored campañas · When `Aceituna entregada`, `Dinero recibido`, `Gastos`, the all-lands card and detail, a land's `Resumen`, the `Apuntar`/`Añadir` forms and `Ajustes` → `Campañas` are opened in turn · Then all nine start on the same campaña, and changing it on one screen reports the same choice to the others as today.

### 6. A choice the person made survives the form

Given the entregas list is showing `2025/2026` and the person opens `Apuntar una entrega` · Then the form keeps `2025/2026`, and `Cancelar` or a save returns the list to `2025/2026`; a new form never overrides a campaña the person was already viewing.

## Technical approach

- `cuaderno/CuadernoModel.kt`: `CampaignAdvice` loses `SameLabel` and gains `Newest(campaign)`; `adviseCampaign(campaigns, today)` returns `Containing`, else `Newest` (the maximum label among the stored campañas, reusing `CampaignLabel`), else `Suggested`. Labels are compared as text, never by dates or insertion order.
- `cuaderno/CuadernoCampaigns.kt`: `advisedChoice` maps `Newest` to `Stored`; `selectorChoice` keeps its current contract (a `New` draft only where `includeNew` is given, otherwise the newest stored one).
- `cuaderno/EntregasState.kt`: `EntregaFormState.newFor` fills `day`/`month`/`year` from `today` and sets `origin = EntregaOrigin.VUELO`; `fromEntrega` already prefills every stored value and must not change. Replace the KDoc sentence "an origin is never assumed" with the rule above.
- `cuaderno/GastosState.kt`, `cuaderno/IngresosState.kt`: `newFor` fills the three date fields from `today`; `fromGasto`/`fromIngreso` unchanged.
- The controllers already resolve `selected ?: selectorChoice(...)`; no controller change beyond the advice type. `CuadernoRepository.adviseCampaign`, `AllLandsController`, `ProfitabilityController` and `CampaignsController` follow for free and are covered by tests.
- No string, store, or backup change: the fields already exist and only their initial values move.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/CuadernoModel.kt`, `CuadernoCampaigns.kt` — the advice rule.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/EntregasState.kt`, `GastosState.kt`, `IngresosState.kt` — defaults and KDoc.
- `shared/src/commonTest/kotlin/com/jamarglex/manijero/cuaderno/CampaignChoicesTest.kt`, `EntregasStateTest.kt`, `GastosStateTest.kt`, `IngresosStateTest.kt`, `CampaignsControllerTest.kt`, `AllLandsControllerTest.kt`, `ProfitabilityControllerTest.kt`, `CuadernoRepositoryTest.kt` — new cases.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/cuaderno/EntregasScreenInteractionTest.kt`, `GastosScreenInteractionTest.kt`, `IngresosScreenInteractionTest.kt`, `ResumenScreenInteractionTest.kt`, `AllLandsScreenInteractionTest.kt` — defaults and the one rule.
- `shared/src/jvmTest/screenshots/EntregasScreenshotsTest.kt`, `GastosScreenshotsTest.kt`, `CampaignsScreenshotsTest.kt` and the matching `shared/src/androidHostTest/...` — only where the default visibly changes.

## Visual design impact

No new control or copy; three forms simply open filled. `DESIGN.md` records the defaults (today, `Vuelo`, the campaña rule) in the cuaderno forms paragraph, so a future agent does not re-empty a field the owner asked to prefill.

## Durable documentation impact (required)

- `docs/domain-model.md`: update — replace the old "same March label" advice with the confirmed three-step rule.
- `CONTEXT.md`: update — the campaña glossary entry states the default rule.
- `DESIGN.md`: update — form defaults.
- `ARCHITECTURE.md`, `docs/constraints/`, `AGENTS.md`, `docs/risks-and-open-questions.md`: not needed — no boundary, rule, workflow, or open risk changes.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --console=plain :shared:jvmTest --tests 'CampaignChoicesTest' --tests 'EntregasStateTest' --tests 'GastosStateTest' --tests 'IngresosStateTest' --tests 'EntregasScreenInteractionTest' --tests 'GastosScreenInteractionTest' --tests 'IngresosScreenInteractionTest'
./gradlew --console=plain :shared:verifyScreenshots
```
<!-- verify:end -->

Goldens this feature owns: only the form and list frames whose visible default changes (`entregas_*`, `gastos_*`, `ingresos_*`, `campaigns_*`). A frame that shows the same campaña and the same values before and after this feature must stay byte-identical, and the re-record must say which frames moved.

## Appendix

See [`cuaderno_form_defaults.appendix.md`](cuaderno_form_defaults.appendix.md) for research, the plan, evidence and the validator checklist.
