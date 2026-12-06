package com.example.androidai.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.androidai.R
import com.example.androidai.ui.greeting.GreetingScreen
import com.example.androidai.ui.roast.RoastMyCodeScreen
import com.example.androidai.ui.sampling.SamplingPlaygroundScreen
import com.example.androidai.ui.theme.AndroidAITheme
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize
import dagger.hilt.android.AndroidEntryPoint

private enum class AppTab(@param:StringRes val labelRes: Int) {
    AskGemini(R.string.tab_ask_gemini),
    SamplingPlayground(R.string.tab_sampling_playground),
    RoastMyCode(R.string.tab_roast_my_code),
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initFirebase()
        enableEdgeToEdge()
        setContent {
            AndroidAITheme {
                AndroidAiApp()
            }
        }
    }

    fun initFirebase() {
        Firebase.initialize(context = this)
        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance(),
        )
    }
}

@Composable
private fun AndroidAiApp() {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.AskGemini) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            PrimaryTabRow(
                selectedTabIndex = selectedTab.ordinal,
                modifier = Modifier.statusBarsPadding(),
            ) {
                AppTab.entries.forEach { tab ->
                    Tab(
                        selected = tab == selectedTab,
                        onClick = { selectedTab = tab },
                        text = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (selectedTab) {
                AppTab.AskGemini -> GreetingScreen()
                AppTab.SamplingPlayground -> SamplingPlaygroundScreen()
                AppTab.RoastMyCode -> RoastMyCodeScreen()
            }
        }
    }
}
