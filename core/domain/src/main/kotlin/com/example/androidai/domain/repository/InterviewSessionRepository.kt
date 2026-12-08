package com.example.androidai.domain.repository

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply

interface InterviewSession {
    suspend fun ask(message: String, memory: InterviewMemory): DomainResult<InterviewReply>
    fun remember(message: String, reply: InterviewReply): DomainResult<Unit>
    fun discard(reply: InterviewReply)
}

fun interface InterviewSessionFactory {
    fun create(topic: String, level: String): InterviewSession
}
