package com.example.telecom

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.audio.CallAudioRecorder
import com.example.data.db.SesliAramaDatabase
import com.example.data.model.CallDirection
import com.example.data.preferences.CallPreferencesStore
import com.example.data.repository.CallRepository
import com.example.data.util.PhoneUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CallRecordForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var recorder: CallAudioRecorder
    private lateinit var repository: CallRepository
    private lateinit var prefsStore: CallPreferencesStore

    private var activeNumber: String = ""
    private var activeDirection: CallDirection = CallDirection.OUTGOING
    private var elapsedSeconds: Int = 0
    private val waveSamples = mutableListOf<Float>()
    private var tickerJob: Job? = null
    private var isCapturing: Boolean = false

    override fun onCreate() {
        super.onCreate()
        recorder = CallAudioRecorder(applicationContext)
        val db = SesliAramaDatabase.getInstance(applicationContext)
        repository = CallRepository(db.callDao(), recorder, applicationContext)
        prefsStore = CallPreferencesStore(applicationContext)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAndPersist()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                val number = intent?.getStringExtra(EXTRA_NUMBER).orEmpty()
                val dirName = intent?.getStringExtra(EXTRA_DIRECTION) ?: CallDirection.OUTGOING.storageValue
                activeNumber = number
                activeDirection = CallDirection.fromStorage(dirName)
                startForegroundAndRecord()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundAndRecord() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }

        val notification = buildNotification(
            number = activeNumber,
            seconds = 0
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            stopSelf()
            return
        }

        if (isCapturing) return
        val started = recorder.start(
            quality = prefsStore.preferences.value.audioQuality,
            preferCallAudioSource = true
        )
        if (started.isFailure) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        isCapturing = true
        elapsedSeconds = 0
        waveSamples.clear()
        _isRunning.value = true
        _elapsedSecondsFlow.value = 0
        TelecomCallManager.updateRecordingStatus(true)

        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            var ticks = 0
            while (isCapturing) {
                delay(200L)
                ticks++
                waveSamples.add(recorder.readNormalizedAmplitude())
                if (ticks % 5 == 0) {
                    elapsedSeconds++
                    _elapsedSecondsFlow.value = elapsedSeconds
                    TelecomCallManager.updateDuration(elapsedSeconds)
                    updateNotification(activeNumber, elapsedSeconds)
                }
            }
        }
    }

    private fun stopAndPersist() {
        if (!isCapturing) {
            _isRunning.value = false
            TelecomCallManager.updateRecordingStatus(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        isCapturing = false
        tickerJob?.cancel()
        val completed = recorder.stopAndSave(elapsedSeconds, waveSamples.toList())
        val savedNumber = activeNumber
        val savedDirection = activeDirection
        _isRunning.value = false
        _elapsedSecondsFlow.value = 0
        TelecomCallManager.updateRecordingStatus(false)

        serviceScope.launch {
            if (completed != null) {
                repository.saveCallRecord(
                    rawNumber = savedNumber,
                    direction = savedDirection,
                    note = "",
                    completedRecording = completed
                )
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun updateNotification(number: String, seconds: Int) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_ID, buildNotification(number, seconds))
    }

    private fun buildNotification(number: String, seconds: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, CallRecordForegroundService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val displayNum = if (number.isNotBlank()) PhoneUtils.formatDisplayNumber(number) else "Arama Kaydı"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Arama kaydediliyor · ${PhoneUtils.formatDuration(seconds)}")
            .setContentText(displayNum)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.action_stop_and_save), stopIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Aktif Arama Kaydı",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Görüşme sırasında aktif ses kaydı durumunu gösterir"
                    }
                )
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickerJob?.cancel()
        if (isCapturing) {
            isCapturing = false
            recorder.stopAndSave(elapsedSeconds, waveSamples.toList())
        } else {
            recorder.release()
        }
        _isRunning.value = false
        TelecomCallManager.updateRecordingStatus(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "sesli_arama_recording_channel"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.example.action.START_CALL_RECORD"
        const val ACTION_STOP = "com.example.action.STOP_CALL_RECORD"
        const val EXTRA_NUMBER = "extra_number"
        const val EXTRA_DIRECTION = "extra_direction"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _elapsedSecondsFlow = MutableStateFlow(0)
        val elapsedSecondsFlow: StateFlow<Int> = _elapsedSecondsFlow.asStateFlow()

        fun start(context: Context, phoneNumber: String, direction: CallDirection) {
            val intent = Intent(context, CallRecordForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_NUMBER, phoneNumber)
                putExtra(EXTRA_DIRECTION, direction.storageValue)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, CallRecordForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
