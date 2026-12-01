package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.media3.common.Player
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MultipleInputVideoGraph
import androidx.media3.effect.SingleInputVideoGraph
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.ProjectState
import com.example.data.model.WatermarkBlurConfig
import com.example.engine.CompositionBuilder
import com.example.ui.theme.WarmCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@OptIn(UnstableApi::class, ExperimentalApi::class)
@Composable
fun CompositionPreviewPlayer(
    project: ProjectState,
    applyEffects: Boolean,
    seekSignalMs: Long?,
    onSeekConsumed: () -> Unit,
    onPositionChanged: (Long) -> Unit,
    showBlurGuide: Boolean,
    onUpdateBlurBox: ((WatermarkBlurConfig) -> WatermarkBlurConfig) -> Unit,
    showStickerGuide: Boolean = false,
    onDragSelectedSticker: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 9f
) {
    val context = LocalContext.current
    val hasOverlayVideo = project.overlayVideo != null && applyEffects
    val latestOnPos by rememberUpdatedState(onPositionChanged)

    var activePlayer by remember { mutableStateOf<Player?>(null) }

    // Recreate player only when switching between ExoPlayer (original), SingleInput, or MultipleInput CompositionPlayer
    val playerModeKey = when {
        !applyEffects -> "raw_exo"
        hasOverlayVideo -> "comp_multi"
        else -> "comp_single"
    }

    val player = remember(playerModeKey) {
        when (playerModeKey) {
            "raw_exo" -> ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
            }
            "comp_multi" -> CompositionPlayer.Builder(context)
                .setVideoGraphFactory(MultipleInputVideoGraph.Factory())
                .build()
                .apply {
                    repeatMode = Player.REPEAT_MODE_ALL
                    playWhenReady = true
                }
            else -> CompositionPlayer.Builder(context)
                .setVideoGraphFactory(SingleInputVideoGraph.Factory())
                .build()
                .apply {
                    repeatMode = Player.REPEAT_MODE_ALL
                    playWhenReady = true
                }
        }.also { activePlayer = it }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
            if (activePlayer === player) activePlayer = null
        }
    }

    LaunchedEffect(player, project, applyEffects) {
        if (project.videoClips.isEmpty()) return@LaunchedEffect
        if (!applyEffects) {
            val exo = player as? ExoPlayer ?: return@LaunchedEffect
            exo.stop()
            exo.setMediaItems(project.videoClips.map { MediaItem.fromUri(it.uri) })
            exo.prepare()
        } else {
            val compPlayer = player as? CompositionPlayer ?: return@LaunchedEffect
            val composition = CompositionBuilder.buildComposition(context, project, forExport = false)
            compPlayer.setComposition(composition)
            compPlayer.prepare()
        }
    }

    LaunchedEffect(player, seekSignalMs) {
        val target = seekSignalMs ?: return@LaunchedEffect
        runCatching { player.seekTo(target) }
        onSeekConsumed()
    }

    LaunchedEffect(player) {
        while (isActive) {
            if (player.isPlaying) {
                latestOnPos(player.currentPosition.coerceAtLeast(0L))
            }
            delay(200L)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
    ) {
        val boxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val boxHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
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

        // Draggable Watermark Blur Guide Box when Blur tool is enabled
        val blur = project.watermarkBlur
        if (showBlurGuide && blur.enabled && boxWidthPx > 0f && boxHeightPx > 0f) {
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
        if (showStickerGuide && activeSticker != null && boxWidthPx > 0f && boxHeightPx > 0f) {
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
                    .background(com.example.ui.theme.ElectricMint.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                    .border(1.5.dp, com.example.ui.theme.ElectricMint, RoundedCornerShape(8.dp))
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
