package com.example.androidai.ui.chat

import androidx.compose.runtime.Immutable
import com.example.androidai.data.model.ReplyStats
import java.util.UUID

enum class ModelLoadState {
    NOT_LOADED,
    LOADING,
    LOADED,
    FAILED
}

enum class Sender {
    USER,
    MODEL
}

@Immutable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
    val isStreaming: Boolean = false,
    val stats: ReplyStats? = null
)

@Immutable
data class OnDeviceChatUiState(
    val modelLoadState: ModelLoadState = ModelLoadState.NOT_LOADED,
    val loadTimeMs: Long = 0L,
    val backend: String = "none",
    val isModelFileMissing: Boolean = false,
    val adbPushCommand: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isStreaming: Boolean = false,
    val errorMessage: String? = null
)
