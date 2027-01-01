package com.example.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.telecom.TelecomCallManager

data class SystemPermissionsStatus(
    val isDefaultDialer: Boolean = false,
    val hasRecordAudio: Boolean = false,
    val hasReadCallLog: Boolean = false,
    val hasWriteCallLog: Boolean = false,
    val hasCallPhone: Boolean = false,
    val hasReadPhoneState: Boolean = false,
    val hasReadContacts: Boolean = false,
    val hasPostNotifications: Boolean = true
) {
    val allCoreGranted: Boolean
        get() = hasRecordAudio && hasReadCallLog && hasCallPhone && hasReadPhoneState && hasReadContacts

    val missingRuntimePermissions: Array<String>
        get() = buildList {
            if (!hasRecordAudio) add(Manifest.permission.RECORD_AUDIO)
            if (!hasReadCallLog) add(Manifest.permission.READ_CALL_LOG)
            if (!hasWriteCallLog) add(Manifest.permission.WRITE_CALL_LOG)
            if (!hasCallPhone) add(Manifest.permission.CALL_PHONE)
            if (!hasReadPhoneState) add(Manifest.permission.READ_PHONE_STATE)
            if (!hasReadContacts) add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !hasCallPhone
            ) {
                add(Manifest.permission.ANSWER_PHONE_CALLS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotifications) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
}

object SystemPermissionsHelper {
    fun readStatus(context: Context): SystemPermissionsStatus {
        fun granted(perm: String) =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        return SystemPermissionsStatus(
            isDefaultDialer = TelecomCallManager.isDefaultDialer(context),
            hasRecordAudio = granted(Manifest.permission.RECORD_AUDIO),
            hasReadCallLog = granted(Manifest.permission.READ_CALL_LOG),
            hasWriteCallLog = granted(Manifest.permission.WRITE_CALL_LOG),
            hasCallPhone = granted(Manifest.permission.CALL_PHONE),
            hasReadPhoneState = granted(Manifest.permission.READ_PHONE_STATE),
            hasReadContacts = granted(Manifest.permission.READ_CONTACTS),
            hasPostNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                granted(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                true
            }
        )
    }

    val allRequestablePermissions: Array<String>
        get() = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(Manifest.permission.ANSWER_PHONE_CALLS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
}
