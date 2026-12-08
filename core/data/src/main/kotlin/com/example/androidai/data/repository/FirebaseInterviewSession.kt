package com.example.androidai.data.repository

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.mapper.toDomainError
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.repository.InterviewSession
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.util.IdentityHashMap

internal class FirebaseInterviewSession(
    private val client: InterviewModelClient,
    private val dispatchers: CoroutineDispatchers,
) : InterviewSession {
    private val history = mutableListOf<Content>()
    private val candidateContentByReply = IdentityHashMap<InterviewReply, Content>()

    internal val pendingResponseCount: Int
        get() = candidateContentByReply.size

    internal val historySize: Int
        get() = history.size

    override suspend fun ask(message: String, memory: InterviewMemory): DomainResult<InterviewReply> {
        val visibleHistory = when (memory) {
            InterviewMemory.FULL -> history.toList()
            InterviewMemory.LAST_3 -> history.takeLast(6)
        }
        val response = try {
            withContext(dispatchers.io) {
                client.send(message, visibleHistory)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return DomainResult.Failure(e.toDomainError())
        }

        val candidateContent = response.candidateContent
            ?: return DomainResult.Failure(
                DomainError.InvalidResponse("The interview response did not include a candidate."),
            )

        return DomainResult.Success(
            InterviewReply(
                text = response.text,
                usage = response.usage,
            ).also { reply ->
                candidateContentByReply[reply] = candidateContent
            },
        )
    }

    override fun remember(message: String, reply: InterviewReply): DomainResult<Unit> {
        val candidateContent = candidateContentByReply.remove(reply)
            ?: return DomainResult.Failure(
                DomainError.InvalidState("The interview reply was not produced by this session."),
            )
        history += content("user") { text(message) }
        history += candidateContent
        return DomainResult.Success(Unit)
    }

    override fun discard(reply: InterviewReply) {
        candidateContentByReply.remove(reply)
    }
}
