package com.example.ui.components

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.ProjectState
import com.example.data.model.TimelineAudioClip
import com.example.data.model.TransitionType
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioBlueContainer
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral
import com.example.ui.theme.WarmCoralContainer
import kotlin.math.roundToInt

@Composable
fun TimelineEditorPanel(
    strings: UiStrings,
    project: ProjectState,
    playheadMs: Long,
    onScrubPlayhead: (Long) -> Unit,
    onSelectVideoClip: (String) -> Unit,
    onCycleTransition: (String, TransitionType) -> Unit,
    onAddVideoClip: () -> Unit,
    onSelectAudioClip: (String) -> Unit,
    onDragAudioClip: (String, Long, Boolean) -> Unit,
    onToggleAudioTrack: (String) -> Unit,
    onPickAudioTrack: (Int) -> Unit,
    onPickOverlayVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = project.totalVideoDurationMs.coerceAtLeast(1000L)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutline, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Playhead Scrubber Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDuration(playheadMs),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = ElectricMint
            )
            Text(
                text = "${project.videoClips.size} clips • ${formatDuration(totalMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Slider(
            value = (playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
            onValueChange = { ratio ->
                onScrubPlayhead((ratio * totalMs).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = ElectricMint,
                activeTrackColor = ElectricMint,
                inactiveTrackColor = StudioOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .testTag("timeline_playhead_slider")
        )

        // 1. Video Track (Clips + Transitions + Add Clip)
        TrackLabelRow(icon = Icons.Rounded.Movie, title = strings.timelineVideoTrack, tint = ElectricMint)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            project.videoClips.forEachIndexed { index, clip ->
                if (index > 0) {
                    val hasTrans = clip.transitionIn != TransitionType.NONE
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (hasTrans) WarmCoralContainer else StudioSurfaceHighlight)
                            .border(
                                1.dp,
                                if (hasTrans) WarmCoral else StudioOutline,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                val nextOrd = (clip.transitionIn.ordinal + 1) % TransitionType.entries.size
                                onCycleTransition(clip.id, TransitionType.entries[nextOrd])
                            }
                            .padding(horizontal = 7.dp, vertical = 10.dp)
                            .testTag("transition_pill_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesomeMotion,
                            contentDescription = strings.transitionTitle,
                            tint = if (hasTrans) WarmCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                val isSelected = clip.id == project.primaryClip?.id
                val clipWidthDp = ((clip.effectiveDurationMs.toFloat() / 1000f) * 8f)
                    .coerceIn(76f, 180f).dp
                Column(
                    modifier = Modifier
                        .width(clipWidthDp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) ElectricMintContainer else StudioSurfaceHighlight)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) ElectricMint else StudioOutline,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectVideoClip(clip.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("video_clip_$index")
                ) {
                    Text(
                        text = clip.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val speedLabel = if (clip.speedCurve == com.example.data.model.SpeedCurvePreset.CONSTANT) {
                        "${"%.1f".format(clip.speedFactor)}x"
                    } else {
                        "Ramp"
                    }
                    Text(
                        text = "${formatDuration(clip.effectiveDurationMs)} • $speedLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) ElectricMint else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioSurfaceHighlight)
                    .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    .clickable(onClick = onAddVideoClip)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("timeline_add_video_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricMint, modifier = Modifier.size(16.dp))
                    Text(
                        text = strings.addClipButton,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricMint
                    )
                }
            }
        }

        // 2. Overlay Video PiP Track
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioSurfaceHighlight)
                .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                .clickable(onClick = onPickOverlayVideo)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = AmberGold, modifier = Modifier.size(15.dp))
                Text(
                    text = project.overlayVideo?.let {
                        val chromaTag = if (it.chromaKeyEnabled) " • Chroma" else ""
                        "${it.displayName}$chromaTag"
                    } ?: strings.pickOverlayVideoBtn,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (project.overlayVideo != null) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (project.overlayVideo != null) {
                Text(
                    text = "${(project.overlayVideo.scale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold
                )
            }
        }

        // 3. Draggable Multi-Track Audio Lanes (Track 0 & Track 1 — side-by-side AND layered)
        AudioLaneRow(
            title = strings.timelineAudioTrack1,
            trackIndex = 0,
            clips = project.audioClips.filter { it.trackIndex == 0 },
            selectedAudioId = project.primaryAudioClip?.id,
            totalDurationMs = totalMs,
            accent = StudioBlue,
            accentBg = StudioBlueContainer,
            onSelectClip = onSelectAudioClip,
            onDragClip = onDragAudioClip,
            onToggleTrack = onToggleAudioTrack,
            onAddAudio = { onPickAudioTrack(0) }
        )

        AudioLaneRow(
            title = strings.timelineAudioTrack2,
            trackIndex = 1,
            clips = project.audioClips.filter { it.trackIndex == 1 },
            selectedAudioId = project.primaryAudioClip?.id,
            totalDurationMs = totalMs,
            accent = WarmCoral,
            accentBg = WarmCoralContainer,
            onSelectClip = onSelectAudioClip,
            onDragClip = onDragAudioClip,
            onToggleTrack = onToggleAudioTrack,
            onAddAudio = { onPickAudioTrack(1) }
        )

        Text(
            text = strings.dragAudioHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TrackLabelRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AudioLaneRow(
    title: String,
    trackIndex: Int,
    clips: List<TimelineAudioClip>,
    selectedAudioId: String?,
    totalDurationMs: Long,
    accent: Color,
    accentBg: Color,
    onSelectClip: (String) -> Unit,
    onDragClip: (String, Long, Boolean) -> Unit,
    onToggleTrack: (String) -> Unit,
    onAddAudio: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackLabelRow(
                icon = if (trackIndex == 1) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
                title = title,
                tint = accent
            )
            Text(
                text = "+ Audio",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAddAudio)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("add_audio_track_$trackIndex")
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioSurfaceHighlight)
                .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
        ) {
            val laneWidthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)

            clips.forEach { clip ->
                val isSelected = clip.id == selectedAudioId
                val safeTotalMs = totalDurationMs.coerceAtLeast(1L)
                val startRatio = (clip.timelineStartMs.toFloat() / safeTotalMs.toFloat()).coerceIn(0f, 0.88f)
                val maxDurRatio = (1f - startRatio).coerceAtLeast(0.12f)
                val durRatio = (clip.effectiveDurationMs.toFloat() / safeTotalMs.toFloat()).coerceIn(0.12f, maxDurRatio)
                val latestStartMs by rememberUpdatedState(clip.timelineStartMs)
                var dragAccumPx by remember(clip.id) { mutableFloatStateOf(0f) }

                val clipWidthDp = maxWidth * durRatio
                val xOffsetPx = startRatio * laneWidthPx

                Row(
                    modifier = Modifier
                        .offset { IntOffset(xOffsetPx.roundToInt(), 0) }
                        .width(clipWidthDp)
                        .fillMaxHeight()
                        .padding(2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) accentBg else accentBg.copy(alpha = 0.6f))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else accent.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectClip(clip.id) }
                        .pointerInput(clip.id, totalDurationMs, laneWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragAccumPx = 0f
                                    onSelectClip(clip.id)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumPx += dragAmount
                                    val deltaMs = ((dragAccumPx / laneWidthPx) * totalDurationMs).toLong()
                                    if (kotlin.math.abs(deltaMs) >= 100L) {
                                        onDragClip(clip.id, (latestStartMs + deltaMs).coerceAtLeast(0L), false)
                                        dragAccumPx = 0f
                                    }
                                },
                                onDragEnd = {
                                    onDragClip(clip.id, latestStartMs, true)
                                }
                            )
                        }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = clip.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { onToggleTrack(clip.id) }
                        )
                    }
                }
            }
        }
    }
}
