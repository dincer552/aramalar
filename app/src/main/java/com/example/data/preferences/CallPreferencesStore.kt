package com.example.data.preferences

import android.content.Context
import com.example.data.model.AudioQuality
import com.example.data.model.RecordingPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CallPreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(read())
    val preferences: StateFlow<RecordingPreferences> = _preferences.asStateFlow()

    private fun read(): RecordingPreferences {
        return RecordingPreferences(
            autoRecordAll = prefs.getBoolean(KEY_AUTO_ALL, true),
            autoRecordSaved = prefs.getBoolean(KEY_AUTO_SAVED, true),
            autoRecordUnsaved = prefs.getBoolean(KEY_AUTO_UNSAVED, true),
            audioQuality = AudioQuality.fromStorage(prefs.getString(KEY_QUALITY, AudioQuality.HIGH.storageValue))
        )
    }

    fun update(transform: (RecordingPreferences) -> RecordingPreferences) {
        val next = transform(_preferences.value)
        prefs.edit()
            .putBoolean(KEY_AUTO_ALL, next.autoRecordAll)
            .putBoolean(KEY_AUTO_SAVED, next.autoRecordSaved)
            .putBoolean(KEY_AUTO_UNSAVED, next.autoRecordUnsaved)
            .putString(KEY_QUALITY, next.audioQuality.storageValue)
            .apply()
        _preferences.value = next
    }

    companion object {
        private const val PREFS_NAME = "sesli_arama_prefs"
        private const val KEY_AUTO_ALL = "auto_record_all"
        private const val KEY_AUTO_SAVED = "auto_record_saved"
        private const val KEY_AUTO_UNSAVED = "auto_record_unsaved"
        private const val KEY_QUALITY = "audio_quality"
    }
}
