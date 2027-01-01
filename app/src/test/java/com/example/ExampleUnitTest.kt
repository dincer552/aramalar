package com.example

import com.example.data.model.AudioQuality
import com.example.data.model.CallDirection
import com.example.data.model.CallRecordEntity
import com.example.data.model.RecordingPreferences
import com.example.data.util.PhoneUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AramalarUnitTest {

    @Test
    fun normalize_returnsLastTenDigitsForTurkishNumbers() {
        assertEquals("5321234567", PhoneUtils.normalize("+90 (532) 123-45-67"))
        assertEquals("2123456789", PhoneUtils.normalize("0212 345 67 89"))
    }

    @Test
    fun sanitizeForDial_keepsDialableCharactersOnly() {
        assertEquals("+905321234567#*", PhoneUtils.sanitizeForDial("+90 (532) 123-45-67#*"))
    }

    @Test
    fun formatDisplayNumber_formatsTurkishMobileNumbers() {
        assertEquals("0532 123 45 67", PhoneUtils.formatDisplayNumber("05321234567"))
        assertEquals("0532 123 45 67", PhoneUtils.formatDisplayNumber("5321234567"))
        assertEquals("", PhoneUtils.formatDisplayNumber("   "))
    }

    @Test
    fun initials_supportsTurkishNames() {
        assertEquals("AY", PhoneUtils.initials("Ayşe Yılmaz"))
        assertEquals("İP", PhoneUtils.initials("İpek"))
        assertEquals("?", PhoneUtils.initials("   "))
    }

    @Test
    fun durationFormatting_handlesMinutesAndHours() {
        assertEquals("01:05", PhoneUtils.formatDuration(65))
        assertEquals("1:01:01", PhoneUtils.formatDuration(3661))
        assertEquals("00:00", PhoneUtils.formatDuration(-1))
    }

    @Test
    fun callAndAudioEnums_fallBackSafely() {
        assertEquals(CallDirection.OUTGOING, CallDirection.fromStorage("unknown"))
        assertEquals(CallDirection.INCOMING, CallDirection.fromStorage("INCOMING"))
        assertEquals(AudioQuality.HIGH, AudioQuality.fromStorage(null))
        assertEquals(AudioQuality.STANDARD, AudioQuality.fromStorage("STANDARD"))
    }

    @Test
    fun callRecord_parsesAndBoundsWaveformSamples() {
        val record = CallRecordEntity(
            phoneNumber = "05321234567",
            normalizedNumber = "5321234567",
            waveformSamples = "0,12,50,100,120,invalid"
        )
        assertEquals(listOf(0.08f, 0.12f, 0.5f, 1f, 1f), record.parsedWaveform())
    }

    @Test
    fun recordingPreferences_applyGlobalAndContactRules() {
        val defaults = RecordingPreferences()
        assertTrue(defaults.shouldRecordCall(isSaved = true, contactAutoRecord = true))
        assertTrue(defaults.shouldRecordCall(isSaved = false, contactAutoRecord = false))
        assertFalse(defaults.shouldRecordCall(isSaved = true, contactAutoRecord = false))

        val disabled = RecordingPreferences(autoRecordAll = false)
        assertFalse(disabled.shouldRecordCall(isSaved = false, contactAutoRecord = true))
    }

    @Test
    fun callRecord_identifiesQuickMemoAndSavedContact() {
        val quickMemo = CallRecordEntity(phoneNumber = "", normalizedNumber = "")
        assertTrue(quickMemo.isQuickMemo)
        assertFalse(quickMemo.isSavedContact)

        val savedCall = CallRecordEntity(
            phoneNumber = "05321234567",
            normalizedNumber = "5321234567",
            contactId = 42,
            contactNameSnapshot = "Ayşe Yılmaz"
        )
        assertTrue(savedCall.isSavedContact)
        assertFalse(savedCall.isQuickMemo)
    }
}
