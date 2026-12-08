package com.example.androidai.ui.roast

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.ParsedRoast
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
import com.example.androidai.domain.usecase.ParseRoastResponseUseCase
import com.example.androidai.domain.usecase.StreamCodeRoastUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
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
class RoastMyCodeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val createdStyles = mutableListOf<Style>()
    private val streamByStyle = mutableMapOf<Style, (String) -> Flow<DomainResult<String>>>()
    private val recordedPrompts = mutableListOf<Pair<Style, String>>()
    private lateinit var viewModel: RoastMyCodeViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        createdStyles.clear()
        streamByStyle.clear()
        recordedPrompts.clear()
        val factory = RoastClientFactory { style ->
            createdStyles.add(style)
            RoastCodeClient { code ->
                recordedPrompts.add(style to code)
                streamByStyle[style]?.invoke(code) ?: flowOf()
            }
        }
        viewModel = RoastMyCodeViewModel(
            streamCodeRoast = StreamCodeRoastUseCase(factory),
            parseRoastResponse = ParseRoastResponseUseCase(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state defaults to Persona plus examples and empty fields`() {
        val state = viewModel.uiState.value

        assertEquals("", state.codeInput)
        assertEquals(Style.EXAMPLES, state.selectedStyle)
        assertEquals("", state.submittedCode)
        assertEquals("", state.rawReply)
        assertNull(state.parsedRoast)
        assertFalse(state.isStreaming)
        assertNull(state.errorMessage)
    }

    @Test
    fun `onCodeChanged updates codeInput and clears previous error`() = runTest(testDispatcher) {
        streamByStyle[Style.EXAMPLES] = { flowOf(DomainResult.Failure(DomainError.Network("Fail"))) }
        viewModel.onCodeChanged("val a = 1")
        viewModel.roastCode()
        runCurrent()
        assertEquals("Fail", viewModel.uiState.value.errorMessage)

        viewModel.onCodeChanged("val x = 1")

        assertEquals("val x = 1", viewModel.uiState.value.codeInput)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `onStyleSelected updates selectedStyle`() {
        viewModel.onStyleSelected(Style.PLAIN)
        assertEquals(Style.PLAIN, viewModel.uiState.value.selectedStyle)

        viewModel.onStyleSelected(Style.PERSONA)
        assertEquals(Style.PERSONA, viewModel.uiState.value.selectedStyle)
    }

    @Test
    fun `roastCode with blank input does nothing`() = runTest(testDispatcher) {
        viewModel.onCodeChanged("   \n  ")
        viewModel.roastCode()
        runCurrent()

        assertTrue(createdStyles.isEmpty())
        assertFalse(viewModel.uiState.value.isStreaming)
        assertNull(viewModel.uiState.value.parsedRoast)
    }

    @Test
    fun `roastCode sets isStreaming immediately before coroutine dispatch`() = runTest(testDispatcher) {
        streamByStyle[Style.EXAMPLES] = { flowOf() }

        viewModel.onCodeChanged("val a = 1")
        viewModel.roastCode()
        assertTrue(viewModel.uiState.value.isStreaming)

        viewModel.onCodeChanged("val b = 2")
        viewModel.roastCode()
        runCurrent()

        assertEquals(1, recordedPrompts.size)
    }

    @Test
    fun `roastCode streams reply chunks and parses structured roast on completion`() =
        runTest(testDispatcher) {
            val channel = Channel<DomainResult<String>>(Channel.UNLIMITED)
            streamByStyle[Style.EXAMPLES] = { channel.receiveAsFlow() }

            viewModel.onCodeChanged("  val name = user!!.name\n")

            viewModel.uiState.test {
                awaitItem() // current state before roastCode

                viewModel.roastCode()
                val started = awaitItem()
                assertTrue(started.isStreaming)
                assertEquals("val name = user!!.name", started.submittedCode)
                assertNull(started.parsedRoast)

                runCurrent()

                channel.send(DomainResult.Success("Roast: Living dangerously with !!.\n"))
                runCurrent()

                val partial = awaitItem()
                assertTrue(partial.isStreaming)
                assertEquals(
                    ParsedRoast.Plain("Roast: Living dangerously with !!.\n"),
                    partial.parsedRoast,
                )

                channel.send(DomainResult.Success("Fix: val name = user?.name.orEmpty()\nScore: 3/10"))
                runCurrent()

                val structuredStreaming = awaitItem()
                assertTrue(structuredStreaming.isStreaming)
                assertEquals(
                    ParsedRoast.Structured(
                        roast = "Living dangerously with !!.",
                        fix = "val name = user?.name.orEmpty()",
                        score = 3,
                    ),
                    structuredStreaming.parsedRoast,
                )

                channel.close()
                runCurrent()

                val completed = awaitItem()
                assertFalse(completed.isStreaming)
                assertNull(completed.errorMessage)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `error during streaming sets errorMessage and stops streaming`() =
        runTest(testDispatcher) {
            streamByStyle[Style.EXAMPLES] = {
                flowOf(DomainResult.Failure(DomainError.Network("Quota exceeded")))
            }

            viewModel.onCodeChanged("val a = 1")
            viewModel.roastCode()
            runCurrent()

            val state = viewModel.uiState.value
            assertFalse(state.isStreaming)
            assertEquals("Quota exceeded", state.errorMessage)
        }

    @Test
    fun `onShareError emits one-off ShowMessage event without mutating roast error state`() =
        runTest(testDispatcher) {
            viewModel.events.test {
                viewModel.onShareError("Share failed")
                assertEquals(RoastUiEvent.ShowMessage("Share failed"), awaitItem())
                assertNull(viewModel.uiState.value.errorMessage)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
