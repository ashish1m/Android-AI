package com.example.androidai.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.usecase.AskInitialInterviewQuestionUseCase
import com.example.androidai.domain.usecase.CreateInterviewSessionUseCase
import com.example.androidai.domain.usecase.EvaluateFinalInterviewTurnUseCase
import com.example.androidai.domain.usecase.ParseScorecardUseCase
import com.example.androidai.domain.usecase.SubmitInterviewAnswerUseCase
import com.example.androidai.ui.common.ShareImageRequest
import com.example.androidai.ui.interview.InterviewViewModel
import com.example.androidai.ui.interview.MockInterviewerApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MockInterviewerUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun setupInterviewAndScorecardNavigation() {
        val viewModel = createViewModel()
        composeRule.setContent { MockInterviewerApp(viewModel) }

        completeInterviewToScorecard(viewModel)
        composeRule.onNodeWithText("Your scorecard").assertIsDisplayed()
        composeRule.onNodeWithText("Share").assertIsDisplayed()
        composeRule.onNodeWithText("New interview").performClick()
        composeRule.onNodeWithText("Ready for your interview?").assertIsDisplayed()
    }

    @Test
    fun shareScorecardPassesFeatureMetadataInRequest() {
        val viewModel = createViewModel()
        var capturedRequest: ShareImageRequest? = null
        composeRule.setContent {
            MockInterviewerApp(
                viewModel = viewModel,
                onShareImage = { request -> capturedRequest = request },
            )
        }

        completeInterviewToScorecard(viewModel)
        composeRule.onNodeWithText("Share").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { capturedRequest != null }

        assertNotNull(capturedRequest)
        assertEquals("interview-scorecards", capturedRequest?.subdirectory)
        assertEquals("interview_scorecard_", capturedRequest?.filePrefix)
        assertEquals("Share interview scorecard", capturedRequest?.chooserTitle)
    }

    @Test
    fun shareScorecardFailureRoutesMessageThroughViewModel() {
        val viewModel = createViewModel()
        val messages = mutableListOf<String>()
        composeRule.setContent {
            MockInterviewerApp(
                viewModel = viewModel,
                onShareImage = { throw IllegalStateException("Disk full") },
                onShowMessage = { messages += it },
            )
        }

        completeInterviewToScorecard(viewModel)
        composeRule.onNodeWithText("Share").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { messages.isNotEmpty() }

        assertEquals(listOf("Disk full"), messages)
    }

    @Test
    fun shareScorecardFailureWithoutMessageUsesFeatureFallback() {
        val viewModel = createViewModel()
        val messages = mutableListOf<String>()
        composeRule.setContent {
            MockInterviewerApp(
                viewModel = viewModel,
                onShareImage = { throw IllegalStateException() },
                onShowMessage = { messages += it },
            )
        }

        completeInterviewToScorecard(viewModel)
        composeRule.onNodeWithText("Share").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { messages.isNotEmpty() }

        assertEquals(listOf("Unable to share the scorecard."), messages)
    }

    private fun createViewModel(): InterviewViewModel {
        val session = FakeInterviewSession()
        return InterviewViewModel(
            createInterviewSession = CreateInterviewSessionUseCase(InterviewSessionFactory { _, _ -> session }),
            askInitialQuestion = AskInitialInterviewQuestionUseCase(),
            submitInterviewAnswer = SubmitInterviewAnswerUseCase(),
            evaluateFinalTurn = EvaluateFinalInterviewTurnUseCase(),
            parseScorecard = ParseScorecardUseCase(),
        )
    }

    private fun completeInterviewToScorecard(viewModel: InterviewViewModel) {
        composeRule.onNodeWithText("Ready for your interview?").assertIsDisplayed()
        composeRule.onNodeWithText("Start interview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Question 1 of 5").fetchSemanticsNodes().isNotEmpty()
        }
        repeat(5) { index ->
            composeRule.runOnIdle { viewModel.submit("Answer ${index + 1}") }
            if (index < 4) {
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    composeRule.onAllNodesWithText("Question ${index + 2} of 5")
                        .fetchSemanticsNodes().isNotEmpty()
                }
            }
        }
    }
}

private class FakeInterviewSession : InterviewSession {
    private var callCount = 0

    override suspend fun ask(message: String, memory: InterviewMemory): DomainResult<InterviewReply> {
        callCount++
        val text = if (message.startsWith("Answer 5 of 5:")) {
            val score = if (memory == InterviewMemory.FULL) "8/10" else "7/10"
            "Score: $score\nStrongest: Answer 4 was clear.\nWeakest: Answer 2 lacked detail.\nStudy next: Compose performance."
        } else if (callCount == 1) {
            "Question one?"
        } else {
            "Question $callCount?"
        }
        return DomainResult.Success(InterviewReply(text, Usage(input = 12, output = 4)))
    }

    override fun remember(message: String, reply: InterviewReply): DomainResult<Unit> =
        DomainResult.Success(Unit)

    override fun discard(reply: InterviewReply) = Unit
}
