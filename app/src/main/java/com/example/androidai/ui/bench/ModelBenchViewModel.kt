package com.example.androidai.ui.bench

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.common.CoroutineDispatchers
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ModelBenchViewModel @Inject constructor(
    private val benchClient: ModelBenchClient,
    private val dispatchers: CoroutineDispatchers,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelBenchUiState())
    val uiState: StateFlow<ModelBenchUiState> = _uiState.asStateFlow()

    init {
        loadModelFiles()
    }

    fun loadModelFiles() {
        val files = benchClient.getModelFiles()
        val items = files.map { file ->
            ModelFileItem(
                file = file,
                name = file.name,
                sizeMb = file.length() / 1_000_000,
                isChecked = true
            )
        }
        val showAdb = items.size < 2
        _uiState.update {
            it.copy(
                modelFiles = items,
                showAdbCommand = showAdb
            )
        }
    }

    fun toggleModelSelection(file: File) {
        _uiState.update { currentState ->
            val updated = currentState.modelFiles.map { item ->
                if (item.file.path == file.path) {
                    item.copy(isChecked = !item.isChecked)
                } else {
                    item
                }
            }
            currentState.copy(modelFiles = updated)
        }
    }

    fun runBench() {
        val currentState = _uiState.value
        if (currentState.isRunning) return
        val checkedItems = currentState.modelFiles.filter { it.isChecked }
        if (checkedItems.isEmpty()) return

        _uiState.update {
            it.copy(
                isRunning = true,
                results = emptyList(),
                comparisonSummary = null,
                currentRunningStatus = null,
                userMessage = null
            )
        }

        viewModelScope.launch(dispatchers.default) {
            val accumulatedResults = mutableListOf<BenchModelResult>()

            for (item in checkedItems) {
                _uiState.update {
                    it.copy(currentRunningStatus = "Benching ${item.name}... probe 1 of 8")
                }

                try {
                    val benchResult = benchClient.runBench(item.file) { probe, total ->
                        _uiState.update { state ->
                            val statusText = if (probe > total) {
                                "Measuring speed for ${item.name}..."
                            } else {
                                "Benching ${item.name}... probe $probe of $total"
                            }
                            state.copy(currentRunningStatus = statusText)
                        }
                    }
                    accumulatedResults.add(
                        BenchModelResult(
                            fileName = benchResult.name,
                            fileMb = benchResult.fileMb,
                            backend = benchResult.backend,
                            loadMs = benchResult.loadMs,
                            ramMb = benchResult.ramMb,
                            passed = benchResult.passed,
                            total = benchResult.total,
                            tokensPerSecond = benchResult.tokensPerSecond,
                            isFailed = false
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    accumulatedResults.add(
                        BenchModelResult(
                            fileName = item.name,
                            fileMb = item.sizeMb,
                            backend = "Failed",
                            isFailed = true,
                            errorMessage = e.message ?: "Failed to load model"
                        )
                    )
                }
            }

            val summary = calculateComparisonSummary(accumulatedResults)
            _uiState.update {
                it.copy(
                    isRunning = false,
                    currentRunningStatus = null,
                    results = accumulatedResults,
                    comparisonSummary = summary
                )
            }
        }
    }

    fun generateCopyableResultsText(): String {
        val state = _uiState.value
        val results = state.results
        if (results.isEmpty()) return ""

        val sb = StringBuilder()
        sb.append("File").append(" | ").append(results.joinToString(" | ") { it.fileName }).append("\n")
        sb.append("Backend").append(" | ").append(results.joinToString(" | ") { it.backend }).append("\n")
        sb.append("Load time").append(" | ").append(results.joinToString(" | ") { if (it.loadMs != null) "${it.loadMs} ms" else "N/A" }).append("\n")
        sb.append("Memory").append(" | ").append(results.joinToString(" | ") { if (it.ramMb != null) "${it.ramMb} MB" else "N/A" }).append("\n")
        sb.append("Probes passed").append(" | ").append(results.joinToString(" | ") { if (it.passed != null && it.total != null) "${it.passed}/${it.total}" else "N/A" }).append("\n")
        sb.append("Speed").append(" | ").append(results.joinToString(" | ") { if (it.tokensPerSecond != null) String.format(Locale.US, "%.1f tok/s", it.tokensPerSecond) else "N/A" }).append("\n")

        state.comparisonSummary?.let { summary ->
            sb.append("\n").append(summary)
        }

        return sb.toString()
    }

    fun userMessageShown() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun calculateComparisonSummary(results: List<BenchModelResult>): String? {
        val successful = results.filter { !it.isFailed && it.loadMs != null && it.passed != null && it.total != null && it.fileMb > 0 }
        if (successful.size < 2) return null

        val sorted = successful.sortedBy { it.fileMb }
        val smaller = sorted.first()
        val larger = sorted.last()

        if (smaller.fileMb == larger.fileMb || larger.fileMb == 0L) return null

        val percentage = ((smaller.fileMb.toDouble() / larger.fileMb) * 100).toInt()
        return "Smaller model passes ${smaller.passed} of ${smaller.total} probes at ${percentage}% of the size."
    }
}
