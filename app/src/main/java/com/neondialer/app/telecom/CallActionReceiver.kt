package com.neondialer.app.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_ANSWER -> {
                CallManager.answer()
                CallNotifier.cancelIncoming(context)
            }
            ACTION_DECLINE -> {
                CallManager.reject()
                CallNotifier.cancelAll(context)
            }
            ACTION_HANGUP -> {
                CallManager.disconnect()
                CallNotifier.cancelAll(context)
            }
            ACTION_TOGGLE_MUTE -> CallManager.toggleMute()
            ACTION_TOGGLE_SPEAKER -> CallManager.toggleSpeaker()
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.neondialer.app.action.CALL_ANSWER"
        const val ACTION_DECLINE = "com.neondialer.app.action.CALL_DECLINE"
        const val ACTION_HANGUP = "com.neondialer.app.action.CALL_HANGUP"
        const val ACTION_TOGGLE_MUTE = "com.neondialer.app.action.CALL_TOGGLE_MUTE"
        const val ACTION_TOGGLE_SPEAKER = "com.neondialer.app.action.CALL_TOGGLE_SPEAKER"
    }
}
