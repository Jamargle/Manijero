# Choose which lands a question is about from a bar above the chat

## Source metadata

- `id`: `chat_land_context_bar` · `area`: `lands-chat` · `depends_on`: `land_clarification`, `minimal_land_context`, `chat_screen_refresh` (all accepted) · `status` at planning: `not_started`
- User-visible behavior: under the `Asistente` top bar, a full-width `Pregunto sobre: Todos mis terrenos (N) · Cambiar` bar lets the person choose all lands or one land before asking. The next question sends only that choice's minimal land context, and each answer opens with one line naming its scope (`Sobre Los Olivos`).
- Verification: shared reducer, request and scope-line tests; Compose interaction tests for the bar and the chooser (radio semantics, names, 48 dp); screenshots on both hosts at 360 dp 2× text and from 840 dp; both host compiles. Commands in Focused verification.
- Notes: from the owner-approved brief [`docs/design/direction-b/chat_land_context_bar.brief.md`](../design/direction-b/chat_land_context_bar.brief.md) and [DESIGN.md](../../DESIGN.md) "Direction B" → "Land context bar (chat)". Owner decisions 2026-12-01: one land or all lands only; the four tabs, the `Ayúdanos a mejorar` row and the round icon-only `Preguntar` button stay; the choice is not persisted across restarts; `Añadir terreno` / `Editar terrenos` open the existing land screens. `/ask` and `contracts/openapi.yaml` stay unchanged: one land = accepted `land_context.mode: selected`, all lands = today's request. No new dependency. **No owner walkthrough: validator accept is final.**

## Goal

Make it obvious, before asking, which lands the answer will be about, and let the person change it in one tap without visiting another tab, while sending nothing new to the service.

## Non-goals

- No multi-land subset in the bar; the accepted clarification chooser still handles "these two of my three".
- No change to `/ask`, `contracts/`, `backend/`, the attribute vocabulary, the retention rule, or the in-app privacy notice copy.
- No stored choice: it lives in the in-memory conversation (kept across tab switches, lost on restart).
- No `Mis terrenos` change: `lands_list_lands_first` adds `Preguntar sobre este terreno` later through the entry point below.
- No hero/suggestion layout change (`chat_conversation_layout`), no new tab, no `Volver` route on the chat.

## Job story

When I want to ask about one of my groves, I want to see and change which lands the question is about right above the chat, so the answer is about the land I mean without opening another screen.

## Acceptance Scenarios

### 1. Default and absence

Given a local land store with N ≥ 1 active lands · When `Asistente` is shown · Then a bar directly under the top bar reads `Pregunto sobre` / `Todos mis terrenos (N)` / `Cambiar` · Given no land store, zero active lands, or a failed land read · Then there is no bar and the chat sends exactly today's request.

### 2. Choosing

Given the bar · When it is activated (touch, Enter or Space) · Then a chooser opens (a modal bottom sheet below 840 dp, a modal side panel from 840 dp) titled `¿Sobre qué terrenos preguntas?` listing `Todos mis terrenos (N)` then each active land in `Mis terrenos` order as radio choice cards (name, plus `Zona: …` and `Municipio: …` when set), then `Añadir terreno` and `Editar terrenos`, and `Cerrar` · When a card is chosen · Then the chooser closes, the bar shows the choice, and nothing is sent · `Cerrar`, a scrim tap, Escape and system back close it unchanged.

### 3. Land screens from the chooser

Given the chooser · When `Añadir terreno` is chosen · Then the existing `Añadir terreno` form opens (its save and back behave as today) · When `Editar terrenos` is chosen · Then the `Mis terrenos` tab opens.

### 4. What a question sends

Given one land chosen · When the person asks or retries · Then the request is `mode: selected` with only that land's id and needed attributes (`selectedAskRequest`), and no clarification can follow · Given all lands · Then the request is byte-identical to today's (`askRequestFor`) and clarification can still appear, with the accepted chooser and `selected` resubmission unchanged · In every case, `Ayúdanos a mejorar` is dropped exactly as today when the wording contains any active land's private label (checked over all active lands, not only the chosen one).

### 5. Scope line on each answer

Given an answered or abstained entry · Then the first line after `Asistente` names the scope the question was sent with: `Sobre <nombre>` (one land, including a single land under all lands or a one-land clarification choice), `Sobre tus N terrenos` (all lands, N ≥ 2) or `Sobre N de tus terrenos` (clarification choice of N ≥ 2) · And the line stays with that entry when the bar or the land changes later · A general request keeps `No tiene en cuenta tus terrenos.` · If the response's `land_scope` differs from the mode sent, the accepted mode caption is shown instead.

### 6. Lands change underneath

Given the chosen land was removed, or renamed · When `Asistente` is shown again · Then the bar shows `Todos mis terrenos (N)` or the new name · And a send never carries a removed land: a chosen id missing from the fresh read sends the all-lands request.

### 7. Accessibility

The bar is one button with a 48 dp minimum, its three texts merged in reading order, wrapping (never clipped) at 2× text, and the click label `Elegir sobre qué terrenos preguntas` · The chooser title is a heading, the cards are one `selectableGroup` of `Role.RadioButton` options whose state is announced and drawn by the radio mark (never colour alone), and every control keeps 48 dp, visible focus and keyboard reach · The content behind an open chooser is not reachable by touch, keyboard or screen reader.

## Technical approach

- **State.** `ChatHomeState.landChoice: String?` (null = all lands). New actions: `LandContextChosen(landId: String?)` (the public entry point; never sends) and `ActiveLandsRead(ids: List<String>)` (resets a choice whose id is missing). `Submit` gains `landChoice` from `AskClicked` and `RetryClicked` (retry uses the bar's current choice). `LandChoiceSubmitted`/`SubmitSelected` are unchanged.
- **Request.** `QuestionEffect.request(lands)`: `Submit` with a choice found in `lands` → `selectedAskRequest(question, listOf(land))`; otherwise `askRequestFor`. Retention keeps `retentionAllowedFor(question, lands)` over the full active list.
- **Scope line.** Pure `askedScopeFor(request, lands): AskedScope?` in `chat/` (`OneLand(name)`, `AllLands(count)`, `SomeLands(count)`, null for `general`), computed in `ChatConversation.submit` from the request it sent and passed as `ResponseReceived(response, askedScope = null)`; the reducer stores it on `ChatMessage.askedScope` only when `askedScope.mode == response.land_scope`. `ChatTranscript` renders it in place of the mode caption, else the accepted caption.
- **Bar and chooser.** `chat/LandContextBar.kt`: `LandContextBar` (tonal full-width `Surface(onClick)`, `secondaryContainer`) and `LandContextChooser` content shared by a `ModalBottomSheet` (< 840 dp) and an in-screen modal side panel (≥ 840 dp: scrim + end-aligned 360 dp `Surface`, `BackHandler`, Escape, behind-content semantics cleared). `ManijeroScreen` gains an optional `topBar` slot mirroring `bottomBar` (same centred column and padding, 1 dp divider below, not scrolled). `ManijeroChoiceCard` gains optional visible `supportingText`.
- **Wiring (`App.kt`).** On entering `AppDestination.Chat` and on opening the chooser, read `landRepository.list()` guarded (never logged) into `chatLands`, then dispatch `ActiveLandsRead`. `ChatHomeScreen` gets `landContext: List<Land>?` (null or empty → no bar), `onAddLand`, `onEditLands`. `lands_list_lands_first` will call `conversation.onAction(LandContextChosen(id))` then set `destination = AppDestination.Chat`.
- Rules: [client-chat constraints](../constraints/client-chat.md) "Client land context", "Land clarification", "Client land scope", "Chat accessibility".

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/ChatHomeState.kt` — modify: choice, two actions, `Submit.landChoice`, `ResponseReceived.askedScope`, `ChatMessage.askedScope`, request mapping.
- `.../ChatConversation.kt` — modify: compute `askedScope` per send.
- `.../chat/LandContextBar.kt` — create: `AskedScope`, `askedScopeFor`, bar, chooser, containers.
- `.../chat/ChatHomeScreen.kt`, `.../chat/ChatTranscript.kt`, `.../chat/ChatPreviews.kt`, `.../chat/ChatTestTags.kt` — modify.
- `.../design/ManijeroScreen.kt` (`topBar`), `.../design/ManijeroChoiceCard.kt` (`supportingText`) — modify, defaults keep every caller unchanged.
- `.../App.kt` — modify: land read on chat entry, chooser navigation callbacks.
- `shared/src/commonMain/composeResources/values/strings.xml` — add the copy table keys only.
- Tests: `commonTest/.../ChatHomeStateTest.kt`, `ChatConversationTest.kt`, `chat/LandContextBarStateTest.kt` (new); `jvmTest/.../chat/LandContextBarInteractionTest.kt` (new); `ChatHomeScreenshotsTest.kt` and `ChatHomeAndroidScreenshotsTest.kt` (new captures).
- Docs per Durable documentation impact. Do not change `contracts/`, `backend/`, `knowledge/`, `lands/`, platform entry points, Gradle files or `scripts/`.

## Copy

| Key | Spanish |
|---|---|
| `chat_land_bar_label` | `Pregunto sobre` |
| `chat_land_bar_all` | `Todos mis terrenos (%1$d)` |
| `chat_land_bar_change` | `Cambiar` |
| `chat_land_bar_click_label` | `Elegir sobre qué terrenos preguntas` |
| `chat_land_chooser_title` | `¿Sobre qué terrenos preguntas?` |
| `chat_land_chooser_body` | `Elige todos tus terrenos o solo uno. Puedes cambiarlo antes de cada pregunta.` |
| `chat_land_chooser_add` | `Añadir terreno` |
| `chat_land_chooser_edit` | `Editar terrenos` |
| `chat_land_chooser_close` | `Cerrar` |
| `chat_land_scope_one` | `Sobre %1$s` |
| `chat_land_scope_all_count` | `Sobre tus %1$d terrenos` |
| `chat_land_scope_some_count` | `Sobre %1$d de tus terrenos` |

The all-lands card reuses `chat_land_bar_all`; land cards reuse `land_list_zone` and `land_list_municipality` joined by ` · `. Existing `chat_land_scope_*` strings stay unchanged.

## Visual design impact

UI involved: yes. `Asistente` gains the pinned bar, the chooser (sheet and side panel) and the new scope line; DESIGN.md "Direction B" → "Land context bar (chat)", "Assistant surface" and "Shared component layer" apply. The composer, `Ayúdanos a mejorar` row, send button, tabs and clarification chooser stay as accepted. At 360 dp with 2× text the bar adds up to about three lines above the transcript; this is reviewed in the captures, not hidden.

## Durable documentation impact (required)

- `ARCHITECTURE.md`: not needed — no new module, boundary, adapter or contract; the choice is chat presentation state.
- `docs/constraints/client-chat.md`: update — "Client land context": all active lands unless the person chose one land in the bar, then `mode: selected` over that land only, and a chosen land missing at send time sends all lands; "Client land scope" and "Client response states": an entry's scope line may name the one land it was sent about, read from the local store at send time (never an id, never an eligibility cue), including on an abstention.
- `DESIGN.md`: update — mark "Land context bar (chat)" adopted, with the chooser title, `Cerrar`, the 360 dp side panel and the scope-line wording; one line under `ManijeroScreen` (`topBar`) and `ManijeroChoiceCard` (`supportingText`).
- `docs/pilot-privacy.md`: update row "Question" — "each active land's opaque id, or only the chosen land's".
- In-app privacy notice and retention rule: **no change**. `privacy_sent_lead` ("el identificador de cada terreno") stays true for one or all lands; `privacy_retention_body_4` and `retentionAllowedFor` stay true because the wording is unchanged, the scope line is never sent, and the check still runs over every active land.
- `docs/screenshot-regression.md`: update the capture list and counts; `AGENTS.md`: not needed.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.ChatHomeStateTest' --tests 'com.jamarglex.manijero.ChatConversationTest' --tests 'com.jamarglex.manijero.chat.*' --tests 'com.jamarglex.manijero.privacy.*' --tests 'com.jamarglex.manijero.platform.LocalSmokeGuardTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.ChatHomeScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ComponentGalleryScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.ChatHomeAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.ComponentGalleryAndroidScreenshotsTest'
```
<!-- verify:end -->

## Appendix

See [`chat_land_context_bar.appendix.md`](../archive/specs/chat_land_context_bar.appendix.md) for research, plan, evidence, and the validator checklist.
