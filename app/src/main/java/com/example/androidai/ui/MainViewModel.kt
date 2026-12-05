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
    object Initial : PromptUiState
    object Loading : PromptUiState
    data class Success(val responseText: String) : PromptUiState
    data class Error(val errorMessage: String) : PromptUiState
}

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<PromptUiState>(PromptUiState.Initial)
    val uiState: StateFlow<PromptUiState> = _uiState.asStateFlow()

    // Initialize the Gemini Developer API backend service with a valid Gemini model.
    private val model = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.6-flash")

    fun sendPrompt(prompt: String) {
        viewModelScope.launch {
            _uiState.value = PromptUiState.Loading
            try {
                Log.d("MainViewModel", "Sending prompt to Gemini: $prompt")
                val response = model.generateContent(prompt)
                val responseText = response.text ?: "No text returned."
                Log.d("MainViewModel", "Received Gemini Response: $responseText")
                _uiState.value = PromptUiState.Success(responseText)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error generating content with Gemini", e)
                _uiState.value = PromptUiState.Error(e.localizedMessage ?: "Unknown error occurred")
            }
        }
    }

}