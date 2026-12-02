package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.OverlaySettings
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.StaticOverlaySettings
import com.example.data.model.BuiltInStickerType
import com.example.data.model.OverlayMotionPreset
import com.example.data.model.StickerOverlayItem
import java.io.File
import java.io.FileInputStream
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

data class AnimatedGifFrames(
    val frames: List<Bitmap>,
    val durationMs: Int
)

@OptIn(UnstableApi::class)
object StickerBitmapHelper {

    private val uriBitmapCache = object : LruCache<String, Bitmap>(20) {}
    private val gifFramesCache = object : LruCache<String, AnimatedGifFrames>(8) {}
    private val badgeBitmapCache = object : LruCache<BuiltInStickerType, Bitmap>(12) {}

    fun resolveBitmap(context: Context, item: StickerOverlayItem): Bitmap? {
        item.localFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                if (isGifFile(file)) {
                    return loadAnimatedGifFrames(file)?.frames?.firstOrNull()
                }
                return loadDownsampledFile(file)
            }
        }
        item.imageUri?.let { uri ->
            return loadDownsampledPng(context, uri)
        }
        item.builtInType?.let { type ->
            return getOrCreateBadgeBitmap(type)
        }
        return null
    }

    fun buildTimedBitmapOverlay(context: Context, item: StickerOverlayItem): BitmapOverlay? {
        val localFile = item.localFilePath?.let { File(it) }?.takeIf { it.exists() }
        val animatedGif = if (localFile != null && isGifFile(localFile)) {
            loadAnimatedGifFrames(localFile)
        } else {
            null
        }
        val staticBitmap = if (animatedGif != null && animatedGif.frames.isNotEmpty()) {
            animatedGif.frames.first()
        } else {
            resolveBitmap(context, item) ?: return null
        }

        return object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                val gif = animatedGif ?: return staticBitmap
                if (gif.frames.isEmpty()) return staticBitmap
                val timeMs = (presentationTimeUs / 1000L - item.startMs).coerceAtLeast(0L)
                val loopDur = gif.durationMs.coerceAtLeast(300)
                val posInLoop = (timeMs % loopDur).toFloat() / loopDur.toFloat()
                val idx = (posInLoop * gif.frames.size).toInt().coerceIn(0, gif.frames.lastIndex)
                return gif.frames[idx]
            }

            override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
                val timeMs = presentationTimeUs / 1000L
                if (timeMs < item.startMs || timeMs > item.endMs) {
                    return StaticOverlaySettings.Builder()
                        .setAlphaScale(0f)
                        .build()
                }

                val elapsedMs = (timeMs - item.startMs).coerceAtLeast(0L)
                val elapsedSec = elapsedMs / 1000f
                val baseScale = item.scale.coerceIn(0.10f, 1.0f)
                val baseAnchorX = item.anchorX.coerceIn(-0.92f, 0.92f)
                val baseAnchorY = item.anchorY.coerceIn(-0.92f, 0.92f)
                val baseAlpha = item.opacity.coerceIn(0.1f, 1f)

                var finalScale = baseScale
                var finalX = baseAnchorX
                var finalY = baseAnchorY
                var finalAlpha = baseAlpha

                when (item.motionPreset) {
                    OverlayMotionPreset.NONE -> Unit
                    OverlayMotionPreset.PULSE_HEARTBEAT -> {
                        val pulse = 1.0f + 0.14f * sin(elapsedSec * 2.0f * PI.toFloat() * 1.15f)
                        finalScale = (baseScale * pulse).coerceIn(0.08f, 1.15f)
                    }
                    OverlayMotionPreset.FLOAT_DRIFT -> {
                        finalX = (baseAnchorX + 0.05f * sin(elapsedSec * 1.6f)).coerceIn(-0.94f, 0.94f)
                        finalY = (baseAnchorY + 0.045f * sin(elapsedSec * 2.2f + 1.1f)).coerceIn(-0.94f, 0.94f)
                    }
                    OverlayMotionPreset.SLIDE_IN -> {
                        val p = (elapsedMs / 520f).coerceIn(0f, 1f)
                        val ease = 1f - (1f - p) * (1f - p)
                        val fromDir = if (baseAnchorX >= 0f) 0.45f else -0.45f
                        finalX = (baseAnchorX + (1f - ease) * fromDir).coerceIn(-1.2f, 1.2f)
                        finalAlpha = (baseAlpha * p).coerceIn(0f, 1f)
                    }
                    OverlayMotionPreset.POP_BOUNCE -> {
                        val p = (elapsedMs / 460f).coerceIn(0f, 1f)
                        val bounce = if (p < 0.65f) {
                            val t = p / 0.65f
                            0.35f + 0.80f * t
                        } else {
                            val t = (p - 0.65f) / 0.35f
                            1.15f - 0.15f * t
                        }
                        finalScale = (baseScale * bounce).coerceIn(0.08f, 1.25f)
                        finalAlpha = (baseAlpha * (p * 1.6f).coerceIn(0f, 1f))
                    }
                }

                return StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(finalX, finalY)
                    .setOverlayFrameAnchor(0f, 0f)
                    .setScale(finalScale, finalScale)
                    .setAlphaScale(finalAlpha)
                    .build()
            }
        }
    }

    private fun isGifFile(file: File): Boolean {
        if (file.extension.equals("gif", ignoreCase = true)) return true
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(3)
                fis.read(header) == 3 && String(header, Charsets.US_ASCII) == "GIF"
            }
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun loadAnimatedGifFrames(file: File): AnimatedGifFrames? {
        val key = "${file.absolutePath}_${file.length()}"
        gifFramesCache.get(key)?.let { cached ->
            if (cached.frames.isNotEmpty() && !cached.frames.first().isRecycled) {
                return cached
            }
        }

        return runCatching {
            val movie = FileInputStream(file).use { Movie.decodeStream(it) } ?: return null
            val rawW = movie.width().coerceAtLeast(1)
            val rawH = movie.height().coerceAtLeast(1)
            val targetMax = 320f
            val downScale = (targetMax / max(rawW, rawH)).coerceAtMost(1f)
            val outW = (rawW * downScale).toInt().coerceAtLeast(16)
            val outH = (rawH * downScale).toInt().coerceAtLeast(16)
            val durMs = movie.duration().takeIf { it > 0 } ?: 1000
            val frameCount = (durMs / 55).coerceIn(8, 22)

            val frames = ArrayList<Bitmap>(frameCount)
            for (i in 0 until frameCount) {
                val frameTime = ((i.toFloat() / frameCount) * durMs).toInt()
                movie.setTime(frameTime)
                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.save()
                canvas.scale(outW.toFloat() / rawW.toFloat(), outH.toFloat() / rawH.toFloat())
                movie.draw(canvas, 0f, 0f)
                canvas.restore()
                frames.add(bmp)
            }
            val result = AnimatedGifFrames(frames = frames, durationMs = durMs)
            gifFramesCache.put(key, result)
            result
        }.getOrNull()
    }

    private fun loadDownsampledFile(file: File): Bitmap? {
        val key = "${file.absolutePath}_${file.length()}"
        uriBitmapCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 512) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
            uriBitmapCache.put(key, decoded)
            decoded
        }.getOrNull()
    }

    private fun loadDownsampledPng(context: Context, uri: Uri): Bitmap? {
        val key = uri.toString()
        uriBitmapCache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 512) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null
            uriBitmapCache.put(key, decoded)
            decoded
        }.getOrNull()
    }

    fun getOrCreateBadgeBitmap(type: BuiltInStickerType): Bitmap {
        badgeBitmapCache.get(type)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val width = 380
        val height = 112
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = type.badgeColorInt
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 0f, 2f, Color.argb(140, 0, 0, 0))
        }

        val rect = RectF(8f, 8f, width - 8f, height - 8f)
        canvas.drawRoundRect(rect, 34f, 34f, bgPaint)
        canvas.drawRoundRect(rect, 34f, 34f, borderPaint)

        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(type.label, rect.centerX(), baseline, textPaint)

        badgeBitmapCache.put(type, bmp)
        return bmp
    }
}
