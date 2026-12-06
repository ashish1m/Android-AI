package com.example.androidai.ui.sampling

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.androidai.domain.model.WordProbability
import com.example.androidai.ui.theme.AndroidAITheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SamplingPlaygroundContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displaysSentenceSliderValuesWordBarsAndPickResults() {
        var pickClicked = false

        composeRule.setContent {
            AndroidAITheme {
                SamplingPlaygroundContent(
                    uiState = SamplingPlaygroundUiState(
                        temperature = 0.80f,
                        topK = 2,
                        topP = 0.75f,
                        words = listOf(
                            WordProbability("flexible", 0.60, isIncluded = true),
                            WordProbability("open", 0.40, isIncluded = true),
                            WordProbability("fun", 0.15, isIncluded = false),
                        ),
                        pickCounts = mapOf("flexible" to 12, "open" to 8),
                    ),
                    onTemperatureChanged = {},
                    onTopKChanged = {},
                    onTopPChanged = {},
                    onPickTwentyWordsClick = { pickClicked = true },
                )
            }
        }

        composeRule.onNodeWithText("The best thing about Android is that it's ___").assertIsDisplayed()
        composeRule.onNodeWithText("0.80").assertIsDisplayed()
        composeRule.onNodeWithText("2").assertIsDisplayed()
        composeRule.onNodeWithText("0.75").assertIsDisplayed()
        composeRule.onNodeWithText("flexible").assertIsDisplayed()
        composeRule.onNodeWithText("60.0%").assertIsDisplayed()
        composeRule.onNodeWithText("open").assertIsDisplayed()
        composeRule.onNodeWithText("40.0%").assertIsDisplayed()
        composeRule.onNodeWithText("fun").assertIsDisplayed()
        composeRule.onNodeWithText("15.0%").assertIsDisplayed()
        composeRule.onNodeWithText("flexible: 12").assertIsDisplayed()
        composeRule.onNodeWithText("open: 8").assertIsDisplayed()

        composeRule.onNodeWithText("Pick 20 words").performClick()
        assertTrue(pickClicked)
    }
}
