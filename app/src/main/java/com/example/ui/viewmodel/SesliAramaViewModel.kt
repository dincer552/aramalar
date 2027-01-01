package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.CallAudioPlayer
import com.example.data.audio.CallAudioRecorder
import com.example.data.audio.PlaybackState
import com.example.data.db.SesliAramaDatabase
import com.example.data.model.AudioQuality
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallRecordEntity
import com.example.data.model.ContactEntity
import com.example.data.model.RecordingFilter
import com.example.data.model.RecordingPreferences
import com.example.data.preferences.CallPreferencesStore
import com.example.data.repository.CallRepository
import com.example.data.system.SystemPermissionsHelper
import com.example.data.system.SystemPermissionsStatus
import com.example.data.util.PhoneUtils
import com.example.telecom.ActiveTelecomCallState
import com.example.telecom.CallRecordForegroundService
import com.example.telecom.TelecomCallManager
import com.example.ui.theme.AvatarPaletteHex
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    DIALPAD,
    RECENTS,
    RECORDINGS,
    CONTACTS
}

data class RecordingSessionState(
    val isOpen: Boolean = false,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedSeconds: Int = 0,
    val phoneNumber: String = "",
    val direction: CallDirection = CallDirection.OUTGOING,
    val note: String = "",
    val liveAmplitudes: List<Float> = emptyList(),
    val attachToCallId: Long? = null,
    val autoStartRequested: Boolean = false,
    val errorMessage: String? = null
)

data class ContactDialogState(
    val isOpen: Boolean = false,
    val editingId: Long = 0L,
    val name: String = "",
    val phoneNumber: String = "",
    val note: String = "",
    val avatarColorHex: String = AvatarPaletteHex.first(),
    val isFavorite: Boolean = false,
    val autoRecord: Boolean = true
)

data class CallStats(
    val totalCalls: Int = 0,
    val savedCalls: Int = 0,
    val unsavedCalls: Int = 0,
    val recordedCalls: Int = 0,
    val totalRecordingSeconds: Int = 0,
    val totalRecordingBytes: Long = 0L
)

class SesliAramaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SesliAramaDatabase.getInstance(application)
    private val recorder = CallAudioRecorder(application)
    private val player = CallAudioPlayer()
    private val prefsStore = CallPreferencesStore(application)
    val repository = CallRepository(db.callDao(), recorder, application)

    private val _selectedTab = MutableStateFlow(AppTab.DIALPAD)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _dialInput = MutableStateFlow("")
    val dialInput: StateFlow<String> = _dialInput.asStateFlow()

    private val _recentsQuery = MutableStateFlow("")
    val recentsQuery: StateFlow<String> = _recentsQuery.asStateFlow()

    private val _recentsFilter = MutableStateFlow(CallFilter.ALL)
    val recentsFilter: StateFlow<CallFilter> = _recentsFilter.asStateFlow()

    private val _recordingsQuery = MutableStateFlow("")
    val recordingsQuery: StateFlow<String> = _recordingsQuery.asStateFlow()

    private val _recordingsFilter = MutableStateFlow(RecordingFilter.ALL)
    val recordingsFilter: StateFlow<RecordingFilter> = _recordingsFilter.asStateFlow()

    private val _contactsQuery = MutableStateFlow("")
    val contactsQuery: StateFlow<String> = _contactsQuery.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _selectedCallDetail = MutableStateFlow<CallRecordEntity?>(null)
    val selectedCallDetail: StateFlow<CallRecordEntity?> = _selectedCallDetail.asStateFlow()

    private val _selectedContactDetail = MutableStateFlow<ContactEntity?>(null)
    val selectedContactDetail: StateFlow<ContactEntity?> = _selectedContactDetail.asStateFlow()

    private val _contactDialog = MutableStateFlow(ContactDialogState())
    val contactDialog: StateFlow<ContactDialogState> = _contactDialog.asStateFlow()

    private val _session = MutableStateFlow(RecordingSessionState())
    val session: StateFlow<RecordingSessionState> = _session.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _permissionsStatus = MutableStateFlow(SystemPermissionsHelper.readStatus(application))
    val permissionsStatus: StateFlow<SystemPermissionsStatus> = _permissionsStatus.asStateFlow()

    private val _isSyncingSystem = MutableStateFlow(false)
    val isSyncingSystem: StateFlow<Boolean> = _isSyncingSystem.asStateFlow()

    val telecomCallState: StateFlow<ActiveTelecomCallState> = TelecomCallManager.callState
    val isBackgroundRecording: StateFlow<Boolean> = CallRecordForegroundService.isRunning
    val backgroundRecordSeconds: StateFlow<Int> = CallRecordForegroundService.elapsedSecondsFlow

    val preferences: StateFlow<RecordingPreferences> = prefsStore.preferences
    val playbackState: StateFlow<PlaybackState> = player.state

    val allContacts: StateFlow<List<ContactEntity>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCalls: StateFlow<List<CallRecordEntity>> = repository.allCalls
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecordings: StateFlow<List<CallRecordEntity>> = repository.allRecordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contactsById: StateFlow<Map<Long, ContactEntity>> = allContacts
        .combine(_selectedTab) { contacts, _ -> contacts.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val matchedDialContact: StateFlow<ContactEntity?> = combine(_dialInput, allContacts) { input, contacts ->
        val norm = PhoneUtils.normalize(input)
        if (norm.length < 3) null else contacts.firstOrNull { it.normalizedNumber == norm }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val callStats: StateFlow<CallStats> = allCalls
        .combine(allRecordings) { calls, recs ->
            CallStats(
                totalCalls = calls.size,
                savedCalls = calls.count { it.isSavedContact },
                unsavedCalls = calls.count { !it.isSavedContact && !it.isQuickMemo },
                recordedCalls = recs.size,
                totalRecordingSeconds = recs.sumOf { it.durationSeconds },
                totalRecordingBytes = recs.sumOf { it.recordingSizeBytes }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CallStats())

    val filteredCalls: StateFlow<List<CallRecordEntity>> = combine(
        allCalls,
        allContacts,
        _recentsQuery,
        _recentsFilter
    ) { calls, contacts, query, filter ->
        val contactMap = contacts.associateBy { it.id }
        val q = query.trim().lowercase()
        calls.filter { call ->
            val filterMatch = when (filter) {
                CallFilter.ALL -> true
                CallFilter.SAVED -> call.isSavedContact
                CallFilter.UNSAVED -> !call.isSavedContact
                CallFilter.RECORDED -> call.hasRecording
                CallFilter.STARRED -> call.isStarred
            }
            if (!filterMatch) return@filter false
            if (q.isEmpty()) return@filter true
            val name = repository.resolveDisplayName(call, contactMap).lowercase()
            name.contains(q) || call.phoneNumber.lowercase().contains(q) || call.note.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredRecordings: StateFlow<List<CallRecordEntity>> = combine(
        allRecordings,
        allContacts,
        _recordingsQuery,
        _recordingsFilter
    ) { recordings, contacts, query, filter ->
        val contactMap = contacts.associateBy { it.id }
        val q = query.trim().lowercase()
        recordings.filter { call ->
            val filterMatch = when (filter) {
                RecordingFilter.ALL -> true
                RecordingFilter.SAVED -> call.isSavedContact
                RecordingFilter.UNSAVED -> !call.isSavedContact
                RecordingFilter.STARRED -> call.isStarred
            }
            if (!filterMatch) return@filter false
            if (q.isEmpty()) return@filter true
            val name = repository.resolveDisplayName(call, contactMap).lowercase()
            name.contains(q) || call.phoneNumber.lowercase().contains(q) || call.note.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredContacts: StateFlow<List<ContactEntity>> = combine(allContacts, _contactsQuery) { contacts, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) contacts else contacts.filter {
            it.name.lowercase().contains(q) ||
                it.phoneNumber.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var timerJob: Job? = null
    private var amplitudeJob: Job? = null
    private var playbackTickerJob: Job? = null
    private val collectedWave = mutableListOf<Float>()

    init {
        // Keep detail sheet synchronized with live DB updates
        viewModelScope.launch {
            allCalls.collect { list ->
                val current = _selectedCallDetail.value
                if (current != null) {
                    val refreshed = list.firstOrNull { it.id == current.id }
                    _selectedCallDetail.value = refreshed
                }
            }
        }
        viewModelScope.launch {
            allContacts.collect { list ->
                val current = _selectedContactDetail.value
                if (current != null) {
                    _selectedContactDetail.value = list.firstOrNull { it.id == current.id }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun appendDigit(digit: String) {
        if (_dialInput.value.length < 24) {
            _dialInput.value += digit
        }
    }

    fun deleteLastDigit() {
        if (_dialInput.value.isNotEmpty()) {
            _dialInput.value = _dialInput.value.dropLast(1)
        }
    }

    fun clearDialInput() {
        _dialInput.value = ""
    }

    fun setDialInput(value: String) {
        _dialInput.value = value.take(24)
    }

    fun setRecentsQuery(q: String) {
        _recentsQuery.value = q
    }

    fun setRecentsFilter(f: CallFilter) {
        _recentsFilter.value = f
    }

    fun setRecordingsQuery(q: String) {
        _recordingsQuery.value = q
    }

    fun setRecordingsFilter(f: RecordingFilter) {
        _recordingsFilter.value = f
    }

    fun setContactsQuery(q: String) {
        _contactsQuery.value = q
    }

    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun openCallDetail(call: CallRecordEntity) {
        _selectedCallDetail.value = call
    }

    fun closeCallDetail() {
        _selectedCallDetail.value = null
    }

    fun openContactDetail(contact: ContactEntity) {
        _selectedContactDetail.value = contact
    }

    fun closeContactDetail() {
        _selectedContactDetail.value = null
    }

    // Contact Dialog
    fun openNewContactDialog(prefillPhone: String = "") {
        val randomColor = AvatarPaletteHex[(System.currentTimeMillis() % AvatarPaletteHex.size).toInt()]
        _contactDialog.value = ContactDialogState(
            isOpen = true,
            phoneNumber = prefillPhone,
            avatarColorHex = randomColor,
            autoRecord = true
        )
    }

    fun openEditContactDialog(contact: ContactEntity) {
        _contactDialog.value = ContactDialogState(
            isOpen = true,
            editingId = contact.id,
            name = contact.name,
            phoneNumber = contact.phoneNumber,
            note = contact.note,
            avatarColorHex = contact.avatarColorHex,
            isFavorite = contact.isFavorite,
            autoRecord = contact.autoRecord
        )
    }

    fun updateContactDialog(transform: (ContactDialogState) -> ContactDialogState) {
        _contactDialog.value = transform(_contactDialog.value)
    }

    fun dismissContactDialog() {
        _contactDialog.value = ContactDialogState()
    }

    fun saveContactFromDialog() {
        val state = _contactDialog.value
        if (state.name.isBlank() || state.phoneNumber.isBlank()) {
            _snackbarMessage.tryEmit("Lütfen ad soyad ve telefon numarası girin")
            return
        }
        viewModelScope.launch {
            repository.saveContact(
                id = state.editingId,
                name = state.name,
                phoneNumber = state.phoneNumber,
                note = state.note,
                avatarColorHex = state.avatarColorHex,
                isFavorite = state.isFavorite,
                autoRecord = state.autoRecord
            )
            _contactDialog.value = ContactDialogState()
            _snackbarMessage.tryEmit(
                if (state.editingId == 0L) "Kişi eklendi ve geçmiş aramalar eşleştirildi" else "Kişi güncellendi"
            )
        }
    }

    fun toggleContactFavorite(contact: ContactEntity) {
        viewModelScope.launch { repository.toggleFavorite(contact) }
    }

    fun toggleContactAutoRecord(contact: ContactEntity) {
        viewModelScope.launch { repository.toggleContactAutoRecord(contact) }
    }

    fun deleteContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            if (_selectedContactDetail.value?.id == contact.id) {
                _selectedContactDetail.value = null
            }
            _snackbarMessage.tryEmit("Kişi silindi")
        }
    }

    // Call & Recording flow
    fun initiateCallAndMaybeRecord(rawNumber: String, forceRecord: Boolean? = null) {
        val cleaned = PhoneUtils.sanitizeForDial(rawNumber)
        if (cleaned.isBlank()) return
        val prefs = preferences.value
        val norm = PhoneUtils.normalize(cleaned)
        val matched = allContacts.value.firstOrNull { it.normalizedNumber == norm }
        val shouldRecord = forceRecord ?: prefs.shouldRecordCall(
            isSaved = matched != null,
            contactAutoRecord = matched?.autoRecord ?: true
        )

        if (shouldRecord) {
            openRecordingSession(
                phoneNumber = cleaned,
                direction = CallDirection.OUTGOING,
                autoStart = true
            )
        } else {
            viewModelScope.launch {
                repository.logUnrecordedCall(cleaned, CallDirection.OUTGOING)
            }
            _snackbarMessage.tryEmit("Arama geçmişe eklendi (otomatik kayıt kapalı)")
        }
    }

    fun openRecordingSession(
        phoneNumber: String = "",
        direction: CallDirection = CallDirection.OUTGOING,
        attachToCallId: Long? = null,
        autoStart: Boolean = false
    ) {
        player.pause()
        collectedWave.clear()
        _selectedCallDetail.value = null
        _session.value = RecordingSessionState(
            isOpen = true,
            isRecording = false,
            isPaused = false,
            elapsedSeconds = 0,
            phoneNumber = phoneNumber,
            direction = direction,
            note = "",
            liveAmplitudes = emptyList(),
            attachToCallId = attachToCallId,
            autoStartRequested = autoStart,
            errorMessage = null
        )
    }

    fun updateSessionNumber(number: String) {
        _session.value = _session.value.copy(phoneNumber = number.take(24))
    }

    fun updateSessionDirection(direction: CallDirection) {
        _session.value = _session.value.copy(direction = direction)
    }

    fun updateSessionNote(note: String) {
        _session.value = _session.value.copy(note = note)
    }

    fun consumeAutoStartFlag() {
        _session.value = _session.value.copy(autoStartRequested = false)
    }

    fun startMediaRecording() {
        if (_session.value.isRecording) return
        player.pause()
        collectedWave.clear()
        val result = recorder.start(preferences.value.audioQuality)
        result.onSuccess {
            _session.value = _session.value.copy(
                isRecording = true,
                isPaused = false,
                elapsedSeconds = 0,
                liveAmplitudes = List(28) { 0.08f },
                autoStartRequested = false,
                errorMessage = null
            )
            startTimers()
        }.onFailure { err ->
            _session.value = _session.value.copy(
                isRecording = false,
                errorMessage = "Mikrofon başlatılamadı: ${err.localizedMessage ?: "Bilinmeyen hata"}"
            )
        }
    }

    fun togglePauseResumeRecording() {
        val current = _session.value
        if (!current.isRecording) return
        if (current.isPaused) {
            if (recorder.resume()) {
                _session.value = current.copy(isPaused = false)
            }
        } else {
            if (recorder.pause()) {
                _session.value = current.copy(isPaused = true)
            }
        }
    }

    fun stopAndSaveRecording() {
        val current = _session.value
        stopTimers()
        val completed = if (current.isRecording) {
            recorder.stopAndSave(current.elapsedSeconds, collectedWave.toList())
        } else {
            null
        }
        val num = current.phoneNumber.trim()
        val note = current.note.trim()
        val attachId = current.attachToCallId
        val direction = current.direction

        _session.value = RecordingSessionState()
        collectedWave.clear()

        if (completed != null) {
            viewModelScope.launch {
                repository.saveCallRecord(
                    rawNumber = num,
                    direction = direction,
                    note = note,
                    completedRecording = completed,
                    existingCallIdToAttach = attachId
                )
                _snackbarMessage.tryEmit("Ses kaydı cihazınıza kaydedildi")
            }
        } else if (num.isNotBlank() && attachId == null) {
            viewModelScope.launch {
                repository.logUnrecordedCall(num, direction)
            }
            _snackbarMessage.tryEmit("Arama kayıtsız olarak geçmişe eklendi")
        }
    }

    fun discardRecordingSession() {
        stopTimers()
        recorder.cancelAndDiscard()
        collectedWave.clear()
        _session.value = RecordingSessionState()
    }

    private fun startTimers() {
        stopTimers()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _session.value
                if (s.isRecording && !s.isPaused) {
                    _session.value = s.copy(elapsedSeconds = s.elapsedSeconds + 1)
                }
            }
        }
        amplitudeJob = viewModelScope.launch {
            while (true) {
                delay(90L)
                val s = _session.value
                if (s.isRecording && !s.isPaused) {
                    val amp = recorder.readNormalizedAmplitude()
                    collectedWave.add(amp)
                    val window = (s.liveAmplitudes + amp).takeLast(36)
                    _session.value = s.copy(liveAmplitudes = window)
                }
            }
        }
    }

    private fun stopTimers() {
        timerJob?.cancel()
        amplitudeJob?.cancel()
        timerJob = null
        amplitudeJob = null
    }

    // Audio playback
    fun togglePlayRecording(call: CallRecordEntity) {
        val fileName = call.recordingFileName ?: return
        val file = repository.getRecordingFile(fileName)
        if (!file.exists()) {
            _snackbarMessage.tryEmit("Ses dosyası bulunamadı")
            return
        }
        val map = allContacts.value.associateBy { it.id }
        val title = repository.resolveDisplayName(call, map)
        val subtitle = if (call.isSavedContact) "Kayıtlı · ${PhoneUtils.formatDisplayNumber(call.phoneNumber)}"
        else if (call.isQuickMemo) "Hızlı Ses Kaydı"
        else "Kayıtsız · ${PhoneUtils.formatDisplayNumber(call.phoneNumber)}"

        player.togglePlay(call.id, file, title, subtitle, call.durationSeconds)
        ensurePlaybackTicker()
    }

    fun seekPlayback(positionMs: Int) {
        player.seekTo(positionMs)
    }

    fun seekPlaybackBy(deltaMs: Int) {
        player.seekBy(deltaMs)
    }

    fun cyclePlaybackSpeed() {
        player.cycleSpeed()
    }

    fun closePlayer() {
        player.stopAndRelease()
        playbackTickerJob?.cancel()
        playbackTickerJob = null
    }

    private fun ensurePlaybackTicker() {
        if (playbackTickerJob?.isActive == true) return
        playbackTickerJob = viewModelScope.launch {
            while (true) {
                delay(120L)
                player.refreshProgress()
                if (player.state.value.activeCallId == null) break
            }
        }
    }

    // Call record mutations
    fun toggleStar(call: CallRecordEntity) {
        viewModelScope.launch { repository.toggleStar(call) }
    }

    fun updateCallNote(callId: Long, note: String) {
        viewModelScope.launch {
            repository.updateCallNote(callId, note)
            _snackbarMessage.tryEmit("Görüşme notu kaydedildi")
        }
    }

    fun deleteCall(call: CallRecordEntity) {
        if (playbackState.value.activeCallId == call.id) {
            closePlayer()
        }
        viewModelScope.launch {
            repository.deleteCall(call)
            _snackbarMessage.tryEmit("Kayıt silindi")
        }
    }

    fun clearAllRecordings() {
        closePlayer()
        viewModelScope.launch {
            repository.clearAllRecordingFiles()
            _snackbarMessage.tryEmit("Tüm ses kayıtları temizlendi")
        }
    }

    // Preferences
    fun setAutoRecordAll(enabled: Boolean) {
        prefsStore.update { it.copy(autoRecordAll = enabled) }
    }

    fun setAutoRecordSaved(enabled: Boolean) {
        prefsStore.update { it.copy(autoRecordSaved = enabled) }
    }

    fun setAutoRecordUnsaved(enabled: Boolean) {
        prefsStore.update { it.copy(autoRecordUnsaved = enabled) }
    }

    fun setAudioQuality(quality: AudioQuality) {
        prefsStore.update { it.copy(audioQuality = quality) }
    }

    fun refreshPermissionsStatus(autoSyncCalls: Boolean = false) {
        val status = SystemPermissionsHelper.readStatus(getApplication())
        _permissionsStatus.value = status
        if (autoSyncCalls && status.hasReadCallLog) {
            syncSystemCallLog(silent = true)
        }
    }

    fun syncSystemCallLog(silent: Boolean = false) {
        if (!_permissionsStatus.value.hasReadCallLog) {
            if (!silent) _snackbarMessage.tryEmit("Önce arama kaydı iznini verin")
            return
        }
        if (_isSyncingSystem.value) return
        viewModelScope.launch {
            _isSyncingSystem.value = true
            val count = runCatching { repository.syncSystemCallLog() }.getOrDefault(0)
            _isSyncingSystem.value = false
            if (!silent) {
                _snackbarMessage.tryEmit(
                    if (count > 0) "$count yeni sistem araması eklendi"
                    else "Arama geçmişiniz güncel"
                )
            }
        }
    }

    fun importSystemContacts() {
        if (!_permissionsStatus.value.hasReadContacts) {
            _snackbarMessage.tryEmit("Önce rehber iznini verin")
            return
        }
        viewModelScope.launch {
            _isSyncingSystem.value = true
            val added = runCatching { repository.importSystemContacts(AvatarPaletteHex) }.getOrDefault(0)
            _isSyncingSystem.value = false
            _snackbarMessage.tryEmit(
                if (added > 0) "$added kişi telefon rehberinden aktarıldı"
                else "Tüm telefon rehberi kişileri zaten ekli"
            )
        }
    }

    fun buildDirectOrDialIntent(rawNumber: String): Intent {
        val sanitized = PhoneUtils.sanitizeForDial(rawNumber)
        val uri = Uri.parse("tel:$sanitized")
        return if (_permissionsStatus.value.hasCallPhone) {
            Intent(Intent.ACTION_CALL, uri)
        } else {
            Intent(Intent.ACTION_DIAL, uri)
        }
    }

    fun startBackgroundCallRecording(rawNumber: String, direction: CallDirection = CallDirection.OUTGOING) {
        CallRecordForegroundService.start(getApplication(), rawNumber, direction)
    }

    fun stopBackgroundCallRecording() {
        CallRecordForegroundService.stop(getApplication())
    }

    fun buildDialIntent(rawNumber: String): Intent {
        val sanitized = PhoneUtils.sanitizeForDial(rawNumber)
        return Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    }

    fun buildShareRecordingIntent(call: CallRecordEntity): Intent? {
        val fileName = call.recordingFileName ?: return null
        val file = repository.getRecordingFile(fileName)
        if (!file.exists()) return null
        val uri = repository.getFileProviderUri(fileName)
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Aramalar Ses Kaydı")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildInsertSystemContactIntent(name: String, phone: String): Intent {
        return Intent(Intent.ACTION_INSERT).apply {
            type = "vnd.android.cursor.dir/contact"
            putExtra(android.provider.ContactsContract.Intents.Insert.NAME, name)
            putExtra(android.provider.ContactsContract.Intents.Insert.PHONE, phone)
        }
    }

    override fun onCleared() {
        stopTimers()
        playbackTickerJob?.cancel()
        recorder.release()
        player.stopAndRelease()
        super.onCleared()
    }
}
