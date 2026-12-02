package com.example.engine

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VoiceRecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitudeRatio: Float = 0f
)

class VoiceRecorderManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startClockMs = 0L
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(VoiceRecordingState())
    val state: StateFlow<VoiceRecordingState> = _state.asStateFlow()

    fun startRecording(scope: CoroutineScope): Boolean {
        stopAndRelease()
        val dir = File(context.filesDir, "voiceovers").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "Voice_$stamp.m4a")
        outputFile = file

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        return try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            startClockMs = SystemClock.elapsedRealtime()
            _state.value = VoiceRecordingState(isRecording = true, elapsedMs = 0L, amplitudeRatio = 0f)
            tickerJob = scope.launch(Dispatchers.Main) {
                while (isActive) {
                    val amp = runCatching { (mediaRecorder.maxAmplitude / 32767f).coerceIn(0f, 1f) }.getOrDefault(0f)
                    _state.value = VoiceRecordingState(
                        isRecording = true,
                        elapsedMs = SystemClock.elapsedRealtime() - startClockMs,
                        amplitudeRatio = amp
                    )
                    delay(80L)
                }
            }
            true
        } catch (_: Throwable) {
            runCatching { mediaRecorder.release() }
            recorder = null
            outputFile = null
            _state.value = VoiceRecordingState()
            false
        }
    }

    fun stopRecording(): Pair<File, Long>? {
        val elapsed = (SystemClock.elapsedRealtime() - startClockMs).coerceAtLeast(300L)
        val file = outputFile
        stopAndRelease()
        return if (file != null && file.exists() && file.length() > 0L) {
            file to elapsed
        } else {
            null
        }
    }

    fun cancelRecording() {
        val file = outputFile
        stopAndRelease()
        runCatching { file?.delete() }
    }

    private fun stopAndRelease() {
        tickerJob?.cancel()
        tickerJob = null
        recorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        recorder = null
        _state.value = VoiceRecordingState()
    }
}
