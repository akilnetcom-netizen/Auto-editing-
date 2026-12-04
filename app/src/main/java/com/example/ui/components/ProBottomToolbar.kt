package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Filter
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProjectState
import com.example.ui.strings.UiStrings
import com.example.ui.theme.ProToolbarBg
import com.example.ui.theme.SelectionYellow
import com.example.ui.theme.StudioOutline
import kotlin.math.abs

@Composable
fun ProBottomToolbar(
    strings: UiStrings,
    project: ProjectState,
    selectionFocus: TimelineSelectionFocus,
    activePanel: ProToolPanel,
    onClearSelectionFocus: () -> Unit,
    onTogglePanel: (ProToolPanel) -> Unit,
    onSplitVideo: () -> Unit,
    onDuplicateVideo: () -> Unit,
    onDeleteVideo: () -> Unit,
    onSplitAudio: () -> Unit,
    onToggleAudioTrack: () -> Unit,
    onToggleSelectedAudioNoiseClean: () -> Unit,
    onDuplicateAudio: () -> Unit,
    onDeleteAudio: () -> Unit,
    onOverlayRootClick: () -> Unit = { onTogglePanel(ProToolPanel.OVERLAY_PIP) },
    onSplitOverlay: () -> Unit = {},
    onFlipOverlay: () -> Unit = {},
    onReplaceOverlay: () -> Unit = {},
    onDeleteOverlay: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ProToolbarBg)
    ) {
        HorizontalDivider(color = StudioOutline.copy(alpha = 0.45f), thickness = 0.8.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionFocus != TimelineSelectionFocus.NONE) {
                IconButton(
                    onClick = onClearSelectionFocus,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toolbar_back_to_root")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = strings.cancelAction,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when (selectionFocus) {
                    TimelineSelectionFocus.NONE -> {
                        ToolbarItemButton(
                            icon = Icons.Rounded.MusicNote,
                            label = strings.proToolAudio,
                            selected = activePanel == ProToolPanel.AUDIO_MIX,
                            hasDot = project.audioClips.isNotEmpty(),
                            onClick = { onTogglePanel(ProToolPanel.AUDIO_MIX) },
                            tag = "pro_tool_audio"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.TextFields,
                            label = strings.proToolText,
                            selected = activePanel == ProToolPanel.TEXT_OVERLAY,
                            hasDot = project.textOverlays.isNotEmpty(),
                            onClick = { onTogglePanel(ProToolPanel.TEXT_OVERLAY) },
                            tag = "pro_tool_text"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Mic,
                            label = strings.proToolVoice,
                            selected = activePanel == ProToolPanel.VOICE_MIC,
                            hasDot = project.audioClips.any { it.isVoiceover },
                            onClick = { onTogglePanel(ProToolPanel.VOICE_MIC) },
                            tag = "pro_tool_voice"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Layers,
                            label = strings.proToolOverlay,
                            selected = activePanel == ProToolPanel.OVERLAY_PIP,
                            hasDot = project.overlayVideo != null,
                            onClick = onOverlayRootClick,
                            tag = "pro_tool_overlay"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.PersonRemove,
                            label = strings.proToolCutout,
                            selected = activePanel == ProToolPanel.CUTOUT_BG,
                            hasDot = project.editConfig.autoBgRemoveMode != com.example.data.model.AutoBgRemoveMode.NONE,
                            onClick = { onTogglePanel(ProToolPanel.CUTOUT_BG) },
                            tag = "pro_tool_cutout"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Filter,
                            label = strings.proToolFilters,
                            selected = activePanel == ProToolPanel.FILTERS_GRADE,
                            hasDot = project.editConfig.colorGrade != com.example.data.model.ColorGradePreset.NATURAL,
                            onClick = { onTogglePanel(ProToolPanel.FILTERS_GRADE) },
                            tag = "pro_tool_filters"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.AutoFixHigh,
                            label = strings.proToolEffects,
                            selected = activePanel == ProToolPanel.EFFECTS_CARTOON,
                            hasDot = project.editConfig.visualStyle != com.example.data.model.VisualStylePreset.NONE ||
                                project.keyframeMotion.preset != com.example.data.model.KeyframeMotionPreset.NONE,
                            onClick = { onTogglePanel(ProToolPanel.EFFECTS_CARTOON) },
                            tag = "pro_tool_effects"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Tune,
                            label = strings.proToolAdjust,
                            selected = activePanel == ProToolPanel.ADJUST_TRANSFORM,
                            hasDot = project.editConfig.autoCornerCrop || project.editConfig.mirrorHorizontal,
                            onClick = { onTogglePanel(ProToolPanel.ADJUST_TRANSFORM) },
                            tag = "pro_tool_adjust"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.EmojiEmotions,
                            label = strings.proToolSticker,
                            selected = activePanel == ProToolPanel.STICKERS_LOGO,
                            hasDot = project.stickerOverlays.isNotEmpty(),
                            onClick = { onTogglePanel(ProToolPanel.STICKERS_LOGO) },
                            tag = "pro_tool_sticker"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.GraphicEq,
                            label = strings.proToolSfx,
                            selected = activePanel == ProToolPanel.SFX_PACK,
                            hasDot = false,
                            onClick = { onTogglePanel(ProToolPanel.SFX_PACK) },
                            tag = "pro_tool_sfx"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.BlurOn,
                            label = strings.proToolBlur,
                            selected = activePanel == ProToolPanel.BLUR_MASK,
                            hasDot = project.watermarkBlur.enabled,
                            onClick = { onTogglePanel(ProToolPanel.BLUR_MASK) },
                            tag = "pro_tool_blur"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.AutoAwesome,
                            label = strings.proToolPresets,
                            selected = activePanel == ProToolPanel.PROJECT_MODE,
                            hasDot = false,
                            onClick = { onTogglePanel(ProToolPanel.PROJECT_MODE) },
                            tag = "pro_tool_presets"
                        )
                    }

                    TimelineSelectionFocus.OVERLAY -> {
                        val ov = project.overlayVideo
                        ToolbarItemButton(
                            icon = Icons.Rounded.ContentCut,
                            label = strings.proToolSplit,
                            selected = false,
                            hasDot = false,
                            onClick = onSplitOverlay,
                            tag = "overlay_tool_split"
                        )
                        ToolbarItemButton(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = strings.proToolVolume,
                            selected = activePanel == ProToolPanel.OVERLAY_VOLUME,
                            hasDot = ov != null && !ov.muted && ov.volume > 0.02f,
                            onClick = { onTogglePanel(ProToolPanel.OVERLAY_VOLUME) },
                            tag = "overlay_tool_volume"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.GraphicEq,
                            label = strings.proToolFadeDuck,
                            selected = activePanel == ProToolPanel.OVERLAY_DUCKING,
                            hasDot = ov?.duckBackgroundAudio == true && ov.muted.not(),
                            onClick = { onTogglePanel(ProToolPanel.OVERLAY_DUCKING) },
                            tag = "overlay_tool_ducking"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Speed,
                            label = strings.proToolSpeed,
                            selected = activePanel == ProToolPanel.OVERLAY_SPEED,
                            hasDot = ov != null && (abs(ov.speedFactor - 1f) > 0.02f || ov.trimStartMs > 0L || ov.trimEndMs < ov.sourceDurationMs),
                            onClick = { onTogglePanel(ProToolPanel.OVERLAY_SPEED) },
                            tag = "overlay_tool_speed"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.PersonRemove,
                            label = strings.proToolCutout,
                            selected = activePanel == ProToolPanel.OVERLAY_CUTOUT,
                            hasDot = ov?.autoBgRemove == true || ov?.chromaKeyEnabled == true,
                            onClick = { onTogglePanel(ProToolPanel.OVERLAY_CUTOUT) },
                            tag = "overlay_tool_cutout"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Opacity,
                            label = strings.proToolOpacity,
                            selected = activePanel == ProToolPanel.OVERLAY_OPACITY,
                            hasDot = ov != null && ov.opacity < 0.99f,
                            onClick = { onTogglePanel(ProToolPanel.OVERLAY_OPACITY) },
                            tag = "overlay_tool_opacity"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Flip,
                            label = strings.proToolFlip,
                            selected = false,
                            hasDot = ov?.mirrorHorizontal == true,
                            onClick = onFlipOverlay,
                            tag = "overlay_tool_flip"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.SwapHoriz,
                            label = strings.proToolReplace,
                            selected = false,
                            hasDot = false,
                            onClick = onReplaceOverlay,
                            tag = "overlay_tool_replace"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.DeleteOutline,
                            label = strings.proToolDelete,
                            selected = false,
                            hasDot = false,
                            onClick = onDeleteOverlay,
                            tag = "overlay_tool_delete"
                        )
                    }

                    TimelineSelectionFocus.AUDIO -> {
                        val audio = project.primaryAudioClip
                        ToolbarItemButton(
                            icon = Icons.Rounded.ContentCut,
                            label = strings.proToolSplit,
                            selected = false,
                            hasDot = false,
                            onClick = onSplitAudio,
                            tag = "audio_tool_split"
                        )
                        ToolbarItemButton(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = strings.proToolVolume,
                            selected = activePanel == ProToolPanel.CLIP_VOLUME,
                            hasDot = audio != null && abs(audio.volume - 1.0f) > 0.03f,
                            onClick = { onTogglePanel(ProToolPanel.CLIP_VOLUME) },
                            tag = "audio_tool_volume"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.GraphicEq,
                            label = strings.proToolFadeDuck,
                            selected = activePanel == ProToolPanel.CLIP_DUCKING,
                            hasDot = project.editConfig.audioDuckingEnabled,
                            onClick = { onTogglePanel(ProToolPanel.CLIP_DUCKING) },
                            tag = "audio_tool_ducking"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.WaterDrop,
                            label = strings.proToolNoiseClean,
                            selected = false,
                            hasDot = audio?.noiseReduction == true,
                            onClick = onToggleSelectedAudioNoiseClean,
                            tag = "audio_tool_noise"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.SwapVert,
                            label = strings.proToolTrackSwitch,
                            selected = false,
                            hasDot = audio?.trackIndex == 1,
                            onClick = onToggleAudioTrack,
                            tag = "audio_tool_track"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.ContentCopy,
                            label = strings.proToolCopy,
                            selected = false,
                            hasDot = false,
                            onClick = onDuplicateAudio,
                            tag = "audio_tool_copy"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.DeleteOutline,
                            label = strings.proToolDelete,
                            selected = false,
                            hasDot = false,
                            onClick = onDeleteAudio,
                            tag = "audio_tool_delete"
                        )
                    }

                    TimelineSelectionFocus.VIDEO -> {
                        val clip = project.primaryClip
                        ToolbarItemButton(
                            icon = Icons.Rounded.ContentCut,
                            label = strings.proToolSplit,
                            selected = false,
                            hasDot = false,
                            onClick = onSplitVideo,
                            tag = "video_tool_split"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.AutoFixHigh,
                            label = strings.proToolEffects,
                            selected = activePanel == ProToolPanel.EFFECTS_CARTOON,
                            hasDot = project.editConfig.visualStyle != com.example.data.model.VisualStylePreset.NONE,
                            onClick = { onTogglePanel(ProToolPanel.EFFECTS_CARTOON) },
                            tag = "video_tool_effects"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Tune,
                            label = strings.proToolAdjust,
                            selected = activePanel == ProToolPanel.ADJUST_TRANSFORM,
                            hasDot = project.editConfig.autoCornerCrop || project.editConfig.mirrorHorizontal,
                            onClick = { onTogglePanel(ProToolPanel.ADJUST_TRANSFORM) },
                            tag = "video_tool_adjust"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Filter,
                            label = strings.proToolFilters,
                            selected = activePanel == ProToolPanel.FILTERS_GRADE,
                            hasDot = project.editConfig.colorGrade != com.example.data.model.ColorGradePreset.NATURAL,
                            onClick = { onTogglePanel(ProToolPanel.FILTERS_GRADE) },
                            tag = "video_tool_filters"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Speed,
                            label = strings.proToolSpeed,
                            selected = activePanel == ProToolPanel.CLIP_SPEED,
                            hasDot = clip != null && (abs(clip.speedFactor - 1f) > 0.02f ||
                                clip.speedCurve != com.example.data.model.SpeedCurvePreset.CONSTANT),
                            onClick = { onTogglePanel(ProToolPanel.CLIP_SPEED) },
                            tag = "video_tool_speed"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.Tune,
                            label = strings.proToolTrim,
                            selected = activePanel == ProToolPanel.CLIP_TRIM,
                            hasDot = false,
                            onClick = { onTogglePanel(ProToolPanel.CLIP_TRIM) },
                            tag = "video_tool_trim"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.ViewInAr,
                            label = strings.proToolTransition,
                            selected = activePanel == ProToolPanel.CLIP_TRANSITION,
                            hasDot = clip?.transitionIn != null && clip.transitionIn != com.example.data.model.TransitionType.NONE,
                            onClick = { onTogglePanel(ProToolPanel.CLIP_TRANSITION) },
                            tag = "video_tool_trans"
                        )
                        ToolbarItemButton(
                            icon = Icons.Rounded.ContentCopy,
                            label = strings.proToolCopy,
                            selected = false,
                            hasDot = false,
                            onClick = onDuplicateVideo,
                            tag = "video_tool_copy"
                        )
                        if (project.videoClips.size > 1) {
                            ToolbarItemButton(
                                icon = Icons.Rounded.DeleteOutline,
                                label = strings.proToolDelete,
                                selected = false,
                                hasDot = false,
                                onClick = onDeleteVideo,
                                tag = "video_tool_delete"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarItemButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    hasDot: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val tint = if (selected) SelectionYellow else Color.White.copy(alpha = 0.90f)
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (hasDot) SelectionYellow else Color.Transparent)
        )
    }
}
