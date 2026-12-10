package com.example.androidai.data.repository

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Usage
import com.example.androidai.fakes.TestCoroutineDispatchers
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.ContinuationInterceptor

class FirebaseInterviewSessionFactoryTest {

    @Test
    fun requestRunsOnInjectedIoDispatcherAndDiscardReleasesResponse() = runTest {
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val client = FakeInterviewModelClient(
            FirebaseInterviewResponse(
                text = "Question one?",
                usage = Usage(input = 3, output = 2),
                candidateContent = candidateContent(),
            ),
        )
        val session = FirebaseInterviewSession(
            client = client,
            dispatchers = TestCoroutineDispatchers(ioDispatcher),
        )

        val result = session.ask("Start", InterviewMemory.FULL)
        val reply = (result as DomainResult.Success<InterviewReply>).value
        session.discard(reply)

        assertSame(ioDispatcher, client.dispatcher)
        assertEquals(0, session.pendingResponseCount)
        val rememberResult = session.remember("Start", reply)
        assertTrue(rememberResult is DomainResult.Failure)
        assertTrue((rememberResult as DomainResult.Failure).error is DomainError.InvalidState)
    }

    @Test
    fun noCandidateFailsWithInvalidResponseWithoutRetainingResponseOrHistory() = runTest {
        val session = FirebaseInterviewSession(
            client = FakeInterviewModelClient(
                FirebaseInterviewResponse(
                    text = "",
                    usage = Usage(input = 3, output = 0),
                    candidateContent = null,
                ),
            ),
            dispatchers = TestCoroutineDispatchers(StandardTestDispatcher(testScheduler)),
        )

        val result = session.ask("Start", InterviewMemory.FULL)

        assertEquals(
            DomainResult.Failure(
                DomainError.InvalidResponse("The interview response did not include a candidate."),
            ),
            result,
        )
        assertEquals(0, session.pendingResponseCount)
        assertEquals(0, session.historySize)
    }

    @Test
    fun networkExceptionMapsToDomainErrorNetwork() = runTest {
        val session = FirebaseInterviewSession(
            client = InterviewModelClient { _, _ -> throw IOException("Timeout") },
            dispatchers = TestCoroutineDispatchers(StandardTestDispatcher(testScheduler)),
        )

        val result = session.ask("Start", InterviewMemory.FULL)

        assertEquals(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")), result)
    }

    private fun candidateContent(): Content = content("model") { text("Question one?") }
}

private class FakeInterviewModelClient(
    private val response: FirebaseInterviewResponse,
) : InterviewModelClient {
    var dispatcher: CoroutineDispatcher? = null

    override suspend fun send(message: String, history: List<Content>): FirebaseInterviewResponse {
        dispatcher = currentCoroutineContext()[ContinuationInterceptor] as? CoroutineDispatcher
        return response
    }
}
