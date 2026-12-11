package com.example.androidai.ui.canrunai

import app.cash.turbine.test
import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.util.DeviceFacts
import com.example.androidai.util.Fit
import com.example.androidai.util.NanoStatus
import com.example.androidai.util.catalogue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CanRunAiViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is checking nano with no device yet`() {
        val viewModel = createViewModel()

        val state = viewModel.uiState.value

        assertNull(state.device)
        assertNull(state.nanoStatus)
        assertTrue(state.isCheckingNano)
        assertTrue(state.models.isEmpty())
        assertNull(state.biggestFittingModel)
    }

    @Test
    fun `facts and model fits are published before the nano check finishes`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<NanoStatus>()
        val facts = device()
        val viewModel = createViewModel(facts = facts, nanoGate = gate)

        viewModel.uiState.test {
            assertNull(awaitItem().device)

            runCurrent()

            val checkingState = awaitItem()
            assertEquals(facts, checkingState.device)
            assertNull(checkingState.nanoStatus)
            assertTrue(checkingState.isCheckingNano)
            assertEquals(catalogue.map { it.name }, checkingState.models.map { it.model.name })

            gate.complete(NanoStatus.AVAILABLE)
            runCurrent()

            val doneState = awaitItem()
            assertEquals(NanoStatus.AVAILABLE, doneState.nanoStatus)
            assertFalse(doneState.isCheckingNano)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `models are classified with fitOf for the loaded device`() = runTest(testDispatcher) {
        // 12 GB RAM, plenty of storage: 1.3 * fileGb <= 4.2 GB fits, <= 6.0 GB is tight.
        val viewModel = createViewModel(facts = device())

        advanceUntilIdle()

        val models = viewModel.uiState.value.models
        assertEquals(Fit.FITS, models.first { it.model.name == "FunctionGemma 270M" }.fit)
        assertEquals(Fit.FITS, models.first { it.model.name == "Gemma 3 1B" }.fit)
        assertEquals(Fit.FITS, models.first { it.model.name == "Gemma 4 E2B" }.fit)
        assertEquals(Fit.TIGHT, models.first { it.model.name == "Gemma 4 E4B" }.fit)
    }

    @Test
    fun `biggest fitting model is the largest model marked Fits`() = runTest(testDispatcher) {
        val viewModel = createViewModel(facts = device())

        advanceUntilIdle()

        assertEquals("Gemma 4 E2B", viewModel.uiState.value.biggestFittingModel?.name)
    }

    @Test
    fun `no model fits on a low RAM device`() = runTest(testDispatcher) {
        val viewModel = createViewModel(facts = device(lowRam = true))

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.models.all { it.fit == Fit.NO_ROOM })
        assertNull(state.biggestFittingModel)
    }

    @Test
    fun `device facts and nano status are each read exactly once`() = runTest(testDispatcher) {
        val reader = FakeDeviceFactsReader(device())
        val checker = FakeNanoStatusChecker(NanoStatus.DOWNLOADABLE)
        val viewModel = CanRunAiViewModel(reader, checker, FakeCoroutineDispatchers(testDispatcher))

        advanceUntilIdle()
        // Re-reading the state (e.g. recomposition) must not re-run the checks.
        viewModel.uiState.value
        advanceUntilIdle()

        assertEquals(1, reader.calls)
        assertEquals(1, checker.calls)
        assertEquals(NanoStatus.DOWNLOADABLE, viewModel.uiState.value.nanoStatus)
        assertFalse(viewModel.uiState.value.isCheckingNano)
    }

    @Test
    fun `nano check failure falls back to UNAVAILABLE`() = runTest(testDispatcher) {
        val checker = FakeNanoStatusChecker(error = IllegalStateException("AICore missing"))
        val viewModel = CanRunAiViewModel(
            FakeDeviceFactsReader(device()),
            checker,
            FakeCoroutineDispatchers(testDispatcher),
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(NanoStatus.UNAVAILABLE, state.nanoStatus)
        assertFalse(state.isCheckingNano)
        assertEquals("Google Pixel 9", state.device?.name)
    }

    @Test
    fun `formatGb shows one decimal place`() {
        assertEquals("12.0 GB", formatGb(12.0))
        assertEquals("2.6 GB", formatGb(2.58))
        assertEquals("0.3 GB", formatGb(0.29))
        assertEquals("100.0 GB", formatGb(100.04))
    }

    private fun createViewModel(
        facts: DeviceFacts = device(),
        nanoStatus: NanoStatus = NanoStatus.AVAILABLE,
        nanoGate: CompletableDeferred<NanoStatus>? = null,
    ): CanRunAiViewModel = CanRunAiViewModel(
        FakeDeviceFactsReader(facts),
        FakeNanoStatusChecker(nanoStatus, gate = nanoGate),
        FakeCoroutineDispatchers(testDispatcher),
    )

    private fun device(
        totalRamGb: Double = 12.0,
        freeStorageGb: Double = 100.0,
        lowRam: Boolean = false,
    ): DeviceFacts = DeviceFacts(
        name = "Google Pixel 9",
        chip = "Google Tensor G4",
        android = 35,
        totalRamGb = totalRamGb,
        freeRamGb = 5.4,
        freeStorageGb = freeStorageGb,
        lowRam = lowRam,
    )

    private class FakeCoroutineDispatchers(
        private val dispatcher: CoroutineDispatcher,
    ) : CoroutineDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

    private class FakeDeviceFactsReader(
        private val facts: DeviceFacts,
    ) : DeviceFactsReader {
        var calls = 0
            private set

        override fun readFacts(): DeviceFacts {
            calls++
            return facts
        }
    }

    private class FakeNanoStatusChecker(
        private val status: NanoStatus = NanoStatus.AVAILABLE,
        private val error: Throwable? = null,
        private val gate: CompletableDeferred<NanoStatus>? = null,
    ) : NanoStatusChecker {
        var calls = 0
            private set

        override suspend fun checkNanoStatus(): NanoStatus {
            calls++
            error?.let { throw it }
            return gate?.await() ?: status
        }
    }

}
