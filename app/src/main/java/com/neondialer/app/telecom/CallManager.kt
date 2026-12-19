package com.neondialer.app.telecom

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.core.content.ContextCompat
import com.neondialer.app.data.ContactsRepository
import com.neondialer.app.logic.PhoneFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AudioRoute {
    EARPIECE,
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADSET
}

enum class ManagedCallState {
    IDLE,
    DIALING,
    RINGING,
    ACTIVE,
    HOLDING,
    DISCONNECTING,
    DISCONNECTED
}

data class SimAccount(
    val handle: PhoneAccountHandle,
    val label: String,
    val slotIndex: Int,
    val highlightColor: Int
)

data class ManagedCallInfo(
    val id: String,
    val number: String,
    val displayName: String,
    val photoUri: String?,
    val state: ManagedCallState,
    val isIncoming: Boolean,
    val isConference: Boolean,
    val connectedAtMillis: Long,
    val canHold: Boolean,
    val canMerge: Boolean,
    val canSwap: Boolean,
    val simLabel: String?
)

data class CallUiState(
    val primaryCall: ManagedCallInfo? = null,
    val secondaryCall: ManagedCallInfo? = null,
    val callCount: Int = 0,
    val audioRoute: AudioRoute = AudioRoute.EARPIECE,
    val supportedRoutes: Set<AudioRoute> = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER),
    val isMuted: Boolean = false,
    val isRecording: Boolean = false,
    val recordingPaused: Boolean = false,
    val recordingNotice: String? = null,
    val elapsedSeconds: Long = 0L,
    val availableSims: List<SimAccount> = emptyList(),
    val showBannerIncoming: Boolean = false,
    val lastError: String? = null
)

object CallManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var service: NeonInCallService? = null
    private val activeCalls = LinkedHashMap<String, Call>()
    private val callCallbacks = LinkedHashMap<String, Call.Callback>()
    private val resolvedContacts = LinkedHashMap<String, Pair<String, String?>>()
    private var timerJob: Job? = null
    private var appContext: Context? = null

    private val _state = MutableStateFlow(CallUiState())
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    fun attachService(inCallService: NeonInCallService) {
        service = inCallService
        appContext = inCallService.applicationContext
        refreshSims(inCallService.applicationContext)
    }

    fun detachService(inCallService: NeonInCallService) {
        if (service === inCallService) {
            service = null
        }
        if (activeCalls.isEmpty()) {
            stopTimer()
            _state.update { CallUiState(availableSims = it.availableSims) }
        }
    }

    fun initContext(context: Context) {
        appContext = context.applicationContext
        refreshSims(context.applicationContext)
    }

    fun refreshSims(context: Context) {
        val sims = listSimAccounts(context)
        _state.update { it.copy(availableSims = sims) }
    }

    fun listSimAccounts(context: Context): List<SimAccount> = runCatching {
        val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return emptyList()
        tm.callCapablePhoneAccounts.mapIndexedNotNull { index, handle ->
            val account = runCatching { tm.getPhoneAccount(handle) }.getOrNull()
            val label = account?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${index + 1}"
            val color = account?.highlightColor ?: 0xFF0A84FF.toInt()
            SimAccount(handle = handle, label = label, slotIndex = index, highlightColor = color)
        }
    }.getOrDefault(emptyList())

    fun placeCall(context: Context, rawNumber: String, simHandle: PhoneAccountHandle? = null): Boolean {
        val number = PhoneFormatter.sanitizeDialable(rawNumber)
        if (number.isEmpty()) return false
        val uri = Uri.fromParts("tel", number, null)
        return runCatching {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            val extras = Bundle().apply {
                if (simHandle != null) {
                    putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, simHandle)
                }
            }
            if (tm != null && hasPermission(context, android.Manifest.permission.CALL_PHONE)) {
                tm.placeCall(uri, extras)
                true
            } else {
                val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }
        }.onFailure { err ->
            _state.update { it.copy(lastError = err.message) }
            runCatching {
                context.startActivity(Intent(Intent.ACTION_DIAL, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        }.getOrDefault(false)
    }

    internal fun onCallAdded(call: Call) {
        val id = callId(call)
        activeCalls[id] = call
        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                emitSnapshot()
                service?.onManagedCallStateChanged(call, state)
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                emitSnapshot()
            }

            override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) {
                emitSnapshot()
            }
        }
        callCallbacks[id] = callback
        call.registerCallback(callback)

        val number = extractNumber(call)
        resolveContactAsync(number)
        emitSnapshot()
    }

    internal fun onCallRemoved(call: Call) {
        val id = callId(call)
        callCallbacks.remove(id)?.let { cb ->
            runCatching { call.unregisterCallback(cb) }
        }
        activeCalls.remove(id)
        emitSnapshot()
        if (activeCalls.isEmpty()) {
            stopTimer()
            _state.update { it.copy(showBannerIncoming = false, isRecording = false, recordingPaused = false) }
        }
    }

    @Suppress("DEPRECATION")
    internal fun onAudioStateChanged(audioState: CallAudioState) {
        val route = when (audioState.route) {
            CallAudioState.ROUTE_SPEAKER -> AudioRoute.SPEAKER
            CallAudioState.ROUTE_BLUETOOTH -> AudioRoute.BLUETOOTH
            CallAudioState.ROUTE_WIRED_HEADSET -> AudioRoute.WIRED_HEADSET
            else -> AudioRoute.EARPIECE
        }
        val supported = buildSet {
            val mask = audioState.supportedRouteMask
            if ((mask and CallAudioState.ROUTE_EARPIECE) != 0) add(AudioRoute.EARPIECE)
            if ((mask and CallAudioState.ROUTE_SPEAKER) != 0) add(AudioRoute.SPEAKER)
            if ((mask and CallAudioState.ROUTE_BLUETOOTH) != 0) add(AudioRoute.BLUETOOTH)
            if ((mask and CallAudioState.ROUTE_WIRED_HEADSET) != 0) add(AudioRoute.WIRED_HEADSET)
            if (isEmpty()) {
                add(AudioRoute.EARPIECE)
                add(AudioRoute.SPEAKER)
            }
        }
        _state.update {
            it.copy(
                audioRoute = route,
                supportedRoutes = supported,
                isMuted = audioState.isMuted
            )
        }
    }

    fun setBannerVisible(visible: Boolean) {
        _state.update { it.copy(showBannerIncoming = visible) }
    }

    fun setRecordingState(recording: Boolean, paused: Boolean = false, notice: String? = null) {
        _state.update {
            it.copy(isRecording = recording, recordingPaused = paused, recordingNotice = notice)
        }
    }

    fun clearNotice() {
        _state.update { it.copy(recordingNotice = null, lastError = null) }
    }

    fun answer() {
        val ringing = findRingingCall() ?: currentCall() ?: return
        runCatching { ringing.answer(VideoProfile.STATE_AUDIO_ONLY) }
        _state.update { it.copy(showBannerIncoming = false) }
    }

    fun reject() {
        val ringing = findRingingCall() ?: currentCall() ?: return
        runCatching {
            if (getCallStateCompat(ringing) == Call.STATE_RINGING) {
                ringing.reject(false, null)
            } else {
                ringing.disconnect()
            }
        }
        _state.update { it.copy(showBannerIncoming = false) }
    }

    fun disconnect() {
        val target = currentCall() ?: return
        runCatching { target.disconnect() }
    }

    fun toggleHold() {
        val target = findActiveOrHoldingCall() ?: return
        runCatching {
            if (getCallStateCompat(target) == Call.STATE_HOLDING) {
                target.unhold()
            } else {
                target.hold()
            }
        }
    }

    fun hold() {
        val target = currentCall() ?: return
        if (getCallStateCompat(target) == Call.STATE_ACTIVE) {
            runCatching { target.hold() }
        }
    }

    fun unhold() {
        val target = activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_HOLDING } ?: return
        runCatching { target.unhold() }
    }

    fun swapCalls() {
        if (activeCalls.size < 2) return
        val calls = activeCalls.values.toList()
        val holding = calls.firstOrNull { getCallStateCompat(it) == Call.STATE_HOLDING }
        val active = calls.firstOrNull { getCallStateCompat(it) == Call.STATE_ACTIVE }
        runCatching {
            if (holding != null && active != null) {
                active.hold()
                holding.unhold()
            } else if (holding != null) {
                holding.unhold()
            }
        }
    }

    fun mergeConference() {
        val primary = currentCall() ?: return
        val other = primary.conferenceableCalls.firstOrNull()
            ?: activeCalls.values.firstOrNull { it !== primary }
            ?: return
        runCatching { primary.conference(other) }
    }

    fun splitFromConference(callId: String) {
        val target = activeCalls[callId] ?: return
        runCatching { target.splitFromConference() }
    }

    @Suppress("DEPRECATION")
    fun toggleMute() {
        val next = !_state.value.isMuted
        runCatching { service?.setMuted(next) }
        _state.update { it.copy(isMuted = next) }
    }

    @Suppress("DEPRECATION")
    fun setAudioRoute(route: AudioRoute) {
        val telecomRoute = when (route) {
            AudioRoute.SPEAKER -> CallAudioState.ROUTE_SPEAKER
            AudioRoute.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
            AudioRoute.WIRED_HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
            AudioRoute.EARPIECE -> CallAudioState.ROUTE_EARPIECE
        }
        runCatching { service?.setAudioRoute(telecomRoute) }
        _state.update { it.copy(audioRoute = route) }
    }

    fun toggleSpeaker() {
        val next = if (_state.value.audioRoute == AudioRoute.SPEAKER) AudioRoute.EARPIECE else AudioRoute.SPEAKER
        setAudioRoute(next)
    }

    fun playDtmf(digit: Char) {
        val target = currentCall() ?: return
        runCatching {
            target.playDtmfTone(digit)
            scope.launch {
                delay(140L)
                runCatching { target.stopDtmfTone() }
            }
        }
    }

    fun hasRingingCall(): Boolean = findRingingCall() != null

    fun currentCallNumber(): String? = currentCall()?.let { extractNumber(it) }

    fun currentCallDisplayName(): String? {
        val call = currentCall() ?: return null
        val num = extractNumber(call)
        return resolvedContacts[PhoneFormatter.matchKey(num)]?.first
            ?: call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: num
    }

    internal fun findRingingCall(): Call? =
        activeCalls.values.firstOrNull { getCallStateCompat(it) == Call.STATE_RINGING }

    private fun findActiveOrHoldingCall(): Call? =
        activeCalls.values.firstOrNull {
            val s = getCallStateCompat(it)
            s == Call.STATE_ACTIVE || s == Call.STATE_HOLDING
        }

    internal fun currentCall(): Call? {
        val calls = activeCalls.values.toList()
        if (calls.isEmpty()) return null
        return calls.firstOrNull { getCallStateCompat(it) == Call.STATE_RINGING }
            ?: calls.firstOrNull { getCallStateCompat(it) == Call.STATE_DIALING }
            ?: calls.firstOrNull { getCallStateCompat(it) == Call.STATE_ACTIVE }
            ?: calls.firstOrNull { getCallStateCompat(it) == Call.STATE_HOLDING }
            ?: calls.first()
    }

    private fun emitSnapshot() {
        val calls = activeCalls.values.toList()
        val primary = currentCall()
        val secondary = calls.firstOrNull { it !== primary }
        val primaryInfo = primary?.let { toInfo(it) }
        val secondaryInfo = secondary?.let { toInfo(it) }

        val shouldRunTimer = primaryInfo?.state == ManagedCallState.ACTIVE ||
            primaryInfo?.state == ManagedCallState.HOLDING
        if (shouldRunTimer) {
            startTimer(primaryInfo?.connectedAtMillis ?: System.currentTimeMillis())
        } else {
            stopTimer()
        }

        _state.update {
            it.copy(
                primaryCall = primaryInfo,
                secondaryCall = secondaryInfo,
                callCount = calls.size
            )
        }
    }

    private fun toInfo(call: Call): ManagedCallInfo {
        val number = extractNumber(call)
        val key = PhoneFormatter.matchKey(number)
        val resolved = resolvedContacts[key]
        val callerName = call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
        val displayName = resolved?.first ?: callerName ?: PhoneFormatter.formatDisplay(number).ifBlank { "Unknown" }
        val state = mapState(getCallStateCompat(call))
        val caps = call.details?.callCapabilities ?: 0
        val isConf = call.details?.hasProperty(Call.Details.PROPERTY_CONFERENCE) == true
        val handle = call.details?.accountHandle
        val simLabel = _state.value.availableSims.firstOrNull { it.handle == handle }?.label

        return ManagedCallInfo(
            id = callId(call),
            number = number,
            displayName = displayName,
            photoUri = resolved?.second,
            state = state,
            isIncoming = call.details?.callDirection == Call.Details.DIRECTION_INCOMING ||
                state == ManagedCallState.RINGING,
            isConference = isConf,
            connectedAtMillis = call.details?.connectTimeMillis ?: 0L,
            canHold = (caps and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0 ||
                (caps and Call.Details.CAPABILITY_HOLD) != 0,
            canMerge = call.conferenceableCalls.isNotEmpty() || activeCalls.size >= 2,
            canSwap = activeCalls.size >= 2,
            simLabel = simLabel
        )
    }

    private fun resolveContactAsync(number: String) {
        val ctx = appContext ?: return
        if (number.isBlank()) return
        val key = PhoneFormatter.matchKey(number)
        if (resolvedContacts.containsKey(key)) return
        scope.launch {
            val found = ContactsRepository(ctx).findByNumber(number)
            if (found != null) {
                resolvedContacts[key] = found.displayName to found.photoUri
                emitSnapshot()
            }
        }
    }

    private fun startTimer(connectTimeMillis: Long) {
        if (timerJob?.isActive == true) return
        val origin = if (connectTimeMillis > 0L) connectTimeMillis else System.currentTimeMillis()
        timerJob = scope.launch {
            while (isActive) {
                val secs = ((System.currentTimeMillis() - origin) / 1000L).coerceAtLeast(0L)
                _state.update { it.copy(elapsedSeconds = secs) }
                delay(1000L)
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _state.update { it.copy(elapsedSeconds = 0L) }
    }

    private fun extractNumber(call: Call): String =
        call.details?.handle?.schemeSpecificPart.orEmpty().ifBlank { "Unknown" }

    private fun callId(call: Call): String = Integer.toHexString(System.identityHashCode(call))

    @Suppress("DEPRECATION")
    internal fun getCallStateCompat(call: Call): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) call.details.state else call.state

    private fun mapState(state: Int): ManagedCallState = when (state) {
        Call.STATE_DIALING, Call.STATE_CONNECTING -> ManagedCallState.DIALING
        Call.STATE_RINGING -> ManagedCallState.RINGING
        Call.STATE_ACTIVE -> ManagedCallState.ACTIVE
        Call.STATE_HOLDING -> ManagedCallState.HOLDING
        Call.STATE_DISCONNECTING -> ManagedCallState.DISCONNECTING
        Call.STATE_DISCONNECTED -> ManagedCallState.DISCONNECTED
        else -> ManagedCallState.IDLE
    }

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
}
