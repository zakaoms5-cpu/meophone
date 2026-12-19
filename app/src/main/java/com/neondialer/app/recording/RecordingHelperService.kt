package com.neondialer.app.recording

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Optional call-audio compatibility helper service.
 * Explicitly reads NO window content and performs NO UI actions.
 */
class RecordingHelperService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally a strict no-op: never inspects screen content.
    }

    override fun onInterrupt() {
        // No-op.
    }

    companion object {
        fun isEnabled(context: Context): Boolean = runCatching {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            enabled.contains("${context.packageName}/${RecordingHelperService::class.java.name}")
        }.getOrDefault(false)
    }
}
