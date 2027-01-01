package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CallRecordEntity
import com.example.data.model.ContactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallDao {
    @Query("SELECT * FROM call_records ORDER BY timestamp DESC")
    fun observeAllCalls(): Flow<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE hasRecording = 1 ORDER BY timestamp DESC")
    fun observeAllRecordings(): Flow<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE id = :id LIMIT 1")
    suspend fun getCallById(id: Long): CallRecordEntity?

    @Query("SELECT * FROM call_records ORDER BY timestamp DESC")
    suspend fun getAllCallsOnce(): List<CallRecordEntity>

    @Query(
        "SELECT * FROM call_records WHERE normalizedNumber = :normalized " +
            "AND ABS(timestamp - :timestampMs) < 90000 LIMIT 1"
    )
    suspend fun findCallNearTimestamp(normalized: String, timestampMs: Long): CallRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(call: CallRecordEntity): Long

    @Update
    suspend fun updateCall(call: CallRecordEntity)

    @Delete
    suspend fun deleteCall(call: CallRecordEntity)

    @Query("UPDATE call_records SET isStarred = :starred WHERE id = :id")
    suspend fun setStarred(id: Long, starred: Boolean)

    @Query("UPDATE call_records SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String)

    @Query(
        "UPDATE call_records SET contactId = :contactId, contactNameSnapshot = :name, isRecordedAsUnsaved = 0 " +
            "WHERE normalizedNumber = :normalizedNumber AND normalizedNumber != ''"
    )
    suspend fun linkCallsToContact(normalizedNumber: String, contactId: Long, name: String)

    @Query(
        "UPDATE call_records SET contactId = NULL, contactNameSnapshot = NULL, isRecordedAsUnsaved = 1 " +
            "WHERE contactId = :contactId"
    )
    suspend fun unlinkCallsForContact(contactId: Long)

    @Query(
        "UPDATE call_records SET contactNameSnapshot = :name WHERE contactId = :contactId"
    )
    suspend fun updateContactNameSnapshot(contactId: Long, name: String)

    @Query(
        "UPDATE call_records SET hasRecording = 0, recordingFileName = NULL, recordingSizeBytes = 0, waveformSamples = '' " +
            "WHERE hasRecording = 1"
    )
    suspend fun clearAllRecordingMetadata()

    @Query("SELECT recordingFileName FROM call_records WHERE hasRecording = 1 AND recordingFileName IS NOT NULL")
    suspend fun getAllRecordingFileNames(): List<String>

    @Query("SELECT * FROM saved_contacts ORDER BY isFavorite DESC, name COLLATE NOCASE ASC")
    fun observeAllContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM saved_contacts WHERE normalizedNumber = :normalized AND normalizedNumber != '' LIMIT 1")
    suspend fun findContactByNormalizedNumber(normalized: String): ContactEntity?

    @Query("SELECT * FROM saved_contacts WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: Long): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity): Long

    @Update
    suspend fun updateContact(contact: ContactEntity)

    @Delete
    suspend fun deleteContact(contact: ContactEntity)
}
