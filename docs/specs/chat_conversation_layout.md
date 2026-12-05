# Hide the chat hero after the first question and show example questions as cards

## Source metadata

- `id`: `chat_conversation_layout` · `area`: `client` · `depends_on`: `chat_screen_refresh`, `chat_accessibility` (both accepted) · `status` at planning: `not_started`
- User-visible behavior: the `¿En qué puedo ayudarte?` hero and the example questions (title and cards) show only while the conversation is empty; once a question exists, the transcript starts at the top. The three example questions become full-width outlined cards instead of small pills, and still only fill the field.
- Verification: shared state and scroll-target tests; a Desktop Compose interaction test for hero and example visibility, the one heading, the example cards and a long answer's start in view; screenshots of the empty and answered states on both hosts (360 dp, 1× in the shell, 2× text); both host compiles. Commands in Focused verification.
- Notes: from the owner-approved brief [`docs/design/direction-b/chat_conversation_layout.brief.md`](../design/direction-b/chat_conversation_layout.brief.md) and [DESIGN.md](../../DESIGN.md) "Direction B" → "Conversation layout" plus "Assistant surface". Owner decisions 2026-12-01: screen space goes to the conversation, as in messaging apps; kept unchanged are the round icon-only send button named `Preguntar`, the `Ayúdanos a mejorar` row, the welcome card, the `⋮` menu, the four tabs and the fixed abstention wording. Owner answers 2026-12-01: the example questions (title and cards) hide together with the hero once the conversation is not empty; the non-visual heading reusing `chat_home_title` is approved; the long-answer scroll refinement (Scenario 4) is accepted. No new copy, no new dependency. **No owner walkthrough: validator accept is final.**

## Goal

Give the answer, its sources and its scope line the space on a phone, instead of a hero that repeats itself above every conversation, and make the example questions easy to read and tap.

## Non-goals

- No new or changed copy: the hero, its description, the examples title and the three questions keep their strings.
- No change to the composer, send button, `Ayúdanos a mejorar` row, transcript entries, scope line, source cards, feedback row, `Inspeccionar`, failure notice, clarification chooser, land context bar, welcome card, footer, `⋮` menu or tabs.
- No "new conversation" or reset action, no persisted transcript, no reducer behavior change.
- No change to `ManijeroCard` (it stays non-clickable), `ManijeroScreen`, `contracts/`, `backend/`, `knowledge/`.

## Job story

When I am reading an answer on my phone, I want the answer, where it comes from and which lands it is about to fill the screen, so I can read it without scrolling past a greeting I have already seen.

## Acceptance Scenarios

### 1. Hero only while empty

Given an empty conversation (no `Tú` entry yet) · Then the hero shows as today, with `¿En qué puedo ayudarte?` as the one `heading()` · Given at least one question was sent (waiting, answered, abstained, needing a land choice, or failed) · Then the hero card, its brand mark and its description are gone, the example questions (their title and the three cards) are gone, the transcript is the first content of the scroll (below the welcome card while it is not dismissed), and the screen still exposes exactly one heading, `¿En qué puedo ayudarte?`, as a non-visual semantics node at the top of the transcript · Typing in the field or choosing an example never hides the hero or the examples; returning to the tab keeps the state the conversation is in.

### 2. Example cards

Given the empty conversation · Then, below the hero and above the privacy summary, each of the three example questions is a full-width outlined card at least 64 dp tall with the decorative `ic_chat` icon and the whole question visible (wrapping at 2× text, never truncated) · Each card is one focusable button whose name is the question text, with a visible focus indication · When one is activated (touch, Enter or Space) · Then the field is filled with that question and nothing is sent, as today.

### 3. Compact phone

Given 360×800 dp with both shell bars, the land context bar, the welcome card dismissed, and one answered question · Then the `Tú` entry, the answer's `Asistente` label, its scope line, its first lines and the pinned composer (field, `Preguntar`, `Ayúdanos a mejorar` row) are visible without scrolling.

### 4. A long answer is read from its start

Given a newly appended `Asistente` entry (answered or abstained) taller than the visible area · When it arrives · Then the view moves once so the entry's top (label and scope line) is visible, not its end · Given a newly appended entry that fits · Then it is shown whole, as today · Every other appended element (the `Tú` entry with the working notice, a failure notice, the clarification chooser) keeps today's end-of-transcript behavior, and a keystroke or an example selection scrolls nothing.

## Technical approach

- **State.** Add `ChatHomeState.isConversationEmpty: Boolean get() = messages.isEmpty()`. `AskClicked` always appends the `Tú` entry and nothing removes one, so this covers waiting, answered, abstained, clarification and failed states without new state.
- **Hero and examples.** In `ChatHomeScreen`, render `ChatHero()` and `SuggestedQuestions(...)` only when `state.isConversationEmpty` (the examples keep their place after the transcript, which is empty then). Otherwise render `ConversationHeading()` as the first child of the transcript `Column`: a full-width 1 dp `Box` with `semantics { heading(); contentDescription = stringResource(chat_home_title) }` (1 dp, not zero: a zero-size node is not visible to TalkBack, the same reason as the end marker). It draws nothing and is not focusable for keyboard.
- **Example cards.** Replace the `FlowRow` of `AssistChip`s in `SuggestedQuestions` with a `Column` of private `ExampleQuestionCard`s: `Surface(onClick)` with `ManijeroShapes.Large`, `surfaceContainerLowest`, a 1 dp `outlineVariant` border (the `ManijeroCard(Outlined)` look), `fillMaxWidth().heightIn(min = 64.dp)`, `semantics(mergeDescendants) { role = Role.Button }`, and a `Row` of the decorative `ic_chat` (`ManijeroIconSize.Inline`, null description) and the question in `bodyLarge`, padded `ManijeroSpacing.Comfortable`. The examples title stays `titleMedium` without heading semantics. Click still dispatches `SuggestedQuestionSelected(question)`.
- **Scroll target.** In `TranscriptScroll.kt` add pure `transcriptScrollTarget(state): TranscriptScrollTarget` (`End`, `NewestAssistantEntry`): `NewestAssistantEntry` when the last message is `Speaker.ASSISTANT`, the phase is `IDLE`, there is no failure and no clarification. `TranscriptScrollKey` stays as is (it decides *when*). In `ChatHomeScreen`, attach a second `BringIntoViewRequester` to the last message's `ChatMessageBubble` modifier when it is an assistant entry, and in the existing `LaunchedEffect(scrollKey)` call it for `NewestAssistantEntry`, else the end marker. Compose's default bring-into-view spec shows a fitting child whole and aligns a taller child's leading edge; the interaction test proves it on Desktop.
- Rules: [client-chat constraints](../constraints/client-chat.md) "Chat accessibility", "Chat surface presentation", "Welcome notice".

## Expected file changes

- `shared/src/commonMain/kotlin/com/jamarglex/manijero/ChatHomeState.kt` — modify: `isConversationEmpty` only.
- `.../TranscriptScroll.kt` — modify: `TranscriptScrollTarget` and `transcriptScrollTarget`.
- `.../chat/ChatHomeScreen.kt` — modify: conditional hero, `ConversationHeading`, `ExampleQuestionCard`, newest-entry requester; update the KDoc.
- Tests: `commonTest/.../ChatHomeStateTest.kt`, `commonTest/.../TranscriptScrollTest.kt` (extend); `jvmTest/.../chat/ChatConversationLayoutTest.kt` (new); `jvmTest/.../chat/ChatHomeInteractionTest.kt` (only if a selector breaks).
- Screenshots: `jvmTest/.../screenshots/ChatHomeScreenshotsTest.kt`, `AppShellScreenshotsTest.kt`; `androidHostTest/.../screenshots/ChatHomeAndroidScreenshotsTest.kt`, `AppShellScreenshotsTest.kt` — new captures plus re-recorded goldens (appendix lists them).
- Docs per Durable documentation impact. Do not change `strings.xml`, `ChatTranscript.kt`, `LandContextBar.kt`, `design/`, `App.kt`, `AppShell.kt`, platform entry points, Gradle files or `scripts/`.

## Copy

No new or changed string; the examples title and questions simply no longer render once a question exists. Reused: `chat_home_title` (hero and the non-visual heading), `chat_home_description`, `chat_home_suggestions_title`, `chat_home_suggestion_solicitud_unica`, `chat_home_suggestion_sigpac`, `chat_home_suggestion_condicionalidad`.

## Visual design impact

UI involved: yes. `Asistente` empty state (cards replace pills) and every conversation state (no hero, no examples; the privacy summary follows the transcript). DESIGN.md "Direction B" → "Conversation layout", "Assistant surface" → "Frame and hero", "Suggestions", "Welcome card", "Compact layout" apply. Tokens, shapes and icons are existing ones; no new colour. At 2× text the three cards grow to wrap the full question; this is reviewed in the captures.

## Durable documentation impact (required)

- `ARCHITECTURE.md`: not needed — no module, boundary, adapter or contract change.
- `docs/constraints/client-chat.md`: update — "Chat surface presentation": the hero and the example questions MUST show only while the conversation has no entry, and the example questions MUST be full-width cards (≥ 64 dp, never truncated) that only fill the field; "Chat accessibility": the surface MUST expose exactly one heading in every state, and a newly appended assistant entry taller than the visible area MUST be brought into view from its top.
- `DESIGN.md`: update — "Direction B" → "Conversation layout": mark adopted and state that the example questions, like the hero, show only while the conversation is empty; "Assistant surface" → "Frame and hero" (hero only while empty; the non-visual heading afterwards), "Suggestions" (outlined cards, empty conversation only), "Welcome card" (sits above the transcript once the hero is gone), "Compact layout" (Scenario 3; the privacy summary follows the transcript).
- `docs/screenshot-regression.md`: update the capture list, counts and the re-recorded goldens.
- `AGENTS.md`, `CONTEXT.md`, privacy notice: not needed — no workflow, domain or data change.

## Focused verification (required)

<!-- verify:start -->
```sh
./gradlew --quiet :shared:jvmTest --tests 'com.jamarglex.manijero.ChatHomeStateTest' --tests 'com.jamarglex.manijero.TranscriptScrollTest' --tests 'com.jamarglex.manijero.chat.ChatHomeInteractionTest' --tests 'com.jamarglex.manijero.chat.ChatConversationLayoutTest' --tests 'com.jamarglex.manijero.chat.LandContextBarInteractionTest' --tests 'com.jamarglex.manijero.platform.LocalSmokeGuardTest'
./gradlew --quiet :androidApp:compileDebugKotlin :desktopApp:compileKotlin
./gradlew :shared:verifyDesktopScreenshots --tests 'com.jamarglex.manijero.screenshots.ChatHomeScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest'
./gradlew :shared:verifyAndroidScreenshots --tests 'com.jamarglex.manijero.screenshots.ChatHomeAndroidScreenshotsTest' --tests 'com.jamarglex.manijero.screenshots.AppShellScreenshotsTest'
```
<!-- verify:end -->

## Appendix

See [`chat_conversation_layout.appendix.md`](../archive/specs/chat_conversation_layout.appendix.md) for research, plan, evidence, and the validator checklist.
