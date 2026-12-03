package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaStoreExporter {

    suspend fun saveToGallery(context: Context, sourceFile: File, title: String): String? =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists()) return@withContext null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "$title.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ClipShift")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collection, values) ?: return@withContext null

                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        sourceFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    itemUri.toString()
                } catch (_: Exception) {
                    resolver.delete(itemUri, null, null)
                    null
                }
            } else {
                val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: return@withContext null
                if (!moviesDir.exists()) moviesDir.mkdirs()
                val destFile = File(moviesDir, "$title.mp4")
                sourceFile.copyTo(destFile, overwrite = true)
                Uri.fromFile(destFile).toString()
            }
        }

    fun shareVideo(context: Context, filePath: String, title: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun isYouTubeAppInstalled(context: Context): Boolean =
        isPackageInstalled(context, "com.google.android.youtube")

    fun detectedFacebookPackage(context: Context): String? =
        listOf("com.facebook.katana", "com.facebook.pages.app", "com.facebook.lite")
            .firstOrNull { isPackageInstalled(context, it) }

    fun isPackageInstalled(context: Context, packageName: String): Boolean =
        runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)

    fun shareDirectToYouTube(context: Context, filePath: String, title: String) {
        shareToTargetPackage(
            context = context,
            filePath = filePath,
            title = title,
            preferredPackage = "com.google.android.youtube".takeIf { isPackageInstalled(context, it) }
        )
    }

    fun shareDirectToFacebook(context: Context, filePath: String, title: String) {
        shareToTargetPackage(
            context = context,
            filePath = filePath,
            title = title,
            preferredPackage = detectedFacebookPackage(context)
        )
    }

    private fun shareToTargetPackage(
        context: Context,
        filePath: String,
        title: String,
        preferredPackage: String?
    ) {
        val file = File(filePath)
        if (!file.exists()) return
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!preferredPackage.isNullOrBlank()) {
                setPackage(preferredPackage)
            }
        }
        val resolved = preferredPackage != null &&
            sendIntent.resolveActivity(context.packageManager) != null

        if (resolved) {
            runCatching {
                sendIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(sendIntent)
            }.onFailure {
                val chooser = Intent.createChooser(sendIntent.apply { setPackage(null) }, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        } else {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(fallback, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
