package com.example.androidai.ui.interview

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.usecase.AskInitialInterviewQuestionUseCase
import com.example.androidai.domain.usecase.CreateInterviewSessionUseCase
import com.example.androidai.domain.usecase.EvaluateFinalInterviewTurnUseCase
import com.example.androidai.domain.usecase.ParseScorecardUseCase
import com.example.androidai.domain.usecase.SubmitInterviewAnswerUseCase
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InterviewViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var session: FakeInterviewSession
    private lateinit var viewModel: InterviewViewModel
    private var factoryCalls = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        session = FakeInterviewSession()
        factoryCalls = 0
        viewModel = InterviewViewModel(
            createInterviewSession = CreateInterviewSessionUseCase(
                InterviewSessionFactory { _, _ ->
                    factoryCalls++
                    session
                },
            ),
            askInitialQuestion = AskInitialInterviewQuestionUseCase(),
            submitInterviewAnswer = SubmitInterviewAnswerUseCase(),
            evaluateFinalTurn = EvaluateFinalInterviewTurnUseCase(),
            parseScorecard = ParseScorecardUseCase(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start creates one session and remembers the initial successful reply`() = runTest(dispatcher) {
        session.replies += reply("Question one?")

        viewModel.uiState.test {
            assertEquals(MockInterviewScreen.Setup, awaitItem().screen)

            viewModel.start("Compose", "Mid")
            val waiting = awaitItem()
            assertEquals(MockInterviewScreen.Interview, waiting.screen)
            assertEquals(true, waiting.isWaiting)

            advanceUntilIdle()
            val ready = awaitItem()
            assertEquals(1, factoryCalls)
            assertEquals(listOf("I'm ready. Ask question 1." to InterviewMemory.FULL), session.requests)
            assertEquals(1, session.remembered.size)
            assertEquals(1, ready.questionNumber)
            assertEquals("Question one?", ready.messages.single().text)
            assertEquals(12, ready.totalUsage.input)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `failed answer keeps draft and history unchanged until retry succeeds`() = runTest(dispatcher) {
        session.replies += reply("Question one?")
        session.replies += reply("Question two?")
        viewModel.start("Compose", "Mid")
        advanceUntilIdle()

        session.failNext = DomainError.Network("Network unavailable")
        viewModel.submit("My answer")
        advanceUntilIdle()

        assertEquals("My answer", viewModel.uiState.value.answer)
        assertEquals("Network unavailable", viewModel.uiState.value.errorMessage)
        assertEquals(1, session.remembered.size)
        assertFalse(viewModel.uiState.value.isWaiting)

        viewModel.retry()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals("", viewModel.uiState.value.answer)
        assertEquals(2, session.remembered.size)
        assertEquals(2, viewModel.uiState.value.questionNumber)
        assertEquals("Answer 1 of 5: My answer", session.requests.last().first)
    }

    @Test
    fun `answer five compares both memory modes without remembering either result`() = runTest(dispatcher) {
        session.replies += reply("Question one?")
        repeat(4) { session.replies += reply("Next question?") }
        session.replies += reply(scorecardReply("8/10"))
        session.replies += reply(scorecardReply("7/10"))
        viewModel.start("Compose", "Mid")
        advanceUntilIdle()

        repeat(5) { index ->
            viewModel.submit("Answer ${index + 1}")
            advanceUntilIdle()
        }

        val finalRequests = session.requests.takeLast(2)
        assertEquals("Answer 5 of 5: Answer 5", finalRequests[0].first)
        assertEquals(InterviewMemory.FULL, finalRequests[0].second)
        assertEquals(finalRequests[0].first, finalRequests[1].first)
        assertEquals(InterviewMemory.LAST_3, finalRequests[1].second)
        assertEquals(5, session.remembered.size)
        assertEquals(2, session.discarded.size)
        assertEquals(7, viewModel.uiState.value.requestInputTokens.size)
        assertEquals(84, viewModel.uiState.value.totalUsage.input)
        assertEquals(12, viewModel.uiState.value.fullMemoryScorecard?.inputTokens)
        assertEquals(12, viewModel.uiState.value.lastThreeTurnsScorecard?.inputTokens)
        assertEquals("8/10", viewModel.uiState.value.fullMemoryScorecard?.score)
        assertEquals("7/10", viewModel.uiState.value.lastThreeTurnsScorecard?.score)
        assertNotNull(viewModel.uiState.value.fullMemoryScorecard)
        assertNotNull(viewModel.uiState.value.lastThreeTurnsScorecard)
    }

    @Test
    fun `retry after last three request failure does not repeat full memory request`() = runTest(dispatcher) {
        session.replies += reply("Question one?")
        repeat(4) { session.replies += reply("Next question?") }
        session.replies += reply(scorecardReply("8/10"))
        session.replies += reply(scorecardReply("7/10"))
        viewModel.start("Compose", "Mid")
        advanceUntilIdle()
        repeat(4) { index ->
            viewModel.submit("Answer ${index + 1}")
            advanceUntilIdle()
        }

        session.failMemory = InterviewMemory.LAST_3
        viewModel.submit("Answer 5")
        advanceUntilIdle()

        assertEquals(72, viewModel.uiState.value.totalUsage.input)
        assertEquals(6, viewModel.uiState.value.requestInputTokens.size)
        assertNotNull(viewModel.uiState.value.fullMemoryScorecard)
        assertNull(viewModel.uiState.value.lastThreeTurnsScorecard)
        assertEquals(5, session.remembered.size)

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(84, viewModel.uiState.value.totalUsage.input)
        assertEquals(7, viewModel.uiState.value.requestInputTokens.size)
        assertEquals(1, session.requests.count {
            it.first == "Answer 5 of 5: Answer 5" && it.second == InterviewMemory.FULL
        })
        assertEquals(InterviewMemory.LAST_3, session.requests.last().second)
        assertEquals(5, session.remembered.size)
        assertNotNull(viewModel.uiState.value.lastThreeTurnsScorecard)
    }

    @Test
    fun `onShareError emits ShowMessage one-off event`() = runTest(dispatcher) {
        viewModel.events.test {
            viewModel.onShareError("Unable to share")
            assertEquals(InterviewUiEvent.ShowMessage("Unable to share"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun reply(text: String) = InterviewReply(
        text = text,
        usage = Usage(input = 12, output = 4),
    )

    private fun scorecardReply(score: String) = """
        Score: $score
        Strongest: Answer 4, clear reasoning.
        Weakest: Answer 2, missing an example.
        Study next: stability and recomposition.
    """.trimIndent()
}

private class FakeInterviewSession : InterviewSession {
    val requests = mutableListOf<Pair<String, InterviewMemory>>()
    val remembered = mutableListOf<String>()
    val discarded = mutableListOf<InterviewReply>()
    val replies = ArrayDeque<InterviewReply>()
    var failNext: DomainError? = null
    var failMemory: InterviewMemory? = null

    override suspend fun ask(message: String, memory: InterviewMemory): DomainResult<InterviewReply> {
        requests += message to memory
        if (memory == failMemory) {
            failMemory = null
            return DomainResult.Failure(DomainError.Network("Final request failed"))
        }
        failNext?.let {
            failNext = null
            return DomainResult.Failure(it)
        }
        return DomainResult.Success(replies.removeFirst())
    }

    override fun remember(message: String, reply: InterviewReply): DomainResult<Unit> {
        remembered += message
        return DomainResult.Success(Unit)
    }

    override fun discard(reply: InterviewReply) {
        discarded += reply
    }
}
