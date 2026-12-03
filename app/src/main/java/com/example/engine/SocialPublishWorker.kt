package com.example.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.model.AutoPublishSettings
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialUploadJobStatus
import com.example.data.model.SocialUploadStatusBus
import com.example.data.model.UploadJobState
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Non-blocking WorkManager worker that uploads the rendered MP4 straight to connected
 * YouTube Channel & Facebook Page in the background with zero UI loading spinner.
 */
class SocialPublishWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val filePath = inputData.getString(KEY_FILE_PATH) ?: return Result.failure()
        val rawTitle = inputData.getString(KEY_TITLE) ?: "ClipShift Video"
        val description = inputData.getString(KEY_DESCRIPTION) ?: ""
        val publishYt = inputData.getBoolean(KEY_PUBLISH_YT, false)
        val publishFb = inputData.getBoolean(KEY_PUBLISH_FB, false)
        val ytPrivacy = inputData.getString(KEY_YT_PRIVACY) ?: "public"
        val fbPageId = inputData.getString(KEY_FB_PAGE_ID) ?: ""
        val deleteAfter = inputData.getBoolean(KEY_DELETE_AFTER, false)

        val videoFile = File(filePath)
        if (!videoFile.exists() || videoFile.length() <= 0L) {
            return Result.failure()
        }

        ensureNotificationChannel()
        var allSucceeded = true

        if (publishYt) {
            val ytJobId = "yt_${videoFile.name}_${System.currentTimeMillis()}"
            SocialUploadStatusBus.upsertJob(
                SocialUploadJobStatus(
                    jobId = ytJobId,
                    platform = SocialPlatform.YOUTUBE,
                    clipTitle = rawTitle,
                    progressPercent = 2,
                    state = UploadJobState.UPLOADING
                )
            )
            val ytRes = SocialVideoUploader.uploadToYouTube(
                context = applicationContext,
                videoFile = videoFile,
                title = rawTitle,
                description = description,
                privacyStatus = ytPrivacy,
                onProgress = { pct ->
                    SocialUploadStatusBus.upsertJob(
                        SocialUploadJobStatus(
                            jobId = ytJobId,
                            platform = SocialPlatform.YOUTUBE,
                            clipTitle = rawTitle,
                            progressPercent = pct,
                            state = UploadJobState.UPLOADING
                        )
                    )
                }
            )
            ytRes.onSuccess { url ->
                SocialUploadStatusBus.upsertJob(
                    SocialUploadJobStatus(
                        jobId = ytJobId,
                        platform = SocialPlatform.YOUTUBE,
                        clipTitle = rawTitle,
                        progressPercent = 100,
                        state = UploadJobState.PUBLISHED,
                        publishedUrl = url
                    )
                )
                postNotification(
                    id = NOTIF_BASE_ID + 1,
                    title = applicationContext.getString(R.string.notif_upload_done),
                    body = "YouTube: $rawTitle"
                )
            }.onFailure { err ->
                allSucceeded = false
                SocialUploadStatusBus.upsertJob(
                    SocialUploadJobStatus(
                        jobId = ytJobId,
                        platform = SocialPlatform.YOUTUBE,
                        clipTitle = rawTitle,
                        state = UploadJobState.FAILED,
                        errorMessage = err.localizedMessage ?: "YouTube upload failed"
                    )
                )
            }
        }

        if (publishFb && fbPageId.isNotBlank()) {
            val fbJobId = "fb_${videoFile.name}_${System.currentTimeMillis()}"
            SocialUploadStatusBus.upsertJob(
                SocialUploadJobStatus(
                    jobId = fbJobId,
                    platform = SocialPlatform.FACEBOOK,
                    clipTitle = rawTitle,
                    progressPercent = 2,
                    state = UploadJobState.UPLOADING
                )
            )
            val fbRes = SocialVideoUploader.uploadToFacebookPage(
                context = applicationContext,
                videoFile = videoFile,
                pageId = fbPageId,
                title = rawTitle,
                description = description,
                onProgress = { pct ->
                    SocialUploadStatusBus.upsertJob(
                        SocialUploadJobStatus(
                            jobId = fbJobId,
                            platform = SocialPlatform.FACEBOOK,
                            clipTitle = rawTitle,
                            progressPercent = pct,
                            state = UploadJobState.UPLOADING
                        )
                    )
                }
            )
            fbRes.onSuccess { url ->
                SocialUploadStatusBus.upsertJob(
                    SocialUploadJobStatus(
                        jobId = fbJobId,
                        platform = SocialPlatform.FACEBOOK,
                        clipTitle = rawTitle,
                        progressPercent = 100,
                        state = UploadJobState.PUBLISHED,
                        publishedUrl = url
                    )
                )
                postNotification(
                    id = NOTIF_BASE_ID + 2,
                    title = applicationContext.getString(R.string.notif_upload_done),
                    body = "Facebook Page: $rawTitle"
                )
            }.onFailure { err ->
                allSucceeded = false
                SocialUploadStatusBus.upsertJob(
                    SocialUploadJobStatus(
                        jobId = fbJobId,
                        platform = SocialPlatform.FACEBOOK,
                        clipTitle = rawTitle,
                        state = UploadJobState.FAILED,
                        errorMessage = err.localizedMessage ?: "Facebook upload failed"
                    )
                )
            }
        }

        if (deleteAfter && allSucceeded) {
            runCatching { videoFile.delete() }
        }

        return if (allSucceeded) Result.success() else Result.retry()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.notif_channel_upload),
                NotificationManager.IMPORTANCE_LOW
            )
            mgr.createNotificationChannel(ch)
        }
    }

    private fun postNotification(id: Int, title: String, body: String) {
        val mgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            applicationContext,
            id,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { mgr.notify(id, notif) }
    }

    companion object {
        private const val CHANNEL_ID = "clipshift_upload_channel"
        private const val NOTIF_BASE_ID = 4300

        private const val KEY_FILE_PATH = "file_path"
        private const val KEY_TITLE = "title"
        private const val KEY_DESCRIPTION = "description"
        private const val KEY_PUBLISH_YT = "publish_yt"
        private const val KEY_PUBLISH_FB = "publish_fb"
        private const val KEY_YT_PRIVACY = "yt_privacy"
        private const val KEY_FB_PAGE_ID = "fb_page_id"
        private const val KEY_DELETE_AFTER = "delete_after"

        fun enqueue(
            context: Context,
            outputPath: String,
            clipTitle: String,
            editsSummary: String,
            settings: AutoPublishSettings,
            forceYouTube: Boolean = settings.autoPublishYouTube && settings.youTubeConnected,
            forceFacebook: Boolean = settings.autoPublishFacebook && settings.facebookConnected,
            deleteTempFileAfterSuccess: Boolean = settings.skipGallerySave && settings.deleteTempAfterPublish
        ) {
            val doYt = forceYouTube && settings.youTubeConnected
            val doFb = forceFacebook && settings.facebookConnected && !settings.facebookPageId.isNullOrBlank()
            if (!doYt && !doFb) return

            val prefix = settings.titlePrefix.trim()
            val fullTitle = if (prefix.isNotBlank()) "$prefix - $clipTitle" else clipTitle

            // Immediately push QUEUED chips to non-blocking UI bus
            if (doYt) {
                SocialUploadStatusBus.upsertJob(
                    SocialUploadJobStatus(
                        jobId = "queued_yt_${UUID.randomUUID()}",
                        platform = SocialPlatform.YOUTUBE,
                        clipTitle = fullTitle,
                        state = UploadJobState.QUEUED
                    )
                )
            }
            if (doFb) {
                SocialUploadStatusBus.upsertJob(
                    SocialUploadJobStatus(
                        jobId = "queued_fb_${UUID.randomUUID()}",
                        platform = SocialPlatform.FACEBOOK,
                        clipTitle = fullTitle,
                        state = UploadJobState.QUEUED
                    )
                )
            }

            val input = Data.Builder()
                .putString(KEY_FILE_PATH, outputPath)
                .putString(KEY_TITLE, fullTitle)
                .putString(KEY_DESCRIPTION, editsSummary)
                .putBoolean(KEY_PUBLISH_YT, doYt)
                .putBoolean(KEY_PUBLISH_FB, doFb)
                .putString(KEY_YT_PRIVACY, settings.youTubePrivacy.apiValue)
                .putString(KEY_FB_PAGE_ID, settings.facebookPageId ?: "")
                .putBoolean(KEY_DELETE_AFTER, deleteTempFileAfterSuccess)
                .build()

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<SocialPublishWorker>()
                .setInputData(input)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueue(request)
        }
    }
}
