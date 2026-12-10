package com.example.androidai.ui.sampling

import app.cash.turbine.test
import com.example.androidai.domain.usecase.EvaluateSamplingUseCase
import com.example.androidai.domain.usecase.PickSampleWordsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SamplingPlaygroundViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: SamplingPlaygroundViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = SamplingPlaygroundViewModel(
            evaluateSampling = EvaluateSamplingUseCase(),
            pickSampleWords = PickSampleWordsUseCase(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state shows sentence template and all six words summing to 1`() {
        val state = viewModel.uiState.value

        assertEquals("The best thing about Android is that it's ___", state.sentenceTemplate)
        assertEquals(1.0f, state.temperature, 1e-6f)
        assertEquals(6, state.topK)
        assertEquals(1.0f, state.topP, 1e-6f)
        assertEquals(6, state.words.size)
        assertTrue(state.words.all { it.isIncluded })
        assertEquals(1.0, state.words.sumOf { it.probability }, 1e-6)
        assertTrue(state.pickCounts.isEmpty())
    }

    @Test
    fun `onTemperatureChanged updates probabilities live and clamps range`() =
        runTest(testDispatcher) {
            viewModel.uiState.test {
                val initial = awaitItem()
                val initialFlexibleProb = initial.words.first { it.word == "flexible" }.probability

                viewModel.onTemperatureChanged(0.2f)
                val lowTempState = awaitItem()
                assertEquals(0.2f, lowTempState.temperature, 1e-6f)
                val lowTempFlexibleProb =
                    lowTempState.words.first { it.word == "flexible" }.probability
                assertTrue(lowTempFlexibleProb > initialFlexibleProb)

                viewModel.onTemperatureChanged(5.0f)
                val clampedHighState = awaitItem()
                assertEquals(2.0f, clampedHighState.temperature, 1e-6f)

                viewModel.onTemperatureChanged(0.01f)
                val clampedLowState = awaitItem()
                assertEquals(0.1f, clampedLowState.temperature, 1e-6f)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `onTopKChanged excludes tail words and renormalizes included words`() =
        runTest(testDispatcher) {
            viewModel.uiState.test {
                awaitItem()

                viewModel.onTopKChanged(2)
                val updated = awaitItem()

                assertEquals(2, updated.topK)
                val included = updated.words.filter { it.isIncluded }
                val excluded = updated.words.filterNot { it.isIncluded }
                assertEquals(listOf("flexible", "open"), included.map { it.word })
                assertEquals(4, excluded.size)
                assertEquals(1.0, included.sumOf { it.probability }, 1e-6)

                viewModel.onTopKChanged(99)
                assertEquals(6, awaitItem().topK)

                viewModel.onTopKChanged(0)
                assertEquals(1, awaitItem().topK)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `onTopPChanged excludes words outside cumulative probability`() =
        runTest(testDispatcher) {
            viewModel.uiState.test {
                awaitItem()

                viewModel.onTopPChanged(0.1f)
                val updated = awaitItem()

                assertEquals(0.1f, updated.topP, 1e-6f)
                val included = updated.words.filter { it.isIncluded }
                assertEquals(listOf("flexible"), included.map { it.word })
                assertFalse(updated.words.first { it.word == "open" }.isIncluded)
                assertEquals(1.0, included.sumOf { it.probability }, 1e-6)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `pickTwentyWords with topK 1 always picks flexible 20 times`() {
        viewModel.onTopKChanged(1)
        viewModel.pickTwentyWords()

        val state = viewModel.uiState.value
        assertEquals(mapOf("flexible" to 20), state.pickCounts)
    }

    @Test
    fun `changing slider clears previous pickCounts`() {
        viewModel.pickTwentyWords()
        assertEquals(20, viewModel.uiState.value.pickCounts.values.sum())

        viewModel.onTemperatureChanged(1.5f)
        assertTrue(viewModel.uiState.value.pickCounts.isEmpty())
    }

    @Test(expected = kotlinx.coroutines.CancellationException::class)
    fun `pickTwentyWords rethrows CancellationException`() {
        val failingViewModel = SamplingPlaygroundViewModel(
            evaluateSampling = EvaluateSamplingUseCase(),
            pickSampleWords = PickSampleWordsUseCase { throw kotlinx.coroutines.CancellationException("Cancelled") },
        )
        failingViewModel.pickTwentyWords()
    }
}
