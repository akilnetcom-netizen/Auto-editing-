package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.SourceVideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class AudioFileInfo(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long
)

object VideoMetadataInspector {

    suspend fun inspectUri(context: Context, uri: Uri): SourceVideoInfo = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "video_clip.mp4"
        var fileSize = 0L

        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            displayName = file.name
            fileSize = file.length()
        } else {
            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                            if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
                        }
                    }
            }
        }

        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var width = 0
        var height = 0
        var thumbnail: Bitmap? = null
        var hasAudio = true

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            val hasAudioMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
            hasAudio = when {
                hasAudioMeta.equals("yes", ignoreCase = true) || hasAudioMeta == "1" -> true
                hasAudioMeta.equals("no", ignoreCase = true) || hasAudioMeta == "0" -> false
                else -> hasAudioTrackViaExtractor(context, uri)
            }

            if (rotation == 90 || rotation == 270) {
                width = rawHeight
                height = rawWidth
            } else {
                width = rawWidth
                height = rawHeight
            }

            thumbnail = retriever.getFrameAtTime(
                (durationMs * 1000L / 4L).coerceAtLeast(0L),
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: retriever.frameAtTime
        } catch (_: Exception) {
            hasAudio = hasAudioTrackViaExtractor(context, uri)
        } finally {
            runCatching { retriever.release() }
        }

        val (hasCornerLogo, suggestedCrop) = detectCornerLogo(thumbnail)

        SourceVideoInfo(
            uri = uri,
            displayName = displayName,
            durationMs = durationMs.coerceAtLeast(1000L),
            width = width.coerceAtLeast(360),
            height = height.coerceAtLeast(360),
            fileSizeBytes = fileSize,
            thumbnail = thumbnail,
            hasAudio = hasAudio,
            hasCornerLogoDetected = hasCornerLogo,
            suggestedCornerCropPercent = suggestedCrop
        )
    }

    /**
     * Inspects outer 15% corner blocks vs inner adjacent strips for high-contrast logo/watermark stamps.
     */
    fun detectCornerLogo(thumbnail: Bitmap?): Pair<Boolean, Float> {
        val bmp = thumbnail ?: return false to 0.14f
        if (bmp.width < 64 || bmp.height < 64) return false to 0.14f

        val w = bmp.width
        val h = bmp.height
        val cw = (w * 0.15f).toInt().coerceAtLeast(8)
        val ch = (h * 0.15f).toInt().coerceAtLeast(8)

        fun regionEdgeAndSat(x0: Int, y0: Int, rw: Int, rh: Int): Float {
            var edgeSum = 0f
            var satSum = 0f
            var brightRatio = 0f
            var samples = 0
            val step = ((rw / 10).coerceAtLeast(1))
            var prevLum = -1f
            var y = y0
            while (y < y0 + rh && y < h) {
                var x = x0
                while (x < x0 + rw && x < w) {
                    val c = bmp.getPixel(x, y)
                    val r = ((c ushr 16) and 0xFF) / 255f
                    val g = ((c ushr 8) and 0xFF) / 255f
                    val b = (c and 0xFF) / 255f
                    val maxC = maxOf(r, g, b)
                    val minC = minOf(r, g, b)
                    val lum = 0.299f * r + 0.587f * g + 0.114f * b
                    if (prevLum >= 0f) {
                        edgeSum += kotlin.math.abs(lum - prevLum)
                    }
                    satSum += (maxC - minC)
                    if (lum > 0.80f) brightRatio += 1f
                    prevLum = lum
                    samples++
                    x += step
                }
                prevLum = -1f
                y += step
            }
            if (samples == 0) return 0f
            return (edgeSum / samples) * 1.8f + (satSum / samples) * 0.45f + (brightRatio / samples) * 0.25f
        }

        val corners = listOf(
            regionEdgeAndSat(0, 0, cw, ch),                     // Top-Left
            regionEdgeAndSat(w - cw, 0, cw, ch),                // Top-Right
            regionEdgeAndSat(0, h - ch, cw, ch),                // Bottom-Left
            regionEdgeAndSat(w - cw, h - ch, cw, ch)            // Bottom-Right
        )
        val innerBaseline = regionEdgeAndSat(cw, ch, (w - 2 * cw).coerceAtLeast(8), (h - 2 * ch).coerceAtLeast(8))
        val maxCorner = corners.maxOrNull() ?: 0f

        // Corner shows strong crisp graphic/logo signature relative to uniform edges or inner region
        val detected = maxCorner > 0.24f || (maxCorner > innerBaseline * 1.28f && maxCorner > 0.17f)
        val suggestedCrop = when {
            maxCorner > 0.38f -> 0.16f
            detected -> 0.14f
            else -> 0.12f
        }
        return detected to suggestedCrop
    }

    private fun hasAudioTrackViaExtractor(context: Context, uri: Uri): Boolean {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    return true
                }
            }
            false
        } catch (_: Throwable) {
            true
        } finally {
            runCatching { extractor.release() }
        }
    }

    suspend fun inspectAudioUri(context: Context, uri: Uri): AudioFileInfo = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "audio_track.mp3"
        if (uri.scheme == "file" && uri.path != null) {
            displayName = File(uri.path!!).name
        } else {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
        }
        val retriever = MediaMetadataRetriever()
        var durationMs = 5000L
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 5000L
        } catch (_: Exception) {
            // fallback 5s
        } finally {
            runCatching { retriever.release() }
        }
        AudioFileInfo(uri = uri, displayName = displayName, durationMs = durationMs.coerceAtLeast(500L))
    }

    suspend fun extractThumbnail(context: Context, filePath: String): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(filePath)
            retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractThumbnailStrip(
        context: Context,
        uri: Uri,
        trimStartMs: Long,
        trimEndMs: Long,
        frameCount: Int = 8
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(context, uri)
            val safeCount = frameCount.coerceIn(2, 16)
            val spanMs = (trimEndMs - trimStartMs).coerceAtLeast(300L)
            val stepMs = spanMs / safeCount
            for (i in 0 until safeCount) {
                val timeUs = (trimStartMs + i * stepMs + stepMs / 2L) * 1000L
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (raw != null) {
                    val targetH = 96
                    val targetW = ((raw.width.toFloat() / raw.height.coerceAtLeast(1)) * targetH)
                        .toInt().coerceIn(54, 140)
                    val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                    if (scaled !== raw) raw.recycle()
                    frames.add(scaled)
                }
            }
        } catch (_: Exception) {
            // Return whatever frames were extracted
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    suspend fun extractWaveformPeaks(
        context: Context,
        uri: Uri,
        barCount: Int = 44
    ): List<Float> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        val samples = mutableListOf<Int>()
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    audioTrack = i
                    break
                }
            }
            if (audioTrack >= 0) {
                extractor.selectTrack(audioTrack)
                var count = 0
                while (count < 400) {
                    val size = extractor.sampleSize
                    if (size <= 0) break
                    samples.add(size.toInt())
                    if (!extractor.advance()) break
                    count++
                }
            }
        } catch (_: Exception) {
            // Fallback below
        } finally {
            runCatching { extractor.release() }
        }

        if (samples.isEmpty()) {
            return@withContext List(barCount) { idx ->
                val v = 0.35f + 0.50f * kotlin.math.abs(kotlin.math.sin(idx * 0.72)).toFloat()
                v.coerceIn(0.2f, 0.95f)
            }
        }
        val maxSample = (samples.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
        val groupSize = (samples.size / barCount.toFloat()).coerceAtLeast(1f)
        List(barCount) { bar ->
            val start = (bar * groupSize).toInt().coerceIn(0, samples.lastIndex)
            val end = ((bar + 1) * groupSize).toInt().coerceIn(start + 1, samples.size)
            val avg = samples.subList(start, end).average().toFloat()
            (0.22f + 0.75f * (avg / maxSample)).coerceIn(0.18f, 1.0f)
        }
    }
}
