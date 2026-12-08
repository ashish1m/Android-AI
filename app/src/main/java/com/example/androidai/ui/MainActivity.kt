package com.example.androidai.ui

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.androidai.ui.common.CardImageSharer
import com.example.androidai.ui.crorepati.AiCrorepatiApp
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
            AiCrorepatiApp(
                onShareImage = { request ->
                    cardImageSharer.share(context = this, request = request)
                },
                onShareText = { text ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share your AI Crorepati result"))
                },
                onShowMessage = { message ->
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                },
            )
        }
    }
}
