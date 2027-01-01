package com.example.telecom

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.InCallService
import com.example.MainActivity
import com.example.data.db.SesliAramaDatabase
import com.example.data.model.CallDirection
import com.example.data.preferences.CallPreferencesStore
import com.example.data.util.PhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SesliAramaInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoRecordTriggeredForCall = false
    private var activeCallRef: Call? = null

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            publishState(call, state)
        }
    }

    override fun onCreate() {
        super.onCreate()
        TelecomCallManager.attachService(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        activeCallRef = call
        autoRecordTriggeredForCall = false
        call.registerCallback(callCallback)

        val currentState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details.state
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
        publishState(call, currentState)

        // Bring In-Call UI forward
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { startActivity(launchIntent) }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        if (autoRecordTriggeredForCall) {
            CallRecordForegroundService.stop(this)
            autoRecordTriggeredForCall = false
        }
        activeCallRef = null
        TelecomCallManager.clearCall()
    }

    private fun publishState(call: Call, state: Int) {
        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val callerName = call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
        val isIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            call.details?.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            state == Call.STATE_RINGING
        }

        val phase = when (state) {
            Call.STATE_RINGING -> TelecomCallPhase.RINGING
            Call.STATE_DIALING, Call.STATE_CONNECTING -> TelecomCallPhase.DIALING
            Call.STATE_ACTIVE -> TelecomCallPhase.ACTIVE
            Call.STATE_HOLDING -> TelecomCallPhase.HOLDING
            Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> TelecomCallPhase.DISCONNECTED
            else -> TelecomCallPhase.DIALING
        }

        val prev = TelecomCallManager.callState.value
        TelecomCallManager.updateActiveCall(
            call = call,
            state = ActiveTelecomCallState(
                phase = phase,
                phoneNumber = number,
                callerName = callerName,
                isIncoming = isIncoming,
                isMuted = prev.isMuted,
                isSpeakerOn = prev.isSpeakerOn,
                isRecording = CallRecordForegroundService.isRunning.value,
                callDurationSeconds = prev.callDurationSeconds
            )
        )

        // Auto-record when call connects (saved OR unsaved!)
        if (phase == TelecomCallPhase.ACTIVE && !autoRecordTriggeredForCall) {
            autoRecordTriggeredForCall = true
            maybeStartAutoRecording(
                number = number,
                direction = if (isIncoming) CallDirection.INCOMING else CallDirection.OUTGOING
            )
        } else if (phase == TelecomCallPhase.DISCONNECTED && autoRecordTriggeredForCall) {
            autoRecordTriggeredForCall = false
            CallRecordForegroundService.stop(this)
        }
    }

    private fun maybeStartAutoRecording(number: String, direction: CallDirection) {
        serviceScope.launch {
            val prefs = CallPreferencesStore(applicationContext).preferences.value
            val db = SesliAramaDatabase.getInstance(applicationContext)
            val norm = PhoneUtils.normalize(number)
            val contact = if (norm.isNotEmpty()) db.callDao().findContactByNormalizedNumber(norm) else null
            val shouldRecord = prefs.shouldRecordCall(
                isSaved = contact != null,
                contactAutoRecord = contact?.autoRecord ?: true
            )
            if (shouldRecord) {
                CallRecordForegroundService.start(
                    context = applicationContext,
                    phoneNumber = number,
                    direction = direction
                )
            }
        }
    }

    override fun onDestroy() {
        TelecomCallManager.attachService(null)
        serviceScope.cancel()
        super.onDestroy()
    }
}
