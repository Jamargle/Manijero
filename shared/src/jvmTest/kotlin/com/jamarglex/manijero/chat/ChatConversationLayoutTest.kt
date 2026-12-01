package com.jamarglex.manijero.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.ChatHomeAction
import com.jamarglex.manijero.ChatHomeState
import com.jamarglex.manijero.ChatMessage
import com.jamarglex.manijero.Speaker
import com.jamarglex.manijero.screenshots.ScreenshotFixtures
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Desktop Compose coverage for `chat_conversation_layout`: the hero and the example questions show
 * only while the conversation is empty, the surface keeps exactly one heading, the examples are
 * full-width button cards that only fill the field, and a long new answer is read from its start.
 */
@OptIn(ExperimentalTestApi::class)
class ChatConversationLayoutTest {
    private val title = "¿En qué puedo ayudarte?"
    private val examplesTitle = "Puedes empezar con una de estas preguntas"
    private val examples = listOf(
        "¿Qué necesito preparar para la solicitud única?",
        "¿Qué es el SIGPAC y para qué sirve?",
        "¿Qué obligaciones tengo por la condicionalidad?",
    )
    private val heroDescription =
        "Pregunta sobre tus olivares con palabras sencillas. Puedes empezar sin añadir ningún terreno."

    private val longAnswer = ScreenshotFixtures.answeredChat.messages.last().let { entry ->
        entry.copy(text = List(60) { "Esta es una frase larga de la respuesta número $it." }.joinToString(" "))
    }

    @Test
    fun heroAndExamplesShowOnlyWhileTheConversationIsEmpty() =
        runDesktopComposeUiTest(width = 400, height = 1600) {
            var state by mutableStateOf(ChatHomeState())
            setContent { ManijeroTheme(darkTheme = false) { ChatHomeScreen(state = state, onAction = {}) } }

            fun assertPresent(present: Boolean) {
                val count = if (present) 1 else 0
                onAllNodesWithText(heroDescription).assertCountEquals(count)
                onAllNodesWithText(examplesTitle).assertCountEquals(count)
                examples.forEach {
                    onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasText(it))
                        .assertCountEquals(count)
                }
            }
            assertPresent(true)
            state = state.copy(question = "¿Puedo regar")
            assertPresent(true)
            state = state.copy(question = examples[1])
            assertPresent(true)

            val asked = ChatHomeState(messages = listOf(ChatMessage(Speaker.USER, "¿Puedo regar hoy?")))
            listOf(
                asked,
                asked.copy(failure = RequestFailure.SERVICE_ERROR),
                ScreenshotFixtures.clarificationChat.copy(messages = asked.messages),
                ScreenshotFixtures.answeredChat,
            ).forEach { conversation ->
                state = conversation
                waitForIdle()
                assertPresent(false)
            }
        }

    @Test
    fun theScreenExposesExactlyOneHeadingInEveryState() =
        runDesktopComposeUiTest(width = 400, height = 1600) {
            var state by mutableStateOf(ChatHomeState())
            setContent { ManijeroTheme(darkTheme = false) { ChatHomeScreen(state = state, onAction = {}) } }
            val asked = ChatHomeState(messages = listOf(ChatMessage(Speaker.USER, "¿Puedo regar hoy?")))
            listOf(
                ChatHomeState(),
                asked.copy(phase = com.jamarglex.manijero.SubmissionPhase.SUBMITTING),
                ScreenshotFixtures.answeredChat,
                asked.copy(failure = RequestFailure.SERVICE_ERROR),
            ).forEach { conversation ->
                state = conversation
                waitForIdle()
                onAllNodes(isHeading()).assertCountEquals(1)
                val node = onAllNodes(isHeading())[0].fetchSemanticsNode()
                val texts = node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }.orEmpty() +
                    node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                assertEquals(true, title in texts, "heading names: $texts")
            }
        }

    @Test
    fun exampleCardsAreFullWidthButtonsAtLeast64dpTall() =
        runDesktopComposeUiTest(width = 360, height = 2400) {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                    ManijeroTheme(darkTheme = false) { ChatHomeScreen(state = ChatHomeState(), onAction = {}) }
                }
            }
            val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            examples.forEach { question ->
                val card = onAllNodes(button and hasText(question))
                card.assertCountEquals(1)
                card[0].assertHeightIsAtLeast(64.dp).assertIsDisplayed()
                onNodeWithText(question).assertIsDisplayed()
            }
            val widths = examples.map { q ->
                onAllNodes(button and hasText(q))[0].fetchSemanticsNode().size.width
            }
            assertEquals(1, widths.toSet().size, "cards share one full width: $widths")
        }

    @Test
    fun anExampleCardOnlyFillsTheField() =
        runDesktopComposeUiTest(width = 400, height = 1600) {
            val actions = mutableListOf<ChatHomeAction>()
            setContent {
                ManijeroTheme(darkTheme = false) {
                    ChatHomeScreen(state = ChatHomeState(), onAction = { actions += it })
                }
            }
            val question = examples[0]
            onNodeWithText(question).performClick()
            val card = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and hasText(examples[1]))[0]
            card.requestFocus()
            card.performKeyInput { pressKey(Key.Enter) }
            assertEquals(
                listOf<ChatHomeAction>(
                    ChatHomeAction.SuggestedQuestionSelected(question),
                    ChatHomeAction.SuggestedQuestionSelected(examples[1]),
                ),
                actions,
            )
        }

    @Test
    fun aLongNewAnswerIsShownFromItsStart() =
        runDesktopComposeUiTest(width = 360, height = 800) {
            val asked = ScreenshotFixtures.answeredChat.copy(
                messages = ScreenshotFixtures.answeredChat.messages.take(1),
                phase = com.jamarglex.manijero.SubmissionPhase.SUBMITTING,
            )
            var state by mutableStateOf(asked)
            setContent { ManijeroTheme(darkTheme = false) { ChatHomeScreen(state = state, onAction = {}) } }
            waitForIdle()

            state = ScreenshotFixtures.answeredChat.copy(
                messages = asked.messages + longAnswer,
            )
            waitForIdle()

            onNodeWithText("Asistente").assertIsDisplayed()
            onNodeWithText("Tiene en cuenta todos tus terrenos.").assertIsDisplayed()
            onNodeWithContentDescription("Preguntar").assertIsDisplayed()
        }

    @Test
    fun aShortNewAnswerAndAFailureKeepTheEndBehavior() =
        runDesktopComposeUiTest(width = 360, height = 800) {
            val asked = ScreenshotFixtures.answeredChat.copy(
                messages = ScreenshotFixtures.answeredChat.messages.take(1),
                phase = com.jamarglex.manijero.SubmissionPhase.SUBMITTING,
            )
            var state by mutableStateOf(asked)
            setContent { ManijeroTheme(darkTheme = false) { ChatHomeScreen(state = state, onAction = {}) } }
            waitForIdle()

            state = ScreenshotFixtures.answeredChat
            waitForIdle()
            onNodeWithText("Asistente").assertIsDisplayed()
            onNodeWithText(ScreenshotFixtures.answeredChat.messages.last().text.take(30), substring = true)
                .assertIsDisplayed()

            state = asked.copy(phase = com.jamarglex.manijero.SubmissionPhase.IDLE, failure = RequestFailure.SERVICE_ERROR)
            waitForIdle()
            onNodeWithText("Reintentar").assertIsDisplayed()
        }
}
