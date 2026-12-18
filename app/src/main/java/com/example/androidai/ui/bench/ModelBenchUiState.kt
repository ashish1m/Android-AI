package com.example.androidai.ui.bench

import androidx.compose.runtime.Immutable
import java.io.File

@Immutable
data class ModelFileItem(
    val file: File,
    val name: String,
    val sizeMb: Long,
    val isChecked: Boolean = true,
)

@Immutable
data class BenchModelResult(
    val fileName: String,
    val fileMb: Long,
    val backend: String,
    val loadMs: Long? = null,
    val ramMb: Int? = null,
    val passed: Int? = null,
    val total: Int? = null,
    val tokensPerSecond: Double? = null,
    val isFailed: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class ModelBenchUiState(
    val modelFiles: List<ModelFileItem> = emptyList(),
    val isRunning: Boolean = false,
    val currentRunningStatus: String? = null,
    val results: List<BenchModelResult> = emptyList(),
    val comparisonSummary: String? = null,
    val adbPushCommand: String = "adb push model.litertlm /sdcard/Android/data/com.example.androidai/files/",
    val showAdbCommand: Boolean = false,
    val userMessage: String? = null,
)
