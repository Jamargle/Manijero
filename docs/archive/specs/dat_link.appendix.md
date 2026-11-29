# dat_link — appendix

## Repository research

### Files inspected

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/chat/SourceCards.kt` — the accepted `LocalUriHandler` pattern: one best-effort `runCatching { uriHandler.openUri(link) }`, a decorative external icon, an accessible description built from the visible title, and a pinned line when a link is unavailable.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/cuaderno/ui/EntregasScreen.kt` — the screen the owner chose; `EntregasListScreen` renders through `CuadernoListScaffold` with a totals card as `header` and no trailing slot.
- `.../cuaderno/ui/CuadernoScaffold.kt` — where a footer slot has to go, and the `PrimaryAction`/`SaveButton` 48 dp `heightIn` convention the new button must follow.
- `.../coverage/CoverageScreen.kt` — `Ayuda`: intro, topics card, limits callout, help card, optional `Ver bienvenida`, optional test tools, optional `Volver`.
- `.../coverage/CoverageContent.kt` and `shared/src/commonTest/.../coverage/CoverageContentTest.kt` — the disclosure model asserts three sections and its own reviewed key list, so the DAT card must stay outside `COVERAGE_SECTIONS`.
- `DESIGN.md` — "Shared component layer" (card, section header, callout, button and 48 dp targets), "Help and privacy surfaces" (`Ayuda` is a stack of neutral outlined cards and one `Volver`), "Layout and interaction" (never hover-dependent, never colour alone), "Accessibility and validation".
- `docs/constraints/ui-shell.md`, `docs/constraints/operations.md` — surface ownership and the rule that no owner command is touched here (`operations.md` applies only to owner-run tooling, so this feature adds no command).
- `shared/src/jvmTest/kotlin/.../screenshots/EntregasScreenshotsTest.kt`, `HelpPrivacyScreenshotsTest.kt`, `AppShellScreenshotsTest.kt`, and their `shared/src/androidHostTest/kotlin/.../screenshots/` counterparts — the exact goldens that can move.
- `shared/src/jvmTest/.../cuaderno/EntregasScreenInteractionTest.kt` — the Compose interaction harness this feature's test follows.
- `CONTEXT.md` and `docs/domain-model.md` — both already fix the boundary: the app may only *open* the official DAT tool.

### Existing patterns to follow

- `LocalUriHandler` with `runCatching`, no `expect`/`actual`, no platform file.
- Heading via `ManijeroSectionHeader(heading = true)`; explanatory text as one `semantics(mergeDescendants = true)` node; the control as its own focusable node with `contentDescription` built from the visible label.
- Every message is a polite live region and carries words, never colour alone.

### Current gaps

- No shared "official external link" card exists; `SourceCards.kt` is chat-specific and chat-shaped, so it is a pattern, not a component to reuse.
- `CuadernoListScaffold` has no trailing slot; nothing else on that screen can host the card without sitting between the app's figures.
- No test currently provides a `LocalUriHandler`, so the "opens exactly this URL" claim needs a new harness.

## Settled decisions

1. **Copy.** Heading `El DAT de la aceituna`; it-is sentence `El DAT es el documento que acompaña a la aceituna cuando se lleva al molino o a la cooperativa.`; responsibility `La Junta de Andalucía tiene una herramienta oficial para rellenarlo. Manijero no lo rellena, no lo firma y no lo envía: eso lo haces tú en el navegador.` *Why:* the first names the acronym only after saying what the thing is, and the second names who acts, so no reading ends with "the app made my DAT". *Risk:* "cuando se lleva" describes the purpose, not a legal obligation — a person who needs the rule itself still has to ask the Junta or their cooperative, and the card must not be read as saying the DAT is always required.
2. **Button and description.** Visible `Abrir la herramienta de la Junta`; description `Abrir en el navegador la herramienta oficial del DAT de la Junta de Andalucía`. *Why:* the visible label stays short and touch-friendly; the description carries "en el navegador" and "oficial" for someone who only hears the control, which is exactly the distinction the app must not blur. *Risk:* the description is longer than the label, so a screen reader reads more than the screen shows; that is the accepted trade in `SourceCards.kt` too.
3. **Only the telematic application is linked.** *Why:* one button, one destination; a second link forces a decision on someone who does not know the tool. *Risk:* if the Junta moves `bienvenido.xhtml`, the button fails until the constant is re-pinned; the failure copy tells the person to search, and `DatLinkInteractionTest` pins the literal so a change is deliberate.
4. **Placement in `Aceituna entregada`.** Last block, below the totals card, the rows and `Apuntar una entrega`, through a new optional `footer` slot on `CuadernoListScaffold`; present in both the empty and populated states. *Why:* the person arrives here from the land card when the olives leave the grove, and the card must never sit beside a figure the app computed. *Risk:* the footer is below the fold on a long list, so some people will not see it; `Ayuda` is the second, shorter path, and no scroll-jump or sticky strip was added because both would compete with the list.
5. **Placement in `Ayuda`.** A neutral outlined card after `Dónde pedir ayuda` and before `Ver bienvenida`. *Why:* `Ayuda` is where a person looks for "where do I do this", and the card keeps the screen's one-card-per-topic shape. *Risk:* the captured coverage frames and `app_shell_help_compact_up_light` are re-recorded if the card reaches them, which is why this feature owns those goldens.
6. **Failure state.** A `Caution` `ManijeroCallout` appears under the button with a fixed sentence; it is cleared by a later successful open and never blocks a retry. *Why:* a failed open is not data loss, so `Caution` rather than `Danger`, and the person keeps a working control. *Risk:* on a host with no browser at all the line stays; the sentence names the manual way in, so the person is not stuck.
7. **No state, no storage.** The card stores nothing; the screen's failure flag lives only while the screen is shown, and nothing about the click is written, logged, or sent. *Why:* the line the app must not cross includes storing a DAT or a claim about one, and the cuaderno already holds what the person actually delivered. *Risk:* someone who expects the app to remember that they already opened the tool sees nothing, so the card must stay quiet about any past visit instead of implying a saved draft or a completed DAT.

## Implementation plan

1. `dat/DatLink.kt`: `DAT_TOOL_URL` and `DatLinkCard(failure, onOpen)` — heading, one merged paragraph, button, and failure callout, all copy read with `stringResource`.
2. `CuadernoListScaffold`: add the optional `footer` parameter and render it after the primary action in both branches.
3. `EntregasListScreen`: own the failure state and pass the card as the footer.
4. `CoverageScreen`: render the same card after the help card, before `Ver bienvenida`.
5. `DatLinkInteractionTest`: a fake `LocalUriHandler` proves the exact URL, the no-crash failure line, the clearing after a later success, and the accessible name.
6. Strings, then the durable docs; finally re-record and inspect the goldens the contract lists.

## Verification plan

- `./scripts/init.sh --feature dat_link` — both commands in the contract pass unchanged.
- `DatLinkInteractionTest` — opening gives exactly `DAT_TOOL_URL`; a throwing handler shows the failure sentence as a polite live region and does not crash; a later success clears it; the merged paragraph reads as one node and the button exposes its description; the card renders in both `Ayuda` and `EntregasListScreen`.
- `EntregasScreenInteractionTest` — still passes: the footer adds no new action and does not move `Apuntar una entrega`.
- `CoverageContentTest` — still expects three disclosure sections (the card is not a coverage section).
- `:shared:verifyScreenshots` — only the goldens listed in the contract change; each is opened after recording.
- E2E: no persistent E2E command exists for Compose surfaces; the interaction test plus the golden re-record is the evidence, and the manual browser check belongs to acceptance on a real Android device and on the owner's Mac.

## Evidence to capture

- Each test class green; the fake handler received the exact URL.
- For every re-recorded golden: its name, one line on which region moved, and confirmation that nothing above the card changed.
- Manual check, one line per host: the browser opened the Junta page from `Aceituna entregada` and from `Ayuda`.

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

### 2026-11-29 — implementer

- `./gradlew :shared:jvmTest --tests 'DatLinkInteractionTest' --tests 'EntregasScreenInteractionTest' --tests 'CoverageContentTest'` — green; the fake handler received `DAT_TOOL_URL` exactly once from `Aceituna entregada` and from `Ayuda`.
- `./scripts/init.sh --feature dat_link` — focused tier passed (both contract commands, including `:shared:verifyScreenshots`).
- `./scripts/init.sh --fast` — all 10 offline checks passed (915 shared host tests, 3526 backend tests).
- `./scripts/init.sh --verify` — fast tier, quality gate, and full tier (Android host tests, Android/Desktop builds) passed.
- Re-recorded and opened, diff confined to the card band: Desktop `entregas_list_light` (y 684–907), `coverage_light`/`coverage_dark` (y 932–1155), `coverage_welcome_link_light` (y 932–1202, the `Ver bienvenida` link moved down with the card); Android `entregas_list_light` (y 684–907), `coverage_light`/`coverage_dark` (y 908–1131). The 360×800 coverage frames and `app_shell_help_compact_up_light` end above the card and did not change.
- Findings and decisions the contract did not cover:
  1. `UpNavigationInteractionTest` asserted exactly three headings on the `Ayuda` route; the DAT card's real heading makes four, so that expectation and the contract's expected-file-changes list were updated (the card is not a `COVERAGE_SECTIONS` entry and `CoverageContentTest` still expects three).
  2. The failure line relies on `ManijeroCallout`'s existing polite live region instead of adding a second `semantics { liveRegion = Polite }` wrapper, so the sentence is announced once; `DatLinkInteractionTest` asserts the raised line carries `LiveRegionMode.Polite`.
  4. The footer renders only in the readable branch, so an unreadable store shows its retry callout alone instead of the DAT card.
- Not run here: opening the Junta page in a real browser on Android and on the owner's Mac stays an acceptance check.

### 2026-11-29 — repair after the validator returned `revise`

- F1: `DatLinkInteractionTest.ayudaShowsTheManualWayWhenTheBrowserRefusesAndClearsItOnALaterOpen` now pins the failure line, its polite live region, the still-usable button, and the later success that clears it on `Ayuda`, not only on `Aceituna entregada`; a probe that never sets the `Ayuda` flag fails it.
- F2: the contract and this appendix name the accepted primary action `Apuntar una entrega` (`entregas_add_action`), and the `EntregasListScreen` KDoc says the same.
- Re-ran the focused block, `./scripts/init.sh --fast` and `./scripts/init.sh --verify`; no golden moved.

## Validator checklist

- [ ] The app only opens the page: no network call of its own, no stored DAT, no claim of filing, signing, or validating.
- [ ] Both surfaces show the same card with the copy in the contract, and no new tab, destination, or settings entry appeared.
- [ ] The card sits below every app figure and the primary action on `Aceituna entregada`, and after `Dónde pedir ayuda` in `Ayuda`.
- [ ] A failed open does not crash, says so in plain Spanish, and leaves the button usable.
- [ ] Accessible name, heading semantics, keyboard reachability, 48 dp target, and polite announcement match the contract.
- [ ] Focused verification passes unchanged through `./scripts/init.sh --feature dat_link`, and only the owned goldens changed.
- [ ] Durable documentation impact followed; no legal claim beyond "the Junta's official tool".
