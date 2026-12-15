package com.example.androidai.ui.summariser

import androidx.compose.runtime.Immutable

sealed interface NanoReadinessState {
    data object Checking : NanoReadinessState
    data class Downloading(val percent: Int) : NanoReadinessState
    data object Ready : NanoReadinessState
    data object Unavailable : NanoReadinessState
}

enum class SummarySourceKind {
    ON_DEVICE,
    CLOUD,
}

@Immutable
data class OfflineSummariserUiState(
    val nanoState: NanoReadinessState = NanoReadinessState.Checking,
    val allowCloud: Boolean = true,
    val inputText: String = "",
    val charCount: Int = 0,
    val estimatedTokens: Int = 0,
    val willUseCloudForLength: Boolean = false,
    val isRunning: Boolean = false,
    val sourceLabel: String? = null,
    val sourceKind: SummarySourceKind? = null,
    val summaryText: String = "",
    val firstWordsMillis: Long? = null,
    val doneMillis: Long? = null,
    val blockedReason: String? = null,
    val errorMessage: String? = null,
)
