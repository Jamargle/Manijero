# Feature spec: dat_link

## Source metadata

- `id`: `dat_link` · `area`: `client` · `depends_on`: `land_entregas_income`, `coverage_and_help` · `status` at planning: `not_started`
- User-visible behavior: the `Aceituna entregada` screen and `Ayuda` each show one card that says what the DAT is and opens the Junta de Andalucía's official DAT tool in the browser. The app never creates, signs, stores, validates, or claims to file a DAT.
- Verification: one focused Compose interaction test with a fake URI handler, plus the screenshot suite because two captured screens gain the card.
- Notes: owner decisions 2026-11-28 (browser link only; the `Aceituna entregada` screen and `Ayuda`; no new tab or settings entry; plain Spanish for someone who does not know what the DAT is). Addresses reviewed on 2026-11-28 are pinned in `DatLink.kt`; the Junta source and its reviewed date are cited in Technical approach.

### Superseded placement note — 2026-11-29

[`dat_topbar_access`](dat_topbar_access.md) supersedes this spec's original placement on `Aceituna
entregada` and its “no new tab, destination, or settings entry” clause only as to an additional entry
point: the compact `DAT` badge adds a shortcut in the `Mis terrenos` and `Cuaderno` top bars while
retaining the same external `DAT_TOOL_URL`. It opens that URL in the browser and creates no in-app
destination, tab, or settings route. The explanatory card remains on `Ayuda`, and a failed open is
announced below the bar. The plain-Spanish explanation and boundary that Manijero never issues a DAT
remain as specified here.

## Goal

Let a person who is carrying olives to the mill or the cooperative reach the Junta's own DAT tool from the screen where their entregas live, with no doubt about who fills, signs, and sends it.

## Non-goals

- No DAT creation, signing, upload, storage, validation, drafting, prefill from the cuaderno, or status tracking; `CONTEXT.md` and `docs/domain-model.md` already place DAT issuance outside the MVP, and this feature does not move that line.
- No new tab, destination, `Ajustes` entry, or `⋮` menu item; no new settings row.
- No network request by the app: the only thing that happens is the platform opening the URL in the browser.
- No legal claim about obligations, deadlines, penalties, or scope, and no wording that the app filled anything in.
- No change to the cuaderno store, the land store, or any record.

## Job story

When I have loaded olives and need the transport document, I want to reach the Junta's official page from the screen where my entregas are, so I do not have to search for it and I know for sure the app has not signed anything for me.

## Acceptance Scenarios

### 1. The button opens the official tool

Given the card is shown · When the person activates `Abrir la herramienta de la Junta` · Then the platform URI handler is given exactly `https://ws142.juntadeandalucia.es/agriculturaypesca/dat/bienvenido.xhtml`, the browser opens, and the app writes, sends, and stores nothing.

### 2. Someone who does not know the DAT understands it

Given a person who has never heard the word DAT · When they read the card · Then two short sentences say that the DAT is the document that travels with the olives and that the Junta de Andalucía has an official tool to fill it in, and one sentence says plainly that Manijero does not fill it, sign it, or send it — that the person does that themselves in the browser.

### 3. The browser cannot open

Given a platform whose URI handler fails (no browser, no AWT BROWSE support) · When the button is activated · Then the screen does not crash, a `Caution` line says the browser could not be opened and tells them to open it themselves and search `DAT Junta de Andalucía`, and the button stays usable so a later tap can succeed and clear the line.

### 4. It never looks like the app computed or sent anything

Given one land with two entregas · When `Aceituna entregada` is shown · Then the card is the last block of the screen, below the totals card, below the rows and below `Apuntar una entrega`, and it carries no figure, no date from the cuaderno, no count, and no success state; on that screen the app's own numbers are only above it.

### 5. One card, two places, same copy

Given `Ayuda` and a land's `Aceituna entregada` · When either is shown · Then both render the same card with the same heading and sentences, `Ayuda` placing it after `Dónde pedir ayuda` and before `Ver bienvenida`, and neither screen adds a second way out or a new destination.

### 6. Screen reader and keyboard

Given a keyboard and a screen reader · When the person reaches the card · Then the heading is a real heading in the reading order, the two explanatory sentences are one merged node read as a paragraph, the button is one focusable control with the visible label `Abrir la herramienta de la Junta` and the accessible description `Abrir en el navegador la herramienta oficial del DAT de la Junta de Andalucía`, it is reachable with Tab, activated with Enter or Space, keeps visible focus, is at least 48 dp tall, and the failure line is announced politely without moving focus.

## Technical approach

- New `com.jamarglex.manijero.dat.DatLink` holds `DAT_TOOL_URL` (the reviewed telematic address) and `DatLinkCard(failure: Boolean, onOpen: () -> Unit)`. `CoverageScreen` and the entregas screen own the flag and the callback; the card is stateless and holds no literal copy — every string comes from `strings.xml`. Inside it, the two sentences are one `semantics(mergeDescendants = true)` paragraph, and the failure callout carries `Modifier.semantics { liveRegion = LiveRegionMode.Polite }`, the repo's convention for a message that appears in place.
- Both screens open it the way `chat/SourceCards.kt` already does: `val uriHandler = LocalUriHandler.current`, `var failed by remember { mutableStateOf(false) }`, and `onOpen = { failed = runCatching { uriHandler.openUri(DAT_TOOL_URL) }.isFailure }`. A thrown error sets the line; a later success clears it. No `expect`/`actual`, no platform code.
- Reviewed on 2026-11-28, Junta de Andalucía: telematic application `https://ws142.juntadeandalucia.es/agriculturaypesca/dat/bienvenido.xhtml`, info page `https://www.juntadeandalucia.es/organismos/agriculturapescaaguaydesarrollorural/areas/agricultura/produccion-agricola/paginas/dat.html`, procedure code 11839. Only the telematic application is linked: one button, one destination, no decision for someone who does not know the tool. The info page is cited here for review, not shown or linked in the app. No claim beyond "the Junta's official tool".
- The entregas placement needs one optional slot, `footer: (@Composable () -> Unit)? = null`, on `CuadernoListScaffold`, rendered after the primary action in both the empty and populated states. Nothing inside `EntregasTotalCard` changes: that card is where the app's own figures live.
- The `Ayuda` card is a plain `ManijeroCard(Outlined)` with `ManijeroSectionHeader(heading = true)`. It is **not** added to `COVERAGE_SECTIONS`, so `CoverageContentTest`'s three-section disclosure stays as accepted.

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/dat/DatLink.kt` — create; `DAT_TOOL_URL` and `DatLinkCard` (`stringResource` copy).
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/CuadernoScaffold.kt` — modify; optional `footer` slot on `CuadernoListScaffold` (default `null`, every other caller unchanged).
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/EntregasScreen.kt` — modify; own the failure state, pass the card as the footer.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/coverage/CoverageScreen.kt` — modify; the card after the help card.
- `shared/src/commonMain/composeResources/values/strings.xml` — modify; the six strings in Visual design impact.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/dat/DatLinkInteractionTest.kt` — create.
- `shared/src/jvmTest/kotlin/com/jamarglex/manijero/navigation/UpNavigationInteractionTest.kt` — modify; the `Ayuda` detail route now carries four headings (top-bar title plus topics, help and DAT section headings), not three.
- `shared/src/jvmTest/screenshots/` and `shared/src/androidHostTest/screenshots/` — re-record only the goldens this feature owns, after visual review.

## Visual design impact

UI involved: yes, two accepted surfaces. The card reuses `ManijeroCard(Outlined)`, `ManijeroSectionHeader`, `Button` with `Modifier.heightIn(min = ManijeroLayout.MinTouchTarget)` and the `ic_external_link` icon at `ManijeroIconSize.Inline` with `contentDescription = null` (decorative, as `SourceCards.kt` does), and `ManijeroCallout(Caution)` for the failure. No new component, token, or vector. Copy, final:

- heading: `El DAT de la aceituna`
- what it is: `El DAT es el documento que acompaña a la aceituna cuando se lleva al molino o a la cooperativa.`
- responsibility: `La Junta de Andalucía tiene una herramienta oficial para rellenarlo. Manijero no lo rellena, no lo firma y no lo envía: eso lo haces tú en el navegador.`
- button: `Abrir la herramienta de la Junta` · description: `Abrir en el navegador la herramienta oficial del DAT de la Junta de Andalucía`
- failure: `No se ha podido abrir el navegador. Abre tu navegador y busca «DAT Junta de Andalucía».`

`DESIGN.md` updates are listed below; no new rule is invented here.

## Durable documentation impact (required)

- `ARCHITECTURE.md`: update — record the app's one external-link pattern (`LocalUriHandler`, best-effort, honest failure) and that no DAT work beyond opening the Junta's page happens in the app.
- `docs/constraints/ui-shell.md`: update — new section `## Official external links`: an external official page opens only through `LocalUriHandler` with the address in shared code, a failed open MUST NOT crash and MUST say so in plain Spanish, and the app MUST NOT create, sign, store, validate, or claim to file the document it links to.
- `AGENTS.md`: not needed — no workflow, startup, or repo-wide rule change.
- `DESIGN.md`: update — one paragraph in "Help and privacy surfaces" (the card closes `Ayuda`) and one line in "MVP surface intent" for the entregas card, including that it sits below the primary action and carries no figure.
- `docs/risks-and-open-questions.md`: update — the existing "The DAT link is mistaken for issuing a DAT" row already anticipates this feature; add the reviewed URL date and that a Junta site change can break the link.
- `CONTEXT.md`, `docs/domain-model.md`: not needed — both already state that the app may only open the official DAT tool.
- `docs/owner-guide/`, `backend/README.md`: not needed — no owner command, backend, or service change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --console=plain :shared:jvmTest --tests 'DatLinkInteractionTest' --tests 'EntregasScreenInteractionTest' --tests 'CoverageContentTest'
./gradlew --console=plain :shared:verifyScreenshots
```
<!-- verify:end -->

Goldens this feature owns, to be re-recorded and opened before committing: `entregas_list_light` on both hosts (the populated list is short, so the footer card lands inside the frame); the six Desktop and six Android `coverage_*` frames plus the Desktop-only `coverage_welcome_link_light`; and `app_shell_help_compact_up_light` on both hosts, which renders `CoverageScreen`. They move only if the card reaches the captured frame at 900 × 1200 dp, 900 × 1400 dp, or 360 × 800 dp, and the re-record must state which ones moved and prove nothing above the card changed. No other golden may change.

## Appendix

See [`docs/archive/specs/dat_link.appendix.md`](../archive/specs/dat_link.appendix.md) for research, the settled copy and placement decisions with their risks, the plan, evidence, and the validator checklist.
