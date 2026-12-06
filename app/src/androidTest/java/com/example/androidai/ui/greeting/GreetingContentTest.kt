package com.example.androidai.ui.greeting

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.androidai.ui.PromptUiState
import com.example.androidai.ui.theme.AndroidAITheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GreetingContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sendDisabledAndCancelVisibleWhileStreaming() {
        var cancelled = false
        composeRule.setContent {
            AndroidAITheme {
                GreetingContent(
                    uiState = PromptUiState.Success(
                        responseText = "Partial reply",
                        tokenCount = 15,
                        isStreaming = true,
                        ttftMillis = 120L,
                        totalSeconds = null
                    ),
                    promptText = "Hello",
                    onPromptChange = {},
                    onSendClick = {},
                    onCancelClick = { cancelled = true }
                )
            }
        }

        composeRule.onNodeWithText("Send").assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").assertIsEnabled().performClick()
        assertTrue(cancelled)
        composeRule.onNodeWithText("Tokens: 15").assertIsDisplayed()
        composeRule.onNodeWithText("TTFT: 120 ms · Streaming…").assertIsDisplayed()
    }

    @Test
    fun completedReplyDisplaysTokenCountAndTtftTotalMetrics() {
        composeRule.setContent {
            AndroidAITheme {
                GreetingContent(
                    uiState = PromptUiState.Success(
                        responseText = "Full reply",
                        tokenCount = 42,
                        isStreaming = false,
                        ttftMillis = 250L,
                        totalSeconds = 1.75
                    ),
                    promptText = "Hello",
                    onPromptChange = {},
                    onSendClick = {},
                    onCancelClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Send").assertIsEnabled()
        composeRule.onNodeWithText("Cancel").assertDoesNotExist()
        composeRule.onNodeWithText("Tokens: 42").assertIsDisplayed()
        composeRule.onNodeWithText("TTFT: 250 ms · Total: 1.75 s").assertIsDisplayed()
    }
}
