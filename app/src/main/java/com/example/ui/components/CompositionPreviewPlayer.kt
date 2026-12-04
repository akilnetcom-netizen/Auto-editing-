package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.SingleInputVideoGraph
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AudioTransformMode
import com.example.data.model.EditorMode
import com.example.data.model.ProjectState
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.WatermarkBlurConfig
import com.example.engine.CompositionBuilder
import com.example.engine.LivePreviewOverrides
import com.example.engine.VideoEffectsBuilder
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.SelectionYellow
import com.example.ui.theme.WarmCoral
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

private data class OverlayStructuralKey(
    val uri: android.net.Uri,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val timelineStartMs: Long,
    val speedFactor: Float,
    val volume: Float,
    val muted: Boolean,
    val hasAudio: Boolean,
    val duckBackgroundAudio: Boolean,
    val duckingLevel: Float
)

private data class PreviewStructuralKey(
    val mode: EditorMode,
    val videoClips: List<com.example.data.model.TimelineVideoClip>,
    val audioClips: List<com.example.data.model.TimelineAudioClip>,
    val overlay: OverlayStructuralKey?,
    val textOverlays: List<com.example.data.model.TextOverlayItem>,
    val stickerOverlays: List<com.example.data.model.StickerOverlayItem>,
    val keyframeMotion: com.example.data.model.KeyframeMotionConfig,
    val aspectRatio: com.example.data.model.AspectRatioOption,
    val autoCornerCrop: Boolean,
    val cornerCropPercent: Float,
    val zoomScale: Float,
    val tiltDegrees: Float,
    val mirrorHorizontal: Boolean,
    val dynamicZoomPulse: Boolean,
    val autoBgRemoveMode: com.example.data.model.AutoBgRemoveMode,
    val audioMode: AudioTransformMode,
    val pitchFactor: Float,
    val noiseReductionEnabled: Boolean,
    val noiseReductionStrength: Float,
    val originalAudioVolume: Float,
    val audioDuckingEnabled: Boolean,
    val audioDuckingLevel: Float,
    val trimStartRatio: Float,
    val trimEndRatio: Float,
    val overlayText: String
)

private fun ProjectState.toStructuralKey(): PreviewStructuralKey {
    val cfg = editConfig
    return PreviewStructuralKey(
        mode = mode,
        videoClips = videoClips,
        audioClips = audioClips,
        overlay = overlayVideo?.let {
            OverlayStructuralKey(
                uri = it.uri,
                trimStartMs = it.trimStartMs,
                trimEndMs = it.trimEndMs,
                timelineStartMs = it.timelineStartMs,
                speedFactor = it.speedFactor,
                volume = it.volume,
                muted = it.muted,
                hasAudio = it.hasAudio,
                duckBackgroundAudio = it.duckBackgroundAudio,
                duckingLevel = it.duckingLevel
            )
        },
        textOverlays = textOverlays,
        stickerOverlays = stickerOverlays,
        keyframeMotion = keyframeMotion,
        aspectRatio = cfg.aspectRatio,
        autoCornerCrop = cfg.autoCornerCrop,
        cornerCropPercent = cfg.cornerCropPercent,
        zoomScale = cfg.zoomScale,
        tiltDegrees = cfg.tiltDegrees,
        mirrorHorizontal = cfg.mirrorHorizontal,
        dynamicZoomPulse = cfg.dynamicZoomPulse,
        autoBgRemoveMode = cfg.autoBgRemoveMode,
        audioMode = cfg.audioMode,
        pitchFactor = cfg.pitchFactor,
        noiseReductionEnabled = cfg.noiseReductionEnabled,
        noiseReductionStrength = cfg.noiseReductionStrength,
        originalAudioVolume = cfg.originalAudioVolume,
        audioDuckingEnabled = cfg.audioDuckingEnabled,
        audioDuckingLevel = cfg.audioDuckingLevel,
        trimStartRatio = cfg.trimStartRatio,
        trimEndRatio = cfg.trimEndRatio,
        overlayText = cfg.overlayText
    )
}

@OptIn(UnstableApi::class, ExperimentalApi::class)
@Composable
fun CompositionPreviewPlayer(
    project: ProjectState,
    applyEffects: Boolean,
    isRendering: Boolean,
    seekSignalMs: Long?,
    onSeekConsumed: () -> Unit,
    onPositionChanged: (Long) -> Unit,
    showBlurGuide: Boolean,
    onUpdateBlurBox: ((WatermarkBlurConfig) -> WatermarkBlurConfig) -> Unit,
    showStickerGuide: Boolean = false,
    onDragSelectedSticker: (Float, Float) -> Unit = { _, _ -> },
    showOverlayGuide: Boolean = false,
    onDragOverlayBox: (Float, Float) -> Unit = { _, _ -> },
    onScaleOverlayBox: (Float) -> Unit = { _ -> },
    currentPlayheadMs: Long = 0L,
    isPlaying: Boolean = true,
    onTogglePlayPause: (() -> Unit)? = null,
    showSelectionFrame: Boolean = false,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 9f / 16f
) {
    val context = LocalContext.current
    val latestOnPos by rememberUpdatedState(onPositionChanged)
    val latestPlayheadMs by rememberUpdatedState(currentPlayheadMs)
    val latestProject by rememberUpdatedState(project)

    // Immediately push visual-only GL params (filters, blur box, overlay position/scale/opacity/cutout/flip)
    // without recreating the media player or interrupting playback.
    SideEffect {
        LivePreviewOverrides.syncFromProject(project)
    }

    val structuralKey = remember(project) { project.toStructuralKey() }

    var previewFallbackRaw by remember(project.videoClips.map { it.uri }, applyEffects) {
        mutableStateOf(false)
    }
    var pendingComposition by remember { mutableStateOf<Composition?>(null) }
    var compRevision by remember { mutableIntStateOf(0) }

    val overlayNeedsAudio = project.overlayVideo?.let { !it.muted && it.hasAudio } == true
    val needsCompositionPlayer = applyEffects && !previewFallbackRaw && project.videoClips.isNotEmpty() && (
        project.videoClips.size > 1 ||
            project.audioClips.isNotEmpty() ||
            overlayNeedsAudio ||
            (project.mode == EditorMode.MANUAL && project.videoClips.any { it.speedCurve != SpeedCurvePreset.CONSTANT })
        )

    // Free all hardware video decoders while Transformer renders in background
    val activePlayerKey: Any = when {
        isRendering || project.videoClips.isEmpty() -> "suspended"
        needsCompositionPlayer && pendingComposition != null -> "comp_$compRevision"
        needsCompositionPlayer -> "raw_waiting"
        else -> "exo_single"
    }

    // Debounce structural composition builds ONLY when timeline/audio/structural items change
    LaunchedEffect(structuralKey, applyEffects, isRendering, previewFallbackRaw) {
        if (isRendering || latestProject.videoClips.isEmpty()) {
            pendingComposition = null
            return@LaunchedEffect
        }
        if (needsCompositionPlayer) {
            delay(260L)
            try {
                val built = CompositionBuilder.buildComposition(context, latestProject, forExport = false)
                pendingComposition = built
                compRevision++
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                pendingComposition = null
                previewFallbackRaw = true
            }
        } else {
            pendingComposition = null
        }
    }

    val player = remember(activePlayerKey) {
        when (activePlayerKey) {
            "suspended" -> null
            "exo_single", "raw_waiting" -> runCatching {
                ExoPlayer.Builder(context).build().apply {
                    repeatMode = Player.REPEAT_MODE_ALL
                    playWhenReady = isPlaying
                }
            }.getOrNull()
            else -> runCatching {
                CompositionPlayer.Builder(context)
                    .setVideoGraphFactory(SingleInputVideoGraph.Factory())
                    .build().apply {
                        repeatMode = Player.REPEAT_MODE_ALL
                        playWhenReady = isPlaying
                    }
            }.getOrNull()
        }
    }

    DisposableEffect(player) {
        val active = player ?: return@DisposableEffect onDispose {}
        val errorListener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (!previewFallbackRaw) {
                    previewFallbackRaw = true
                }
            }
        }
        active.addListener(errorListener)
        onDispose {
            runCatching { active.removeListener(errorListener) }
            runCatching { active.release() }
        }
    }

    // Configure ExoPlayer ONLY on structural changes (never on filter or overlay drag changes)
    LaunchedEffect(player, structuralKey, applyEffects, previewFallbackRaw, isRendering) {
        val exo = player as? ExoPlayer ?: return@LaunchedEffect
        val snap = latestProject
        if (isRendering || snap.videoClips.isEmpty()) return@LaunchedEffect

        if (!applyEffects || previewFallbackRaw) {
            try {
                exo.stop()
                exo.setVideoEffects(emptyList())
                exo.setMediaItems(snap.videoClips.map { MediaItem.fromUri(it.uri) })
                exo.setPlaybackSpeed(1f)
                exo.volume = 1f
                exo.prepare()
                if (latestPlayheadMs > 120L) {
                    exo.seekTo(latestPlayheadMs)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep UI alive even if media URI cannot be decoded
            }
            return@LaunchedEffect
        }

        if (!needsCompositionPlayer) {
            delay(180L)
            try {
                val latestSnap = latestProject
                val clip = latestSnap.videoClips.first()
                val config = latestSnap.editConfig
                val safeSourceDurMs = clip.sourceDurationMs.coerceAtLeast(300L)

                val mediaItemBuilder = MediaItem.Builder().setUri(clip.uri)
                if (latestSnap.mode == EditorMode.AUTO &&
                    (config.trimStartRatio > 0.01f || config.trimEndRatio < 0.99f)
                ) {
                    val startMs = (safeSourceDurMs * config.trimStartRatio.coerceIn(0f, 0.95f)).toLong()
                    val endMs = (safeSourceDurMs * config.trimEndRatio.coerceIn(0.05f, 1f)).toLong()
                        .coerceIn((startMs + 300L).coerceAtMost(safeSourceDurMs), safeSourceDurMs)
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(startMs)
                            .setEndPositionMs(endMs)
                            .build()
                    )
                } else if (clip.trimStartMs > 0L || clip.trimEndMs < safeSourceDurMs) {
                    val startMs = clip.trimStartMs.coerceIn(0L, (safeSourceDurMs - 250L).coerceAtLeast(0L))
                    val endMs = clip.trimEndMs.coerceIn((startMs + 250L).coerceAtMost(safeSourceDurMs), safeSourceDurMs)
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(startMs)
                            .setEndPositionMs(endMs)
                            .build()
                    )
                }

                val effects = VideoEffectsBuilder.buildGlobalVideoEffects(
                    config = config,
                    watermarkBlur = latestSnap.watermarkBlur,
                    overlayVideo = latestSnap.overlayVideo,
                    textOverlays = latestSnap.textOverlays,
                    stickerOverlays = latestSnap.stickerOverlays,
                    keyframeMotion = latestSnap.keyframeMotion,
                    totalDurationMs = latestSnap.totalVideoDurationMs,
                    context = context,
                    includeResolutionCap = false,
                    forPreview = true
                )

                val speed = if (latestSnap.mode == EditorMode.AUTO) {
                    config.speedFactor.coerceIn(0.5f, 2.0f)
                } else {
                    clip.speedFactor.coerceIn(0.5f, 2.0f)
                }

                exo.stop()
                exo.clearMediaItems()
                exo.setVideoEffects(effects)
                exo.setMediaItem(mediaItemBuilder.build())
                exo.setPlaybackSpeed(speed)
                exo.volume = if (config.audioMode == AudioTransformMode.MUTE_AUDIO) {
                    0f
                } else {
                    config.originalAudioVolume.coerceIn(0f, 1f)
                }
                exo.prepare()
                val restoreMs = latestPlayheadMs.coerceIn(0L, latestSnap.totalVideoDurationMs.coerceAtLeast(0L))
                if (restoreMs > 120L) {
                    exo.seekTo(restoreMs)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                previewFallbackRaw = true
            }
        }
    }

    // Prepare fresh CompositionPlayer once per debounced revision AND restore current playhead
    LaunchedEffect(player) {
        val compPlayer = player as? CompositionPlayer ?: return@LaunchedEffect
        val comp = pendingComposition ?: return@LaunchedEffect
        try {
            compPlayer.setComposition(comp)
            compPlayer.prepare()
            val restoreMs = latestPlayheadMs.coerceIn(0L, latestProject.totalVideoDurationMs.coerceAtLeast(0L))
            if (restoreMs > 120L) {
                compPlayer.seekTo(restoreMs)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            previewFallbackRaw = true
        }
    }

    // Smooth lightweight single-frame refresh when PAUSED and live GL visual parameters change
    val liveVisualSignature = remember(project) {
        listOf(
            project.editConfig.colorGrade,
            project.editConfig.visualStyle,
            project.editConfig.edgeStrength,
            project.editConfig.vignetteStrength,
            project.watermarkBlur,
            project.overlayVideo?.anchorX,
            project.overlayVideo?.anchorY,
            project.overlayVideo?.scale,
            project.overlayVideo?.opacity,
            project.overlayVideo?.mirrorHorizontal,
            project.overlayVideo?.autoBgRemove,
            project.overlayVideo?.chromaKeyEnabled,
            project.overlayVideo?.chromaKeyColor,
            project.overlayVideo?.chromaSimilarity,
            project.overlayVideo?.chromaSmoothness
        )
    }
    LaunchedEffect(player, isPlaying, liveVisualSignature) {
        val active = player ?: return@LaunchedEffect
        if (!isPlaying && applyEffects && !isRendering) {
            delay(75L)
            runCatching {
                val pos = active.currentPosition.coerceAtLeast(0L)
                active.seekTo(pos)
            }
        }
    }

    LaunchedEffect(player, seekSignalMs) {
        val target = seekSignalMs ?: return@LaunchedEffect
        val active = player ?: return@LaunchedEffect
        delay(35L)
        runCatching { active.seekTo(target) }
        onSeekConsumed()
    }

    LaunchedEffect(player, isPlaying) {
        val active = player ?: return@LaunchedEffect
        runCatching {
            if (active.playWhenReady != isPlaying) {
                active.playWhenReady = isPlaying
            }
        }
    }

    LaunchedEffect(player) {
        val active = player ?: return@LaunchedEffect
        while (isActive) {
            if (runCatching { active.isPlaying }.getOrDefault(false)) {
                latestOnPos(runCatching { active.currentPosition }.getOrDefault(0L).coerceAtLeast(0L))
            }
            delay(180L)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val safeAspect = aspectRatio.coerceIn(0.45f, 2.2f)
        val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
        val canvasSizeModifier = if (containerAspect > safeAspect) {
            Modifier.fillMaxHeight().aspectRatio(safeAspect)
        } else {
            Modifier.fillMaxWidth().aspectRatio(safeAspect)
        }

        BoxWithConstraints(
            modifier = canvasSizeModifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
                .border(
                    width = if (showSelectionFrame) 1.5.dp else 0.dp,
                    color = if (showSelectionFrame) SelectionYellow else Color.Transparent,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable(enabled = onTogglePlayPause != null) { onTogglePlayPause?.invoke() }
        ) {
            val boxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val boxHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

            if (isRendering) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = ElectricMint, modifier = Modifier.size(32.dp))
                    Text(
                        text = "Hardware encoding in progress…",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            } else if (player != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            this.player = player
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        if (view.player !== player) {
                            view.player = player
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Interactive Yellow Selection Frame around PiP Overlay (matching InShot reference)
            val overlay = project.overlayVideo
            if (!isRendering && showOverlayGuide && overlay != null && boxWidthPx > 0f && boxHeightPx > 0f) {
                val rect = com.example.engine.PipVideoGlEffect.computePipUvRect(
                    mainWidth = boxWidthPx.roundToInt().coerceAtLeast(1),
                    mainHeight = boxHeightPx.roundToInt().coerceAtLeast(1),
                    ovDisplayWidth = overlay.width,
                    ovDisplayHeight = overlay.height,
                    scale = overlay.scale,
                    anchorX = overlay.anchorX,
                    anchorY = overlay.anchorY
                )
                val ovW = ((rect[2] - rect[0]) * maxWidth.value).dp
                val ovH = ((rect[3] - rect[1]) * maxHeight.value).dp
                val ovLeftPx = rect[0] * boxWidthPx
                val ovTopPx = (1f - rect[3]) * boxHeightPx

                Box(
                    modifier = Modifier
                        .offset { IntOffset(ovLeftPx.roundToInt(), ovTopPx.roundToInt()) }
                        .size(width = ovW, height = ovH)
                        .border(2.dp, SelectionYellow, RoundedCornerShape(3.dp))
                        .pointerInput(overlay.uri) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxNdc = (dragAmount.x / boxWidthPx) * 2f
                                val dyNdc = -(dragAmount.y / boxHeightPx) * 2f
                                onDragOverlayBox(dxNdc, dyNdc)
                            }
                        }
                ) {
                    // Bottom-Right Resize Knob
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 6.dp, y = 6.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(SelectionYellow)
                            .border(1.5.dp, Color.Black, CircleShape)
                            .pointerInput(overlay.uri) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val delta = (dragAmount.x + dragAmount.y) / boxWidthPx.coerceAtLeast(1f)
                                    onScaleOverlayBox(1f + delta * 1.9f)
                                }
                            }
                    )
                }
            }

            // Draggable Watermark Blur Guide Box when Blur tool is enabled
            val blur = project.watermarkBlur
            if (!isRendering && showBlurGuide && blur.enabled && boxWidthPx > 0f && boxHeightPx > 0f) {
                val wDp = maxWidth * blur.boxWidth
                val hDp = maxHeight * blur.boxHeight
                val offsetX = (blur.centerX - blur.boxWidth / 2f) * boxWidthPx
                val offsetY = (blur.centerY - blur.boxHeight / 2f) * boxHeightPx

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                        .size(width = wDp, height = hDp)
                        .background(WarmCoral.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                        .border(1.5.dp, WarmCoral, RoundedCornerShape(6.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxNorm = dragAmount.x / boxWidthPx
                                val dyNorm = dragAmount.y / boxHeightPx
                                onUpdateBlurBox { cur ->
                                    cur.copy(
                                        centerX = (cur.centerX + dxNorm).coerceIn(0.08f, 0.92f),
                                        centerY = (cur.centerY + dyNorm).coerceIn(0.08f, 0.92f)
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "BLUR",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            // Draggable Sticker Placement Guide Box when Sticker tab is active
            val activeSticker = project.primarySticker
            if (!isRendering && showStickerGuide && activeSticker != null && boxWidthPx > 0f && boxHeightPx > 0f) {
                val guideW = maxWidth * (activeSticker.scale * 0.6f).coerceIn(0.16f, 0.45f)
                val guideH = maxHeight * (activeSticker.scale * 0.45f).coerceIn(0.14f, 0.35f)
                val centerNormX = (activeSticker.anchorX + 1f) * 0.5f
                val centerNormY = (1f - activeSticker.anchorY) * 0.5f
                val offsetX = centerNormX * boxWidthPx - with(LocalDensity.current) { guideW.toPx() } / 2f
                val offsetY = centerNormY * boxHeightPx - with(LocalDensity.current) { guideH.toPx() } / 2f

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                        .size(width = guideW, height = guideH)
                        .background(ElectricMint.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                        .border(1.5.dp, ElectricMint, RoundedCornerShape(8.dp))
                        .pointerInput(activeSticker.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxNdc = (dragAmount.x / boxWidthPx) * 2f
                                val dyNdc = -(dragAmount.y / boxHeightPx) * 2f
                                onDragSelectedSticker(dxNdc, dyNdc)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "DRAG",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}
