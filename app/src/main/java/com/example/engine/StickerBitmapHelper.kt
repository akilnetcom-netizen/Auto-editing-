package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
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
import com.example.data.model.StickerOverlayItem
import kotlin.math.max

@OptIn(UnstableApi::class)
object StickerBitmapHelper {

    private val uriBitmapCache = object : LruCache<String, Bitmap>(16) {}
    private val badgeBitmapCache = object : LruCache<BuiltInStickerType, Bitmap>(12) {}

    fun resolveBitmap(context: Context, item: StickerOverlayItem): Bitmap? {
        item.imageUri?.let { uri ->
            return loadDownsampledPng(context, uri)
        }
        item.builtInType?.let { type ->
            return getOrCreateBadgeBitmap(type)
        }
        return null
    }

    fun buildTimedBitmapOverlay(context: Context, item: StickerOverlayItem): BitmapOverlay? {
        val bitmap = resolveBitmap(context, item) ?: return null
        return object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap = bitmap

            override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
                val timeMs = presentationTimeUs / 1000L
                if (timeMs < item.startMs || timeMs > item.endMs) {
                    return StaticOverlaySettings.Builder()
                        .setAlphaScale(0f)
                        .build()
                }
                val s = item.scale.coerceIn(0.12f, 1.0f)
                return StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(item.anchorX.coerceIn(-0.92f, 0.92f), item.anchorY.coerceIn(-0.92f, 0.92f))
                    .setOverlayFrameAnchor(0f, 0f)
                    .setScale(s, s)
                    .setAlphaScale(item.opacity.coerceIn(0.1f, 1f))
                    .build()
            }
        }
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
            textSize = 44f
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
