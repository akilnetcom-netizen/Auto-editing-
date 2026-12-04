package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProjectState
import com.example.data.model.TimelineAudioClip
import com.example.data.model.TimelineVideoClip
import com.example.data.model.TransitionType
import com.example.engine.VideoMetadataInspector
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AudioTrackPurple
import com.example.ui.theme.AudioTrackPurpleDark
import com.example.ui.theme.AudioWaveformPink
import com.example.ui.theme.ProBackground
import com.example.ui.theme.ProTrackRailBg
import com.example.ui.theme.SelectionYellow
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.WarmCoral
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TimelineSelectionFocus {
    NONE,
    VIDEO,
    AUDIO
}

@Composable
fun TimelineEditorPanel(
    strings: UiStrings,
    project: ProjectState,
    playheadMs: Long,
    selectionFocus: TimelineSelectionFocus,
    onSelectionFocusChange: (TimelineSelectionFocus) -> Unit,
    onScrubPlayhead: (Long) -> Unit,
    onSelectVideoClip: (String) -> Unit,
    onCycleTransition: (String, TransitionType) -> Unit,
    onAddVideoClip: () -> Unit,
    onSelectAudioClip: (String) -> Unit,
    onDragAudioClip: (String, Long, Boolean) -> Unit,
    onPickAudioTrack: (Int) -> Unit,
    onPickOverlayVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = project.totalVideoDurationMs.coerceAtLeast(1000L)
    val density = LocalDensity.current
    val pxPerSecDp = 32.dp
    val pxPerSecPx = with(density) { pxPerSecDp.toPx() }.coerceAtLeast(8f)
    val scrollState = rememberScrollState()
    val latestOnScrub by rememberUpdatedState(onScrubPlayhead)
    val latestTotalMs by rememberUpdatedState(totalMs)

    val track0Clips = remember(project.audioClips) { project.audioClips.filter { it.trackIndex == 0 } }
    val track1Clips = remember(project.audioClips) { project.audioClips.filter { it.trackIndex == 1 } }

    // Sync programmatic playback -> scroll position
    LaunchedEffect(playheadMs, pxPerSecPx) {
        if (!scrollState.isScrollInProgress) {
            val targetPx = ((playheadMs.coerceIn(0L, totalMs) / 1000f) * pxPerSecPx).roundToInt()
            if (abs(scrollState.value - targetPx) > 4) {
                scrollState.scrollTo(targetPx)
            }
        }
    }

    // Sync user horizontal drag/fling -> playhead position
    LaunchedEffect(scrollState, pxPerSecPx) {
        snapshotFlow { scrollState.isScrollInProgress to scrollState.value }
            .collect { (scrolling, value) ->
                if (scrolling) {
                    val ms = ((value / pxPerSecPx) * 1000f).toLong().coerceIn(0L, latestTotalMs)
                    latestOnScrub(ms)
                }
            }
    }

    val trackLaneHeight = 36.dp
    val videoLaneHeight = 52.dp
    val laneSpacing = 4.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ProBackground)
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    trackLaneHeight + laneSpacing +
                        trackLaneHeight + laneSpacing +
                        videoLaneHeight + 18.dp
                )
        ) {
            // Fixed Left Track Speaker / Channel Rail (~44dp)
            Column(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .background(ProTrackRailBg)
                    .padding(top = 12.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(laneSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val t0Muted = track0Clips.isNotEmpty() && track0Clips.all { it.volume <= 0.01f }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackLaneHeight)
                        .clickable { onPickAudioTrack(0) }
                        .testTag("rail_audio_track_0"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (t0Muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = strings.timelineAudioTrack1,
                        tint = if (track0Clips.isNotEmpty()) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                val t1Muted = track1Clips.isNotEmpty() && track1Clips.all { it.volume <= 0.01f }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackLaneHeight)
                        .clickable { onPickAudioTrack(1) }
                        .testTag("rail_audio_track_1"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (t1Muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = strings.timelineAudioTrack2,
                        tint = if (track1Clips.isNotEmpty()) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Spacer aligning beside main video strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(videoLaneHeight)
                        .background(ProTrackRailBg.copy(alpha = 0.65f))
                )
            }

            // Center-Playhead Scrollable Tracks Container
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val viewportWidth = maxWidth
                val halfViewport = viewportWidth / 2
                val timelineSpanDp = ((totalMs / 1000f) * pxPerSecDp.value).dp.coerceAtLeast(140.dp)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(scrollState)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            onSelectionFocusChange(TimelineSelectionFocus.NONE)
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(start = halfViewport, end = halfViewport)
                            .width(timelineSpanDp + 72.dp),
                        verticalArrangement = Arrangement.spacedBy(laneSpacing)
                    ) {
                        // Subtle Time Ruler Row (e.g. 0s, 10s, 20s)
                        TimeTicksRow(
                            totalMs = totalMs,
                            pxPerSecDp = pxPerSecDp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        )

                        // Audio Track 0 (Purple Waveform Lane)
                        ProAudioLane(
                            clips = track0Clips,
                            selectedAudioId = project.primaryAudioClip?.id,
                            selectionActive = selectionFocus == TimelineSelectionFocus.AUDIO,
                            pxPerSecDp = pxPerSecDp,
                            pxPerSecPx = pxPerSecPx,
                            totalDurationMs = totalMs,
                            laneHeight = trackLaneHeight,
                            onSelectClip = { id ->
                                onSelectAudioClip(id)
                                onSelectionFocusChange(TimelineSelectionFocus.AUDIO)
                            },
                            onDragClip = onDragAudioClip,
                            onEmptyTap = { onPickAudioTrack(0) }
                        )

                        // Audio Track 1 (Purple Waveform Lane)
                        ProAudioLane(
                            clips = track1Clips,
                            selectedAudioId = project.primaryAudioClip?.id,
                            selectionActive = selectionFocus == TimelineSelectionFocus.AUDIO,
                            pxPerSecDp = pxPerSecDp,
                            pxPerSecPx = pxPerSecPx,
                            totalDurationMs = totalMs,
                            laneHeight = trackLaneHeight,
                            onSelectClip = { id ->
                                onSelectAudioClip(id)
                                onSelectionFocusChange(TimelineSelectionFocus.AUDIO)
                            },
                            onDragClip = onDragAudioClip,
                            onEmptyTap = { onPickAudioTrack(1) }
                        )

                        // Main Video Filmstrip + Transitions + White '+' Button
                        Row(
                            modifier = Modifier.height(videoLaneHeight),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            project.videoClips.forEachIndexed { index, clip ->
                                if (index > 0) {
                                    val hasTrans = clip.transitionIn != TransitionType.NONE
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (hasTrans) WarmCoral else Color(0xFF232630))
                                            .border(1.dp, StudioOutline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                val nextOrd = (clip.transitionIn.ordinal + 1) % TransitionType.entries.size
                                                onCycleTransition(clip.id, TransitionType.entries[nextOrd])
                                            }
                                            .testTag("transition_pill_$index"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesomeMotion,
                                            contentDescription = strings.transitionTitle,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                val isSelected = selectionFocus == TimelineSelectionFocus.VIDEO &&
                                    clip.id == project.primaryClip?.id
                                val clipWidthDp = ((clip.effectiveDurationMs / 1000f) * pxPerSecDp.value)
                                    .dp.coerceAtLeast(68.dp)

                                VideoFilmstripClipBox(
                                    clip = clip,
                                    width = clipWidthDp,
                                    height = videoLaneHeight,
                                    isSelected = isSelected,
                                    onClick = {
                                        onSelectVideoClip(clip.id)
                                        onSelectionFocusChange(TimelineSelectionFocus.VIDEO)
                                    },
                                    modifier = Modifier.testTag("video_clip_$index")
                                )
                            }

                            // Crisp White Rounded '+' Button at the end of strip
                            Box(
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color.White)
                                    .clickable(onClick = onAddVideoClip)
                                    .testTag("timeline_add_video_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.addClipButton,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Fixed Vertical White Playhead Line Down Exact Horizontal Center
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .background(Color.White)
                )
            }
        }

        // Compact PiP Indicator Pill Only When An Overlay Video Exists
        val overlay = project.overlayVideo
        if (overlay != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF191C24))
                    .clickable(onClick = onPickOverlayVideo)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = AmberGold, modifier = Modifier.size(13.dp))
                    Text(
                        text = "${overlay.displayName}${if (overlay.chromaKeyEnabled) " • Chroma" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${(overlay.scale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold
                )
            }
        }
    }
}

@Composable
private fun TimeTicksRow(
    totalMs: Long,
    pxPerSecDp: Dp,
    modifier: Modifier = Modifier
) {
    val totalSecs = (totalMs / 1000L).toInt().coerceAtLeast(1)
    Box(modifier = modifier) {
        for (sec in 10..totalSecs step 10) {
            val xDp = (sec * pxPerSecDp.value).dp
            Text(
                text = "${sec}s",
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.28f),
                modifier = Modifier.offset(x = xDp)
            )
        }
    }
}

@Composable
private fun ProAudioLane(
    clips: List<TimelineAudioClip>,
    selectedAudioId: String?,
    selectionActive: Boolean,
    pxPerSecDp: Dp,
    pxPerSecPx: Float,
    totalDurationMs: Long,
    laneHeight: Dp,
    onSelectClip: (String) -> Unit,
    onDragClip: (String, Long, Boolean) -> Unit,
    onEmptyTap: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(laneHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF111319))
            .clickable(onClick = onEmptyTap)
    ) {
        clips.forEach { clip ->
            val context = LocalContext.current
            val peaks by produceWaveformPeaks(context = context, clip = clip)
            val isSelected = selectionActive && clip.id == selectedAudioId
            val xOffsetDp = ((clip.timelineStartMs / 1000f) * pxPerSecDp.value).dp
            val clipWidthDp = ((clip.effectiveDurationMs / 1000f) * pxPerSecDp.value).dp.coerceAtLeast(64.dp)

            val latestStartMs by rememberUpdatedState(clip.timelineStartMs)
            var dragAccumPx by remember(clip.id) { mutableFloatStateOf(0f) }

            Row(
                modifier = Modifier
                    .offset(x = xOffsetDp)
                    .width(clipWidthDp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) AudioTrackPurple else AudioTrackPurpleDark.copy(alpha = 0.92f))
                    .border(
                        width = if (isSelected) 2.dp else 0.dp,
                        color = if (isSelected) SelectionYellow else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onSelectClip(clip.id) }
                    .pointerInput(clip.id, totalDurationMs, pxPerSecPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragAccumPx = 0f
                                onSelectClip(clip.id)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumPx += dragAmount
                                val deltaMs = ((dragAccumPx / pxPerSecPx) * 1000f).toLong()
                                if (abs(deltaMs) >= 80L) {
                                    onDragClip(clip.id, (latestStartMs + deltaMs).coerceAtLeast(0L), false)
                                    dragAccumPx = 0f
                                }
                            },
                            onDragEnd = {
                                onDragClip(clip.id, latestStartMs, true)
                            }
                        )
                    }
            ) {
                // Yellow Left Trim/Move Pill Handle when selected (matching screenshot 3 & 4)
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .fillMaxHeight()
                            .background(SelectionYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(Color.Black)
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Waveform Peak Spikes along Top Half
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barCount = peaks.size.coerceAtLeast(1)
                        val stepX = size.width / barCount.toFloat()
                        val maxSpikeH = size.height * 0.42f
                        peaks.forEachIndexed { idx, amp ->
                            val x = idx * stepX + stepX * 0.5f
                            val h = (amp * maxSpikeH).coerceAtLeast(2f)
                            drawLine(
                                color = AudioWaveformPink,
                                start = Offset(x, 0f),
                                end = Offset(x, h),
                                strokeWidth = (stepX * 0.65f).coerceIn(1.5f, 4f)
                            )
                        }
                    }

                    Text(
                        text = clip.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoFilmstripClipBox(
    clip: TimelineVideoClip,
    width: Dp,
    height: Dp,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val frameCount = ((width.value / 42f).roundToInt()).coerceIn(3, 12)
    var frames by remember(clip.uri, clip.trimStartMs, clip.trimEndMs) {
        mutableStateOf<List<Bitmap>>(emptyList())
    }

    LaunchedEffect(clip.uri, clip.trimStartMs, clip.trimEndMs, frameCount) {
        frames = VideoMetadataInspector.extractThumbnailStrip(
            context = context,
            uri = clip.uri,
            trimStartMs = clip.trimStartMs,
            trimEndMs = clip.trimEndMs,
            frameCount = frameCount
        )
    }

    val durationText = remember(clip.effectiveDurationMs) {
        String.format(Locale.US, "%.1fs", clip.effectiveDurationMs / 1000f)
    }

    Row(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF1F222C))
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) SelectionYellow else Color.Transparent,
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Yellow Left Handle When Video Clip Selected (Screenshot 5)
        if (isSelected) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(SelectionYellow),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color.Black)
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (frames.isNotEmpty()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        frames.forEach { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color(0xFF252834)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = clip.displayName,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
                // Subtle purple bottom underline bar (visible in screenshots)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(AudioTrackPurpleDark.copy(alpha = 0.85f))
                )
            }

            // Duration Badge ("45.3s") Top-Left
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = durationText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun produceWaveformPeaks(
    context: android.content.Context,
    clip: TimelineAudioClip
): androidx.compose.runtime.State<List<Float>> {
    val state = remember(clip.id, clip.uri) {
        mutableStateOf(
            List(32) { idx ->
                (0.32f + 0.55f * kotlin.math.abs(kotlin.math.sin(idx * 0.75)).toFloat()).coerceIn(0.2f, 0.95f)
            }
        )
    }
    LaunchedEffect(clip.uri) {
        state.value = VideoMetadataInspector.extractWaveformPeaks(context, clip.uri, barCount = 36)
    }
    return state
}
