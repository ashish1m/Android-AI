package com.example.androidai.data.model

import android.content.Context
import android.os.SystemClock
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class LocalLlm(
    val context: Context
) {

    private var engine: Engine? = null
    private var chat: Conversation? = null
    var backend = "none"
        private set

    val modelFile = File(
        context.getExternalFilesDir(null),
        "Qwen3-0.6B.litertlm"
    )

    suspend fun load(model: File): Long = withContext(Dispatchers.IO) {
        require(model.exists()) { "No model at${model.path}" }
        val start = SystemClock.elapsedRealtime()
        val choices = listOf(
            "GPU" to Backend.GPU(),
            "CPU" to Backend.CPU(),
        )
        var lastException: Throwable? = null
        for ([name, choice] in choices) {
            val candidate = Engine(
                EngineConfig(
                    modelPath = model.path,
                    backend = choice,
                    cacheDir = context.cacheDir.path,
                )
            )
            try {
                candidate.initialize()
                engine = candidate
                backend = name
                break
            } catch (e: Exception) {
                lastException = e
                runCatching { candidate.close() }
            }
        }
        checkNotNull(engine) {
            "Didn't load on GPU or CPU: ${lastException?.message ?: "Initialization failed"}"
        }
        newChat()
        SystemClock.elapsedRealtime() - start
    }

    /** Forgets the history. The model stays. */
    fun newChat() {
        chat?.close()
        chat = checkNotNull(engine).createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(
                    "You are a helpful assistant for Android " +
                            "developers. Answer in at most five sentences."
                ),
                samplerConfig = SamplerConfig(
                    topK = 40, topP = 0.95, temperature = 0.7
                ),
            )
        )
    }

    /** Streams the reply, piece by piece. */
    fun send(text: String): Flow<String> =
        checkNotNull(chat).sendMessageAsync(text)
            .map { it.toString() }
            .flowOn(Dispatchers.IO)

    fun close() {
        chat?.close()
        engine?.close()
    }

}

data class ReplyStats(
    val firstTokenMs: Long,
    val tokensPerSecond: Double,
)

suspend fun LocalLlm.sendMeasured(
    text: String,
    onPiece: (String) -> Unit,
): ReplyStats {
    val sent = SystemClock.elapsedRealtime()
    var first = 0L
    var chars = 0
    send(text).collect { piece ->
        if (first == 0L) first = SystemClock.elapsedRealtime()
        chars += piece.length
        onPiece(piece)
    }
    val decodeSeconds =
        (SystemClock.elapsedRealtime() - first)
            .coerceAtLeast(1) / 1000.0
    return ReplyStats(
        firstTokenMs = first - sent,
        tokensPerSecond = (chars / 4.0) / decodeSeconds,
    )
}