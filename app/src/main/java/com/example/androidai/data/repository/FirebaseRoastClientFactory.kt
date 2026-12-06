package com.example.androidai.data.repository

import com.example.androidai.domain.common.CoroutineDispatchers
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
import com.example.androidai.domain.service.systemInstructionFor
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import javax.inject.Inject

const val ROAST_MODEL_NAME = "gemini-3.5-flash-lite"

fun modelFor(style: Style): GenerativeModel {
    val instruction = systemInstructionFor(style)
    return Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = ROAST_MODEL_NAME,
            systemInstruction = instruction?.let { content { text(it) } },
        )
}

fun interface RawRoastModel {
    fun generateContentStream(prompt: String): Flow<String?>
}

fun interface RawRoastModelFactory {
    fun create(style: Style): RawRoastModel
}

class FirebaseRawRoastModelFactory @Inject constructor() : RawRoastModelFactory {
    override fun create(style: Style): RawRoastModel {
        val model = modelFor(style)
        return RawRoastModel { prompt ->
            model.generateContentStream(prompt).map { it.text }
        }
    }
}

class FirebaseRoastClientFactory @Inject constructor(
    private val rawModelFactory: RawRoastModelFactory,
    private val dispatchers: CoroutineDispatchers,
) : RoastClientFactory {
    override fun create(style: Style): RoastCodeClient {
        val rawModel = rawModelFactory.create(style)
        return RoastCodeClient { code ->
            rawModel.generateContentStream(code)
                .mapNotNull { it?.takeIf(String::isNotEmpty) }
                .flowOn(dispatchers.io)
        }
    }
}
