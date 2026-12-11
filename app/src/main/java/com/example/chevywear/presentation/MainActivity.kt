package com.example.chevywear.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import com.example.chevywear.ChevyWearApplication

class MainActivity : ComponentActivity() {

    private var requestedPage by mutableIntStateOf(PAGE_CONTROLS)
    private var confirmStartOnLaunch by mutableStateOf(false)
    private var intentSequence by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as ChevyWearApplication).container
        val currentSettings = container.settingsStore.currentSettings()
        val defaultPage = if (currentSettings.isUrlValid && currentSettings.hasToken) {
            PAGE_CONTROLS
        } else {
            PAGE_SETTINGS
        }
        applyLaunchIntent(intent, fallbackPage = defaultPage)

        setContent {
            CompositionLocalProvider(LocalAmbientModeManager provides rememberAmbientModeManager()) {
                ChevyWearApp(
                    container = container,
                    initialPage = requestedPage,
                    confirmStartOnLaunch = confirmStartOnLaunch,
                    intentSequence = intentSequence,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyLaunchIntent(intent, fallbackPage = requestedPage)
    }

    private fun applyLaunchIntent(intent: Intent?, fallbackPage: Int) {
        requestedPage = intent?.getIntExtra(EXTRA_INITIAL_PAGE, fallbackPage) ?: fallbackPage
        confirmStartOnLaunch = intent?.getBooleanExtra(EXTRA_CONFIRM_START, false) ?: false
        intentSequence += 1
    }

    companion object {
        const val EXTRA_INITIAL_PAGE = "com.example.chevywear.EXTRA_INITIAL_PAGE"
        const val EXTRA_CONFIRM_START = "com.example.chevywear.EXTRA_CONFIRM_START"
    }
}
