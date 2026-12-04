package com.example.engine

import android.content.Context
import android.graphics.Color
import android.graphics.Matrix
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.OverlaySettings
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Effects
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoBgRemoveMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.ColorGradePreset
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.VisualStylePreset
import com.example.data.model.WatermarkBlurConfig
import kotlin.math.abs
import kotlin.math.sin

@OptIn(UnstableApi::class)
object VideoEffectsBuilder {

    fun buildGlobalVideoEffects(
        config: AutoEditConfig,
        watermarkBlur: WatermarkBlurConfig = WatermarkBlurConfig(),
        overlayVideo: OverlayVideoConfig? = null,
        textOverlays: List<TextOverlayItem> = emptyList(),
        stickerOverlays: List<StickerOverlayItem> = emptyList(),
        keyframeMotion: KeyframeMotionConfig = KeyframeMotionConfig(),
        totalDurationMs: Long = 0L,
        context: Context? = null,
        includeResolutionCap: Boolean = false,
        sourceShortSide: Int = Int.MAX_VALUE,
        forPreview: Boolean = false
    ): List<Effect> {
        val videoEffects = mutableListOf<Effect>()

        // Aspect Ratio Reframe
        config.aspectRatio.ratio?.let { ratio ->
            videoEffects.add(
                Presentation.createForAspectRatio(
                    ratio,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
            )
        }

        if (includeResolutionCap &&
            (sourceShortSide > config.renderProfile.targetShortSide + 16 ||
                config.aspectRatio != AspectRatioOption.ORIGINAL)
        ) {
            videoEffects.add(Presentation.createForShortSide(config.renderProfile.targetShortSide))
        }

        // Auto Corner-Logo Crop + User Zoom + Horizontal Mirror & Micro-Tilt
        val cornerCropZoom = if (config.autoCornerCrop) {
            (1f / (1f - 1.75f * config.cornerCropPercent.coerceIn(0.05f, 0.24f))).coerceIn(1.08f, 1.72f)
        } else {
            1f
        }
        val effectiveZoom = (config.zoomScale * cornerCropZoom).coerceIn(0.8f, 2.5f)
        val scaleX = if (config.mirrorHorizontal) -effectiveZoom else effectiveZoom
        val scaleY = effectiveZoom
        if (config.mirrorHorizontal || abs(effectiveZoom - 1f) > 0.005f || abs(config.tiltDegrees) > 0.05f) {
            videoEffects.add(
                ScaleAndRotateTransformation.Builder()
                    .setScale(scaleX, scaleY)
                    .setRotationDegrees(config.tiltDegrees)
                    .build()
            )
        }

        // Keyframe Motion (Smooth Pan / Zoom Tracking)
        if (keyframeMotion.preset != KeyframeMotionPreset.NONE && totalDurationMs > 0L) {
            val durUs = (totalDurationMs * 1000.0).coerceAtLeast(1_000_000.0)
            videoEffects.add(
                MatrixTransformation { presentationTimeUs ->
                    val linear = (presentationTimeUs / durUs).toFloat().coerceIn(0f, 1f)
                    val ease = linear * linear * (3f - 2f * linear)
                    val zoom = keyframeMotion.startZoom + (keyframeMotion.endZoom - keyframeMotion.startZoom) * ease
                    val panX = keyframeMotion.startPanX + (keyframeMotion.endPanX - keyframeMotion.startPanX) * ease
                    val panY = keyframeMotion.startPanY + (keyframeMotion.endPanY - keyframeMotion.startPanY) * ease
                    val maxShift = (zoom - 1f).coerceAtLeast(0f)
                    Matrix().apply {
                        postScale(zoom, zoom)
                        postTranslate(panX * maxShift, panY * maxShift)
                    }
                }
            )
        }

        // Dynamic Micro-Zoom Motion Pulse
        if (config.dynamicZoomPulse) {
            videoEffects.add(
                MatrixTransformation { presentationTimeUs ->
                    val seconds = presentationTimeUs / 1_000_000.0
                    val pulse = (1.035 + 0.035 * sin(seconds * 1.4)).toFloat()
                    Matrix().apply {
                        postScale(pulse, pulse)
                    }
                }
            )
        }

        // Color Grading
        when (config.colorGrade) {
            ColorGradePreset.NATURAL -> Unit
            ColorGradePreset.WARM_CINEMA -> {
                videoEffects.add(
                    RgbAdjustment.Builder()
                        .setRedScale(1.06f)
                        .setGreenScale(1.01f)
                        .setBlueScale(0.93f)
                        .build()
                )
                videoEffects.add(Contrast(0.10f))
                videoEffects.add(HslAdjustment.Builder().adjustSaturation(8f).build())
            }
            ColorGradePreset.VIVID_POP -> {
                videoEffects.add(Contrast(0.18f))
                videoEffects.add(HslAdjustment.Builder().adjustSaturation(22f).adjustLightness(3f).build())
            }
            ColorGradePreset.COOL_STUDIO -> {
                videoEffects.add(
                    RgbAdjustment.Builder()
                        .setRedScale(0.94f)
                        .setGreenScale(1.01f)
                        .setBlueScale(1.08f)
                        .build()
                )
                videoEffects.add(Contrast(0.12f))
            }
            ColorGradePreset.CRISP_HIGH -> {
                videoEffects.add(Contrast(0.20f))
                videoEffects.add(HslAdjustment.Builder().adjustSaturation(6f).build())
            }
        }

        // Offline ML Kit Auto Background Remove (Studio Blur / Dark Studio / Green Screen)
        if (config.autoBgRemoveMode != AutoBgRemoveMode.NONE) {
            videoEffects.add(
                AutoBgRemoveGlEffect(
                    mode = config.autoBgRemoveMode,
                    forPreview = forPreview
                )
            )
        }

        // GPU 2D Cartoon / Anime Cel / Comic Ink + Region Watermark Blur + Vignette
        if (config.visualStyle != VisualStylePreset.NONE ||
            config.vignetteStrength > 0.01f ||
            watermarkBlur.enabled
        ) {
            videoEffects.add(
                StylizedGlEffect(
                    style = config.visualStyle,
                    edgeStrength = config.edgeStrength,
                    vignetteStrength = config.vignetteStrength,
                    watermarkBlur = watermarkBlur
                )
            )
        }

        // Hardware single-input GPU PiP overlay video (rendered after main styling, under text/logo)
        if (overlayVideo != null) {
            videoEffects.add(
                PipVideoGlEffect(
                    overlay = overlayVideo,
                    totalMainDurationMs = totalDurationMs,
                    forPreview = forPreview
                )
            )
        }

        // Sticker / PNG Overlays & Text Overlays
        val overlays = mutableListOf<TextureOverlay>()
        if (context != null && stickerOverlays.isNotEmpty()) {
            stickerOverlays.forEach { sticker ->
                StickerBitmapHelper.buildTimedBitmapOverlay(context, sticker)?.let { bmpOverlay ->
                    overlays.add(bmpOverlay)
                }
            }
        }
        if (config.overlayText.isNotBlank()) {
            val cleanText = config.overlayText.trim().take(28)
            val spannable = SpannableString("  $cleanText  ").apply {
                setSpan(ForegroundColorSpan(Color.WHITE), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val settings = StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(0f, -0.82f)
                .setOverlayFrameAnchor(0f, -0.82f)
                .setAlphaScale(0.88f)
                .build()
            overlays.add(TextOverlay.createStaticTextOverlay(spannable, settings))
        }

        textOverlays.forEach { item ->
            if (item.text.isNotBlank()) {
                overlays.add(buildAnimatedTextOverlay(item))
            }
        }

        if (overlays.isNotEmpty()) {
            videoEffects.add(OverlayEffect(overlays))
        }

        return videoEffects
    }

    private fun buildAnimatedTextOverlay(item: TextOverlayItem): TextOverlay {
        val spannable = SpannableString(" ${item.text.trim()} ").apply {
            setSpan(ForegroundColorSpan(item.colorInt), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(item.fontSizeScale.coerceIn(0.6f, 2.2f)), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return object : TextOverlay() {
            override fun getText(presentationTimeUs: Long): SpannableString = spannable

            override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
                val timeMs = presentationTimeUs / 1000L
                if (timeMs < item.startMs || timeMs > item.endMs) {
                    return StaticOverlaySettings.Builder()
                        .setAlphaScale(0f)
                        .build()
                }
                val localProgress = ((timeMs - item.startMs).toFloat() / 450f).coerceIn(0f, 1f)
                var alpha = 1f
                var scale = 1f
                var yOffset = item.anchorY
                when (item.animation) {
                    TextAnimationType.STATIC -> Unit
                    TextAnimationType.FADE_IN -> {
                        alpha = localProgress
                    }
                    TextAnimationType.POP_ZOOM -> {
                        scale = 0.55f + 0.45f * localProgress
                        alpha = localProgress
                    }
                    TextAnimationType.SLIDE_UP -> {
                        yOffset = item.anchorY - (1f - localProgress) * 0.16f
                        alpha = localProgress
                    }
                }
                return StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(item.anchorX, yOffset)
                    .setOverlayFrameAnchor(0f, 0f)
                    .setScale(scale, scale)
                    .setAlphaScale(alpha)
                    .build()
            }
        }
    }

    fun buildPreviewVideoEffects(config: AutoEditConfig): List<Effect> =
        buildGlobalVideoEffects(config = config)

    fun buildExportEffects(config: AutoEditConfig): Effects {
        val videoEffects = buildGlobalVideoEffects(config = config, includeResolutionCap = true).toMutableList()
        val audioProcessors = mutableListOf<AudioProcessor>()

        val hasSpeedChange = abs(config.speedFactor - 1f) >= 0.01f
        if (hasSpeedChange && config.audioMode != AudioTransformMode.MUTE_AUDIO) {
            audioProcessors.add(SonicAudioProcessor().apply { setSpeed(config.speedFactor.coerceIn(0.25f, 4.0f)) })
        }

        if (config.audioMode == AudioTransformMode.PITCH_AND_SPEED && abs(config.pitchFactor - 1f) >= 0.005f) {
            val sonic = SonicAudioProcessor().apply {
                setPitch(config.pitchFactor.coerceIn(0.5f, 2.0f))
            }
            audioProcessors.add(sonic)
        }

        return Effects(audioProcessors, videoEffects)
    }
}
