package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CallDirection(val storageValue: String) {
    OUTGOING("OUTGOING"),
    INCOMING("INCOMING"),
    MISSED("MISSED");

    companion object {
        fun fromStorage(value: String): CallDirection =
            entries.firstOrNull { it.storageValue == value } ?: OUTGOING
    }
}

enum class AudioQuality(val bitRate: Int, val sampleRate: Int, val storageValue: String) {
    STANDARD(64_000, 32_000, "STANDARD"),
    HIGH(128_000, 44_100, "HIGH");

    companion object {
        fun fromStorage(value: String?): AudioQuality =
            entries.firstOrNull { it.storageValue == value } ?: HIGH
    }
}

enum class CallFilter {
    ALL,
    SAVED,
    UNSAVED,
    RECORDED,
    STARRED
}

enum class RecordingFilter {
    ALL,
    SAVED,
    UNSAVED,
    STARRED
}

@Entity(
    tableName = "saved_contacts",
    indices = [Index(value = ["normalizedNumber"])]
)
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val note: String = "",
    val avatarColorHex: String = "#0A7E64",
    val isFavorite: Boolean = false,
    val autoRecord: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "call_records",
    indices = [Index(value = ["normalizedNumber"]), Index(value = ["timestamp"])]
)
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val normalizedNumber: String,
    val contactId: Long? = null,
    val contactNameSnapshot: String? = null,
    val callType: String = CallDirection.OUTGOING.storageValue,
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 0,
    val hasRecording: Boolean = false,
    val recordingFileName: String? = null,
    val recordingSizeBytes: Long = 0L,
    val waveformSamples: String = "",
    val note: String = "",
    val isStarred: Boolean = false,
    val isRecordedAsUnsaved: Boolean = false
) {
    val direction: CallDirection
        get() = CallDirection.fromStorage(callType)

    val isSavedContact: Boolean
        get() = contactId != null && !contactNameSnapshot.isNullOrBlank()

    val isQuickMemo: Boolean
        get() = phoneNumber.isBlank()

    fun parsedWaveform(): List<Float> {
        if (waveformSamples.isBlank()) return emptyList()
        return waveformSamples.split(",")
            .mapNotNull { it.trim().toFloatOrNull() }
            .map { (it / 100f).coerceIn(0.08f, 1f) }
    }
}

data class RecordingPreferences(
    val autoRecordAll: Boolean = true,
    val autoRecordSaved: Boolean = true,
    val autoRecordUnsaved: Boolean = true,
    val audioQuality: AudioQuality = AudioQuality.HIGH
) {
    fun shouldRecordCall(isSaved: Boolean, contactAutoRecord: Boolean): Boolean {
        if (!autoRecordAll) return false
        return if (isSaved) {
            autoRecordSaved && contactAutoRecord
        } else {
            autoRecordUnsaved
        }
    }
}
