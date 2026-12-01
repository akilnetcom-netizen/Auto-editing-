package com.example.data.model

import android.graphics.Bitmap
import android.net.Uri
import com.example.data.local.RenderedClipEntity

enum class AutoEditPreset(val id: String) {
    AUTO_REMIX("auto_remix"),
    CARTOON_2D("cartoon_2d"),
    REELS_VERTICAL("reels_9_16"),
    FAST_TURBO("fast_turbo"),
    MUTE_VISUAL("mute_visual"),
    CUSTOM("custom")
}

enum class VisualStylePreset(val id: String) {
    NONE("none"),
    CARTOON_2D("cartoon_2d"),
    ANIME_CEL("anime_cel"),
    COMIC_INK("comic_ink")
}

enum class AspectRatioOption(val id: String, val ratio: Float?) {
    ORIGINAL("original", null),
    VERTICAL_9_16("9:16", 9f / 16f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    SQUARE_1_1("1:1", 1f)
}

enum class ColorGradePreset(val id: String) {
    NATURAL("natural"),
    WARM_CINEMA("warm"),
    VIVID_POP("vivid"),
    COOL_STUDIO("cool"),
    CRISP_HIGH("crisp")
}

enum class AudioTransformMode(val id: String) {
    PITCH_AND_SPEED("pitch_speed"),
    MUTE_AUDIO("mute"),
    KEEP_AUDIO("keep")
}

enum class RenderSpeedProfile(val id: String, val label: String, val targetShortSide: Int, val videoBitrate: Int) {
    FAST_480P("480p", "480p Fast", 480, 2_000_000),
    BALANCED_720P("720p", "720p HD", 720, 4_200_000),
    HIGH_1080P("1080p", "1080p FHD", 1080, 8_000_000)
}

data class AutoEditConfig(
    val preset: AutoEditPreset = AutoEditPreset.AUTO_REMIX,
    val visualStyle: VisualStylePreset = VisualStylePreset.NONE,
    val edgeStrength: Float = 0.75f,
    val vignetteStrength: Float = 0f,
    val dynamicZoomPulse: Boolean = false,
    val trimStartRatio: Float = 0f,
    val trimEndRatio: Float = 1f,
    val zoomScale: Float = 1.08f,
    val mirrorHorizontal: Boolean = true,
    val tiltDegrees: Float = 0f,
    val speedFactor: Float = 1.05f,
    val pitchFactor: Float = 1.04f,
    val originalAudioVolume: Float = 1.0f,
    val noiseReductionEnabled: Boolean = false,
    val noiseReductionStrength: Float = 0.55f,
    val audioDuckingEnabled: Boolean = true,
    val audioDuckingLevel: Float = 0.28f,
    val aspectRatio: AspectRatioOption = AspectRatioOption.ORIGINAL,
    val colorGrade: ColorGradePreset = ColorGradePreset.WARM_CINEMA,
    val audioMode: AudioTransformMode = AudioTransformMode.PITCH_AND_SPEED,
    val overlayText: String = "",
    val renderProfile: RenderSpeedProfile = RenderSpeedProfile.BALANCED_720P
) {
    companion object {
        fun forPreset(preset: AutoEditPreset): AutoEditConfig = when (preset) {
            AutoEditPreset.AUTO_REMIX -> AutoEditConfig(
                preset = AutoEditPreset.AUTO_REMIX,
                visualStyle = VisualStylePreset.NONE,
                vignetteStrength = 0.2f,
                zoomScale = 1.08f,
                mirrorHorizontal = true,
                tiltDegrees = 0f,
                speedFactor = 1.05f,
                pitchFactor = 1.04f,
                aspectRatio = AspectRatioOption.ORIGINAL,
                colorGrade = ColorGradePreset.WARM_CINEMA,
                audioMode = AudioTransformMode.PITCH_AND_SPEED,
                renderProfile = RenderSpeedProfile.BALANCED_720P
            )
            AutoEditPreset.CARTOON_2D -> AutoEditConfig(
                preset = AutoEditPreset.CARTOON_2D,
                visualStyle = VisualStylePreset.CARTOON_2D,
                edgeStrength = 0.85f,
                vignetteStrength = 0.25f,
                dynamicZoomPulse = false,
                zoomScale = 1.06f,
                mirrorHorizontal = false,
                tiltDegrees = 0f,
                speedFactor = 1.04f,
                pitchFactor = 1.05f,
                aspectRatio = AspectRatioOption.ORIGINAL,
                colorGrade = ColorGradePreset.VIVID_POP,
                audioMode = AudioTransformMode.PITCH_AND_SPEED,
                renderProfile = RenderSpeedProfile.BALANCED_720P
            )
            AutoEditPreset.REELS_VERTICAL -> AutoEditConfig(
                preset = AutoEditPreset.REELS_VERTICAL,
                visualStyle = VisualStylePreset.NONE,
                zoomScale = 1.05f,
                mirrorHorizontal = false,
                tiltDegrees = 0f,
                speedFactor = 1.06f,
                pitchFactor = 1.03f,
                aspectRatio = AspectRatioOption.VERTICAL_9_16,
                colorGrade = ColorGradePreset.VIVID_POP,
                audioMode = AudioTransformMode.PITCH_AND_SPEED,
                renderProfile = RenderSpeedProfile.HIGH_1080P
            )
            AutoEditPreset.FAST_TURBO -> AutoEditConfig(
                preset = AutoEditPreset.FAST_TURBO,
                visualStyle = VisualStylePreset.NONE,
                zoomScale = 1.06f,
                mirrorHorizontal = true,
                tiltDegrees = 0f,
                speedFactor = 1.04f,
                pitchFactor = 1.02f,
                aspectRatio = AspectRatioOption.ORIGINAL,
                colorGrade = ColorGradePreset.CRISP_HIGH,
                audioMode = AudioTransformMode.PITCH_AND_SPEED,
                renderProfile = RenderSpeedProfile.FAST_480P
            )
            AutoEditPreset.MUTE_VISUAL -> AutoEditConfig(
                preset = AutoEditPreset.MUTE_VISUAL,
                visualStyle = VisualStylePreset.NONE,
                vignetteStrength = 0.3f,
                zoomScale = 1.10f,
                mirrorHorizontal = true,
                tiltDegrees = 0f,
                speedFactor = 1.08f,
                pitchFactor = 1.0f,
                aspectRatio = AspectRatioOption.ORIGINAL,
                colorGrade = ColorGradePreset.COOL_STUDIO,
                audioMode = AudioTransformMode.MUTE_AUDIO,
                renderProfile = RenderSpeedProfile.BALANCED_720P
            )
            AutoEditPreset.CUSTOM -> AutoEditConfig(
                preset = AutoEditPreset.CUSTOM,
                zoomScale = 1.0f,
                mirrorHorizontal = false,
                speedFactor = 1.0f,
                pitchFactor = 1.0f,
                colorGrade = ColorGradePreset.NATURAL,
                audioMode = AudioTransformMode.KEEP_AUDIO
            )
        }
    }

    fun summaryString(): String {
        val parts = mutableListOf<String>()
        when (visualStyle) {
            VisualStylePreset.NONE -> Unit
            VisualStylePreset.CARTOON_2D -> parts.add("2D Cartoon")
            VisualStylePreset.ANIME_CEL -> parts.add("Anime Cel")
            VisualStylePreset.COMIC_INK -> parts.add("Comic Ink")
        }
        if (zoomScale > 1.01f) parts.add("Zoom ${"%.2f".format(zoomScale)}x")
        if (mirrorHorizontal) parts.add("Mirror")
        if (dynamicZoomPulse) parts.add("Motion Pulse")
        if (vignetteStrength > 0.05f) parts.add("Vignette")
        if (kotlin.math.abs(tiltDegrees) >= 0.5f) parts.add("Tilt ${"%.1f".format(tiltDegrees)}°")
        if (aspectRatio != AspectRatioOption.ORIGINAL) parts.add(aspectRatio.id)
        if (colorGrade != ColorGradePreset.NATURAL) parts.add(colorGrade.id.replaceFirstChar { it.uppercase() })
        if (trimStartRatio > 0.01f || trimEndRatio < 0.99f) parts.add("Trimmed")
        if (kotlin.math.abs(speedFactor - 1f) >= 0.01f) parts.add("${"%.2f".format(speedFactor)}x")
        when (audioMode) {
            AudioTransformMode.MUTE_AUDIO -> parts.add("Muted")
            AudioTransformMode.PITCH_AND_SPEED -> {
                val pct = ((pitchFactor - 1f) * 100).toInt()
                if (pct != 0) parts.add("Pitch ${if (pct > 0) "+$pct%" else "$pct%"}")
            }
            AudioTransformMode.KEEP_AUDIO -> Unit
        }
        if (noiseReductionEnabled && audioMode != AudioTransformMode.MUTE_AUDIO) {
            parts.add("Noise Clean")
        }
        parts.add(renderProfile.id)
        if (overlayText.isNotBlank()) parts.add("Badge")
        return parts.joinToString(" • ")
    }
}

data class SourceVideoInfo(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val thumbnail: Bitmap?
)

sealed interface RenderState {
    data object Idle : RenderState
    data object Preparing : RenderState
    data class Rendering(val progressPercent: Int, val elapsedMs: Long) : RenderState
    data class Completed(val clip: RenderedClipEntity) : RenderState
    data class Error(val message: String) : RenderState
}
