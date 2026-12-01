package com.example.engine

import android.graphics.Color
import android.graphics.Matrix
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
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
import androidx.media3.transformer.Effects
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.ColorGradePreset
import com.example.data.model.VisualStylePreset
import kotlin.math.abs
import kotlin.math.sin

@OptIn(UnstableApi::class)
object VideoEffectsBuilder {

    fun buildPreviewVideoEffects(config: AutoEditConfig): List<Effect> {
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

        // Scale (Zoom), Horizontal Mirror & Micro-Tilt
        val scaleX = if (config.mirrorHorizontal) -config.zoomScale else config.zoomScale
        val scaleY = config.zoomScale
        if (config.mirrorHorizontal || abs(config.zoomScale - 1f) > 0.005f || abs(config.tiltDegrees) > 0.05f) {
            videoEffects.add(
                ScaleAndRotateTransformation.Builder()
                    .setScale(scaleX, scaleY)
                    .setRotationDegrees(config.tiltDegrees)
                    .build()
            )
        }

        // Dynamic Micro-Zoom Motion Pulse (gentle Ken Burns wave)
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

        // Color Grading (skipped/softened if Comic Ink, applied cleanly otherwise)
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

        // GPU 2D Cartoon / Anime Cel / Comic Ink + Vignette Shader
        if (config.visualStyle != VisualStylePreset.NONE || config.vignetteStrength > 0.01f) {
            videoEffects.add(
                StylizedGlEffect(
                    style = config.visualStyle,
                    edgeStrength = config.edgeStrength,
                    vignetteStrength = config.vignetteStrength
                )
            )
        }

        // Optional Creator Badge Text Overlay
        if (config.overlayText.isNotBlank()) {
            val cleanText = config.overlayText.trim().take(28)
            val spannable = SpannableString("  $cleanText  ").apply {
                setSpan(
                    ForegroundColorSpan(Color.WHITE),
                    0,
                    length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            val overlaySettings = StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(0f, -0.82f)
                .setOverlayFrameAnchor(0f, -0.82f)
                .setAlphaScale(0.88f)
                .build()
            val textOverlay = TextOverlay.createStaticTextOverlay(spannable, overlaySettings)
            videoEffects.add(OverlayEffect(listOf(textOverlay)))
        }

        return videoEffects
    }

    fun buildExportEffects(config: AutoEditConfig): Effects {
        val videoEffects = mutableListOf<Effect>()
        val audioProcessors = mutableListOf<AudioProcessor>()

        // Resolution cap for fast hardware encoding
        if (config.aspectRatio == AspectRatioOption.ORIGINAL) {
            videoEffects.add(Presentation.createForShortSide(config.renderProfile.targetShortSide))
        }

        videoEffects.addAll(buildPreviewVideoEffects(config))

        // Synchronized Speed Change (Video + Audio)
        val hasSpeedChange = abs(config.speedFactor - 1f) >= 0.01f
        if (hasSpeedChange) {
            val speedProvider = object : SpeedProvider {
                override fun getSpeed(presentationTimeUs: Long): Float = config.speedFactor
                override fun getNextSpeedChangeTimeUs(presentationTimeUs: Long): Long = C.TIME_UNSET
            }
            val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
            if (config.audioMode != AudioTransformMode.MUTE_AUDIO) {
                audioProcessors.add(speedPair.first)
            }
            videoEffects.add(speedPair.second)
        }

        // Independent Audio Pitch Shift via SonicAudioProcessor
        if (config.audioMode == AudioTransformMode.PITCH_AND_SPEED && abs(config.pitchFactor - 1f) >= 0.005f) {
            val sonic = SonicAudioProcessor().apply {
                setPitch(config.pitchFactor)
            }
            audioProcessors.add(sonic)
        }

        return Effects(audioProcessors, videoEffects)
    }
}
