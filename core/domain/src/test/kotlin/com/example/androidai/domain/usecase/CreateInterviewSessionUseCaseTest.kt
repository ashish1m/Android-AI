package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.repository.InterviewSessionFactory
import org.junit.Assert.assertSame
import org.junit.Test

class CreateInterviewSessionUseCaseTest {

    @Test
    fun `creates a session with the requested topic and level`() {
        val expectedSession = object : InterviewSession {
            override suspend fun ask(
                message: String,
                memory: InterviewMemory,
            ): DomainResult<InterviewReply> = DomainResult.Success(InterviewReply("", Usage(0, 0)))

            override fun remember(message: String, reply: InterviewReply): DomainResult<Unit> =
                DomainResult.Success(Unit)

            override fun discard(reply: InterviewReply) = Unit
        }
        var requestedTopic = ""
        var requestedLevel = ""
        val useCase = CreateInterviewSessionUseCase(
            InterviewSessionFactory { topic, level ->
                requestedTopic = topic
                requestedLevel = level
                expectedSession
            },
        )

        val session = useCase(topic = "Compose", level = "Senior")

        assertSame(expectedSession, session)
        assertSame("Compose", requestedTopic)
        assertSame("Senior", requestedLevel)
    }
}
