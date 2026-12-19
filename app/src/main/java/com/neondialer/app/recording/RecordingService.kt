package com.neondialer.app.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.R
import com.neondialer.app.telecom.CallManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground microphone service for optional call recording.
 * Always started from the visible call screen and auto-stops when the call ends.
 */
class RecordingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var engine: RecorderEngine
    private var currentNumber: String = ""
    private var currentName: String = ""

    override fun onCreate() {
        super.onCreate()
        engine = RecorderEngine(applicationContext)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                currentNumber = intent.getStringExtra(EXTRA_NUMBER).orEmpty()
                currentName = intent.getStringExtra(EXTRA_NAME).orEmpty().ifBlank { currentNumber }
                promoteForeground("Recording call…")
                scope.launch {
                    val result = engine.start(currentName.ifBlank { currentNumber })
                    if (result.success) {
                        CallManager.setRecordingState(
                            recording = true,
                            paused = false,
                            notice = result.notice
                        )
                    } else {
                        CallManager.setRecordingState(
                            recording = false,
                            paused = false,
                            notice = result.notice
                        )
                        stopSelf()
                    }
                }
            }
            ACTION_PAUSE -> {
                engine.pause()
                CallManager.setRecordingState(recording = true, paused = true)
            }
            ACTION_RESUME -> {
                engine.resume()
                CallManager.setRecordingState(recording = true, paused = false)
            }
            ACTION_STOP -> finishAndStop()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        saveAndClearEngine()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun finishAndStop() {
        saveAndClearEngine()
        stopSelf()
    }

    private fun saveAndClearEngine() {
        val finished = engine.stop()
        CallManager.setRecordingState(recording = false, paused = false)
        if (finished != null) {
            val tagged = finished.copy(
                number = currentNumber,
                displayName = currentName
            )
            scope.launch {
                RecordingLibrary.addEntry(applicationContext, tagged)
            }
        }
    }

    private fun promoteForeground(text: String) {
        val notif = buildNotification(text)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(
                    NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }
    }

    private fun buildNotification(text: String): Notification {
        val stopIntent = Intent(this, RecordingService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this,
            51,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fg_handset_white)
            .setContentTitle("NeonDialer Recording")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Call Recording",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Active call recording indicator"
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "neon_recording_v1"
        private const val NOTIF_ID = 2201
        private const val ACTION_START = "com.neondialer.app.rec.START"
        private const val ACTION_PAUSE = "com.neondialer.app.rec.PAUSE"
        private const val ACTION_RESUME = "com.neondialer.app.rec.RESUME"
        private const val ACTION_STOP = "com.neondialer.app.rec.STOP"
        private const val EXTRA_NUMBER = "extra_number"
        private const val EXTRA_NAME = "extra_name"

        fun start(context: Context, number: String, displayName: String) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_NUMBER, number)
                putExtra(EXTRA_NAME, displayName)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun pauseIfActive(context: Context) {
            if (!CallManager.state.value.isRecording) return
            runCatching {
                context.startService(
                    Intent(context, RecordingService::class.java).apply { action = ACTION_PAUSE }
                )
            }
        }

        fun resumeIfActive(context: Context) {
            if (!CallManager.state.value.isRecording) return
            runCatching {
                context.startService(
                    Intent(context, RecordingService::class.java).apply { action = ACTION_RESUME }
                )
            }
        }

        fun stopIfActive(context: Context) {
            if (!CallManager.state.value.isRecording) return
            runCatching {
                context.startService(
                    Intent(context, RecordingService::class.java).apply { action = ACTION_STOP }
                )
            }
        }
    }
}
