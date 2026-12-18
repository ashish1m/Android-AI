package com.example.androidai.ui.bench

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.model.Bench
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ModelBenchViewModelTest {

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
    fun `initial state shows ADB push command when fewer than two models found`() = runTest(testDispatcher) {
        val file1 = File("model-a.litertlm")
        val fakeClient = FakeModelBenchClient(files = listOf(file1))

        val viewModel = ModelBenchViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        val state = viewModel.uiState.value
        assertEquals(1, state.modelFiles.size)
        assertTrue(state.showAdbCommand)
    }

    @Test
    fun `initial state hides ADB push command when two or more models found`() = runTest(testDispatcher) {
        val file1 = File("model-a.litertlm")
        val file2 = File("model-b.litertlm")
        val fakeClient = FakeModelBenchClient(files = listOf(file1, file2))

        val viewModel = ModelBenchViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        val state = viewModel.uiState.value
        assertEquals(2, state.modelFiles.size)
        assertFalse(state.showAdbCommand)
    }

    @Test
    fun `toggleModelSelection updates model checked state`() = runTest(testDispatcher) {
        val file1 = File("model-a.litertlm")
        val fakeClient = FakeModelBenchClient(files = listOf(file1))
        val viewModel = ModelBenchViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        viewModel.toggleModelSelection(file1)

        val state = viewModel.uiState.value
        assertFalse(state.modelFiles.first().isChecked)
    }

    @Test
    fun `runBench executes models sequentially and calculates comparison summary`() = runTest(testDispatcher) {
        val file1 = File("model-a.litertlm")
        val file2 = File("model-b.litertlm")
        val fakeClient = FakeModelBenchClient(
            files = listOf(file1, file2),
            benchResponses = mapOf(
                "model-a.litertlm" to Bench(
                    name = "model-a.litertlm",
                    fileMb = 300,
                    loadMs = 450,
                    ramMb = 120,
                    passed = 7,
                    total = 8,
                    tokensPerSecond = 14.2,
                    backend = "GPU"
                ),
                "model-b.litertlm" to Bench(
                    name = "model-b.litertlm",
                    fileMb = 600,
                    loadMs = 820,
                    ramMb = 250,
                    passed = 8,
                    total = 8,
                    tokensPerSecond = 18.5,
                    backend = "GPU"
                )
            )
        )
        val viewModel = ModelBenchViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        viewModel.runBench()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertEquals(2, state.results.size)
        assertEquals("Smaller model passes 7 of 8 probes at 50% of the size.", state.comparisonSummary)
    }

    @Test
    fun `runBench continues execution when a model fails to load`() = runTest(testDispatcher) {
        val file1 = File("model-a.litertlm")
        val file2 = File("model-b.litertlm")
        val fakeClient = FakeModelBenchClient(
            files = listOf(file1, file2),
            shouldFailForFile = setOf("model-a.litertlm"),
            benchResponses = mapOf(
                "model-b.litertlm" to Bench(
                    name = "model-b.litertlm",
                    fileMb = 600,
                    loadMs = 820,
                    ramMb = 250,
                    passed = 8,
                    total = 8,
                    tokensPerSecond = 18.5,
                    backend = "GPU"
                )
            )
        )
        val viewModel = ModelBenchViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        viewModel.runBench()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRunning)
        assertEquals(2, state.results.size)
        assertTrue(state.results[0].isFailed)
        assertEquals("Failed", state.results[0].backend)
        assertFalse(state.results[1].isFailed)
        assertEquals("GPU", state.results[1].backend)
    }

    @Test
    fun `generateCopyableResultsText outputs formatted table text`() = runTest(testDispatcher) {
        val file1 = File("model-a.litertlm")
        val file2 = File("model-b.litertlm")
        val fakeClient = FakeModelBenchClient(
            files = listOf(file1, file2),
            benchResponses = mapOf(
                "model-a.litertlm" to Bench(
                    name = "model-a.litertlm",
                    fileMb = 300,
                    loadMs = 450,
                    ramMb = 120,
                    passed = 7,
                    total = 8,
                    tokensPerSecond = 14.2,
                    backend = "GPU"
                ),
                "model-b.litertlm" to Bench(
                    name = "model-b.litertlm",
                    fileMb = 600,
                    loadMs = 820,
                    ramMb = 250,
                    passed = 8,
                    total = 8,
                    tokensPerSecond = 18.5,
                    backend = "GPU"
                )
            )
        )
        val viewModel = ModelBenchViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        viewModel.runBench()
        advanceUntilIdle()

        val copyText = viewModel.generateCopyableResultsText()
        assertTrue(copyText.contains("File | model-a.litertlm | model-b.litertlm"))
        assertTrue(copyText.contains("Backend | GPU | GPU"))
        assertTrue(copyText.contains("Smaller model passes 7 of 8 probes at 50% of the size."))
    }

    private class FakeModelBenchClient(
        private val files: List<File> = emptyList(),
        private val benchResponses: Map<String, Bench> = emptyMap(),
        private val shouldFailForFile: Set<String> = emptySet(),
    ) : ModelBenchClient {

        override fun getModelFiles(): List<File> = files

        override suspend fun runBench(
            file: File,
            onProgress: (probe: Int, total: Int) -> Unit
        ): Bench {
            if (shouldFailForFile.contains(file.name)) {
                throw RuntimeException("Out of memory loading model ${file.name}")
            }
            onProgress(1, 8)
            onProgress(8, 8)
            return benchResponses[file.name] ?: Bench(
                name = file.name,
                fileMb = file.length() / 1_000_000,
                loadMs = 500,
                ramMb = 150,
                passed = 7,
                total = 8,
                tokensPerSecond = 15.0,
                backend = "GPU"
            )
        }
    }

    private class FakeCoroutineDispatchers(
        private val testDispatcher: CoroutineDispatcher
    ) : CoroutineDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }
}
