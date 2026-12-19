package com.neondialer.app.telecom

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.neondialer.app.data.AppSettingsStore
import com.neondialer.app.data.IncomingStyle
import com.neondialer.app.recording.RecordingService
import com.neondialer.app.ui.incall.InCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NeonInCallService : InCallService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        CallNotifier.ensureChannels(this)
        CallManager.attachService(this)
    }

    override fun onDestroy() {
        FlashAlert.stop(this)
        CallNotifier.cancelAll(this)
        CallManager.detachService(this)
        scope.cancel()
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(call)
        val settings = AppSettingsStore.currentSnapshot.value
        val callState = CallManager.getCallStateCompat(call)
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val displayName = call.details?.callerDisplayName.orEmpty().ifBlank { number }

        if (callState == Call.STATE_RINGING) {
            if (settings.flashAlert) {
                FlashAlert.start(this)
            }
            val fullScreenAllowed = CallNotifier.showIncoming(
                context = this,
                displayName = displayName,
                number = number,
                preferredStyle = settings.incomingStyle
            )
            if (fullScreenAllowed && settings.incomingStyle == IncomingStyle.FULL_SCREEN) {
                CallManager.setBannerVisible(false)
                launchInCallActivity()
            } else {
                // Banner fallback — never show both full-screen and banner simultaneously
                CallManager.setBannerVisible(true)
            }
        } else {
            promoteOngoingForeground(displayName, number, "Dialing…")
            launchInCallActivity()
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
        if (CallManager.state.value.callCount == 0) {
            FlashAlert.stop(this)
            CallNotifier.cancelAll(this)
            stopService(Intent(this, RecordingService::class.java))
            stopForegroundCompat()
        }
    }

    internal fun onManagedCallStateChanged(call: Call, state: Int) {
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val name = CallManager.currentCallDisplayName().orEmpty().ifBlank { number }
        val settings = AppSettingsStore.currentSnapshot.value

        when (state) {
            Call.STATE_ACTIVE -> {
                FlashAlert.stop(this)
                CallNotifier.cancelIncoming(this)
                CallManager.setBannerVisible(false)
                promoteOngoingForeground(name, number, "In call")
                if (settings.recordingEnabled && settings.autoRecord && !CallManager.state.value.isRecording) {
                    scope.launch {
                        RecordingService.start(this@NeonInCallService, number, name)
                    }
                }
            }
            Call.STATE_HOLDING -> {
                FlashAlert.stop(this)
                promoteOngoingForeground(name, number, "On hold")
                RecordingService.pauseIfActive(this)
            }
            Call.STATE_DISCONNECTED -> {
                FlashAlert.stop(this)
                if (CallManager.state.value.callCount <= 1) {
                    CallNotifier.cancelAll(this)
                    RecordingService.stopIfActive(this)
                    stopForegroundCompat()
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }

    private fun promoteOngoingForeground(name: String, number: String, status: String) {
        val notification = CallNotifier.showOngoing(this, name, number, status)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    CallNotifier.NOTIF_ID_ONGOING,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                )
            } else {
                startForeground(CallNotifier.NOTIF_ID_ONGOING, notification)
            }
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun launchInCallActivity() {
        runCatching {
            val intent = Intent(this, InCallActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                )
            }
            startActivity(intent)
        }
    }
}
