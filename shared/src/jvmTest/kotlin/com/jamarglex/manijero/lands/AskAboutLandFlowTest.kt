package com.jamarglex.manijero.lands

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.jamarglex.manijero.App
import com.jamarglex.manijero.chat.AnswerService
import com.jamarglex.manijero.chat.AskRequest
import com.jamarglex.manijero.chat.AskResponse
import com.jamarglex.manijero.chat.ChatTestTags
import kotlin.test.Test
import kotlin.test.assertEquals

/** The cross-tab flow: `Preguntar sobre este terreno` opens `Asistente` on that land and sends nothing. */
@OptIn(ExperimentalTestApi::class)
class AskAboutLandFlowTest {
    private class MemoryLandStorage : LandStorage {
        private var snapshot: String? = null
        override fun read(): String? = snapshot
        override fun write(value: String) { snapshot = value }
    }

    private class CountingAnswerService : AnswerService {
        var calls = 0
        override suspend fun ask(request: AskRequest): AskResponse {
            calls++
            error("must not be called")
        }
    }

    private fun repository(): LandRepository = LandRepository(MemoryLandStorage()).also {
        it.create(LandDraft("Los Olivos", "El Llano"), now = 1)
        it.create(LandDraft("La Loma", "La Umbría"), now = 2)
    }

    @Test
    fun askingSelectsTheAssistantWithThatLandAndFocusedFieldAndSendsNothing() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val repository = repository()
            val service = CountingAnswerService()
            val before = repository.list()
            setContent { App(landRepository = repository, answerService = service) }

            onNodeWithContentDescription("Preguntar sobre La Loma").performClick()
            waitForIdle()

            onNodeWithText("Asistente").assertIsSelected()
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assert(hasText("La Loma", substring = true))
            onNodeWithTag(ChatTestTags.QUESTION_FIELD).assertIsFocused()
            assertEquals(0, service.calls)
            assertEquals(before, repository.list())
        }

    @Test
    fun aDraftAlreadyTypedInTheChatIsKept() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val repository = repository()
            setContent { App(landRepository = repository, answerService = CountingAnswerService()) }

            onNodeWithText("Asistente").performClick()
            waitForIdle()
            onNodeWithTag(ChatTestTags.QUESTION_FIELD).performTextInput("hola")
            onNodeWithText("Mis terrenos").performClick()
            onNodeWithContentDescription("Preguntar sobre Los Olivos").performClick()
            waitForIdle()

            onNodeWithTag(ChatTestTags.QUESTION_FIELD).assert(hasText("hola", substring = true))
            onNodeWithTag(ChatTestTags.LAND_CONTEXT_BAR).assert(hasText("Los Olivos", substring = true))
        }

    @Test
    fun leavingWithAFilteredSearchClearsTheQueryOnReturn() =
        runDesktopComposeUiTest(width = 900, height = 2400) {
            val repository = repository()
            setContent { App(landRepository = repository, answerService = CountingAnswerService()) }

            onNodeWithContentDescription("Buscar terreno").performClick()
            onNodeWithText("Buscar por nombre, municipio o tipo…").performTextInput("loma")
            onNodeWithText("Los Olivos").assertDoesNotExist()
            onNodeWithContentDescription("Preguntar sobre La Loma").performClick()
            waitForIdle()
            onNodeWithText("Mis terrenos").performClick()
            waitForIdle()

            onNodeWithText("Los Olivos").assertExists()
            onNodeWithText("La Loma").assertExists()
        }
}
