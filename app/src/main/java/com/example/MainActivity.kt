package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.ui.SesliAramaApp
import com.example.ui.theme.SesliAramaTheme

class MainActivity : ComponentActivity() {
    private val initialDialNumberState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialDialNumberState.value = extractTelNumber(intent)
        enableEdgeToEdge()
        setContent {
            SesliAramaTheme {
                SesliAramaApp(initialDialNumber = initialDialNumberState.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractTelNumber(intent)?.let { initialDialNumberState.value = it }
    }

    private fun extractTelNumber(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return if (data.scheme == "tel") data.schemeSpecificPart?.takeIf { it.isNotBlank() } else null
    }
}
