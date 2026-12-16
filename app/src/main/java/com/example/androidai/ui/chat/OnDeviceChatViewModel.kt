package com.example.androidai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.common.CoroutineDispatchers
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class OnDeviceChatViewModel @Inject constructor(
    private val llmClient: LocalLlmClient,
    private val dispatchers: CoroutineDispatchers,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnDeviceChatUiState())
    val uiState: StateFlow<OnDeviceChatUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null

    init {
        checkModelFile()
    }

    fun checkModelFile() {
        val exists = llmClient.isModelFileExists()
        val adbCmd = "adb push gemma.litertlm /sdcard/Android/data/com.example.androidai/files/gemma.litertlm"
        _uiState.update {
            it.copy(
                isModelFileMissing = !exists,
                adbPushCommand = adbCmd
            )
        }
    }

    fun loadModel() {
        if (_uiState.value.modelLoadState == ModelLoadState.LOADING) return
        _uiState.update { it.copy(modelLoadState = ModelLoadState.LOADING, errorMessage = null) }

        viewModelScope.launch(dispatchers.io) {
            try {
                val loadTime = llmClient.loadModel(llmClient.modelFile)
                val backendName = llmClient.backend
                _uiState.update {
                    it.copy(
                        modelLoadState = ModelLoadState.LOADED,
                        loadTimeMs = loadTime,
                        backend = backendName,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        modelLoadState = ModelLoadState.FAILED,
                        errorMessage = "Failed to load model: ${e.message ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun onInputTextChange(newText: String) {
        _uiState.update { it.copy(inputText = newText) }
    }

    fun sendMessage() {
        val prompt = _uiState.value.inputText.trim()
        if (prompt.isBlank() || _uiState.value.isStreaming) return

        val userMessage = ChatMessage(sender = Sender.USER, text = prompt)
        val modelMessage = ChatMessage(sender = Sender.MODEL, text = "", isStreaming = true)

        val updatedMessages = _uiState.value.messages + userMessage + modelMessage
        val modelMessageId = modelMessage.id

        _uiState.update {
            it.copy(
                messages = updatedMessages,
                inputText = "",
                isStreaming = true,
                errorMessage = null
            )
        }

        streamJob = viewModelScope.launch(dispatchers.io) {
            try {
                val stats = llmClient.sendMeasured(prompt) { piece ->
                    _uiState.update { currentState ->
                        val currentList = currentState.messages.map { msg ->
                            if (msg.id == modelMessageId) {
                                msg.copy(text = msg.text + piece)
                            } else {
                                msg
                            }
                        }
                        currentState.copy(messages = currentList)
                    }
                }
                _uiState.update { currentState ->
                    val currentList = currentState.messages.map { msg ->
                        if (msg.id == modelMessageId) {
                            msg.copy(isStreaming = false, stats = stats)
                        } else {
                            msg
                        }
                    }
                    currentState.copy(messages = currentList, isStreaming = false)
                }
            } catch (e: CancellationException) {
                _uiState.update { currentState ->
                    val currentList = currentState.messages.map { msg ->
                        if (msg.id == modelMessageId) {
                            msg.copy(isStreaming = false)
                        } else {
                            msg
                        }
                    }
                    currentState.copy(messages = currentList, isStreaming = false)
                }
                throw e
            } catch (e: Exception) {
                _uiState.update { currentState ->
                    val currentList = currentState.messages.map { msg ->
                        if (msg.id == modelMessageId) {
                            msg.copy(isStreaming = false)
                        } else {
                            msg
                        }
                    }
                    currentState.copy(
                        messages = currentList,
                        isStreaming = false,
                        errorMessage = e.message ?: "Failed to receive response"
                    )
                }
            }
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        _uiState.update { currentState ->
            val updatedMessages = currentState.messages.map { msg ->
                if (msg.isStreaming) msg.copy(isStreaming = false) else msg
            }
            currentState.copy(messages = updatedMessages, isStreaming = false)
        }
    }

    fun newChat() {
        stopStreaming()
        try {
            llmClient.newChat()
        } catch (_: Exception) {
        }
        _uiState.update {
            it.copy(
                messages = emptyList(),
                inputText = "",
                isStreaming = false,
                errorMessage = null
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopStreaming()
        try {
            llmClient.close()
        } catch (_: Exception) {
        }
    }
}
