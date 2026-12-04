package com.example.engine

import com.example.data.model.ChromaKeyColor
import com.example.data.model.ColorGradePreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.VisualStylePreset
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe live parameter holder read on the GL rendering thread by [StylizedGlEffect]
 * and [PipVideoGlEffect] when `forPreview = true`.
 *
 * Updating these fields lets drags, resizes, filter switches, chroma tweaks, and blur mask
 * movements render immediately on the next frame with ZERO player/MediaCodec teardown.
 */
object LivePreviewOverrides {

    val visualChangeCounter = AtomicLong(0L)

    // --- Stylized & Color Grade live params ---
    @Volatile var colorGrade: ColorGradePreset = ColorGradePreset.NATURAL
    @Volatile var visualStyle: VisualStylePreset = VisualStylePreset.NONE
    @Volatile var edgeStrength: Float = 0.65f
    @Volatile var vignetteStrength: Float = 0.25f
    @Volatile var blurEnabled: Boolean = false
    @Volatile var blurCenterX: Float = 0.80f
    @Volatile var blurCenterY: Float = 0.14f
    @Volatile var blurBoxWidth: Float = 0.24f
    @Volatile var blurBoxHeight: Float = 0.12f
    @Volatile var blurRadius: Float = 0.85f

    // --- PiP Overlay live params ---
    @Volatile var ovTimelineStartMs: Long = 0L
    @Volatile var ovScale: Float = 0.36f
    @Volatile var ovAnchorX: Float = 0.52f
    @Volatile var ovAnchorY: Float = 0.52f
    @Volatile var ovOpacity: Float = 1.0f
    @Volatile var ovMirrorHorizontal: Boolean = false
    @Volatile var ovChromaEnabled: Boolean = false
    @Volatile var ovChromaColor: ChromaKeyColor = ChromaKeyColor.GREEN
    @Volatile var ovChromaSim: Float = 0.38f
    @Volatile var ovChromaSmooth: Float = 0.14f
    @Volatile var ovAutoBgRemove: Boolean = false

    fun syncFromProject(project: ProjectState) {
        val cfg = project.editConfig
        val blur = project.watermarkBlur
        val ov: OverlayVideoConfig? = project.overlayVideo

        var changed = false
        if (colorGrade != cfg.colorGrade) { colorGrade = cfg.colorGrade; changed = true }
        if (visualStyle != cfg.visualStyle) { visualStyle = cfg.visualStyle; changed = true }
        if (edgeStrength != cfg.edgeStrength) { edgeStrength = cfg.edgeStrength; changed = true }
        if (vignetteStrength != cfg.vignetteStrength) { vignetteStrength = cfg.vignetteStrength; changed = true }
        if (blurEnabled != blur.enabled) { blurEnabled = blur.enabled; changed = true }
        if (blurCenterX != blur.centerX) { blurCenterX = blur.centerX; changed = true }
        if (blurCenterY != blur.centerY) { blurCenterY = blur.centerY; changed = true }
        if (blurBoxWidth != blur.boxWidth) { blurBoxWidth = blur.boxWidth; changed = true }
        if (blurBoxHeight != blur.boxHeight) { blurBoxHeight = blur.boxHeight; changed = true }
        if (blurRadius != blur.blurRadius) { blurRadius = blur.blurRadius; changed = true }

        if (ov != null) {
            if (ovTimelineStartMs != ov.timelineStartMs) { ovTimelineStartMs = ov.timelineStartMs; changed = true }
            if (ovScale != ov.scale) { ovScale = ov.scale; changed = true }
            if (ovAnchorX != ov.anchorX) { ovAnchorX = ov.anchorX; changed = true }
            if (ovAnchorY != ov.anchorY) { ovAnchorY = ov.anchorY; changed = true }
            if (ovOpacity != ov.opacity) { ovOpacity = ov.opacity; changed = true }
            if (ovMirrorHorizontal != ov.mirrorHorizontal) { ovMirrorHorizontal = ov.mirrorHorizontal; changed = true }
            if (ovChromaEnabled != ov.chromaKeyEnabled) { ovChromaEnabled = ov.chromaKeyEnabled; changed = true }
            if (ovChromaColor != ov.chromaKeyColor) { ovChromaColor = ov.chromaKeyColor; changed = true }
            if (ovChromaSim != ov.chromaSimilarity) { ovChromaSim = ov.chromaSimilarity; changed = true }
            if (ovChromaSmooth != ov.chromaSmoothness) { ovChromaSmooth = ov.chromaSmoothness; changed = true }
            if (ovAutoBgRemove != ov.autoBgRemove) { ovAutoBgRemove = ov.autoBgRemove; changed = true }
        }

        if (changed) {
            visualChangeCounter.incrementAndGet()
        }
    }
}
