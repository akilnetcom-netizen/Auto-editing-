package com.example.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import kotlin.math.min

object SocialVideoUploader {

    private val uploadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private const val CHUNK_SIZE = 2 * 1024 * 1024 // 2 MB streaming chunks
    private const val YT_RESUMABLE_INIT =
        "https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status"

    /**
     * Streams MP4 video directly to user's connected YouTube channel via Resumable Upload API.
     */
    suspend fun uploadToYouTube(
        context: Context,
        videoFile: File,
        title: String,
        description: String,
        privacyStatus: String,
        onProgress: (Int) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!videoFile.exists() || videoFile.length() <= 0L) {
                throw IllegalStateException("Rendered video file not found")
            }
            val accessToken = SocialAuthManager.getValidYouTubeAccessToken(context)
                ?: throw IllegalStateException("YouTube account not connected")

            val fileLength = videoFile.length()
            val snippet = JSONObject().apply {
                put("title", title.take(96))
                put("description", description.take(1500))
                put("categoryId", "22")
            }
            val status = JSONObject().apply {
                put("privacyStatus", privacyStatus)
                put("selfDeclaredMadeForKids", false)
            }
            val metaJson = JSONObject().apply {
                put("snippet", snippet)
                put("status", status)
            }.toString()

            val initReq = Request.Builder()
                .url(YT_RESUMABLE_INIT)
                .header("Authorization", "Bearer $accessToken")
                .header("X-Upload-Content-Length", fileLength.toString())
                .header("X-Upload-Content-Type", "video/mp4")
                .post(metaJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .build()

            val sessionUrl = uploadClient.newCall(initReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("YouTube init failed (${resp.code})")
                }
                resp.header("Location")
                    ?: throw IllegalStateException("Missing YouTube upload session URL")
            }

            onProgress(5)
            var offset = 0L
            var videoId = ""
            val buffer = ByteArray(CHUNK_SIZE)

            RandomAccessFile(videoFile, "r").use { raf ->
                while (offset < fileLength) {
                    val toRead = min(CHUNK_SIZE.toLong(), fileLength - offset).toInt()
                    raf.seek(offset)
                    raf.readFully(buffer, 0, toRead)
                    val endByte = offset + toRead - 1L
                    val body = buffer.toRequestBody("video/mp4".toMediaType(), 0, toRead)

                    val putReq = Request.Builder()
                        .url(sessionUrl)
                        .header("Authorization", "Bearer $accessToken")
                        .header("Content-Range", "bytes $offset-$endByte/$fileLength")
                        .put(body)
                        .build()

                    uploadClient.newCall(putReq).execute().use { resp ->
                        if (resp.code == 308) {
                            // Chunk accepted, continue to next range
                            offset += toRead
                            val pct = ((offset * 95L) / fileLength).toInt().coerceIn(5, 95)
                            onProgress(pct)
                        } else if (resp.isSuccessful) {
                            val json = JSONObject(resp.body?.string() ?: "{}")
                            videoId = json.optString("id")
                            offset = fileLength
                            onProgress(100)
                        } else {
                            throw IllegalStateException("YouTube upload error HTTP ${resp.code}")
                        }
                    }
                }
            }

            if (videoId.isNotBlank()) "https://youtube.com/watch?v=$videoId" else "https://studio.youtube.com"
        }
    }

    /**
     * Streams MP4 video directly to user's connected Facebook Page via Graph Video Resumable API.
     */
    suspend fun uploadToFacebookPage(
        context: Context,
        videoFile: File,
        pageId: String,
        title: String,
        description: String,
        onProgress: (Int) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!videoFile.exists() || videoFile.length() <= 0L) {
                throw IllegalStateException("Rendered video file not found")
            }
            val pageToken = SecureTokenStore.getFacebookPageToken(context)
                ?: throw IllegalStateException("Facebook Page not connected")
            if (pageId.isBlank()) {
                throw IllegalStateException("Missing Facebook Page ID")
            }

            val graphVideoUrl = "https://graph-video.facebook.com/v21.0/$pageId/videos"
            val fileLength = videoFile.length()

            // Phase 1: Start resumable upload session
            val startBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("access_token", pageToken)
                .addFormDataPart("upload_phase", "start")
                .addFormDataPart("file_size", fileLength.toString())
                .build()

            val startJson = uploadClient.newCall(
                Request.Builder().url(graphVideoUrl).post(startBody).build()
            ).execute().use { resp ->
                val str = resp.body?.string() ?: ""
                if (!resp.isSuccessful) throw IllegalStateException("FB start failed (${resp.code})")
                JSONObject(str)
            }

            val sessionId = startJson.optString("upload_session_id")
            var startOffset = startJson.optString("start_offset").toLongOrNull() ?: 0L
            var endOffset = startJson.optString("end_offset").toLongOrNull()
                ?: min(CHUNK_SIZE.toLong(), fileLength)
            val videoId = startJson.optString("video_id")
            if (sessionId.isBlank()) {
                throw IllegalStateException("Missing Facebook upload session")
            }

            onProgress(5)

            // Phase 2: Stream chunks using start_offset / end_offset from Graph API
            RandomAccessFile(videoFile, "r").use { raf ->
                while (startOffset < fileLength) {
                    val chunkSize = (endOffset - startOffset).coerceIn(1L, CHUNK_SIZE.toLong()).toInt()
                    val chunkBytes = ByteArray(chunkSize)
                    raf.seek(startOffset)
                    raf.readFully(chunkBytes)

                    val transferBody = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("access_token", pageToken)
                        .addFormDataPart("upload_phase", "transfer")
                        .addFormDataPart("upload_session_id", sessionId)
                        .addFormDataPart("start_offset", startOffset.toString())
                        .addFormDataPart(
                            "video_file_chunk",
                            videoFile.name,
                            chunkBytes.toRequestBody("video/mp4".toMediaType())
                        )
                        .build()

                    val transferJson = uploadClient.newCall(
                        Request.Builder().url(graphVideoUrl).post(transferBody).build()
                    ).execute().use { resp ->
                        val str = resp.body?.string() ?: ""
                        if (!resp.isSuccessful) throw IllegalStateException("FB chunk failed (${resp.code})")
                        JSONObject(str)
                    }

                    val nextStart = transferJson.optString("start_offset").toLongOrNull() ?: (startOffset + chunkSize)
                    val nextEnd = transferJson.optString("end_offset").toLongOrNull()
                        ?: min(nextStart + CHUNK_SIZE.toLong(), fileLength)
                    startOffset = nextStart
                    endOffset = nextEnd

                    val pct = ((startOffset * 92L) / fileLength).toInt().coerceIn(5, 92)
                    onProgress(pct)
                }
            }

            // Phase 3: Finish & publish on Facebook Page
            val finishBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("access_token", pageToken)
                .addFormDataPart("upload_phase", "finish")
                .addFormDataPart("upload_session_id", sessionId)
                .addFormDataPart("title", title.take(120))
                .addFormDataPart("description", description.take(1500))
                .build()

            uploadClient.newCall(Request.Builder().url(graphVideoUrl).post(finishBody).build()).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("FB finish failed (${resp.code})")
            }

            onProgress(100)
            if (videoId.isNotBlank()) "https://www.facebook.com/$pageId/videos/$videoId"
            else "https://www.facebook.com/$pageId"
        }
    }
}
