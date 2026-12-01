package com.example.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.local.RenderedClipEntity
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.RenderState
import com.example.data.model.SourceVideoInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class VideoRenderEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    private val _renderState = MutableStateFlow<RenderState>(RenderState.Idle)
    val renderState: StateFlow<RenderState> = _renderState.asStateFlow()

    fun startRender(
        source: SourceVideoInfo,
        config: AutoEditConfig,
        onClipSaved: (RenderedClipEntity) -> Unit
    ) {
        cancelRender()
        _renderState.value = RenderState.Preparing

        val exportsDir = File(context.filesDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val title = "ClipShift_$stamp"
        val outputFile = File(exportsDir, "$title.mp4")
        if (outputFile.exists()) outputFile.delete()

        val startClockMs = SystemClock.elapsedRealtime()
        val effects = VideoEffectsBuilder.buildExportEffects(config)
        val mediaItemBuilder = MediaItem.Builder().setUri(source.uri)
        if (source.durationMs > 1000L && (config.trimStartRatio > 0.01f || config.trimEndRatio < 0.99f)) {
            val startMs = (source.durationMs * config.trimStartRatio.coerceIn(0f, 0.95f)).toLong()
            val endMs = (source.durationMs * config.trimEndRatio.coerceIn(0.05f, 1f)).toLong()
                .coerceAtLeast(startMs + 500L)
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
        }
        val mediaItem = mediaItemBuilder.build()
        val editedMediaItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(effects)
            .setRemoveAudio(config.audioMode == AudioTransformMode.MUTE_AUDIO)
            .build()

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(config.renderProfile.videoBitrate)
                    .build()
            )
            .build()

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                stopProgressPolling()
                val elapsedMs = SystemClock.elapsedRealtime() - startClockMs
                val fileSize = if (outputFile.exists()) outputFile.length() else exportResult.fileSizeBytes
                val outWidth = if (exportResult.width > 0) exportResult.width else source.width
                val outHeight = if (exportResult.height > 0) exportResult.height else source.height
                val outDuration = if (exportResult.durationMs > 0) exportResult.durationMs else source.durationMs

                val clip = RenderedClipEntity(
                    title = title,
                    sourceName = source.displayName,
                    outputPath = outputFile.absolutePath,
                    presetName = config.preset.id,
                    durationMs = outDuration,
                    fileSizeBytes = fileSize,
                    renderTimeMs = elapsedMs,
                    width = outWidth,
                    height = outHeight,
                    appliedEditsSummary = config.summaryString(),
                    createdAtMillis = System.currentTimeMillis()
                )
                onClipSaved(clip)
                _renderState.value = RenderState.Completed(clip)
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                stopProgressPolling()
                if (outputFile.exists()) outputFile.delete()
                _renderState.value = RenderState.Error(
                    exportException.localizedMessage ?: "Hardware encoding error (${exportException.errorCodeName})"
                )
            }
        }

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setEncoderFactory(encoderFactory)
            .addListener(listener)
            .build()

        activeTransformer = transformer
        _renderState.value = RenderState.Rendering(progressPercent = 0, elapsedMs = 0L)

        try {
            transformer.start(editedMediaItem, outputFile.absolutePath)
            startProgressPolling(transformer, startClockMs)
        } catch (e: Exception) {
            stopProgressPolling()
            _renderState.value = RenderState.Error(e.localizedMessage ?: "Failed to start Transformer")
        }
    }

    private fun startProgressPolling(transformer: Transformer, startClockMs: Long) {
        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(progressHolder)
                val elapsed = SystemClock.elapsedRealtime() - startClockMs
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    _renderState.value = RenderState.Rendering(
                        progressPercent = progressHolder.progress.coerceIn(0, 99),
                        elapsedMs = elapsed
                    )
                } else if (state == Transformer.PROGRESS_STATE_WAITING_FOR_AVAILABILITY) {
                    val currentPct = (_renderState.value as? RenderState.Rendering)?.progressPercent ?: 0
                    _renderState.value = RenderState.Rendering(
                        progressPercent = currentPct,
                        elapsedMs = elapsed
                    )
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 200L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 200L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    fun cancelRender() {
        stopProgressPolling()
        runCatching { activeTransformer?.cancel() }
        activeTransformer = null
        if (_renderState.value is RenderState.Rendering || _renderState.value is RenderState.Preparing) {
            _renderState.value = RenderState.Idle
        }
    }

    fun resetState() {
        _renderState.value = RenderState.Idle
    }
}
