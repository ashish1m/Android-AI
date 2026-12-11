package com.example.androidai.ui.canrunai

import com.example.androidai.util.DeviceFacts
import com.example.androidai.util.Fit
import com.example.androidai.util.LocalModel
import com.example.androidai.util.NanoStatus
import java.util.Locale

data class ModelFit(
    val model: LocalModel,
    val fit: Fit,
)

data class CanRunAiUiState(
    val device: DeviceFacts? = null,
    val nanoStatus: NanoStatus? = null,
    val isCheckingNano: Boolean = true,
    val models: List<ModelFit> = emptyList(),
) {
    /** Largest catalogue model that comfortably fits in RAM, if any. */
    val biggestFittingModel: LocalModel?
        get() = models
            .filter { it.fit == Fit.FITS }
            .maxByOrNull { it.model.fileGb }
            ?.model
}

fun formatGb(valueGb: Double): String = String.format(Locale.US, "%.1f GB", valueGb)
