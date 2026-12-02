package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoEditConfig
import com.example.engine.VideoEffectsBuilder

import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.PlaybackException
import kotlinx.coroutines.CancellationException

@OptIn(UnstableApi::class)
@Composable
fun VideoPreviewPlayer(
    videoUri: Uri,
    editConfig: AutoEditConfig?,
    applyEffects: Boolean,
    modifier: Modifier = Modifier,
    durationMs: Long = 0L,
    autoPlay: Boolean = true,
    aspectRatio: Float = 16f / 9f
) {
    val context = LocalContext.current
    var playbackError by remember(videoUri) { mutableStateOf<String?>(null) }

    val exoPlayer = remember(videoUri) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            playWhenReady = autoPlay
        }
    }

    LaunchedEffect(videoUri, editConfig, applyEffects, durationMs) {
        playbackError = null
        try {
            val effects = if (applyEffects && editConfig != null) {
                VideoEffectsBuilder.buildPreviewVideoEffects(editConfig)
            } else {
                emptyList()
            }
            val mediaItemBuilder = MediaItem.Builder().setUri(videoUri)
            if (applyEffects && editConfig != null && durationMs > 1000L &&
                (editConfig.trimStartRatio > 0.01f || editConfig.trimEndRatio < 0.99f)
            ) {
                val startMs = (durationMs * editConfig.trimStartRatio.coerceIn(0f, 0.95f)).toLong()
                val endMs = (durationMs * editConfig.trimEndRatio.coerceIn(0.05f, 1f)).toLong()
                    .coerceIn((startMs + 500L).coerceAtMost(durationMs), durationMs)
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs)
                        .setEndPositionMs(endMs)
                        .build()
                )
            }
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.setVideoEffects(effects)
            exoPlayer.setMediaItem(mediaItemBuilder.build())
            if (applyEffects && editConfig != null) {
                exoPlayer.setPlaybackSpeed(editConfig.speedFactor.coerceIn(0.5f, 2.0f))
                exoPlayer.volume = if (editConfig.audioMode == AudioTransformMode.MUTE_AUDIO) 0f else 1f
            } else {
                exoPlayer.setPlaybackSpeed(1f)
                exoPlayer.volume = 1f
            }
            exoPlayer.prepare()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            playbackError = t.localizedMessage ?: "Unable to preview video"
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.localizedMessage ?: "Playback error"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            runCatching { exoPlayer.removeListener(listener) }
            runCatching { exoPlayer.release() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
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
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        playbackError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
            )
        }
    }
}
