package com.example.data.model

import android.net.Uri
import java.util.UUID

enum class EditorMode {
    AUTO,
    MANUAL
}

enum class TransitionType(val id: String) {
    NONE("none"),
    FADE_BLACK("fade_black"),
    WHITE_FLASH("white_flash"),
    ZOOM_CUT("zoom_cut"),
    SLIDE_WIPE("slide_wipe")
}

enum class ChromaKeyColor(val id: String, val r: Float, val g: Float, val b: Float) {
    GREEN("green", 0.0f, 1.0f, 0.0f),
    BLUE("blue", 0.0f, 0.2f, 1.0f),
    BLACK("black", 0.0f, 0.0f, 0.0f)
}

enum class TextAnimationType(val id: String) {
    STATIC("static"),
    FADE_IN("fade_in"),
    POP_ZOOM("pop_zoom"),
    SLIDE_UP("slide_up")
}

enum class SpeedCurvePreset(val id: String, val segmentSpeeds: List<Float>) {
    CONSTANT("constant", listOf(1.0f)),
    HERO_SLOW_MO("hero_slow", listOf(1.4f, 1.15f, 0.50f, 0.50f, 1.15f, 1.4f)),
    RAMP_IN("ramp_in", listOf(1.65f, 1.35f, 1.0f, 0.70f, 0.55f, 0.55f)),
    RAMP_OUT("ramp_out", listOf(0.55f, 0.55f, 0.75f, 1.05f, 1.35f, 1.65f)),
    BEAT_PULSE("beat_pulse", listOf(1.30f, 0.75f, 1.30f, 0.75f, 1.30f, 0.75f));

    fun averageSpeed(baseSpeed: Float): Float {
        if (this == CONSTANT) return baseSpeed.coerceIn(0.25f, 4.0f)
        val total = segmentSpeeds.fold(0.0) { acc, seg ->
            acc + (1.0 / seg.coerceIn(0.25f, 4.0f))
        }
        return (segmentSpeeds.size / total).toFloat().coerceIn(0.25f, 4.0f)
    }
}

enum class KeyframeMotionPreset(val id: String) {
    NONE("none"),
    ZOOM_IN("zoom_in"),
    ZOOM_OUT("zoom_out"),
    PAN_LEFT_RIGHT("pan_lr"),
    PAN_UP_DOWN("pan_ud"),
    KEN_BURNS_DOC("ken_burns"),
    CUSTOM("custom")
}

enum class OverlayMotionPreset(val id: String) {
    NONE("none"),
    PULSE_HEARTBEAT("pulse"),
    FLOAT_DRIFT("float"),
    SLIDE_IN("slide_in"),
    POP_BOUNCE("bounce")
}

enum class LogoCornerPreset(val id: String, val anchorX: Float, val anchorY: Float) {
    TOP_RIGHT("top_right", 0.72f, 0.76f),
    TOP_LEFT("top_left", -0.72f, 0.76f),
    BOTTOM_RIGHT("bottom_right", 0.72f, -0.76f),
    BOTTOM_LEFT("bottom_left", -0.72f, -0.76f)
}

data class DefaultLogoConfig(
    val logoPath: String? = null,
    val autoApply: Boolean = true,
    val anchorX: Float = LogoCornerPreset.TOP_RIGHT.anchorX,
    val anchorY: Float = LogoCornerPreset.TOP_RIGHT.anchorY,
    val scale: Float = 0.24f,
    val opacity: Float = 0.92f,
    val motionPreset: OverlayMotionPreset = OverlayMotionPreset.NONE
)

data class KeyframeMotionConfig(
    val preset: KeyframeMotionPreset = KeyframeMotionPreset.NONE,
    val startZoom: Float = 1.0f,
    val endZoom: Float = 1.24f,
    val startPanX: Float = 0f, // -1f..1f
    val startPanY: Float = 0f,
    val endPanX: Float = 0f,
    val endPanY: Float = 0f
) {
    companion object {
        fun fromPreset(preset: KeyframeMotionPreset): KeyframeMotionConfig = when (preset) {
            KeyframeMotionPreset.NONE -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.NONE,
                startZoom = 1.0f,
                endZoom = 1.0f
            )
            KeyframeMotionPreset.ZOOM_IN -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.ZOOM_IN,
                startZoom = 1.0f,
                endZoom = 1.26f
            )
            KeyframeMotionPreset.ZOOM_OUT -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.ZOOM_OUT,
                startZoom = 1.26f,
                endZoom = 1.0f
            )
            KeyframeMotionPreset.PAN_LEFT_RIGHT -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.PAN_LEFT_RIGHT,
                startZoom = 1.18f,
                endZoom = 1.18f,
                startPanX = -0.85f,
                endPanX = 0.85f
            )
            KeyframeMotionPreset.PAN_UP_DOWN -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.PAN_UP_DOWN,
                startZoom = 1.18f,
                endZoom = 1.18f,
                startPanY = 0.85f,
                endPanY = -0.85f
            )
            KeyframeMotionPreset.KEN_BURNS_DOC -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.KEN_BURNS_DOC,
                startZoom = 1.08f,
                endZoom = 1.32f,
                startPanX = -0.55f,
                startPanY = 0.35f,
                endPanX = 0.55f,
                endPanY = -0.35f
            )
            KeyframeMotionPreset.CUSTOM -> KeyframeMotionConfig(
                preset = KeyframeMotionPreset.CUSTOM,
                startZoom = 1.04f,
                endZoom = 1.28f
            )
        }
    }
}

enum class BuiltInStickerType(val id: String, val label: String, val badgeColorInt: Int) {
    SUBSCRIBE("sub", "SUBSCRIBE", 0xFFEF4444.toInt()),
    LIVE_REC("live", "BREAKING NEWS", 0xFFF97316.toInt()),
    NEW_DROP("new", "NEW", 0xFF00E5A3.toInt()),
    HD_PRO("hd", "4K PRO", 0xFF3B82F6.toInt()),
    FOLLOW("follow", "FOLLOW +", 0xFFA855F7.toInt()),
    TRENDING("top", "FACT CHECK", 0xFFF59E0B.toInt())
}

data class StickerOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val imageUri: Uri? = null,
    val localFilePath: String? = null,
    val builtInType: BuiltInStickerType? = null,
    val scale: Float = 0.34f,
    val anchorX: Float = 0.55f, // -1f..1f NDC
    val anchorY: Float = 0.55f, // -1f..1f NDC
    val opacity: Float = 1.0f,
    val startMs: Long = 0L,
    val endMs: Long = 6000L,
    val motionPreset: OverlayMotionPreset = OverlayMotionPreset.NONE,
    val isDefaultLogo: Boolean = false
)

data class TimelineVideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val width: Int = 1280,
    val height: Int = 720,
    val speedFactor: Float = 1.0f,
    val speedCurve: SpeedCurvePreset = SpeedCurvePreset.CONSTANT,
    val transitionIn: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 600L,
    val hasAudio: Boolean = true,
    val hasCornerLogoDetected: Boolean = false
) {
    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(250L)

    val effectiveDurationMs: Long
        get() {
            val avgSpeed = if (speedCurve == SpeedCurvePreset.CONSTANT) {
                speedFactor.coerceIn(0.25f, 4.0f)
            } else {
                speedCurve.averageSpeed(speedFactor)
            }
            return (trimmedSourceDurationMs / avgSpeed).toLong().coerceAtLeast(250L)
        }
}

data class TimelineAudioClip(
    val id: String = UUID.randomUUID().toString(),
    val trackIndex: Int = 0, // 0 = Track 1 (Music/SFX), 1 = Track 2 (Voiceover/Layer)
    val uri: Uri,
    val displayName: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val timelineStartMs: Long = 0L,
    val volume: Float = 1.0f,
    val pitchFactor: Float = 1.0f,
    val noiseReduction: Boolean = false,
    val isVoiceover: Boolean = false
) {
    val effectiveDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(250L)

    val timelineEndMs: Long
        get() = timelineStartMs + effectiveDurationMs
}

data class OverlayVideoConfig(
    val uri: Uri,
    val displayName: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val timelineStartMs: Long = 0L,
    val width: Int = 640,
    val height: Int = 360,
    val speedFactor: Float = 1.0f,
    val volume: Float = 1.0f,
    val mirrorHorizontal: Boolean = false,
    val scale: Float = 0.36f,
    val anchorX: Float = 0.52f,
    val anchorY: Float = 0.52f,
    val opacity: Float = 1.0f,
    val chromaKeyEnabled: Boolean = false,
    val chromaKeyColor: ChromaKeyColor = ChromaKeyColor.GREEN,
    val chromaSimilarity: Float = 0.38f,
    val chromaSmoothness: Float = 0.14f,
    val autoBgRemove: Boolean = false,
    val muted: Boolean = false,
    val hasAudio: Boolean = true,
    val duckBackgroundAudio: Boolean = true,
    val duckingLevel: Float = 0.25f
) {
    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(250L)

    val effectiveDurationMs: Long
        get() = (trimmedSourceDurationMs / speedFactor.coerceIn(0.5f, 2.0f)).toLong().coerceAtLeast(250L)

    fun activeTimelineInterval(totalMainDurationMs: Long): Pair<Long, Long>? {
        if (totalMainDurationMs <= 0L) return null
        val start = timelineStartMs.coerceIn(0L, totalMainDurationMs)
        val end = (start + effectiveDurationMs).coerceAtMost(totalMainDurationMs)
        if (end <= start + 100L) return null
        return start to end
    }
}

data class WatermarkBlurConfig(
    val enabled: Boolean = false,
    val centerX: Float = 0.80f,
    val centerY: Float = 0.14f,
    val boxWidth: Float = 0.24f,
    val boxHeight: Float = 0.12f,
    val blurRadius: Float = 0.85f
)

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val colorInt: Int = 0xFFFFFFFF.toInt(),
    val fontSizeScale: Float = 1.0f,
    val anchorX: Float = 0.0f,
    val anchorY: Float = -0.68f,
    val startMs: Long = 0L,
    val endMs: Long = 5000L,
    val animation: TextAnimationType = TextAnimationType.FADE_IN
)

data class ProjectState(
    val mode: EditorMode = EditorMode.AUTO,
    val videoClips: List<TimelineVideoClip> = emptyList(),
    val selectedVideoClipId: String? = null,
    val audioClips: List<TimelineAudioClip> = emptyList(),
    val selectedAudioClipId: String? = null,
    val overlayVideo: OverlayVideoConfig? = null,
    val watermarkBlur: WatermarkBlurConfig = WatermarkBlurConfig(),
    val keyframeMotion: KeyframeMotionConfig = KeyframeMotionConfig(),
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val stickerOverlays: List<StickerOverlayItem> = emptyList(),
    val selectedStickerId: String? = null,
    val editConfig: AutoEditConfig = AutoEditConfig.forPreset(AutoEditPreset.NEWS_DOC)
) {
    val totalVideoDurationMs: Long
        get() = videoClips.sumOf { it.effectiveDurationMs }

    val primaryClip: TimelineVideoClip?
        get() = videoClips.firstOrNull { it.id == selectedVideoClipId } ?: videoClips.firstOrNull()

    val primaryAudioClip: TimelineAudioClip?
        get() = audioClips.firstOrNull { it.id == selectedAudioClipId } ?: audioClips.firstOrNull()

    val primarySticker: StickerOverlayItem?
        get() = stickerOverlays.firstOrNull { it.id == selectedStickerId } ?: stickerOverlays.firstOrNull()

    fun clipStartOffsetMs(clipId: String): Long {
        var acc = 0L
        for (clip in videoClips) {
            if (clip.id == clipId) return acc
            acc += clip.effectiveDurationMs
        }
        return 0L
    }

    fun buildSummary(): String {
        val parts = mutableListOf<String>()
        if (videoClips.size > 1) parts.add("${videoClips.size} Clips")
        if (videoClips.any { it.speedCurve != SpeedCurvePreset.CONSTANT }) {
            parts.add("Speed Ramp")
        }
        val transitionsCount = videoClips.drop(1).count { it.transitionIn != TransitionType.NONE }
        if (transitionsCount > 0) parts.add("$transitionsCount Transitions")
        if (audioClips.isNotEmpty()) parts.add("${audioClips.size} Audio Layers")
        if (editConfig.audioDuckingEnabled &&
            audioClips.any { it.trackIndex == 0 } &&
            audioClips.any { it.trackIndex == 1 }
        ) {
            parts.add("Auto Ducking")
        }
        if (keyframeMotion.preset != KeyframeMotionPreset.NONE) {
            parts.add("Keyframe Motion")
        }
        if (overlayVideo != null) {
            when {
                overlayVideo.autoBgRemove -> parts.add("Auto BG PiP")
                overlayVideo.chromaKeyEnabled -> parts.add("Chroma PiP")
                else -> parts.add("Video PiP")
            }
        }
        if (watermarkBlur.enabled) parts.add("Blur Mask")
        if (textOverlays.isNotEmpty()) parts.add("${textOverlays.size} Text")
        if (stickerOverlays.isNotEmpty()) parts.add("${stickerOverlays.size} Stickers/GIF")
        parts.add(editConfig.summaryString())
        return parts.joinToString(" • ")
    }
}
