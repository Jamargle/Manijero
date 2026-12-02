# chat_conversation_layout — appendix

## Repository research

### Files inspected

- `docs/design/direction-b/chat_conversation_layout.brief.md` — owner-approved behavior, decisions and the three brief scenarios (kept as Scenarios 1–3).
- `DESIGN.md` "Assistant surface" and "Direction B" → "Conversation layout" — hero, suggestions, welcome card and compact-layout rules this feature revises.
- `docs/specs/chat_land_context_bar.md` — the bar sits in `ManijeroScreen`'s `topBar`; the scope line is the first line after `Asistente` on each answer.
- `docs/specs/chat_accessibility.md` — the one-heading rule, the end-of-transcript marker (1 dp, not zero) and the scroll-key contract.
- `docs/constraints/client-chat.md` "Welcome notice", "Chat accessibility", "Chat surface presentation" — rules to keep and extend.
- `shared/src/commonMain/kotlin/com/jamarglex/manijero/chat/ChatHomeScreen.kt` — `ChatHero` (always rendered, holds the only `heading()`), `SuggestedQuestions` (`FlowRow` of pill `AssistChip`s after the transcript), end marker and `LaunchedEffect(scrollKey)`.
- `.../ChatHomeState.kt` — `AskClicked` always appends the `Tú` entry; nothing removes messages; no reset action exists.
- `.../TranscriptScroll.kt` — `TranscriptScrollKey`/`transcriptScrollKey`, the pure "when to scroll" decision.
- `.../chat/ChatTranscript.kt` — `ChatMessageBubble` applies the caller's `modifier` on every branch (user row, answered column with sources/feedback, abstained, defensive branch).
- `.../design/ManijeroCard.kt` — not clickable by design ("a caller that needs an action puts an interactive child inside it"), so the cards use `Surface(onClick)` with the same tokens.
- `.../design/navigation/ManijeroTopAppBar.kt` — on top-level tabs the bar shows the app name without `heading()`, so it cannot be the chat's heading.
- `.../theme/ManijeroTokens.kt` — `ManijeroLayout.MinTouchTarget` 48 dp, `BorderWidth` 1 dp; no 64 dp token exists (use a private constant).
- `shared/src/jvmTest/.../chat/ChatHomeInteractionTest.kt` — `runDesktopComposeUiTest(width, height)` harness; the example test finds the question by text, which survives the card change.
- `shared/src/jvmTest/.../screenshots/ChatHomeScreenshotsTest.kt`, `AppShellScreenshotsTest.kt`; `androidHostTest/.../ChatHomeAndroidScreenshotsTest.kt`, `AppShellScreenshotsTest.kt` — capture names, `PHONE_WIDTH`/`PHONE_HEIGHT` 360×800, `AssistantShell()` (idle chat only today).
- `shared/src/commonTest/.../screenshots/ScreenshotFixtures.kt` — `idleChat`, `answeredChat`, `answeredOneLandChat`, `abstainedResponse`, `clarificationChat`, `twoLands`.
- `docs/screenshot-regression.md` — record commands (`recordDesktopScreenshots`, `recordAndroidScreenshots`) and the "open every re-recorded frame" rule.

### Existing patterns to follow

- Pure, Compose-free decisions in `com.jamarglex.manijero` (`transcriptScrollKey`) with `commonTest` coverage; the renderer only knows *how*.
- Full-width clickable surface with merged text and an explicit role: `LandContextBar` (`Surface(onClick)`).
- 1 dp semantics/marker nodes instead of zero-size ones (end marker reasoning in `ChatHomeScreen.kt`).
- Screenshot additions follow "Adding a capture" in `docs/screenshot-regression.md`; re-recorded frames are opened and listed.

### Current gaps

- No heading candidate remains once the hero is gone; the contract uses a non-visual heading node with the existing `chat_home_title` text (no new copy, nothing drawn; owner approved 2026-12-01).
- Today the examples render after the transcript in every state; the owner decided (2026-12-01) they hide with the hero once a question exists.
- Today the end marker scrolls a long new answer to its end, hiding its label and scope line; Scenario 4 adds the newest-entry target so Scenario 3 holds in real use, not only in a scroll-0 capture.
- Shell captures only show the idle chat; Scenario 3 needs an answered shell frame with the land bar.

## Implementation plan

1. `ChatHomeState.isConversationEmpty`; tests in `ChatHomeStateTest`: true initially, after `QuestionChanged` and `SuggestedQuestionSelected`; false after `AskClicked`, `ResponseReceived` (answered, abstained, clarification) and `RequestFailed`.
2. `TranscriptScrollTarget` + `transcriptScrollTarget` in `TranscriptScroll.kt`; tests in `TranscriptScrollTest`: `NewestAssistantEntry` after an answered or abstained response; `End` for empty, submitting, failed and clarification states.
3. `ChatHomeScreen`: render `ChatHero` and `SuggestedQuestions` only while empty; else `ConversationHeading` first in the transcript `Column` (owner answers 2026-12-01).
4. Replace the chip `FlowRow` with `ExampleQuestionCard`s (private `ExampleCardMinHeight = 64.dp`); keep the title and click action.
5. Add the newest-entry `BringIntoViewRequester` on the last assistant bubble and branch the existing `LaunchedEffect` on `transcriptScrollTarget`; keep the initial-key guard (opening the tab scrolls nothing).
6. New `jvmTest/.../chat/ChatConversationLayoutTest.kt` (behaviors below); run `ChatHomeInteractionTest` and `LandContextBarInteractionTest` unchanged.
7. Screenshots: new captures, then re-record the changed goldens on both hosts; open every changed frame.
8. Docs: `client-chat.md`, `DESIGN.md`, `docs/screenshot-regression.md` per the contract; append Feature evidence.

## Verification plan

- `ChatHomeStateTest`, `TranscriptScrollTest` — hero-state and scroll-target rules (steps 1–2).
- `ChatConversationLayoutTest` (Desktop Compose):
  - `heroAndExamplesShowOnlyWhileTheConversationIsEmpty` — hero description, examples title and the three questions present when empty (also after typing or choosing an example), all absent after a `Tú` entry, a failure, a clarification and an answer.
  - `theScreenExposesExactlyOneHeadingInEveryState` — `onAllNodes(isHeading())` count 1 with text `¿En qué puedo ayudarte?` for empty, waiting, answered, failed (chooser closed).
  - `exampleCardsAreFullWidthButtonsAtLeast64dpTall` — three nodes with `Role.Button`, height ≥ 64 dp, width equal to the content column, full question text at `fontScale = 2f` at 360 dp.
  - `anExampleCardOnlyFillsTheField` — Enter on a focused card and a click each emit only `SuggestedQuestionSelected`.
  - `aLongNewAnswerIsShownFromItsStart` — 360×800, state moves from submitting to a long answered entry; the `Asistente` label and scope line are displayed, the `Preguntar` button is displayed.
  - `aShortNewAnswerAndAFailureKeepTheEndBehavior` — the end of a fitting entry and the failure's `Reintentar` are displayed.
- Screenshots, new (both hosts unless noted): `chat_home_examples_phone_large_text_light` (empty, 2×); `chat_answered_phone_large_text_dark` (answered, 2×, top of page); `app_shell_assistant_answered_compact_light` (360×800, shell bars, land bar, `answeredOneLandChat`, welcome dismissed — Scenario 3). `AssistantShell()` gains optional `state`/`landContext` parameters.
- Screenshots, re-recorded: empty-state frames (idle, saving-on, welcome, land bar idle, both `app_shell_assistant_compact_*`) show the cards instead of pills; conversation frames (answered, feedback sent, abstention, inspect links, clarification, land bar answered, chooser wide) lose the hero and the examples, the privacy summary following the transcript. Inspector and chooser-content frames must stay unchanged.
- E2E: no persistent E2E command covers the chat UI; `LocalSmokeGuardTest` plus the Desktop interaction test are enough (test tags unchanged).
- Manual (optional, record if run): Android emulator at 360 dp with TalkBack heading navigation on an answered chat.

## Evidence to capture

- Each focused-verification command with a one-line result.
- The list of new and re-recorded captures per host, each confirmed opened, and that inspector/chooser frames did not change.
- Scenario 3 frame name and what it shows above the composer.
- Mechanism note for Scenario 4 (default bring-into-view spec sufficed, or what was needed).

## Feature evidence

<!-- Implementer appends here: date, each command with its one-line result, manual checks in one or two lines. No pasted logs. -->

2026-12-01 (implementer):
- `./scripts/init.sh --feature chat_conversation_layout` — passed: jvmTest (ChatHomeStateTest, TranscriptScrollTest, ChatHomeInteractionTest, ChatConversationLayoutTest 6 tests, LandContextBarInteractionTest, LocalSmokeGuardTest), `:androidApp:compileDebugKotlin :desktopApp:compileKotlin`, `verifyDesktopScreenshots`, `verifyAndroidScreenshots` all green.
- `./scripts/init.sh --fast` — passed (10 offline checks; backend 3654 passed, 9 skipped).
- New captures per host (all opened): `chat_home_examples_phone_large_text_light` (360×2400, 2×: three cards whole, icon omitted at 2× so `condicionalidad?` stays whole; cards use 16 dp padding and 12 dp icon gap; repair after validator REVISE, all card frames re-opened at 1× and 2×), `chat_answered_phone_large_text_dark` (no hero, `Tú` then `Asistente` and scope line from the top), `app_shell_assistant_answered_compact_light`.
- Scenario 3 frame `app_shell_assistant_answered_compact_light` (360×800): land bar, `Tú`, `Asistente`, `Sobre Los Olivos`, first six answer lines, then the pinned field, `Preguntar` and `Ayúdanos a mejorar` row, no scrolling.
- Re-recorded (14 Desktop, 8 Android, listed in docs/screenshot-regression.md), each opened; inspector and chooser-content frames unchanged. On-disk PNG counts: 77 Desktop / 68 Android (`ls *.png | wc -l`).
- Scenario 4 mechanism: Compose's default bring-into-view spec sufficed (second `BringIntoViewRequester` on the last assistant bubble, chosen by pure `transcriptScrollTarget`); `aLongNewAnswerIsShownFromItsStart` proves label, scope line and `Preguntar` display on Desktop.
- Not run: `--verify` (no Gradle/packaging change), Android emulator TalkBack check (optional).

## Validator checklist

- [ ] Scope matches the contract; no copy, composer, send button, `Ayúdanos a mejorar`, welcome card, menu, tab, transcript-entry or abstention change; no new dependency.
- [ ] Scenario 1: hero and examples (title and cards) only while `messages` is empty; exactly one heading in every state, with the hero's text.
- [ ] Scenario 2: on the empty chat, three full-width outlined cards ≥ 64 dp, decorative icon, whole question, button role, fill only.
- [ ] `DESIGN.md` "Conversation layout" says the examples show only while the conversation is empty.
- [ ] Scenario 3: the shell capture shows `Tú`, `Asistente`, scope line, first answer lines and the composer at 360×800.
- [ ] Scenario 4: long answer shown from its top; other appends and keystrokes behave as before.
- [ ] `client-chat.md`, `DESIGN.md`, `docs/screenshot-regression.md` updated without restating this spec.
- [ ] Focused verification block runs unchanged through `./scripts/init.sh --feature chat_conversation_layout`.
- [ ] `feature_list.json` and `PROGRESS.md` updated correctly; validator accept is final (no owner walkthrough).
