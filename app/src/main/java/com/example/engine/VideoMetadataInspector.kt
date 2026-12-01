package com.example.engine

import android.content.Context
import android.graphics.Bitmap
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

        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var width = 0
        var height = 0
        var thumbnail: Bitmap? = null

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
            // Leave fallback defaults if metadata extraction is partially unavailable
        } finally {
            runCatching { retriever.release() }
        }

        SourceVideoInfo(
            uri = uri,
            displayName = displayName,
            durationMs = durationMs.coerceAtLeast(1000L),
            width = width.coerceAtLeast(360),
            height = height.coerceAtLeast(360),
            fileSizeBytes = fileSize,
            thumbnail = thumbnail
        )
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
}
