package com.example.androidai.ui.crorepati

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiCrorepatiViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var viewModel: AiCrorepatiViewModel
    private var requestedTopics = mutableListOf<String>()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        requestedTopics = mutableListOf()
        viewModel = AiCrorepatiViewModel(
            quizProvider = QuizProvider { topic ->
                requestedTopics += topic
                sampleQuestions()
            },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state starts on topic screen with Cricket selected`() {
        val state = viewModel.uiState.value
        assertEquals(CrorepatiScreen.Topic, state.screen)
        assertEquals("Cricket", state.selectedPresetTopic)
        assertEquals("Cricket", state.activeTopic)
        assertFalse(state.isLoading)
    }

    @Test
    fun `custom topic overrides preset chip and selecting chip clears custom topic`() {
        viewModel.onCustomTopicChanged("  90s Cartoons  ")
        assertNull(viewModel.uiState.value.selectedPresetTopic)
        assertEquals("90s Cartoons", viewModel.uiState.value.activeTopic)

        viewModel.selectPresetTopic("Space")
        assertEquals("Space", viewModel.uiState.value.selectedPresetTopic)
        assertEquals("", viewModel.uiState.value.customTopic)
        assertEquals("Space", viewModel.uiState.value.activeTopic)
    }

    @Test
    fun `startGame ignores blank active topic`() = runTest(dispatcher) {
        viewModel.onCustomTopicChanged("   ")
        viewModel.startGame()
        advanceUntilIdle()

        assertEquals(CrorepatiScreen.Topic, viewModel.uiState.value.screen)
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(requestedTopics.isEmpty())
    }

    @Test
    fun `startGame shows loading state then enters Question screen with 10 questions`() = runTest(dispatcher) {
        viewModel.selectPresetTopic("Bollywood")

        viewModel.uiState.test {
            assertEquals(CrorepatiScreen.Topic, awaitItem().screen)

            viewModel.startGame()
            val loadingState = awaitItem()
            assertTrue(loadingState.isLoading)
            assertEquals(CrorepatiScreen.Topic, loadingState.screen)

            advanceUntilIdle()
            val questionState = awaitItem()
            assertFalse(questionState.isLoading)
            assertEquals(CrorepatiScreen.Question, questionState.screen)
            assertEquals(listOf("Bollywood"), requestedTopics)
            assertEquals(10, questionState.questions.size)
            assertEquals(1, questionState.currentQuestionNumber)
            assertEquals("₹1,000", questionState.currentPrize)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `correct answer updates won prize and advances to next question`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()

        val firstCorrect = viewModel.uiState.value.currentQuestion!!.correctIndex
        viewModel.selectOption(firstCorrect)

        val revealed = viewModel.uiState.value
        assertTrue(revealed.isAnswerRevealed)
        assertTrue(revealed.isCurrentAnswerCorrect)
        assertEquals("₹1,000", revealed.wonPrize)
        assertNull(revealed.missedQuestion)

        viewModel.continueAfterAnswer()
        val next = viewModel.uiState.value
        assertEquals(CrorepatiScreen.Question, next.screen)
        assertEquals(2, next.currentQuestionNumber)
        assertEquals("₹2,000", next.currentPrize)
        assertNull(next.selectedOptionIndex)
    }

    @Test
    fun `wrong answer on question 10 keeps question 9 prize of 1250000 and opens Result`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()

        // Answer first 9 questions correctly
        repeat(9) {
            val correct = viewModel.uiState.value.currentQuestion!!.correctIndex
            viewModel.selectOption(correct)
            viewModel.continueAfterAnswer()
        }

        val q10 = viewModel.uiState.value
        assertEquals(10, q10.currentQuestionNumber)
        assertEquals("₹1,00,00,000", q10.currentPrize)
        assertEquals("₹12,50,000", q10.wonPrize)

        // Miss question 10
        val wrongIndex = (q10.currentQuestion!!.correctIndex + 1) % 4
        viewModel.selectOption(wrongIndex)

        val revealed = viewModel.uiState.value
        assertTrue(revealed.isAnswerRevealed)
        assertFalse(revealed.isCurrentAnswerCorrect)
        assertEquals("₹12,50,000", revealed.wonPrize)
        assertEquals(q10.currentQuestion, revealed.missedQuestion)

        viewModel.continueAfterAnswer()
        val result = viewModel.uiState.value
        assertEquals(CrorepatiScreen.Result, result.screen)
        assertEquals("₹12,50,000", result.wonPrize)
        assertNotNull(result.missedQuestion)
    }

    @Test
    fun `answering all 10 questions correctly wins 1 crore with no missed question`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()

        repeat(10) {
            val correct = viewModel.uiState.value.currentQuestion!!.correctIndex
            viewModel.selectOption(correct)
            viewModel.continueAfterAnswer()
        }

        val result = viewModel.uiState.value
        assertEquals(CrorepatiScreen.Result, result.screen)
        assertEquals("₹1,00,00,000", result.wonPrize)
        assertNull(result.missedQuestion)
    }

    @Test
    fun `lifelines can each be used once per game and cannot be used after answer revealed`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()

        val q1 = viewModel.uiState.value.currentQuestion!!
        viewModel.useFiftyFifty()

        val afterFiftyFifty = viewModel.uiState.value
        assertTrue(afterFiftyFifty.fiftyFiftyUsed)
        assertEquals(2, afterFiftyFifty.eliminatedOptionIndices.size)
        assertFalse(q1.correctIndex in afterFiftyFifty.eliminatedOptionIndices)

        // Eliminated option tap should be ignored
        val eliminatedOption = afterFiftyFifty.eliminatedOptionIndices.first()
        viewModel.selectOption(eliminatedOption)
        assertFalse(viewModel.uiState.value.isAnswerRevealed)

        // Ask AI works on same question
        viewModel.useAskAi()
        val afterAskAi = viewModel.uiState.value
        assertTrue(afterAskAi.askAiUsed)
        assertEquals(q1.aiHint, afterAskAi.aiHintMessage)

        // Answer Q1 and move to Q2: lifelines remain used & greyed out
        viewModel.selectOption(q1.correctIndex)
        viewModel.continueAfterAnswer()

        val q2 = viewModel.uiState.value
        assertTrue(q2.fiftyFiftyUsed)
        assertTrue(q2.askAiUsed)
        assertTrue(q2.eliminatedOptionIndices.isEmpty())
        assertNull(q2.aiHintMessage)

        // Second attempt to use lifelines does nothing
        viewModel.useFiftyFifty()
        viewModel.useAskAi()
        assertTrue(viewModel.uiState.value.eliminatedOptionIndices.isEmpty())
        assertNull(viewModel.uiState.value.aiHintMessage)
    }

    @Test
    fun `reportWrongAnswer marks reported and emits one-off message`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.reportWrongAnswer()
            assertTrue(viewModel.uiState.value.hasReportedCurrentQuestion)
            assertEquals(1, viewModel.reportedWrongQuestions.size)
            assertEquals(viewModel.uiState.value.activeTopic, viewModel.reportedWrongQuestions.single().topic)
            val event = awaitItem()
            assertTrue(event is AiCrorepatiUiEvent.ShowMessage)

            // Duplicate tap on same question does not emit again
            viewModel.reportWrongAnswer()
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `shareText emits exact Crorepati result text`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.shareText()
            val event = awaitItem()
            assertTrue(event is AiCrorepatiUiEvent.ShareText)
            val text = (event as AiCrorepatiUiEvent.ShareText).text
            assertEquals(
                """
                I reached ₹0 on my AI Crorepati 💰
                Topic: Cricket
                Can you beat me?
                #31DaysOfAndroidAI
                """.trimIndent(),
                text,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `playAgain resets back to topic screen`() = runTest(dispatcher) {
        viewModel.startGame()
        advanceUntilIdle()
        val wrong = (viewModel.uiState.value.currentQuestion!!.correctIndex + 1) % 4
        viewModel.selectOption(wrong)
        viewModel.continueAfterAnswer()
        assertEquals(CrorepatiScreen.Result, viewModel.uiState.value.screen)

        viewModel.playAgain()
        val reset = viewModel.uiState.value
        assertEquals(CrorepatiScreen.Topic, reset.screen)
        assertFalse(reset.fiftyFiftyUsed)
        assertFalse(reset.askAiUsed)
        assertEquals("₹0", reset.wonPrize)
        assertNull(reset.missedQuestion)
    }

    private fun sampleQuestions(): List<QuizQuestion> = (1..10).map { step ->
        QuizQuestion(
            id = step,
            prompt = "Sample question $step?",
            options = listOf("Alpha $step", "Beta $step", "Gamma $step", "Delta $step"),
            correctIndex = (step - 1) % 4,
            explanation = "Option ${(step - 1) % 4} is correct for step $step.",
            aiHint = "AI thinks option ${AiCrorepatiUiState.OPTION_LABELS[(step - 1) % 4]} is most likely.",
        )
    }
}
