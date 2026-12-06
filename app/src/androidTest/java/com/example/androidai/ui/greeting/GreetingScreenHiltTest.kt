package com.example.androidai.ui.greeting

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.androidai.HiltTestActivity
import com.example.androidai.di.FakeAndroidGenerativeAiRepository
import com.example.androidai.ui.theme.AndroidAITheme
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class GreetingScreenHiltTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @Inject
    lateinit var fakeRepository: FakeAndroidGenerativeAiRepository

    @Before
    fun init() {
        hiltRule.inject()
    }

    @Test
    fun greetingScreen_injectsMainViewModelAndDisplaysStreamedResponse() {
        fakeRepository.tokenCountResult = 9
        fakeRepository.responseChunks = listOf("Hilt ", "works!")

        composeRule.setContent {
            AndroidAITheme {
                GreetingScreen()
            }
        }

        composeRule.onNodeWithText("Enter prompt").performTextInput("Test Hilt")
        composeRule.onNodeWithText("Send").performClick()

        composeRule.onNodeWithText("Hilt works!").assertIsDisplayed()
        composeRule.onNodeWithText("Tokens: 9").assertIsDisplayed()
    }
}
