package com.example.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesRepository
import com.example.data.local.ClipShiftDatabase
import com.example.data.local.RenderedClipEntity
import com.example.data.model.ProjectState
import com.example.data.model.RenderState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class VideoRenderService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelActiveRender()
            return START_NOT_STICKY
        }

        val project = RenderProgressBus.pendingProject
        if (project == null || project.videoClips.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        val initialNotif = buildProgressNotification(
            percent = 0,
            indeterminate = true,
            statusText = getString(R.string.notif_render_preparing)
        )
        if (!startForegroundSafely(initialNotif)) {
            return START_NOT_STICKY
        }
        startTransformation(project)
        return START_NOT_STICKY
    }

    private fun startForegroundSafely(notification: Notification): Boolean {
        val fgsType = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            else -> 0
        }
        return try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            true
        } catch (t: Throwable) {
            RenderProgressBus.updateState(
                RenderState.Error(t.localizedMessage ?: "Unable to start render service")
            )
            stopSelf()
            false
        }
    }

    private fun startTransformation(project: ProjectState) {
        RenderProgressBus.updateState(RenderState.Preparing)

        val exportsDir = File(filesDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val title = "ClipShift_$stamp"
        val outputFile = File(exportsDir, "$title.mp4")
        if (outputFile.exists()) outputFile.delete()

        try {
            val startClockMs = SystemClock.elapsedRealtime()
            val composition = CompositionBuilder.buildComposition(this, project, forExport = true)
            val primaryClip = project.videoClips.first()

            val encoderFactory = DefaultEncoderFactory.Builder(this)
                .setEnableFallback(true)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(project.editConfig.renderProfile.videoBitrate)
                        .build()
                )
                .build()

            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    val elapsedMs = SystemClock.elapsedRealtime() - startClockMs
                    val fileSize = if (outputFile.exists()) outputFile.length() else exportResult.fileSizeBytes
                    val outWidth = if (exportResult.width > 0) exportResult.width else primaryClip.width
                    val outHeight = if (exportResult.height > 0) exportResult.height else primaryClip.height
                    val outDuration = if (exportResult.durationMs > 0) exportResult.durationMs else project.totalVideoDurationMs

                    val clip = RenderedClipEntity(
                        title = title,
                        sourceName = primaryClip.displayName,
                        outputPath = outputFile.absolutePath,
                        presetName = project.editConfig.preset.id,
                        durationMs = outDuration,
                        fileSizeBytes = fileSize,
                        renderTimeMs = elapsedMs,
                        width = outWidth,
                        height = outHeight,
                        appliedEditsSummary = project.buildSummary(),
                        createdAtMillis = System.currentTimeMillis()
                    )

                    serviceScope.launch {
                        val publishSettings = runCatching {
                            PreferencesRepository(applicationContext).autoPublishFlow.first()
                        }.getOrNull()

                        val dao = ClipShiftDatabase.getInstance(applicationContext).renderedClipDao()
                        val insertedId = dao.insert(clip)

                        val skipSave = publishSettings?.shouldSkipGallerySave == true
                        val galleryUri = if (!skipSave) {
                            MediaStoreExporter.saveToGallery(
                                applicationContext,
                                outputFile,
                                title
                            )
                        } else {
                            null
                        }
                        if (galleryUri != null) {
                            dao.updateGalleryUri(insertedId, galleryUri)
                        }
                        val finalClip = clip.copy(id = insertedId, galleryUri = galleryUri)
                        RenderProgressBus.updateState(RenderState.Completed(finalClip))
                        postFinishedNotification(getString(R.string.notif_render_done), "$title.mp4")

                        if (publishSettings != null && publishSettings.hasAnyAutoPublishTarget) {
                            SocialPublishWorker.enqueue(
                                context = applicationContext,
                                outputPath = outputFile.absolutePath,
                                clipTitle = title,
                                editsSummary = finalClip.appliedEditsSummary,
                                settings = publishSettings
                            )
                        }
                        stopForegroundAndSelf()
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopProgressPolling()
                    runCatching { if (outputFile.exists()) outputFile.delete() }
                    val msg = exportException.localizedMessage
                        ?: "Export error (${exportException.errorCodeName})"
                    RenderProgressBus.updateState(RenderState.Error(msg))
                    postFinishedNotification(getString(R.string.notif_render_failed), msg)
                    stopForegroundAndSelf()
                }
            }

            val transformer = Transformer.Builder(this)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setEncoderFactory(encoderFactory)
                .addListener(listener)
                .build()

            activeTransformer = transformer
            RenderProgressBus.updateState(RenderState.Rendering(0, 0L))

            transformer.start(composition, outputFile.absolutePath)
            startProgressPolling(transformer, startClockMs)
        } catch (t: Throwable) {
            stopProgressPolling()
            runCatching { if (outputFile.exists()) outputFile.delete() }
            val msg = t.localizedMessage ?: "Failed to start export"
            RenderProgressBus.updateState(RenderState.Error(msg))
            postFinishedNotification(getString(R.string.notif_render_failed), msg)
            stopForegroundAndSelf()
        }
    }

    private fun startProgressPolling(transformer: Transformer, startClockMs: Long) {
        val progressHolder = ProgressHolder()
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val runnable = object : Runnable {
            override fun run() {
                val state = runCatching { transformer.getProgress(progressHolder) }
                    .getOrDefault(Transformer.PROGRESS_STATE_NOT_STARTED)
                val elapsed = SystemClock.elapsedRealtime() - startClockMs
                val currentPct = if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    progressHolder.progress.coerceIn(0, 99)
                } else {
                    (RenderProgressBus.renderState.value as? RenderState.Rendering)?.progressPercent ?: 0
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    RenderProgressBus.updateState(RenderState.Rendering(currentPct, elapsed))
                    runCatching {
                        notifManager.notify(
                            NOTIFICATION_ID,
                            buildProgressNotification(
                                percent = currentPct,
                                indeterminate = state == Transformer.PROGRESS_STATE_WAITING_FOR_AVAILABILITY,
                                statusText = "$currentPct%"
                            )
                        )
                    }
                    mainHandler.postDelayed(this, 300L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 300L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun cancelActiveRender() {
        stopProgressPolling()
        runCatching { activeTransformer?.cancel() }
        activeTransformer = null
        RenderProgressBus.reset()
        stopForegroundAndSelf()
    }

    private fun stopForegroundAndSelf() {
        mainHandler.post {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        cancelActiveRender()
        super.onTimeout(startId, fgsType)
    }

    override fun onDestroy() {
        stopProgressPolling()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_render),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildProgressNotification(
        percent: Int,
        indeterminate: Boolean,
        statusText: String
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, VideoRenderService::class.java).apply {
                action = ACTION_CANCEL
            },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(getString(R.string.notif_render_title))
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, percent, indeterminate)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notif_action_cancel), cancelIntent)
            .build()
    }

    private fun postFinishedNotification(title: String, body: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID + 1, notif) }
    }

    companion object {
        private const val CHANNEL_ID = "clipshift_render_channel"
        private const val NOTIFICATION_ID = 4101
        const val ACTION_START = "com.example.action.START_RENDER"
        const val ACTION_CANCEL = "com.example.action.CANCEL_RENDER"

        fun start(context: Context, project: ProjectState) {
            RenderProgressBus.pendingProject = project
            RenderProgressBus.updateState(RenderState.Preparing)
            val intent = Intent(context, VideoRenderService::class.java).apply {
                action = ACTION_START
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (t: Throwable) {
                RenderProgressBus.updateState(
                    RenderState.Error(t.localizedMessage ?: "Unable to start render service")
                )
            }
        }

        fun cancel(context: Context) {
            val intent = Intent(context, VideoRenderService::class.java).apply {
                action = ACTION_CANCEL
            }
            runCatching { context.startService(intent) }
        }
    }
}
