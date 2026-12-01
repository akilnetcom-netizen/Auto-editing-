package com.example.engine

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.example.data.model.AudioTransformMode
import com.example.data.model.EditorMode
import com.example.data.model.ProjectState
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.TimelineAudioClip
import com.example.data.model.TransitionType
import kotlin.math.abs

@OptIn(UnstableApi::class)
object CompositionBuilder {

    fun buildComposition(
        context: Context,
        project: ProjectState,
        forExport: Boolean
    ): Composition {
        val config = project.editConfig
        val mainClips = project.videoClips

        val globalVideoEffects = VideoEffectsBuilder.buildGlobalVideoEffects(
            config = config,
            watermarkBlur = project.watermarkBlur,
            textOverlays = project.textOverlays,
            stickerOverlays = project.stickerOverlays,
            keyframeMotion = project.keyframeMotion,
            totalDurationMs = project.totalVideoDurationMs,
            context = context,
            includeResolutionCap = forExport
        )

        val editedVideoItems = mainClips.mapIndexed { index, clip ->
            val builder = MediaItem.Builder().setUri(clip.uri)
            if (project.mode == EditorMode.AUTO && mainClips.size == 1 &&
                (config.trimStartRatio > 0.01f || config.trimEndRatio < 0.99f)
            ) {
                val startMs = (clip.sourceDurationMs * config.trimStartRatio.coerceIn(0f, 0.95f)).toLong()
                val endMs = (clip.sourceDurationMs * config.trimEndRatio.coerceIn(0.05f, 1f)).toLong()
                    .coerceAtLeast(startMs + 300L)
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs)
                        .setEndPositionMs(endMs)
                        .build()
                )
            } else if (clip.trimStartMs > 0L || clip.trimEndMs < clip.sourceDurationMs) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                        .build()
                )
            }

            val itemVideoEffects = mutableListOf<Effect>()
            if (index > 0 && clip.transitionIn != TransitionType.NONE) {
                itemVideoEffects.add(TransitionGlEffect(clip.transitionIn, clip.transitionDurationMs))
            }

            val effectiveSpeed = if (project.mode == EditorMode.AUTO) {
                config.speedFactor
            } else {
                clip.speedFactor
            }
            val useCurve = project.mode == EditorMode.MANUAL && clip.speedCurve != SpeedCurvePreset.CONSTANT

            val itemAudioProcessors = mutableListOf<AudioProcessor>()
            if (useCurve) {
                val speedProvider = buildSpeedCurveProvider(
                    curve = clip.speedCurve,
                    sourceDurationUs = clip.trimmedSourceDurationMs * 1000L
                )
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                if (config.audioMode != AudioTransformMode.MUTE_AUDIO) {
                    itemAudioProcessors.add(speedPair.first)
                }
                itemVideoEffects.add(speedPair.second)
            } else if (abs(effectiveSpeed - 1f) >= 0.01f) {
                val speedProvider = object : SpeedProvider {
                    override fun getSpeed(presentationTimeUs: Long): Float = effectiveSpeed
                    override fun getNextSpeedChangeTimeUs(presentationTimeUs: Long): Long = C.TIME_UNSET
                }
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                if (config.audioMode != AudioTransformMode.MUTE_AUDIO) {
                    itemAudioProcessors.add(speedPair.first)
                }
                itemVideoEffects.add(speedPair.second)
            }

            if (config.audioMode == AudioTransformMode.PITCH_AND_SPEED && abs(config.pitchFactor - 1f) >= 0.005f) {
                itemAudioProcessors.add(SonicAudioProcessor().apply { setPitch(config.pitchFactor) })
            }

            if (config.noiseReductionEnabled && config.audioMode != AudioTransformMode.MUTE_AUDIO) {
                itemAudioProcessors.add(NoiseReductionAudioProcessor(config.noiseReductionStrength))
            }

            if (abs(config.originalAudioVolume - 1f) >= 0.02f && config.audioMode != AudioTransformMode.MUTE_AUDIO) {
                itemAudioProcessors.add(VolumeAudioProcessor(config.originalAudioVolume))
            }

            val itemBuilder = EditedMediaItem.Builder(builder.build())
                .setDurationUs(clip.trimmedSourceDurationMs * 1000L)
                .setEffects(Effects(itemAudioProcessors, itemVideoEffects))

            if (config.audioMode == AudioTransformMode.MUTE_AUDIO || config.originalAudioVolume <= 0.01f) {
                itemBuilder.setRemoveAudio(true)
            }

            itemBuilder.build()
        }

        val mainVideoSequence = EditedMediaItemSequence.withAudioAndVideoFrom(editedVideoItems)
        val sequences = mutableListOf<EditedMediaItemSequence>()
        val overlay = project.overlayVideo
        var hasOverlaySequence = false

        if (overlay != null) {
            val overlayVideoEffects = mutableListOf<Effect>()
            if (overlay.chromaKeyEnabled) {
                overlayVideoEffects.add(
                    ChromaKeyGlEffect(
                        keyColor = overlay.chromaKeyColor,
                        similarity = overlay.chromaSimilarity,
                        smoothness = overlay.chromaSmoothness,
                        opacity = overlay.opacity
                    )
                )
            }
            val maxOverlayDurMs = (project.totalVideoDurationMs - overlay.timelineStartMs)
                .coerceIn(500L, overlay.sourceDurationMs)

            val overlayItem = EditedMediaItem.Builder(
                MediaItem.Builder()
                    .setUri(overlay.uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(maxOverlayDurMs)
                            .build()
                    )
                    .build()
            )
                .setDurationUs(maxOverlayDurMs * 1000L)
                .setRemoveAudio(overlay.muted)
                .setEffects(Effects(emptyList(), overlayVideoEffects))
                .build()

            val seqBuilder = EditedMediaItemSequence.Builder(emptyList())
            if (overlay.timelineStartMs > 0L) {
                seqBuilder.addGap(overlay.timelineStartMs * 1000L)
            }
            seqBuilder.addItem(overlayItem)
            sequences.add(seqBuilder.build())
            hasOverlaySequence = true
        }

        sequences.add(mainVideoSequence)

        // Multi-track Audio Sequences (Track 0 = Music/SFX, Track 1 = Voiceover/Layer)
        val track0Clips = project.audioClips.filter { it.trackIndex == 0 }.sortedBy { it.timelineStartMs }
        val track1Clips = project.audioClips.filter { it.trackIndex == 1 }.sortedBy { it.timelineStartMs }

        val voiceIntervalsMs = if (config.audioDuckingEnabled) {
            track1Clips.map { it.timelineStartMs to it.timelineEndMs }
        } else {
            emptyList()
        }

        buildAudioSequence(
            clips = track0Clips,
            totalVideoDurationMs = project.totalVideoDurationMs,
            voiceIntervalsForDuckingMs = voiceIntervalsMs,
            duckMultiplier = config.audioDuckingLevel,
            noiseReductionStrength = config.noiseReductionStrength
        )?.let { sequences.add(it) }

        buildAudioSequence(
            clips = track1Clips,
            totalVideoDurationMs = project.totalVideoDurationMs,
            voiceIntervalsForDuckingMs = emptyList(),
            duckMultiplier = 1.0f,
            noiseReductionStrength = config.noiseReductionStrength
        )?.let { sequences.add(it) }

        val compositionBuilder = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), globalVideoEffects))

        if (hasOverlaySequence && overlay != null) {
            compositionBuilder.setVideoCompositorSettings(object : VideoCompositorSettings {
                override fun getOutputSize(inputSizes: List<Size>): Size {
                    return inputSizes.getOrElse(1) { inputSizes.first() }
                }

                override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings {
                    return if (inputId == 0) {
                        StaticOverlaySettings.Builder()
                            .setScale(overlay.scale, overlay.scale)
                            .setOverlayFrameAnchor(0f, 0f)
                            .setBackgroundFrameAnchor(overlay.anchorX, overlay.anchorY)
                            .setAlphaScale(if (overlay.chromaKeyEnabled) 1f else overlay.opacity)
                            .build()
                    } else {
                        StaticOverlaySettings.Builder().build()
                    }
                }
            })
        }

        return compositionBuilder.build()
    }

    private fun buildSpeedCurveProvider(
        curve: SpeedCurvePreset,
        sourceDurationUs: Long
    ): SpeedProvider {
        val speeds = curve.segmentSpeeds
        val stepUs = (sourceDurationUs / speeds.size.coerceAtLeast(1)).coerceAtLeast(100_000L)
        return object : SpeedProvider {
            override fun getSpeed(presentationTimeUs: Long): Float {
                val idx = (presentationTimeUs / stepUs).toInt().coerceIn(0, speeds.lastIndex)
                return speeds[idx]
            }

            override fun getNextSpeedChangeTimeUs(presentationTimeUs: Long): Long {
                val idx = (presentationTimeUs / stepUs).toInt()
                val nextIdx = idx + 1
                return if (nextIdx < speeds.size) nextIdx * stepUs else C.TIME_UNSET
            }
        }
    }

    private fun buildAudioSequence(
        clips: List<TimelineAudioClip>,
        totalVideoDurationMs: Long,
        voiceIntervalsForDuckingMs: List<Pair<Long, Long>>,
        duckMultiplier: Float,
        noiseReductionStrength: Float
    ): EditedMediaItemSequence? {
        if (clips.isEmpty()) return null
        val seqBuilder = EditedMediaItemSequence.Builder(emptyList())
        var cursorMs = 0L
        var addedAny = false

        for (clip in clips) {
            if (clip.timelineStartMs >= totalVideoDurationMs) continue
            val startAtMs = clip.timelineStartMs.coerceAtLeast(cursorMs)
            val gapMs = startAtMs - cursorMs
            if (gapMs > 15L) {
                seqBuilder.addGap(gapMs * 1000L)
            }
            val maxAvailMs = (totalVideoDurationMs - startAtMs).coerceAtLeast(250L)
            val trimDurMs = (clip.trimEndMs - clip.trimStartMs).coerceIn(250L, maxAvailMs)
            val endPosMs = (clip.trimStartMs + trimDurMs).coerceAtMost(clip.sourceDurationMs)

            val processors = mutableListOf<AudioProcessor>()
            if (clip.noiseReduction) {
                processors.add(NoiseReductionAudioProcessor(noiseReductionStrength))
            }
            if (voiceIntervalsForDuckingMs.isNotEmpty() && clip.volume > 0.01f) {
                processors.add(
                    DuckingVolumeAudioProcessor(
                        baseVolume = clip.volume,
                        duckMultiplier = duckMultiplier.coerceIn(0.08f, 0.9f),
                        voiceIntervalsMs = voiceIntervalsForDuckingMs,
                        clipTimelineStartMs = startAtMs
                    )
                )
            } else if (abs(clip.volume - 1f) >= 0.02f) {
                processors.add(VolumeAudioProcessor(clip.volume))
            }
            if (abs(clip.pitchFactor - 1f) >= 0.005f) {
                processors.add(SonicAudioProcessor().apply { setPitch(clip.pitchFactor) })
            }

            val mediaItem = MediaItem.Builder()
                .setUri(clip.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(endPosMs)
                        .build()
                )
                .build()

            val editedAudio = EditedMediaItem.Builder(mediaItem)
                .setDurationUs((endPosMs - clip.trimStartMs).coerceAtLeast(250L) * 1000L)
                .setRemoveVideo(true)
                .setEffects(Effects(processors, emptyList()))
                .build()

            seqBuilder.addItem(editedAudio)
            cursorMs = startAtMs + (endPosMs - clip.trimStartMs)
            addedAny = true
        }

        return if (addedAny) seqBuilder.build() else null
    }
}
