package com.example.androidai.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PromptUiState {
    data object Initial : PromptUiState
    data object Loading : PromptUiState
    data class Success(
        val responseText: String,
        val tokenCount: Int
    ) : PromptUiState
    data class Error(val errorMessage: String) : PromptUiState
}

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<PromptUiState>(PromptUiState.Initial)
    val uiState: StateFlow<PromptUiState> = _uiState.asStateFlow()

    // Initialize the Gemini Developer API backend service using GenerativeBackend.googleAI()
    // No API key is stored in the app; Firebase AI Logic handles backend authentication securely.
    private val model = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.6-flash")

    fun sendPrompt(prompt: String) {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty()) return

        viewModelScope.launch {
            _uiState.value = PromptUiState.Loading
            try {
                Log.d("MainViewModel", "Counting tokens for prompt: $trimmedPrompt")
                // Call countTokens() before sending content generation request
                val countResponse = model.countTokens(trimmedPrompt)
                val tokenCount = countResponse.totalTokens

                Log.d("MainViewModel", "Sending prompt to Gemini: $trimmedPrompt (Tokens: $tokenCount)")
                val response = model.generateContent(trimmedPrompt)
                val responseText = response.text ?: "No text returned from Gemini."
                Log.d("MainViewModel", "Received Gemini Response: $responseText")

                _uiState.value = PromptUiState.Success(
                    responseText = responseText,
                    tokenCount = tokenCount
                )
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error generating content with Gemini", e)
                _uiState.value = PromptUiState.Error(
                    errorMessage = e.localizedMessage ?: "An unknown error occurred while communicating with Gemini."
                )
            }
        }
    }

}