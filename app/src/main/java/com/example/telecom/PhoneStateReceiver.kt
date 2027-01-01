package com.example.telecom

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.db.SesliAramaDatabase
import com.example.data.model.CallDirection
import com.example.data.preferences.CallPreferencesStore
import com.example.data.util.PhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fallback receiver that detects incoming/outgoing cellular call state changes
 * when the user has not yet set Sesli Arama as the Default Dialer.
 */
class PhoneStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        // If Telecom InCallService is already handling the call, avoid duplicate recording
        if (TelecomCallManager.callState.value.isInCall) return

        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION")
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()

        when (stateStr) {
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                    PackageManager.PERMISSION_GRANTED
                ) return

                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val prefs = CallPreferencesStore(context.applicationContext).preferences.value
                        val db = SesliAramaDatabase.getInstance(context.applicationContext)
                        val norm = PhoneUtils.normalize(number)
                        val contact = if (norm.isNotEmpty()) {
                            db.callDao().findContactByNormalizedNumber(norm)
                        } else null
                        val shouldRecord = prefs.shouldRecordCall(
                            isSaved = contact != null,
                            contactAutoRecord = contact?.autoRecord ?: true
                        )
                        if (shouldRecord && !CallRecordForegroundService.isRunning.value) {
                            CallRecordForegroundService.start(
                                context = context.applicationContext,
                                phoneNumber = number,
                                direction = CallDirection.INCOMING
                            )
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                if (CallRecordForegroundService.isRunning.value) {
                    CallRecordForegroundService.stop(context.applicationContext)
                }
            }
        }
    }
}
