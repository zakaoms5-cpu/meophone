package com.neondialer.app.ui.incall

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.neondialer.app.data.AppSettingsStore
import com.neondialer.app.telecom.AudioRoute
import com.neondialer.app.telecom.CallManager
import com.neondialer.app.telecom.ManagedCallState
import com.neondialer.app.ui.theme.NeonDialerTheme

class InCallActivity : ComponentActivity() {

    private var proximityWakeLock: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenDisplay()
        enableEdgeToEdge()

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        proximityWakeLock = runCatching {
            pm?.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "NeonDialer:Proximity")
        }.getOrNull()

        setContent {
            val settings by AppSettingsStore.observe(this).collectAsStateWithLifecycle(
                initialValue = AppSettingsStore.currentSnapshot.value
            )
            val callState by CallManager.state.collectAsStateWithLifecycle()

            LaunchedEffect(callState.primaryCall?.state, callState.audioRoute) {
                val activeState = callState.primaryCall?.state
                val shouldHoldProximity = activeState == ManagedCallState.ACTIVE ||
                    activeState == ManagedCallState.DIALING
                if (shouldHoldProximity && callState.audioRoute == AudioRoute.EARPIECE) {
                    acquireProximity()
                } else {
                    releaseProximity()
                }
            }

            LaunchedEffect(callState.callCount, callState.primaryCall?.state) {
                if (callState.callCount == 0 ||
                    callState.primaryCall == null ||
                    callState.primaryCall?.state == ManagedCallState.DISCONNECTED
                ) {
                    releaseProximity()
                    finish()
                }
            }

            NeonDialerTheme(settings = settings) {
                InCallScreen(
                    settings = settings,
                    callState = callState,
                    onRequestAddCall = {
                        runCatching {
                            startActivity(
                                Intent(this@InCallActivity, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        releaseProximity()
    }

    override fun onDestroy() {
        releaseProximity()
        super.onDestroy()
    }

    private fun acquireProximity() {
        val lock = proximityWakeLock ?: return
        runCatching {
            if (!lock.isHeld) lock.acquire(4L * 60L * 60L * 1000L)
        }
    }

    private fun releaseProximity() {
        val lock = proximityWakeLock ?: return
        runCatching {
            if (lock.isHeld) lock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
        }
    }

    private fun enableLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}
