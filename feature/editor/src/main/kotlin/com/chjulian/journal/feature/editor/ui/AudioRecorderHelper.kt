package com.chjulian.journal.feature.editor.ui

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File
import java.util.UUID

data class RecordedAudioResult(
    val filePath: String,
    val durationMs: Long,
)

class AudioRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var segmentStartElapsedMs: Long = 0L
    private var accumulatedDurationMs: Long = 0L
    private var isRecording: Boolean = false
    private var isPaused: Boolean = false

    fun start(): Boolean {
        if (isRecording) return true
        val dir = File(context.filesDir, AUDIO_DIR_PATH).apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(dir, "rec_${UUID.randomUUID()}.m4a")
        val mediaRecorder = createMediaRecorder()
        return try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(AUDIO_BITRATE_BPS)
                setAudioSamplingRate(AUDIO_SAMPLE_RATE_HZ)
                setOutputFile(targetFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = targetFile
            segmentStartElapsedMs = SystemClock.elapsedRealtime()
            accumulatedDurationMs = 0L
            isRecording = true
            isPaused = false
            true
        } catch (_: Throwable) {
            runCatching { mediaRecorder.release() }
            runCatching { targetFile.delete() }
            recorder = null
            outputFile = null
            isRecording = false
            isPaused = false
            false
        }
    }

    fun pause(): Boolean {
        if (!isRecording || isPaused) return false
        return try {
            recorder?.pause()
            accumulatedDurationMs += (SystemClock.elapsedRealtime() - segmentStartElapsedMs)
                .coerceAtLeast(0L)
            isPaused = true
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun resume(): Boolean {
        if (!isRecording || !isPaused) return false
        return try {
            recorder?.resume()
            segmentStartElapsedMs = SystemClock.elapsedRealtime()
            isPaused = false
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun stop(): RecordedAudioResult? {
        val currentRecorder = recorder ?: return null
        val file = outputFile ?: return null
        val totalDuration = elapsedDurationMs()
        return try {
            currentRecorder.stop()
            if (file.exists() && file.length() > 0L) {
                RecordedAudioResult(filePath = file.absolutePath, durationMs = totalDuration)
            } else {
                runCatching { file.delete() }
                null
            }
        } catch (_: Throwable) {
            runCatching { file.delete() }
            null
        } finally {
            runCatching { currentRecorder.release() }
            resetState()
        }
    }

    fun cancel() {
        val currentRecorder = recorder
        val file = outputFile
        if (currentRecorder != null) {
            if (isRecording) {
                runCatching { currentRecorder.stop() }
            }
            runCatching { currentRecorder.release() }
        }
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
        resetState()
    }

    fun maxAmplitude(): Int {
        if (!isRecording || isPaused) return 0
        return runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
    }

    fun elapsedDurationMs(): Long {
        if (!isRecording) return accumulatedDurationMs
        val currentSegment = if (isPaused) {
            0L
        } else {
            (SystemClock.elapsedRealtime() - segmentStartElapsedMs).coerceAtLeast(0L)
        }
        return (accumulatedDurationMs + currentSegment).coerceAtLeast(0L)
    }

    private fun resetState() {
        recorder = null
        outputFile = null
        segmentStartElapsedMs = 0L
        accumulatedDurationMs = 0L
        isRecording = false
        isPaused = false
    }

    private fun createMediaRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

    private companion object {
        const val AUDIO_DIR_PATH = "media/audio"
        const val AUDIO_BITRATE_BPS = 128_000
        const val AUDIO_SAMPLE_RATE_HZ = 44_100
    }
}
