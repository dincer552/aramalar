package com.example.telecom

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TelecomCallPhase {
    IDLE,
    RINGING,
    DIALING,
    ACTIVE,
    HOLDING,
    DISCONNECTED
}

data class ActiveTelecomCallState(
    val phase: TelecomCallPhase = TelecomCallPhase.IDLE,
    val phoneNumber: String = "",
    val callerName: String? = null,
    val isIncoming: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isRecording: Boolean = false,
    val callDurationSeconds: Int = 0
) {
    val isInCall: Boolean
        get() = phase != TelecomCallPhase.IDLE && phase != TelecomCallPhase.DISCONNECTED
}

object TelecomCallManager {
    private val _callState = MutableStateFlow(ActiveTelecomCallState())
    val callState: StateFlow<ActiveTelecomCallState> = _callState.asStateFlow()

    private var currentCall: Call? = null
    private var inCallService: SesliAramaInCallService? = null

    fun attachService(service: SesliAramaInCallService?) {
        inCallService = service
    }

    fun updateActiveCall(call: Call?, state: ActiveTelecomCallState) {
        currentCall = call
        _callState.value = state
    }

    fun updateRecordingStatus(isRecording: Boolean) {
        _callState.value = _callState.value.copy(isRecording = isRecording)
    }

    fun updateDuration(seconds: Int) {
        _callState.value = _callState.value.copy(callDurationSeconds = seconds)
    }

    fun clearCall() {
        currentCall = null
        _callState.value = ActiveTelecomCallState()
    }

    fun answer() {
        currentCall?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY)
    }

    fun reject() {
        currentCall?.reject(false, null)
    }

    fun disconnect() {
        currentCall?.disconnect()
    }

    fun toggleHold() {
        val call = currentCall ?: return
        if (_callState.value.phase == TelecomCallPhase.HOLDING) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    fun toggleMute() {
        val newMuted = !_callState.value.isMuted
        inCallService?.setMuted(newMuted)
        _callState.value = _callState.value.copy(isMuted = newMuted)
    }

    fun toggleSpeaker() {
        val newSpeaker = !_callState.value.isSpeakerOn
        val route = if (newSpeaker) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        inCallService?.setAudioRoute(route)
        _callState.value = _callState.value.copy(isSpeakerOn = newSpeaker)
    }

    fun playDtmf(digit: Char) {
        currentCall?.playDtmfTone(digit)
        currentCall?.stopDtmfTone()
    }

    fun isDefaultDialer(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage == context.packageName
        }
    }

    fun createRequestDefaultDialerIntent(context: Context): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else null
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }
}
