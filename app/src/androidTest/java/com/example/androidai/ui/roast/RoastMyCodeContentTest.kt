package com.example.androidai.ui.roast

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.androidai.domain.model.ParsedRoast
import com.example.androidai.ui.theme.AndroidAITheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoastMyCodeContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun defaultStyleIsPersonaPlusExamplesAndButtonDisabledWhenCodeEmpty() {
        composeRule.setContent {
            AndroidAITheme {
                RoastMyCodeContent(
                    uiState = RoastUiState(),
                    onCodeChanged = {},
                    onStyleSelected = {},
                    onRoastClick = {},
                    onShareClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Persona + examples").assertIsSelected()
        composeRule.onNodeWithText("Plain").assertIsDisplayed()
        composeRule.onNodeWithText("Persona").assertIsDisplayed()
        composeRule.onNodeWithText("Roast me").assertIsNotEnabled()
    }

    @Test
    fun structuredRoastCardShowsRoastFixFooterAndShareButton() {
        var shared = false
        composeRule.setContent {
            AndroidAITheme {
                RoastMyCodeContent(
                    uiState = RoastUiState(
                        codeInput = "val x = a!!",
                        submittedCode = "val x = a!!",
                        parsedRoast = ParsedRoast.Structured(
                            roast = "Null safety on a prayer.",
                            fix = "val x = a.orEmpty()",
                            score = 3,
                        ),
                        isStreaming = false,
                    ),
                    onCodeChanged = {},
                    onStyleSelected = {},
                    onRoastClick = {},
                    onShareClick = { shared = true },
                )
            }
        }

        composeRule.onNodeWithText("Null safety on a prayer.").assertIsDisplayed()
        composeRule.onNodeWithText("val x = a.orEmpty()").assertIsDisplayed()
        composeRule.onNodeWithText("Roasted by my own AI app · #31DaysOfAndroidAI").assertIsDisplayed()
        composeRule.onNodeWithText("Share").assertIsEnabled().performClick()
        assertTrue(shared)
    }

    @Test
    fun plainFallbackAndErrorAreDisplayedAsText() {
        composeRule.setContent {
            AndroidAITheme {
                RoastMyCodeContent(
                    uiState = RoastUiState(
                        codeInput = "hello",
                        submittedCode = "hello",
                        parsedRoast = ParsedRoast.Plain("Give me Kotlin code!"),
                        errorMessage = "Network error",
                    ),
                    onCodeChanged = {},
                    onStyleSelected = {},
                    onRoastClick = {},
                    onShareClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Give me Kotlin code!").assertIsDisplayed()
        composeRule.onNodeWithText("Network error").assertIsDisplayed()
    }
}
