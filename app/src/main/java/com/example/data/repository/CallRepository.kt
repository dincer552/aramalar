package com.example.data.repository

import android.content.Context
import com.example.data.audio.CallAudioRecorder
import com.example.data.audio.CompletedRecording
import com.example.data.db.CallDao
import com.example.data.model.CallDirection
import com.example.data.model.CallRecordEntity
import com.example.data.model.ContactEntity
import com.example.data.util.PhoneUtils
import kotlinx.coroutines.flow.Flow
import java.io.File

class CallRepository(
    private val dao: CallDao,
    private val recorder: CallAudioRecorder,
    private val context: Context
) {
    val allCalls: Flow<List<CallRecordEntity>> = dao.observeAllCalls()
    val allRecordings: Flow<List<CallRecordEntity>> = dao.observeAllRecordings()
    val allContacts: Flow<List<ContactEntity>> = dao.observeAllContacts()

    fun getRecordingFile(fileName: String): File = recorder.getFile(fileName)

    suspend fun findContactByNumber(rawNumber: String): ContactEntity? {
        val normalized = PhoneUtils.normalize(rawNumber)
        if (normalized.isEmpty()) return null
        return dao.findContactByNormalizedNumber(normalized)
    }

    suspend fun saveCallRecord(
        rawNumber: String,
        direction: CallDirection,
        note: String,
        completedRecording: CompletedRecording?,
        existingCallIdToAttach: Long? = null
    ): Long {
        val cleaned = rawNumber.trim()
        val normalized = PhoneUtils.normalize(cleaned)
        val matchedContact = if (normalized.isNotEmpty()) dao.findContactByNormalizedNumber(normalized) else null

        if (existingCallIdToAttach != null) {
            val existing = dao.getCallById(existingCallIdToAttach)
            if (existing != null && completedRecording != null) {
                existing.recordingFileName?.let { oldFile ->
                    runCatching { recorder.getFile(oldFile).delete() }
                }
                val updated = existing.copy(
                    durationSeconds = maxOf(existing.durationSeconds, completedRecording.durationSeconds),
                    hasRecording = true,
                    recordingFileName = completedRecording.fileName,
                    recordingSizeBytes = completedRecording.fileSizeBytes,
                    waveformSamples = completedRecording.waveformSamples,
                    note = note.ifBlank { existing.note }
                )
                dao.updateCall(updated)
                return existing.id
            }
        }

        val entity = CallRecordEntity(
            phoneNumber = cleaned,
            normalizedNumber = normalized,
            contactId = matchedContact?.id,
            contactNameSnapshot = matchedContact?.name,
            callType = direction.storageValue,
            timestamp = System.currentTimeMillis(),
            durationSeconds = completedRecording?.durationSeconds ?: 0,
            hasRecording = completedRecording != null,
            recordingFileName = completedRecording?.fileName,
            recordingSizeBytes = completedRecording?.fileSizeBytes ?: 0L,
            waveformSamples = completedRecording?.waveformSamples.orEmpty(),
            note = note.trim(),
            isStarred = false,
            isRecordedAsUnsaved = matchedContact == null
        )
        return dao.insertCall(entity)
    }

    suspend fun logUnrecordedCall(rawNumber: String, direction: CallDirection = CallDirection.OUTGOING): Long {
        return saveCallRecord(
            rawNumber = rawNumber,
            direction = direction,
            note = "",
            completedRecording = null
        )
    }

    suspend fun toggleStar(call: CallRecordEntity) {
        dao.setStarred(call.id, !call.isStarred)
    }

    suspend fun updateCallNote(callId: Long, note: String) {
        dao.updateNote(callId, note.trim())
    }

    suspend fun deleteCall(call: CallRecordEntity) {
        call.recordingFileName?.let { fileName ->
            runCatching { recorder.getFile(fileName).delete() }
        }
        dao.deleteCall(call)
    }

    suspend fun clearAllRecordingFiles() {
        val files = dao.getAllRecordingFileNames()
        files.forEach { fileName ->
            runCatching { recorder.getFile(fileName).delete() }
        }
        // Clean any orphaned files in recordings directory
        runCatching {
            recorder.recordingsDir.listFiles()?.forEach { it.delete() }
        }
        dao.clearAllRecordingMetadata()
    }

    suspend fun saveContact(
        id: Long = 0,
        name: String,
        phoneNumber: String,
        note: String,
        avatarColorHex: String,
        isFavorite: Boolean,
        autoRecord: Boolean
    ): Long {
        val normalized = PhoneUtils.normalize(phoneNumber)
        val trimmedName = name.trim()
        val trimmedPhone = phoneNumber.trim()
        val savedId = if (id == 0L) {
            val newId = dao.insertContact(
                ContactEntity(
                    name = trimmedName,
                    phoneNumber = trimmedPhone,
                    normalizedNumber = normalized,
                    note = note.trim(),
                    avatarColorHex = avatarColorHex,
                    isFavorite = isFavorite,
                    autoRecord = autoRecord
                )
            )
            newId
        } else {
            val existing = dao.getContactById(id)
            dao.updateContact(
                ContactEntity(
                    id = id,
                    name = trimmedName,
                    phoneNumber = trimmedPhone,
                    normalizedNumber = normalized,
                    note = note.trim(),
                    avatarColorHex = avatarColorHex,
                    isFavorite = isFavorite,
                    autoRecord = autoRecord,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
            dao.updateContactNameSnapshot(id, trimmedName)
            id
        }
        if (normalized.isNotEmpty()) {
            dao.linkCallsToContact(normalized, savedId, trimmedName)
        }
        return savedId
    }

    suspend fun toggleFavorite(contact: ContactEntity) {
        dao.updateContact(contact.copy(isFavorite = !contact.isFavorite))
    }

    suspend fun toggleContactAutoRecord(contact: ContactEntity) {
        dao.updateContact(contact.copy(autoRecord = !contact.autoRecord))
    }

    suspend fun deleteContact(contact: ContactEntity) {
        dao.unlinkCallsForContact(contact.id)
        dao.deleteContact(contact)
    }

    suspend fun syncSystemCallLog(): Int {
        val systemCalls = com.example.data.system.SystemCallLogReader.readRecentCalls(context)
        if (systemCalls.isEmpty()) return 0
        var imported = 0
        for (entry in systemCalls) {
            val normalized = PhoneUtils.normalize(entry.number)
            if (normalized.isEmpty()) continue
            val existing = dao.findCallNearTimestamp(normalized, entry.timestampMs)
            if (existing != null) continue
            val localContact = dao.findContactByNormalizedNumber(normalized)
            val resolvedName = localContact?.name ?: entry.cachedName
            val isSaved = resolvedName != null
            dao.insertCall(
                CallRecordEntity(
                    phoneNumber = entry.number,
                    normalizedNumber = normalized,
                    contactId = localContact?.id,
                    contactNameSnapshot = resolvedName,
                    callType = entry.direction.storageValue,
                    timestamp = entry.timestampMs,
                    durationSeconds = entry.durationSeconds,
                    hasRecording = false,
                    recordingFileName = null,
                    recordingSizeBytes = 0L,
                    waveformSamples = "",
                    note = "",
                    isStarred = false,
                    isRecordedAsUnsaved = !isSaved
                )
            )
            imported++
        }
        return imported
    }

    suspend fun importSystemContacts(paletteHex: List<String>): Int {
        val deviceContacts = com.example.data.system.SystemCallLogReader.readDeviceContacts(context)
        if (deviceContacts.isEmpty()) return 0
        var added = 0
        deviceContacts.forEachIndexed { idx, entry ->
            val norm = PhoneUtils.normalize(entry.phoneNumber)
            if (norm.isEmpty()) return@forEachIndexed
            val existing = dao.findContactByNormalizedNumber(norm)
            if (existing == null) {
                val color = paletteHex[idx % paletteHex.size]
                val newId = dao.insertContact(
                    ContactEntity(
                        name = entry.name,
                        phoneNumber = entry.phoneNumber,
                        normalizedNumber = norm,
                        note = "",
                        avatarColorHex = color,
                        isFavorite = false,
                        autoRecord = true
                    )
                )
                dao.linkCallsToContact(norm, newId, entry.name)
                added++
            }
        }
        return added
    }

    fun resolveDisplayName(call: CallRecordEntity, contactsById: Map<Long, ContactEntity>): String {
        if (call.isQuickMemo) {
            return call.note.takeIf { it.isNotBlank() }?.take(36) ?: "Hızlı Ses Kaydı"
        }
        val liveContact = call.contactId?.let { contactsById[it] }
        return liveContact?.name ?: call.contactNameSnapshot ?: PhoneUtils.formatDisplayNumber(call.phoneNumber)
    }

    fun getFileProviderUri(fileName: String) = androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        recorder.getFile(fileName)
    )
}
