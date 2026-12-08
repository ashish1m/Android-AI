package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.InterviewSession
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InterviewTurnUseCasesTest {

    @Test
    fun `AskInitialInterviewQuestionUseCase asks with FULL memory and remembers on success`() = runTest {
        val session = FakeUseCaseInterviewSession()
        val expectedReply = InterviewReply("Question 1?", Usage(10, 5))
        session.nextResult = DomainResult.Success(expectedReply)

        val result = AskInitialInterviewQuestionUseCase()(session)

        assertEquals(DomainResult.Success(expectedReply), result)
        assertEquals(listOf("I'm ready. Ask question 1." to InterviewMemory.FULL), session.asked)
        assertEquals(listOf("I'm ready. Ask question 1." to expectedReply), session.remembered)
        assertTrue(session.discarded.isEmpty())
    }

    @Test
    fun `AskInitialInterviewQuestionUseCase does not remember on failure`() = runTest {
        val session = FakeUseCaseInterviewSession()
        val failure = DomainResult.Failure(DomainError.Network("Offline"))
        session.nextResult = failure

        val result = AskInitialInterviewQuestionUseCase()(session)

        assertEquals(failure, result)
        assertTrue(session.remembered.isEmpty())
    }

    @Test
    fun `SubmitInterviewAnswerUseCase formats answer label and remembers reply`() = runTest {
        val session = FakeUseCaseInterviewSession()
        val expectedReply = InterviewReply("Question 3?", Usage(20, 6))
        session.nextResult = DomainResult.Success(expectedReply)

        val result = SubmitInterviewAnswerUseCase()(
            session = session,
            questionNumber = 2,
            totalQuestions = 5,
            answer = "  StateFlow is hot.  ",
        )

        val expectedMessage = "Answer 2 of 5: StateFlow is hot."
        assertEquals(DomainResult.Success(expectedReply), result)
        assertEquals(listOf(expectedMessage to InterviewMemory.FULL), session.asked)
        assertEquals(listOf(expectedMessage to expectedReply), session.remembered)
    }

    @Test
    fun `EvaluateFinalInterviewTurnUseCase asks with requested memory and discards reply`() = runTest {
        val session = FakeUseCaseInterviewSession()
        val expectedReply = InterviewReply("Score: 8/10", Usage(30, 8))
        session.nextResult = DomainResult.Success(expectedReply)

        val result = EvaluateFinalInterviewTurnUseCase()(
            session = session,
            questionNumber = 5,
            totalQuestions = 5,
            answer = "  Final answer  ",
            memory = InterviewMemory.LAST_3,
        )

        val expectedMessage = "Answer 5 of 5: Final answer"
        assertEquals(DomainResult.Success(expectedReply), result)
        assertEquals(listOf(expectedMessage to InterviewMemory.LAST_3), session.asked)
        assertTrue(session.remembered.isEmpty())
        assertEquals(listOf(expectedReply), session.discarded)
    }
}

private class FakeUseCaseInterviewSession : InterviewSession {
    val asked = mutableListOf<Pair<String, InterviewMemory>>()
    val remembered = mutableListOf<Pair<String, InterviewReply>>()
    val discarded = mutableListOf<InterviewReply>()
    var nextResult: DomainResult<InterviewReply> = DomainResult.Success(InterviewReply("", Usage(0, 0)))

    override suspend fun ask(message: String, memory: InterviewMemory): DomainResult<InterviewReply> {
        asked += message to memory
        return nextResult
    }

    override fun remember(message: String, reply: InterviewReply): DomainResult<Unit> {
        remembered += message to reply
        return DomainResult.Success(Unit)
    }

    override fun discard(reply: InterviewReply) {
        discarded += reply
    }
}
