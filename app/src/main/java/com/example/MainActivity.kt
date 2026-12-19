package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neondialer.app.CrashLog
import com.neondialer.app.data.AppSettingsStore
import com.neondialer.app.ui.main.MainScreen
import com.neondialer.app.ui.theme.NeonDialerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If a prior crash occurred, show CrashReportActivity instead of crash-looping
        if (CrashLog.consumeAndOpenIfNeeded(this)) {
            finish()
            return
        }

        enableEdgeToEdge()
        val initialNumber = extractDialNumber(intent)

        setContent {
            val settings by AppSettingsStore.observe(this).collectAsStateWithLifecycle(
                initialValue = AppSettingsStore.currentSnapshot.value
            )
            NeonDialerTheme(settings = settings) {
                MainScreen(
                    settings = settings,
                    initialDialNumber = initialNumber
                )
            }
        }
    }

    private fun extractDialNumber(intent: Intent?): String {
        val data = intent?.data ?: return ""
        return if (data.scheme == "tel") data.schemeSpecificPart.orEmpty() else ""
    }
}
