package com.neondialer.app.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R
import com.neondialer.app.data.IncomingStyle
import com.neondialer.app.logic.PhoneFormatter
import com.neondialer.app.ui.incall.InCallActivity

/**
 * Posts silent NORMAL/HIGH priority call notifications (never LOW) so ColorOS,
 * EMUI, and MIUI do not collapse ringing calls into silent drawers without Answer/Decline.
 */
object CallNotifier {
    const val CHANNEL_RINGING = "neon_calls_ringing_v2"
    const val CHANNEL_ONGOING = "neon_calls_ongoing_v2"
    const val NOTIF_ID_INCOMING = 2101
    const val NOTIF_ID_ONGOING = 2102

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val ringingChannel = NotificationChannel(
            CHANNEL_RINGING,
            "Incoming Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Silent high-priority incoming call controls"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            "Ongoing Calls",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Active call status and quick hang-up"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }

        nm.createNotificationChannel(ringingChannel)
        nm.createNotificationChannel(ongoingChannel)
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return nm.canUseFullScreenIntent()
    }

    /**
     * Shows incoming notification using either full-screen intent or banner mode.
     * Never displays both simultaneously; falls back to banner if full-screen intent is blocked.
     */
    fun showIncoming(
        context: Context,
        displayName: String,
        number: String,
        preferredStyle: IncomingStyle
    ): Boolean {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        val useFullScreen = preferredStyle == IncomingStyle.FULL_SCREEN && canUseFullScreenIntent(context)

        val contentIntent = inCallPendingIntent(context, requestCode = 10)
        val answerIntent = actionPendingIntent(context, CallActionReceiver.ACTION_ANSWER, 11)
        val declineIntent = actionPendingIntent(context, CallActionReceiver.ACTION_DECLINE, 12)

        val formattedNumber = PhoneFormatter.formatDisplay(number)
        val title = displayName.ifBlank { formattedNumber.ifBlank { "Incoming call" } }
        val subtitle = if (displayName.isNotBlank() && displayName != formattedNumber) {
            formattedNumber
        } else {
            "Incoming call"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_fg_handset_white)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setContentIntent(contentIntent)
            .addAction(0, "Decline", declineIntent)
            .addAction(0, "Answer", answerIntent)

        if (useFullScreen) {
            builder.setFullScreenIntent(contentIntent, true)
        }

        runCatching { nm.notify(NOTIF_ID_INCOMING, builder.build()) }
        return useFullScreen
    }

    fun showOngoing(
        context: Context,
        displayName: String,
        number: String,
        statusLabel: String
    ): Notification {
        ensureChannels(context)
        val contentIntent = inCallPendingIntent(context, requestCode = 20)
        val hangupIntent = actionPendingIntent(context, CallActionReceiver.ACTION_HANGUP, 21)
        val muteIntent = actionPendingIntent(context, CallActionReceiver.ACTION_TOGGLE_MUTE, 22)

        val title = displayName.ifBlank { PhoneFormatter.formatDisplay(number).ifBlank { "Active call" } }
        val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_fg_handset_white)
            .setContentTitle(title)
            .setContentText(statusLabel)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(contentIntent)
            .addAction(0, "Mute", muteIntent)
            .addAction(0, "Hang up", hangupIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching { nm?.notify(NOTIF_ID_ONGOING, notification) }
        return notification
    }

    fun cancelIncoming(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(NOTIF_ID_INCOMING) }
    }

    fun cancelAll(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            nm.cancel(NOTIF_ID_INCOMING)
            nm.cancel(NOTIF_ID_ONGOING)
        }
    }

    private fun inCallPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, CallActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
