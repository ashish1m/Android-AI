package com.example.androidai.ui.canrunai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.util.DeviceFacts
import com.example.androidai.util.NanoStatus
import com.example.androidai.util.catalogue
import com.example.androidai.util.fitOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Seam over `readDeviceFacts(context)` so the ViewModel stays unit-testable. */
interface DeviceFactsReader {
    fun readFacts(): DeviceFacts
}

/** Seam over `checkNano(context)` so the ViewModel stays unit-testable. */
interface NanoStatusChecker {
    suspend fun checkNanoStatus(): NanoStatus
}

@HiltViewModel
class CanRunAiViewModel @Inject constructor(
    private val deviceFactsReader: DeviceFactsReader,
    private val nanoStatusChecker: NanoStatusChecker,
    private val dispatchers: CoroutineDispatchers,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CanRunAiUiState())
    val uiState: StateFlow<CanRunAiUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(dispatchers.io) {
            val device = try {
                deviceFactsReader.readFacts()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            if (device != null) {
                val models = catalogue.map { model ->
                    ModelFit(model = model, fit = fitOf(model, device))
                }
                _uiState.update { it.copy(device = device, models = models) }
            }

            val nanoStatus = try {
                nanoStatusChecker.checkNanoStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                NanoStatus.UNAVAILABLE
            }
            _uiState.update {
                it.copy(nanoStatus = nanoStatus, isCheckingNano = false)
            }
        }
    }
}
