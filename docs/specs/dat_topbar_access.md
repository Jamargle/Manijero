# Feature spec: dat_topbar_access

## Source metadata

- `id`: `dat_topbar_access` · `area`: `client` · `depends_on`: `dat_link`, `cuaderno_home_tab` (accepted) · `status` at planning: `not_started`
- User-visible behavior: a compact `DAT` badge sits in the top bar of `Mis terrenos` and of `Cuaderno`; one tap opens the Junta de Andalucía's official DAT tool in the browser, and if the browser cannot be opened a short notice under the bar says so in plain Spanish. The explanatory card is no longer on `Aceituna entregada` and stays unchanged on `Ayuda`.
- Verification: the DAT interaction suite with a fake URI handler, the entregas and coverage interaction suites, the top-bar navigation suite and the re-recorded top-bar, land-list, cuaderno and entregas screenshots; commands in Focused verification.
- Notes — owner decisions 2026-11-29: this feature **supersedes** two clauses of the accepted `dat_link` contract (the card's placement on the entregas screen and "no new destination"); the accepted record is not rewritten, a dated note is added instead. `dat_link` stays `accepted`.

## Goal

Make the one official external tool reachable in one tap from the two screens where the person works, without the long card taking the place of the entregas list, and without ever implying the app fills, signs, or sends a DAT.

## Non-goals

- No DAT creation, signing, upload, storage, validation, drafting, prefill, status, or figure; `CONTEXT.md` already places issuance outside the MVP.
- No second address, menu entry, `Ajustes` row, `⋮` item, or settings toggle; the badge is the only new control.
- No network request, no `expect`/`actual`, no platform code: only `LocalUriHandler`.
- No change to the `Ayuda` card, its copy, or the three-section disclosure there.
- No change to the cuaderno store, land store, records, or totals.

## Job story

When I need the transport document, I want the Junta's page one tap away from whatever cuaderno screen I am on, so I do not have to search for it and I can see at a glance that Manijero has not filled anything in.

## Acceptance Scenarios

### 1. One badge, one address, one tap

Given `Mis terrenos` or `Cuaderno` · When the top bar is shown · Then it carries one `DAT` badge whose accessible name is `Abrir en el navegador la herramienta oficial del DAT de la Junta de Andalucía`, and activating it hands `LocalUriHandler` exactly `DAT_TOOL_URL` and writes, sends, and stores nothing.

### 2. It reads in both themes and at 2× text

Given light or dark theme and 1× or 2× text · Then the badge keeps at least 4.5:1 contrast between its label and its own background and at least 3:1 between its background and `surfaceContainerLowest`, keeps a 48 dp touch target, and never pushes the title, the search action, the menu or the privacy action off the bar; at 2× text the title truncates before the badge does.

### 3. Only where it belongs

Given any detail route (`Aceituna entregada`, `Dinero recibido`, `Gastos`, `Resumen`, the forms, `Ayuda`, `Ajustes`, `Asistente`) · Then no badge is shown; the two tab screens show it, and `Ayuda` keeps its existing card as the only DAT block there.

### 4. The browser cannot open

Given a platform whose URI handler throws · When the badge is activated · Then the app does not crash, a polite one-line notice under the top bar says `No se ha podido abrir el navegador. Abre tu navegador y busca «DAT Junta de Andalucía».`, the badge keeps its focus and stays usable, and the notice clears on the next successful open.

### 5. The entregas screen is the list again

Given one land with two entregas · When `Aceituna entregada` is shown · Then the screen ends with its own totals, rows and `Apuntar una entrega`, with no DAT card, no extra heading, and no DAT figure or success state anywhere on it.

### 6. The accepted DAT contract is amended, not rewritten

Given `docs/specs/dat_link.md` and its archived appendix · When this feature is finished · Then the spec carries a dated note saying that the placement, the failure notice and the "no new destination" clause are superseded here, its acceptance record and archived appendix are untouched, and `feature_list.json` still lists `dat_link` as `accepted`.

## Technical approach

- `ManijeroTopAppBar.kt`: new `internal data class ManijeroTopBarAction(val label: String, val description: String, val onClick: () -> Unit)` and an optional parameter. It renders as one `TextButton`-based pill immediately after the title, before the search action and the `⋮` menu: `Surface(shape = pill, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)` around a `Text(label)` inside a 48 dp `IconButton`-sized target. The bar is the only owner of its layout; the action is dropped when `description` is blank, because an unnamed control is not acceptable.
- `AppShell.kt`: new `topBarAction: ManijeroTopBarAction? = null` and `topBarNotice: String? = null`. The notice renders as a `ManijeroCallout(Caution)` directly under the divider, outside the content padding, and is already a polite live region; it never replaces the action.
- `App.kt`: one `var datFailed by remember { mutableStateOf(false) }` and one `openDat()` that sets the flag only on failure; the action is passed on `LandList` and `CuadernoHome`, its `label` is `DAT`, its `description` is `stringResource(dat_link_open_description)`, and `topBarNotice` is the failure string only while `datFailed`.
- `dat/DatLink.kt`: keep `DAT_TOOL_URL` and `DatLinkCard` for `Ayuda`; add the one builder for the top-bar action so the address and the accessible name live in one file.
- `cuaderno/ui/CuadernoScaffold.kt`: remove the `footer` parameter and its doc; `cuaderno/ui/EntregasScreen.kt`: remove the failure state, the card and the footer argument.
- `coverage/CoverageScreen.kt`: unchanged — its card is the accepted `Ayuda` block.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/design/navigation/ManijeroTopAppBar.kt` — action type, slot, previews.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/AppShell.kt` — action and notice plumbing.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/App.kt` — failure flag and the two screens.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/dat/DatLink.kt` — top-bar action builder; card unchanged.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CuadernoScaffold.kt`, `cuaderno/ui/EntregasScreen.kt` — remove the footer and the card.
- `shared/src/commonMain/composeResources/values/strings.xml` — the badge label; the description and the failure line are reused.
- `docs/specs/dat_link.md` — dated superseded note only.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/dat/DatLinkInteractionTest.kt`, `cuaderno/EntregasScreenInteractionTest.kt`, `navigation/UpNavigationInteractionTest.kt`, `screenshots/EntregasScreenshotsTest.kt`, `AppShellScreenshotsTest.kt`, `LandListScreenshotsTest.kt`, `AllLandsScreenshotsTest.kt` and the matching `shared/src/androidHostTest/...` — update.

## Visual design impact

One new top-bar control and one new notice placement. No new icon: the visible label is the word `DAT`, the same word the person already met in `Ayuda`. `DESIGN.md` records the badge (size, contrast, position), the notice under the bar, and that the entregas screen lost the card. Copy: badge `DAT`; accessible name and failure line reuse `dat_link_open_description` and `dat_link_open_failed` verbatim.

## Durable documentation impact (required)

- `docs/specs/dat_link.md`: update — dated superseded note; never rewrite the accepted record.
- `DESIGN.md`: update — top-bar action pattern and the notice slot; remove the entregas card from the MVP surface list.
- `docs/constraints/ui-shell.md`: update — `## Official external links` gains the top-bar badge rule (only tab screens, one address, polite failure notice, clears on success).
- `ARCHITECTURE.md`: update — the one external-link seam now surfaces as a top-bar action.
- `docs/risks-and-open-questions.md`: update — the existing DAT-mistaken-for-issuance row notes the badge and that a Junta site change breaks both entry points.
- `AGENTS.md`, `CONTEXT.md`, `docs/domain-model.md`: not needed — no workflow, term, or repository rule change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --console=plain :shared:jvmTest --tests 'DatLinkInteractionTest' --tests 'EntregasScreenInteractionTest' --tests 'CoverageContentTest' --tests 'UpNavigationInteractionTest'
./gradlew --console=plain :shared:verifyScreenshots
```
<!-- verify:end -->

Goldens this feature owns: `entregas_list_*` on both hosts (the card is gone), the `land_list_*` and cuaderno frames that show the top bar (badge added), and the top-bar component previews; every `coverage_*` frame must be byte-identical. Each re-recorded frame is opened before committing.

## Appendix

See [`dat_topbar_access.appendix.md`](dat_topbar_access.appendix.md) for research, the plan, evidence and the validator checklist.
