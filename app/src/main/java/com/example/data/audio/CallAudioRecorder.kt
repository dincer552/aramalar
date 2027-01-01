package com.example.data.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import com.example.data.model.AudioQuality
import java.io.File
import java.util.UUID

data class CompletedRecording(
    val fileName: String,
    val fileSizeBytes: Long,
    val durationSeconds: Int,
    val waveformSamples: String
)

class CallAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var isRecordingFlag: Boolean = false
    private var isPausedFlag: Boolean = false

    val recordingsDir: File by lazy {
        File(context.applicationContext.filesDir, "recordings").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getFile(fileName: String): File = File(recordingsDir, fileName)

    /**
     * Starts recording to an .m4a file.
     * When [preferCallAudioSource] is true, tries VOICE_COMMUNICATION / VOICE_RECOGNITION
     * first for clearer phone call capture, then cleanly falls back to MIC.
     */
    fun start(quality: AudioQuality, preferCallAudioSource: Boolean = false): Result<String> {
        releaseInternal()
        val sources = if (preferCallAudioSource) {
            listOf(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.MIC
            )
        } else {
            listOf(MediaRecorder.AudioSource.MIC)
        }

        var lastError: Throwable? = null
        for (source in sources) {
            val fileName = "rec_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
            val outputFile = File(recordingsDir, fileName)
            val attempt = runCatching {
                val mediaRecorder = createMediaRecorder().apply {
                    setAudioSource(source)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(quality.bitRate)
                    setAudioSamplingRate(quality.sampleRate)
                    setOutputFile(outputFile.absolutePath)
                    prepare()
                    start()
                }
                recorder = mediaRecorder
                currentFile = outputFile
                isRecordingFlag = true
                isPausedFlag = false
                fileName
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
            outputFile.delete()
            releaseInternal()
        }
        return Result.failure(lastError ?: IllegalStateException("Mikrofon başlatılamadı"))
    }

    fun pause(): Boolean {
        val active = recorder ?: return false
        if (!isRecordingFlag || isPausedFlag) return false
        return runCatching {
            active.pause()
            isPausedFlag = true
            true
        }.getOrDefault(false)
    }

    fun resume(): Boolean {
        val active = recorder ?: return false
        if (!isRecordingFlag || !isPausedFlag) return false
        return runCatching {
            active.resume()
            isPausedFlag = false
            true
        }.getOrDefault(false)
    }

    fun readNormalizedAmplitude(): Float {
        val active = recorder ?: return 0.05f
        if (!isRecordingFlag || isPausedFlag) return 0.05f
        val raw = runCatching { active.maxAmplitude }.getOrDefault(0)
        val scaled = (raw / 22_000f).coerceIn(0f, 1f)
        return kotlin.math.sqrt(scaled).coerceIn(0.06f, 1f)
    }

    fun stopAndSave(durationSeconds: Int, rawWaveform: List<Float>): CompletedRecording? {
        val file = currentFile
        val active = recorder
        isRecordingFlag = false
        isPausedFlag = false
        recorder = null
        currentFile = null

        if (active != null) {
            runCatching { active.stop() }
            runCatching { active.reset() }
            runCatching { active.release() }
        }

        if (file == null || !file.exists() || file.length() == 0L) {
            file?.delete()
            return null
        }

        val compactWave = downsampleWaveform(rawWaveform, targetCount = 36)
            .joinToString(",") { (it * 100f).toInt().coerceIn(8, 100).toString() }

        return CompletedRecording(
            fileName = file.name,
            fileSizeBytes = file.length(),
            durationSeconds = durationSeconds.coerceAtLeast(1),
            waveformSamples = compactWave
        )
    }

    fun cancelAndDiscard() {
        val file = currentFile
        releaseInternal()
        file?.delete()
    }

    fun release() {
        releaseInternal()
    }

    private fun releaseInternal() {
        val active = recorder
        recorder = null
        currentFile = null
        isRecordingFlag = false
        isPausedFlag = false
        if (active != null) {
            runCatching { active.stop() }
            runCatching { active.reset() }
            runCatching { active.release() }
        }
    }

    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context.applicationContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    private fun downsampleWaveform(samples: List<Float>, targetCount: Int): List<Float> {
        if (samples.isEmpty()) return List(targetCount) { 0.16f }
        if (samples.size <= targetCount) {
            return List(targetCount) { idx -> samples[(idx * samples.size) / targetCount] }
        }
        val bucketSize = samples.size.toFloat() / targetCount
        return List(targetCount) { i ->
            val start = (i * bucketSize).toInt().coerceIn(0, samples.lastIndex)
            val end = ((i + 1) * bucketSize).toInt().coerceIn(start + 1, samples.size)
            val peak = samples.subList(start, end).maxOrNull() ?: 0.12f
            peak.coerceIn(0.08f, 1f)
        }
    }
}
