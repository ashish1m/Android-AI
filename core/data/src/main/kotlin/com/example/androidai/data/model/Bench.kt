package com.example.androidai.data.model

import android.content.Context
import android.os.Debug
import java.io.File

data class Bench(
    val name: String, val fileMb: Long,
    val loadMs: Long, val ramMb: Int,
    val passed: Int, val total: Int,
    val tokensPerSecond: Double, val backend: String,
)
fun pssMb(): Int = Debug.MemoryInfo()
    .also { Debug.getMemoryInfo(it) }.totalPss / 1024

suspend fun bench(
    context: Context,
    file: File,
    onProgress: (probe: Int, total: Int) -> Unit = { _, _ -> }
): Bench {
    val llm = LocalLlm(context)
    val before = pssMb()
    val loadMs = llm.load(file)
    val ramMb = pssMb() - before
    try {
        var passed = 0
        val speeds = mutableListOf<Double>()
        llm.newChat(GREEDY)
        for ([index, probe] in PROBES.withIndex()) {
            onProgress(index + 1, PROBES.size)
            try {
                val answer = StringBuilder()
                val stats = llm.sendMeasured(probe.question, onPiece = { answer.append(it) }, timeoutMs = 15_000L)
                if (stats.tokensPerSecond > 0.0) {
                    speeds.add(stats.tokensPerSecond)
                }
                if (probe.mustContain.all {
                        answer.contains(it, ignoreCase = true) })
                    passed++
            } catch (e: kotlinx.coroutines.CancellationException) {
                if (e !is kotlinx.coroutines.TimeoutCancellationException) throw e
            } catch (_: Exception) {
            }
        }
        onProgress(PROBES.size + 1, PROBES.size)
        try {
            val speedStat = llm.sendMeasured(SPEED_PROMPT, onPiece = {}, timeoutMs = 15_000L)
            if (speedStat.tokensPerSecond > 0.0) {
                speeds.add(speedStat.tokensPerSecond)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (e !is kotlinx.coroutines.TimeoutCancellationException) throw e
        } catch (_: Exception) {
        }
        val tps = if (speeds.isNotEmpty()) speeds.sorted()[speeds.size / 2] else 0.0
        return Bench(file.name, file.length() / 1_000_000,
            loadMs, ramMb, passed, PROBES.size,
            tps, llm.backend)
    } finally {
        llm.close()
    }
}