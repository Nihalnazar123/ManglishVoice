package com.manglishvoice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.manglishvoice.ui.ManglishVoiceApp
import com.manglishvoice.ui.navigation.SetupStep
import com.manglishvoice.ui.theme.ManglishVoiceTheme

/**
 * Entry point for the Manglish Voice companion app.
 * Also hosts the runtime RECORD_AUDIO permission screen when launched from the keyboard service.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialSetupStep = if (intent?.getBooleanExtra(EXTRA_OPEN_MIC_PERMISSION, false) == true) {
            SetupStep.MIC_PERMISSION
        } else {
            null
        }

        setContent {
            ManglishVoiceTheme {
                ManglishVoiceApp(initialSetupStep = initialSetupStep)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_MIC_PERMISSION = "com.manglishvoice.extra.OPEN_MIC_PERMISSION"
    }
}
