package com.jamarglex.manijero.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Switch
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.jamarglex.manijero.ChatHomeAction
import com.jamarglex.manijero.ChatHomeState
import com.jamarglex.manijero.ChatMessage
import com.jamarglex.manijero.SubmissionPhase
import com.jamarglex.manijero.design.ManijeroBrandMark
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroIcon
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.theme.ManijeroIconSize
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroShapes
import com.jamarglex.manijero.theme.ManijeroSpacing
import com.jamarglex.manijero.TranscriptScrollTarget
import com.jamarglex.manijero.Speaker
import com.jamarglex.manijero.transcriptScrollKey
import com.jamarglex.manijero.transcriptScrollTarget
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.chat_home_ask
import manijero.shared.generated.resources.chat_home_description
import manijero.shared.generated.resources.chat_home_privacy_summary
import manijero.shared.generated.resources.chat_home_question_hint
import manijero.shared.generated.resources.chat_home_question_label
import manijero.shared.generated.resources.chat_home_question_too_long
import manijero.shared.generated.resources.chat_home_retention_active
import manijero.shared.generated.resources.chat_home_retention_switch
import manijero.shared.generated.resources.chat_home_retention_label
import manijero.shared.generated.resources.chat_home_retention_link
import manijero.shared.generated.resources.chat_home_suggestion_condicionalidad
import manijero.shared.generated.resources.chat_home_suggestion_sigpac
import manijero.shared.generated.resources.chat_home_suggestion_solicitud_unica
import manijero.shared.generated.resources.chat_home_suggestions_title
import manijero.shared.generated.resources.chat_home_title
import manijero.shared.generated.resources.chat_home_working
import manijero.shared.generated.resources.ic_chat
import manijero.shared.generated.resources.ic_send
import manijero.shared.generated.resources.welcome_can
import manijero.shared.generated.resources.welcome_dismiss
import manijero.shared.generated.resources.welcome_lands
import manijero.shared.generated.resources.welcome_limits
import manijero.shared.generated.resources.welcome_privacy
import manijero.shared.generated.resources.welcome_title
import org.jetbrains.compose.resources.stringResource

/**
 * The assistant surface inside the one app shell: while the conversation is empty, one tonal hero
 * and the accepted example questions as cards; once a question exists, the transcript starts at the
 * top (with a non-visual heading). Then the always-visible privacy summary, and the composer
 * (question field, round send button and retention choice) pinned to the bottom of the screen.
 *
 * The screen owns no request, land read or validation rule; it renders the pure state it is given.
 * Newest transcript content is brought into view once per appended element — a new entry, the
 * working indication, a failure notice, or the chooser. `transcriptScrollKey` (pure, tested) decides
 * when and `transcriptScrollTarget` where (the end marker, or the top of a newly answered entry so a
 * long answer is read from its start); those two requesters are the only things that move. The key at first composition is
 * remembered, so opening or returning to the chat never scrolls, and nothing else on the page
 * (composer text, focus, page bottom) is touched.
 */
@Composable
internal fun ChatHomeScreen(
    state: ChatHomeState,
    onAction: (ChatHomeAction) -> Unit,
    clarificationLands: List<Land>? = null,
    modifier: Modifier = Modifier,
    showWelcome: Boolean = false,
    onDismissWelcome: () -> Unit = {},
    onInspect: ((ChatMessage) -> Unit)? = null,
    onRetentionInfoClick: (() -> Unit)? = null,
    landContext: List<Land>? = null,
    onOpenLandChooser: () -> Unit = {},
    onAddLand: () -> Unit = {},
    onEditLands: () -> Unit = {},
    focusQuestion: Boolean = false,
    onQuestionFocusHandled: () -> Unit = {},
) {
    val transcriptEndRequester = remember { BringIntoViewRequester() }
    val newestEntryRequester = remember { BringIntoViewRequester() }
    val scrollKey = transcriptScrollKey(state)
    val initialScrollKey = remember { scrollKey }
    LaunchedEffect(scrollKey) {
        if (scrollKey != initialScrollKey) {
            when (transcriptScrollTarget(state)) {
                TranscriptScrollTarget.NewestAssistantEntry -> newestEntryRequester.bringIntoView()
                TranscriptScrollTarget.End -> transcriptEndRequester.bringIntoView()
            }
        }
    }

    // The land context bar exists only with at least one active land; a missing, empty or failed
    // read sends and shows exactly what the chat did before the bar.
    val hasLandBar = !landContext.isNullOrEmpty()
    var chooserOpen by remember { mutableStateOf(false) }
    val behindModal = hasLandBar && chooserOpen
    Box(modifier = modifier.fillMaxSize()) {
        ManijeroScreen(
            // While the chooser is open, nothing behind it can be touched, focused or announced.
            modifier = if (behindModal) {
                Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
            } else {
                Modifier
            },
            topBar = if (hasLandBar) {
                {
                    LandContextBar(
                        model = landContextBarModel(landContext.orEmpty(), state.landChoice),
                        onClick = {
                            onOpenLandChooser()
                            chooserOpen = true
                        },
                    )
                }
            } else {
                null
            },
            // The composer stays attached to the bottom of the screen; the transcript scrolls above it.
            bottomBar = {
                ChatComposer(
                    state = state,
                    onAction = onAction,
                    onRetentionInfoClick = onRetentionInfoClick,
                    focusQuestion = focusQuestion,
                    onQuestionFocusHandled = onQuestionFocusHandled,
                )
            },
        ) {
            if (showWelcome) WelcomeCard(onDismiss = onDismissWelcome)
            if (state.isConversationEmpty) ChatHero()

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            ) {
                if (!state.isConversationEmpty) ConversationHeading()
                state.messages.forEachIndexed { index, message ->
                    val isNewestAssistantEntry =
                        index == state.messages.lastIndex && message.speaker == Speaker.ASSISTANT
                    ChatMessageBubble(
                        message = message,
                        index = index,
                        modifier = if (isNewestAssistantEntry) {
                            Modifier.bringIntoViewRequester(newestEntryRequester)
                        } else {
                            Modifier
                        },
                        onFeedback = { messageIndex, rating ->
                            onAction(ChatHomeAction.FeedbackClicked(messageIndex, rating))
                        },
                        onInspect = onInspect,
                    )
                }

                // A failure is state, never a transcript entry, so it can never be read as an
                // assistant answer. It is mutually exclusive with the working indication
                // (failure != null only when idle, the working notice only while submitting).
                state.failure?.let { failure ->
                    ChatFailureNotice(
                        failure = failure,
                        onRetry = { onAction(ChatHomeAction.RetryClicked) },
                    )
                }

                if (state.phase == SubmissionPhase.SUBMITTING) {
                    ChatNoticeBubble(
                        text = stringResource(Res.string.chat_home_working),
                        liveRegionMode = LiveRegionMode.Polite,
                    )
                }

                if (state.awaitingLandClarification) {
                    LandClarificationChooser(
                        lands = clarificationLands?.filter { land -> land.id in state.landIdsToChoose },
                        landIdsToChoose = state.landIdsToChoose,
                        onAction = onAction,
                    )
                }

                // The end-of-transcript marker: a 1dp, decorative node after every transcript element.
                // `bringIntoView` on it scrolls just enough to show the newest content, not to the bottom
                // of the page (the composer and the privacy summary stay below it). The height must not
                // be zero: `NodeCoordinator.localBoundingBoxOf` collapses an empty (zero-height) rect to
                // `Rect.Zero`, which the scroll responder then reads as "already visible at the container
                // origin" and silently drops the request (verified on the Android emulator).
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .bringIntoViewRequester(transcriptEndRequester),
                )
            }

            if (state.isConversationEmpty) SuggestedQuestions(onAction = onAction)
            ChatFooter()
        }
        if (behindModal) {
            LandContextChooserLayer(
                lands = landContext.orEmpty(),
                choice = state.landChoice,
                onChoose = { landId ->
                    onAction(ChatHomeAction.LandContextChosen(landId))
                    chooserOpen = false
                },
                onAddLand = {
                    chooserOpen = false
                    onAddLand()
                },
                onEditLands = {
                    chooserOpen = false
                    onEditLands()
                },
                onDismiss = { chooserOpen = false },
            )
        }
    }
}

/**
 * The first-use welcome card: what the assistant answers, what it does not, and how land data is
 * handled, in the accepted facts only. It is dismissible, blocks nothing, and adds no heading
 * semantics (the chat keeps exactly one heading).
 */
@Composable
private fun WelcomeCard(onDismiss: () -> Unit) {
    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        Text(
            text = stringResource(Res.string.welcome_title),
            style = MaterialTheme.typography.titleMedium,
        )
        listOf(
            Res.string.welcome_can,
            Res.string.welcome_limits,
            Res.string.welcome_privacy,
            Res.string.welcome_lands,
        ).forEach { line ->
            Text(text = stringResource(line), style = MaterialTheme.typography.bodyLarge)
        }
        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.welcome_dismiss))
        }
    }
}

/**
 * The hero: the 32 dp identity mark beside the one heading of the surface and the accepted
 * description. The mark is identity only (decorative), never a verification cue, and the block adds
 * no date, badge, status or greeting.
 */
@Composable
private fun ChatHero() {
    ManijeroCard(tone = ManijeroCardTone.Tonal, shape = ManijeroShapes.ExtraLarge) {
        // The mark sits above the heading, not beside it: at 2× text a side-by-side mark narrows the
        // title column enough to break a single word and the final question mark onto its own line.
        ManijeroBrandMark()
        Column(verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro)) {
            Text(
                text = stringResource(Res.string.chat_home_title),
                style = MaterialTheme.typography.headlineMedium,
                // The screen title is the one heading semantic on this surface.
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.chat_home_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The non-visual heading of a conversation: once the hero is gone the surface still exposes exactly
 * one heading, `¿En qué puedo ayudarte?`. It is 1 dp (a zero-size node is invisible to TalkBack),
 * draws nothing and takes no keyboard focus.
 */
@Composable
private fun ConversationHeading() {
    val title = stringResource(Res.string.chat_home_title)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .semantics {
                heading()
                contentDescription = title
            },
    )
}

/**
 * The three accepted example questions as full-width outlined cards, shown only while the
 * conversation is empty. Selecting one only fills the composer through
 * [ChatHomeAction.SuggestedQuestionSelected]; it never submits. A question is never truncated.
 */
@Composable
private fun SuggestedQuestions(onAction: (ChatHomeAction) -> Unit) {
    val suggestedQuestionResources = listOf(
        Res.string.chat_home_suggestion_solicitud_unica,
        Res.string.chat_home_suggestion_sigpac,
        Res.string.chat_home_suggestion_condicionalidad,
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
    ) {
        Text(
            text = stringResource(Res.string.chat_home_suggestions_title),
            style = MaterialTheme.typography.titleMedium,
        )
        suggestedQuestionResources.forEach { resource ->
            val question = stringResource(resource)
            ExampleQuestionCard(
                question = question,
                onClick = { onAction(ChatHomeAction.SuggestedQuestionSelected(question)) },
            )
        }
    }
}

/** One example question: a focusable outlined card (the `ManijeroCard` outlined look) at least 64 dp tall. */
@Composable
private fun ExampleQuestionCard(question: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ExampleCardMinHeight)
            .semantics(mergeDescendants = true) { role = Role.Button },
        shape = ManijeroShapes.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(ManijeroLayout.BorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(ManijeroSpacing.Comfortable),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // At large text the decorative icon (no description) is dropped so words stay whole.
            if (LocalDensity.current.fontScale < LargeTextFontScale) {
                ManijeroIcon(
                    resource = Res.drawable.ic_chat,
                    contentDescription = null,
                    size = ManijeroIconSize.Inline,
                )
            }
            Text(text = question, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private val ExampleCardMinHeight: Dp = 64.dp

private const val LargeTextFontScale = 1.5f

/**
 * The pinned composer: the question field with a round send button beside it (messaging-app
 * style), and the short `Ayúdanos a mejorar` choice below them. The button is icon-only on purpose; its
 * accessible name is the visible-action word `Preguntar`, so screen readers and keyboard users still
 * hear the action. The choice is its own control: ticking it never sends, and sending keeps it.
 */
@Composable
private fun ChatComposer(
    state: ChatHomeState,
    onAction: (ChatHomeAction) -> Unit,
    onRetentionInfoClick: (() -> Unit)?,
    focusQuestion: Boolean,
    onQuestionFocusHandled: () -> Unit,
) {
    val askLabel = stringResource(Res.string.chat_home_ask)
    // One-shot request from outside the chat (the land list's ask action); nothing is typed or sent.
    val questionFocus = remember { FocusRequester() }
    LaunchedEffect(focusQuestion) {
        if (focusQuestion) {
            runCatching { questionFocus.requestFocus() }
            onQuestionFocusHandled()
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
        verticalAlignment = Alignment.Bottom,
    ) {
        OutlinedTextField(
            value = state.question,
            onValueChange = { onAction(ChatHomeAction.QuestionChanged(it)) },
            modifier = Modifier.weight(1f).focusRequester(questionFocus).testTag(ChatTestTags.QUESTION_FIELD),
            label = { Text(stringResource(Res.string.chat_home_question_label)) },
            placeholder = { Text(stringResource(Res.string.chat_home_question_hint)) },
            isError = state.isOverCharacterLimit,
            supportingText = if (state.isOverCharacterLimit) {
                { Text(stringResource(Res.string.chat_home_question_too_long)) }
            } else {
                null
            },
            shape = ManijeroShapes.Large,
            minLines = 1,
            maxLines = 5,
        )
        FilledIconButton(
            onClick = { onAction(ChatHomeAction.AskClicked) },
            enabled = state.canAsk,
            shape = CircleShape,
            modifier = Modifier
                // Lines up with the bottom edge of a one-line outlined field (its label sits above).
                .padding(bottom = if (state.isOverCharacterLimit) ComposerErrorLineHeight else 0.dp)
                .size(ComposerSendButtonSize)
                .testTag(ChatTestTags.ASK_BUTTON),
        ) {
            ManijeroIcon(
                resource = Res.drawable.ic_send,
                contentDescription = askLabel,
                size = ManijeroIconSize.Default,
            )
        }
    }
    // Once `Ayúdanos a mejorar` is on, the chat no longer offers it: it can only be turned off in
    // `Ajustes` (owner decision 2026-11-08).
    if (state.retainQuestions) {
        RetentionActiveNotice()
    } else {
        RetentionChoice(
            onCheckedChange = { onAction(ChatHomeAction.RetentionChoiceChanged(it)) },
            onInfoClick = onRetentionInfoClick,
        )
    }
}

/** The round send button: as tall as a one-line outlined field, well above the 48 dp target. */
private val ComposerSendButtonSize = 56.dp

/** Height of the over-limit supporting line, so the button stays level with the field box. */
private val ComposerErrorLineHeight = 20.dp

/**
 * The short `Ayúdanos a mejorar` choice, shown only while it is off: turning the switch on enables
 * the same standing permission as the switch in `Ajustes`, after which this row is replaced by
 * [RetentionActiveNotice] and the choice can only be turned off there.
 *
 * The visible label sits on the left as a separate link to the `Ajustes` section that explains the
 * full purpose (what is kept, what is never kept, and the 30-day deletion); without [onInfoClick]
 * (previews, the iOS scaffold) it is plain text. The switch sits on the right as its own 48 dp
 * control, announced as a switch with its state and a name that says what it saves. Turning it on
 * never sends.
 */
@Composable
private fun RetentionChoice(
    onCheckedChange: (Boolean) -> Unit,
    onInfoClick: (() -> Unit)?,
) {
    val switchName = stringResource(Res.string.chat_home_retention_switch)
    val label = stringResource(Res.string.chat_home_retention_label)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The label takes the free width (start-aligned) so the switch always sits at the end.
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (onInfoClick != null) {
                val linkName = stringResource(Res.string.chat_home_retention_link)
                TextButton(
                    onClick = onInfoClick,
                    modifier = Modifier.semantics { contentDescription = linkName },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = TextDecoration.Underline,
                    )
                }
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = ManijeroSpacing.Compact),
                )
            }
        }
        Switch(
            // Shown only while off: turning it on enables the choice and the row disappears.
            checked = false,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = switchName },
        )
    }
}

/**
 * The one small line shown while `Ayúdanos a mejorar` is on, so the person always knows their
 * questions are being kept. Plain `labelSmall` text, centred, no icon or colour cue, and not
 * interactive: the choice is changed in `Ajustes`.
 */
@Composable
private fun RetentionActiveNotice() {
    Text(
        text = stringResource(Res.string.chat_home_retention_active),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * The essential facts are always visible on the chat home — before a question is asked — as plain
 * text, never colour-only. `Privacidad y ayuda` and `Qué cubre la app`, which open the fuller
 * notices, live in the top bar's menu on this screen (owner decision 2026-11-08). The copy is the
 * accepted copy, unchanged.
 */
@Composable
private fun ChatFooter() {
    Text(
        text = stringResource(Res.string.chat_home_privacy_summary),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}
