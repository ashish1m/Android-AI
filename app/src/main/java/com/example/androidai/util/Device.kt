package com.example.androidai.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.guava.await

data class DeviceFacts(
    val name: String, val chip: String, val android: Int,
    val totalRamGb: Double, val freeRamGb: Double,
    val freeStorageGb: Double, val lowRam: Boolean,
)

fun readDeviceFacts(context: Context): DeviceFacts {
    val am = context
        .getSystemService(ActivityManager::class.java)
    val mem = ActivityManager.MemoryInfo()
        .also { am.getMemoryInfo(it) }
    val gb = 1_000_000_000.0
    val chip = if (Build.VERSION.SDK_INT >= 31)
        "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}"
    else "Unknown"
    return DeviceFacts(
        name = "${Build.MANUFACTURER} ${Build.MODEL}",
        chip = chip,
        android = Build.VERSION.SDK_INT,
        totalRamGb = mem.totalMem / gb,
        freeRamGb = mem.availMem / gb,
        freeStorageGb =
            StatFs(context.filesDir.path).availableBytes / gb,
        lowRam = am.isLowRamDevice,
    )
}

enum class NanoStatus(val label: String) {
    AVAILABLE("Ready on this phone"),
    DOWNLOADABLE("Supported. Downloads on first use"),
    DOWNLOADING("Supported. Downloading now"),
    UNAVAILABLE("Not supported here. Use the cloud"),
}

suspend fun checkNano(context: Context): NanoStatus {
    val summarizer = Summarization.getClient(
        SummarizerOptions.builder(context)
            .setInputType(SummarizerOptions.InputType.ARTICLE)
            .setOutputType(SummarizerOptions.OutputType.ONE_BULLET)
            .setLanguage(SummarizerOptions.Language.ENGLISH)
            .build()
    )
    return try {
        when (summarizer.checkFeatureStatus().await()) {
            FeatureStatus.AVAILABLE -> NanoStatus.AVAILABLE
            FeatureStatus.DOWNLOADABLE -> NanoStatus.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> NanoStatus.DOWNLOADING
            else -> NanoStatus.UNAVAILABLE
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        NanoStatus.UNAVAILABLE
    } finally {
        summarizer.close()
    }
}

data class LocalModel(
    val name: String,
    val fileGb: Double,
    val measured: String,
)

val catalogue = listOf(
    LocalModel("FunctionGemma 270M", 0.29, "not published"),
    LocalModel("Gemma 3 1B", 1.0, "33 tok/s · S24 Ultra"),
    LocalModel("Gemma 4 E2B", 2.58, "47 tok/s · S26 Ultra"),
    LocalModel("Gemma 4 E4B", 3.65, "18 tok/s · S26 Ultra"),
)

enum class Fit { FITS, TIGHT, NO_ROOM }

fun fitOf(model: LocalModel, device: DeviceFacts): Fit {
    if (model.fileGb * 1.2 > device.freeStorageGb) {
        return Fit.NO_ROOM
    }
// weights + KV cache + engine ≈ 1.3 × the file
    val needGb = model.fileGb * 1.3
    return when {
        device.lowRam -> Fit.NO_ROOM
        needGb <= device.totalRamGb * 0.35 -> Fit.FITS
        needGb <= device.totalRamGb * 0.5 -> Fit.TIGHT
        else -> Fit.NO_ROOM
    }
}
