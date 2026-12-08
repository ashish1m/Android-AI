package com.example.androidai.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.androidai.ui.common.CardImageSharer
import com.example.androidai.ui.interview.MockInterviewerApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var cardImageSharer: CardImageSharer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MockInterviewerApp(
                onShareImage = { request ->
                    cardImageSharer.share(context = this, request = request)
                },
                onShowMessage = { message ->
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                },
            )
        }
    }
}
