# chat_land_context_bar — appendix

## Repository research

### Files inspected

- `docs/design/direction-b/chat_land_context_bar.brief.md` — owner-approved behavior and scenarios; the contract keeps them.
- `DESIGN.md` "Shared component layer", "Assistant surface", "Direction B" — bar, chooser and component rules.
- `docs/specs/minimal_land_context.md`, `docs/specs/land_clarification.md` — `all_active` default, `selected` resubmission, no re-clarification of `selected`.
- `docs/constraints/client-chat.md` — "Client land context" (all lands always) and "Client land scope" / "Client response states" (no land name) need the updates in the contract.
- `shared/.../ChatHomeState.kt` — reducer, `Submit`/`SubmitSelected`, `request(lands)` with `retentionAllowedFor`, `ChatMessage.landScope`.
- `shared/.../ChatConversation.kt` — guarded `landsProvider` read per send; the place to compute the scope from the sent request.
- `shared/.../chat/LandContextBuilder.kt` — `askRequestFor`, `selectedAskRequest` (reused unchanged).
- `shared/.../chat/ChatTranscript.kt` — `landScopeCaption` and `ChatBubble` (label, then scope line, inside one merged node).
- `shared/.../chat/ChatHomeScreen.kt` — `ManijeroScreen` with `bottomBar` composer; new parameters go here.
- `shared/.../design/ManijeroScreen.kt` — `bottomBar` slot, `WideWindowBreakpoint = 840.dp`.
- `shared/.../design/ManijeroChoiceCard.kt` — radio card with no visible supporting line today.
- `shared/.../App.kt` — `ChatConversation` remembered at app level (survives tab switches, not restarts), clarification land read pattern, `AddLand`/`LandList` routes, `openSection`.
- `shared/.../privacy/QuestionRetention.kt` — label check over the passed land list.
- `shared/src/commonMain/composeResources/values/strings.xml` — `chat_land_scope_*`, `privacy_sent_lead`, `privacy_retention_body_4`, `land_list_zone`/`_municipality`.
- `docs/pilot-privacy.md` row "Question" — says "each active land's opaque id".
- `gradle/libs.versions.toml` — material3 `1.12.0-alpha03` ships `ModalBottomSheet`; `compose-uiBackhandler` is present. No new dependency.
- `docs/design/direction-b/lands_list_lands_first.brief.md` — needs "open `Asistente` with a land chosen".
- Screenshot tests: `jvmTest/.../screenshots/ChatHomeScreenshotsTest.kt`, `androidHostTest/.../ChatHomeAndroidScreenshotsTest.kt`, `ComponentGallery*ScreenshotsTest`; `docs/screenshot-regression.md` record/verify rules.

### Existing patterns to follow

- Reducer stays pure; the lands are passed into `request(lands)` by `ChatConversation`, never read in the reducer.
- Guarded local read with `runCatching { … }.getOrElse { emptyList() }`, never logged (clarification read in `App.kt`).
- `ResponseReceived` is the single creation site for assistant entries; new fields default so old tests and previews compile unchanged.
- In-memory session state lives in `App` `remember` (like `viewedCampaign`), never `rememberSaveable`.
- Design components take every string as a parameter and own no copy.

### Current gaps

- No `topBar` slot in `ManijeroScreen` and no visible supporting line on `ManijeroChoiceCard` (added with defaults).
- Material 3 has no modal side sheet in Compose; the ≥ 840 dp panel is built in-screen.
- Host screenshot harnesses may not capture a `ModalBottomSheet` popup; if so, capture `LandContextChooser` content inside a 360 dp frame and record the limit in evidence.
- Pre-existing drift, not this feature: `client-chat.md` "Chat surface presentation" still says the send action is never icon-only, while DESIGN.md (owner 2026-11-08) adopted the icon-only round button. Do not change the send button.

## Implementation plan

1. Add `landChoice`, `LandContextChosen`, `ActiveLandsRead`, `Submit.landChoice`, `ResponseReceived.askedScope`, `ChatMessage.askedScope`; update `request(lands)` (chosen and present → `selectedAskRequest`, else `askRequestFor`; retention over full list).
2. Create `chat/LandContextBar.kt` pure part: `AskedScope` (sealed, each with `mode`), `askedScopeFor(request, lands)` resolving ids to names in the sent list, plus a small bar model (`count`, `chosen: Land?`).
3. In `ChatConversation.submit`, build the request once, compute `askedScopeFor(request, lands)`, send, and dispatch `ResponseReceived(response, askedScope)`.
4. In `ChatTranscript`, render the `AskedScope` string in place of `landScopeCaption` when present (answered and abstained only).
5. Add `ManijeroScreen.topBar` and `ManijeroChoiceCard.supportingText` with null defaults and previews.
6. Build `LandContextBar`, `LandContextChooser`, the `ModalBottomSheet` container and the ≥ 840 dp side panel; add test tags (`LAND_CONTEXT_BAR`, `LAND_CONTEXT_CHOOSER`).
7. Extend `ChatHomeScreen` with `landContext`, `onAddLand`, `onEditLands`; bar only when the list is non-empty.
8. Wire `App.kt`: guarded read on entering Chat and on opening the chooser, dispatch `ActiveLandsRead`; `onAddLand` → fresh `AddLandState` + `AppDestination.AddLand`; `onEditLands` → `openSection(AppSection.Lands)`.
9. Add strings from the copy table; add previews (bar all/one, chooser phone/wide, scope lines).
10. Write tests (below), record the new captures after visual review, update the durable docs listed in the contract.

## Verification plan

- `ChatHomeStateTest`: default `landChoice` null; `LandContextChosen` changes only the choice and emits no effect; `AskClicked`/`RetryClicked` carry the current choice; `ActiveLandsRead` resets a missing id and keeps a present one; `askedScope` is stored only when its mode equals `response.land_scope`; `LandChoiceSubmitted` unchanged.
- `ChatConversationTest` (captured requests): one land chosen → `selected` with that id only; all lands → identical to `askRequestFor`; chosen id removed before send → all-lands request; retention dropped when the question names a *non-chosen* land; scope recorded per entry stays after the choice changes.
- `chat/LandContextBarStateTest`: `askedScopeFor` for general (null), all with 1 and 2+ lands, selected with 1 and 2+, an id missing from the list.
- `chat/LandContextBarInteractionTest` (jvm Compose): no bar without lands; bar text and click label; chooser opens on click and Enter; radio role, selected state, `selectableGroup`; choosing closes and dispatches without a send; `Cerrar`/Escape close unchanged; `Añadir terreno`/`Editar terrenos` callbacks; 48 dp bounds on bar, cards and buttons; scope line text inside the entry's merged node; side panel used from 840 dp.
- `privacy.*` and `LocalSmokeGuardTest` stay green (disclosure tied to payload; test tags do not change semantics).
- Screenshots, both hosts: `chat_land_bar_answered_light` (1200 dp, one land chosen, `Sobre Los Olivos` entry), `chat_land_bar_phone_large_text_dark` (360 dp, 2×), `chat_land_chooser_phone_large_text_light` (360 dp, 2×), `chat_land_chooser_wide_light` (side panel at 1200 dp). Existing chat and gallery captures must not change.
- E2E: no persistent E2E command covers the chat UI; the jvm Compose interaction tests plus request capture are enough because the wire contract is unchanged.

## Evidence to capture

- Each focused verification command with a one-line result.
- New capture names per host, each opened after recording; confirm no existing baseline changed.
- One line confirming `contracts/`, `backend/` and `privacy_*` strings are unchanged (`git diff --stat`).

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

2026-12-01, implementer:
- `./scripts/init.sh --feature chat_land_context_bar` (all 4 spec commands): passed. Includes `ChatHomeStateTest`, `ChatConversationTest`, `chat.*` (new `LandContextBarStateTest` 6 tests, `LandContextBarInteractionTest` 9 tests, jvm Compose, wide panel and 360 dp sheet), `privacy.*`, `LocalSmokeGuardTest`, both host compiles, and both screenshot verifies.
- `./scripts/init.sh --fast`: passed (10 offline checks; backend 3654 passed, 9 skipped).
- New captures, each opened after recording: Desktop `chat_land_bar_answered_light`, `chat_land_bar_phone_large_text_dark`, `chat_land_chooser_phone_large_text_light`, `chat_land_chooser_wide_light`; Android the first three. `git status` shows no existing golden changed.
- Harness limit: neither host captures a `ModalBottomSheet` popup, so the sheet's content is captured in a 360 dp frame; the Android harness is fixed at 360 dp, so the side panel is Desktop only. The interaction test does open the sheet at 360 dp.
- `git diff --stat -- contracts backend knowledge lands`: empty; no `privacy_*` string touched.
- `--verify` not run: no Gradle, packaging or platform entry-point change; both host compiles ran in the focused tier.

## Validator checklist

- [ ] Scope matches the contract; non-goals respected (no persistence, no subset, no `/ask` or contract change, no `Mis terrenos` change).
- [ ] Scenarios 1–7 pass with evidence; a one-land send is `selected` with exactly one id and the all-lands send is unchanged.
- [ ] Retention still checks every active land; privacy notice copy unchanged.
- [ ] Scope line comes from the sent request, survives later choice changes, and falls back on a mode mismatch.
- [ ] Copy matches the copy table exactly; no land id ever rendered.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature chat_land_context_bar`.
- [ ] Constraints, DESIGN.md, pilot-privacy row and screenshot doc updated as listed; nothing restated across files.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly; validator accept is final (no owner walkthrough).
