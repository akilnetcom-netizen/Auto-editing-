package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.RenderedClipEntity
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoBgRemoveMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.BuiltInStickerType
import com.example.data.model.ChromaKeyColor
import com.example.data.model.ColorGradePreset
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.EditorMode
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.RenderState
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TransitionType
import com.example.data.model.VisualStylePreset
import com.example.data.model.WatermarkBlurConfig
import com.example.engine.BuiltInSfxType
import com.example.engine.VoiceRecordingState
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ProPanelSurface
import com.example.ui.theme.SelectionYellow
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral
import com.example.ui.theme.WarmCoralContainer
import java.util.Locale

enum class ProToolPanel {
    NONE,
    PROJECT_MODE,
    AUDIO_MIX,
    TEXT_OVERLAY,
    VOICE_MIC,
    OVERLAY_PIP,
    OVERLAY_VOLUME,
    OVERLAY_DUCKING,
    OVERLAY_SPEED,
    OVERLAY_CUTOUT,
    OVERLAY_OPACITY,
    CUTOUT_BG,
    FILTERS_GRADE,
    EFFECTS_CARTOON,
    ADJUST_TRANSFORM,
    STICKERS_LOGO,
    SFX_PACK,
    BLUR_MASK,
    CLIP_TRIM,
    CLIP_SPEED,
    CLIP_TRANSITION,
    CLIP_VOLUME,
    CLIP_DUCKING,
    FORMAT_HD,
    EXPORT_NEXT
}

@Composable
fun ProToolPanelOverlay(
    panel: ProToolPanel,
    strings: UiStrings,
    project: ProjectState,
    defaultLogoConfig: DefaultLogoConfig,
    voiceState: VoiceRecordingState,
    renderState: RenderState,
    onClosePanel: () -> Unit,
    onSetEditorMode: (EditorMode) -> Unit,
    onPickNewProjectVideos: () -> Unit,
    onSelectPreset: (AutoEditPreset) -> Unit,
    onUpdateConfig: ((AutoEditConfig) -> AutoEditConfig) -> Unit,
    onSplitClip: () -> Unit,
    onTrimClip: (Long, Long) -> Unit,
    onSetClipSpeed: (Float) -> Unit,
    onSetClipSpeedCurve: (SpeedCurvePreset) -> Unit,
    onSetTransition: (String, TransitionType) -> Unit,
    onDeleteVideoClip: () -> Unit,
    onPickAudioTrack: (Int) -> Unit,
    onAddBuiltInSfx: (BuiltInSfxType, String) -> Unit,
    onOpenOnlineSfx: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: () -> Unit,
    onUpdateAudioVolume: (Float) -> Unit,
    onToggleAudioTrack: (String) -> Unit,
    onToggleAudioNoiseClean: (String) -> Unit,
    onDeleteAudioClip: (String) -> Unit,
    onSelectKeyframePreset: (KeyframeMotionPreset) -> Unit,
    onUpdateKeyframeMotion: ((KeyframeMotionConfig) -> KeyframeMotionConfig) -> Unit,
    onAddTextOverlay: (String, TextAnimationType, Int) -> Unit,
    onDeleteTextOverlay: (String) -> Unit,
    onPickCustomPngSticker: () -> Unit,
    onOpenOnlineGifs: () -> Unit,
    onPickDefaultLogo: () -> Unit,
    onUpdateDefaultLogoCorner: (LogoCornerPreset) -> Unit,
    onUpdateDefaultLogoAutoApply: (Boolean) -> Unit,
    onApplyDefaultLogoNow: () -> Unit,
    onClearDefaultLogo: () -> Unit,
    onAddBuiltInSticker: (BuiltInStickerType) -> Unit,
    onSelectSticker: (String) -> Unit,
    onUpdateSelectedSticker: ((StickerOverlayItem) -> StickerOverlayItem) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onUpdateBlur: ((WatermarkBlurConfig) -> WatermarkBlurConfig) -> Unit,
    onPickOverlayVideo: () -> Unit,
    onUpdateOverlayVideo: ((OverlayVideoConfig) -> OverlayVideoConfig) -> Unit,
    onTrimOverlay: (Long, Long) -> Unit = { _, _ -> },
    onSplitOverlay: () -> Unit = {},
    onRemoveOverlayVideo: () -> Unit,
    onSetExportResolution: (RenderSpeedProfile) -> Unit,
    onStartRender: () -> Unit,
    onCancelRender: () -> Unit,
    onPlayClip: (RenderedClipEntity) -> Unit,
    onSaveToGallery: (RenderedClipEntity) -> Unit,
    onShareClip: (RenderedClipEntity) -> Unit,
    onDismissRenderResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (panel == ProToolPanel.NONE) return

    val title = when (panel) {
        ProToolPanel.PROJECT_MODE -> strings.newProjectDropdown
        ProToolPanel.AUDIO_MIX -> strings.proToolAudio
        ProToolPanel.TEXT_OVERLAY -> strings.proToolText
        ProToolPanel.VOICE_MIC -> strings.proToolVoice
        ProToolPanel.OVERLAY_PIP -> strings.overlayVideoTitle
        ProToolPanel.OVERLAY_VOLUME -> strings.overlayVolumeLabel
        ProToolPanel.OVERLAY_DUCKING -> strings.overlayDuckingLabel
        ProToolPanel.OVERLAY_SPEED -> strings.overlaySpeedLabel
        ProToolPanel.OVERLAY_CUTOUT -> strings.overlayAutoBgLabel
        ProToolPanel.OVERLAY_OPACITY -> strings.overlayOpacityLabel
        ProToolPanel.CUTOUT_BG -> strings.autoBgRemoveLabel
        ProToolPanel.FILTERS_GRADE -> strings.proToolFilters
        ProToolPanel.EFFECTS_CARTOON -> strings.proToolEffects
        ProToolPanel.ADJUST_TRANSFORM -> strings.proToolAdjust
        ProToolPanel.STICKERS_LOGO -> strings.stickerSectionTitle
        ProToolPanel.SFX_PACK -> strings.sfxSectionTitle
        ProToolPanel.BLUR_MASK -> strings.watermarkBlurTitle
        ProToolPanel.CLIP_TRIM -> strings.proToolTrim
        ProToolPanel.CLIP_SPEED -> strings.proToolSpeed
        ProToolPanel.CLIP_TRANSITION -> strings.transitionTitle
        ProToolPanel.CLIP_VOLUME -> strings.proToolVolume
        ProToolPanel.CLIP_DUCKING -> strings.proToolFadeDuck
        ProToolPanel.FORMAT_HD -> strings.renderQualityLabel
        ProToolPanel.EXPORT_NEXT -> strings.startManualRender
        ProToolPanel.NONE -> ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(ProPanelSurface)
            .border(
                width = 1.dp,
                color = StudioOutline,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .clickable(onClick = onClosePanel)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("close_pro_tool_panel"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.doneBtnLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SelectionYellow
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.cancelAction,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = StudioOutline.copy(alpha = 0.6f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (panel) {
                ProToolPanel.PROJECT_MODE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModeOptionPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = strings.modeAuto,
                            selected = project.mode == EditorMode.AUTO,
                            onClick = { onSetEditorMode(EditorMode.AUTO) },
                            modifier = Modifier.weight(1f)
                        )
                        ModeOptionPill(
                            icon = Icons.Rounded.Tune,
                            label = strings.modeManual,
                            selected = project.mode == EditorMode.MANUAL,
                            onClick = { onSetEditorMode(EditorMode.MANUAL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PresetCarousel(
                        strings = strings,
                        selectedPreset = project.editConfig.preset,
                        onSelectPreset = onSelectPreset
                    )
                    OutlinedButton(
                        onClick = {
                            onClosePanel()
                            onPickNewProjectVideos()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.changeVideoButton)
                    }
                }

                ProToolPanel.AUDIO_MIX -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPickAudioTrack(0) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addAudioTrack1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onPickAudioTrack(1) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = WarmCoral, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addAudioTrack2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    SfxAndOnlineSoundSection(
                        strings = strings,
                        onAddBuiltInSfx = onAddBuiltInSfx,
                        onOpenOnlineSfx = onOpenOnlineSfx
                    )
                    AudioCleanAndDuckingSection(
                        strings = strings,
                        config = project.editConfig,
                        selectedAudioClip = project.primaryAudioClip,
                        onUpdateConfig = onUpdateConfig,
                        onToggleSelectedClipNoiseClean = onToggleAudioNoiseClean
                    )
                }

                ProToolPanel.VOICE_MIC -> {
                    Button(
                        onClick = {
                            if (voiceState.isRecording) onStopVoiceRecord() else onStartVoiceRecord()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (voiceState.isRecording) ErrorCrimson else WarmCoralContainer,
                            contentColor = if (voiceState.isRecording) Color.White else WarmCoral
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_record_button")
                    ) {
                        Icon(
                            imageVector = if (voiceState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (voiceState.isRecording) {
                                "${strings.stopRecordBtn} (${formatDuration(voiceState.elapsedMs)})"
                            } else {
                                strings.recordVoiceBtn
                            }
                        )
                    }
                    AudioCleanAndDuckingSection(
                        strings = strings,
                        config = project.editConfig,
                        selectedAudioClip = project.primaryAudioClip,
                        onUpdateConfig = onUpdateConfig,
                        onToggleSelectedClipNoiseClean = onToggleAudioNoiseClean
                    )
                }

                ProToolPanel.CLIP_VOLUME, ProToolPanel.CLIP_DUCKING -> {
                    val audioClip = project.primaryAudioClip
                    if (audioClip != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioSurfaceHighlight)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${audioClip.displayName} (T${audioClip.trackIndex + 1})",
                                style = MaterialTheme.typography.labelMedium,
                                color = SelectionYellow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onToggleAudioTrack(audioClip.id) }) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = strings.switchTrackBtn, tint = StudioBlue)
                            }
                            IconButton(onClick = { onDeleteAudioClip(audioClip.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteClipBtn, tint = ErrorCrimson)
                            }
                        }
                        ManualSliderRow(
                            label = strings.clipVolumeLabel,
                            valueText = "${(audioClip.volume * 100).toInt()}%",
                            value = audioClip.volume,
                            range = 0f..1.5f,
                            onChange = onUpdateAudioVolume
                        )
                    }
                    ManualSliderRow(
                        label = strings.origAudioVolLabel,
                        valueText = "${(project.editConfig.originalAudioVolume * 100).toInt()}%",
                        value = project.editConfig.originalAudioVolume,
                        range = 0f..1.5f,
                        onChange = { v -> onUpdateConfig { it.copy(originalAudioVolume = v) } }
                    )
                    AudioCleanAndDuckingSection(
                        strings = strings,
                        config = project.editConfig,
                        selectedAudioClip = audioClip,
                        onUpdateConfig = onUpdateConfig,
                        onToggleSelectedClipNoiseClean = onToggleAudioNoiseClean
                    )
                }

                ProToolPanel.TEXT_OVERLAY -> {
                    TextOverlaySection(
                        strings = strings,
                        project = project,
                        onAddTextOverlay = onAddTextOverlay,
                        onDeleteTextOverlay = onDeleteTextOverlay
                    )
                }

                ProToolPanel.OVERLAY_PIP -> {
                    OverlayPipSection(
                        strings = strings,
                        overlay = project.overlayVideo,
                        onPickOverlayVideo = onPickOverlayVideo,
                        onUpdateOverlayVideo = onUpdateOverlayVideo,
                        onTrimOverlay = onTrimOverlay,
                        onSplitOverlay = onSplitOverlay,
                        onRemoveOverlayVideo = onRemoveOverlayVideo
                    )
                }

                ProToolPanel.OVERLAY_VOLUME -> {
                    val ov = project.overlayVideo
                    if (ov != null) {
                        ManualSwitchRow(
                            label = strings.overlayMuteLabel,
                            checked = ov.muted,
                            onCheckedChange = { m -> onUpdateOverlayVideo { it.copy(muted = m) } }
                        )
                        if (!ov.muted) {
                            ManualSliderRow(
                                label = strings.overlayVolumeLabel,
                                valueText = "${(ov.volume * 100).toInt()}%",
                                value = ov.volume,
                                range = 0f..1.5f,
                                onChange = { v -> onUpdateOverlayVideo { it.copy(volume = v) } }
                            )
                            ManualSwitchRow(
                                label = strings.overlayDuckingLabel,
                                checked = ov.duckBackgroundAudio,
                                onCheckedChange = { d -> onUpdateOverlayVideo { it.copy(duckBackgroundAudio = d) } }
                            )
                        }
                    }
                }

                ProToolPanel.OVERLAY_DUCKING -> {
                    val ov = project.overlayVideo
                    if (ov != null) {
                        ManualSwitchRow(
                            label = strings.overlayDuckingLabel,
                            checked = ov.duckBackgroundAudio && !ov.muted,
                            onCheckedChange = { d ->
                                onUpdateOverlayVideo {
                                    it.copy(duckBackgroundAudio = d, muted = if (d) false else it.muted)
                                }
                            }
                        )
                        if (ov.duckBackgroundAudio && !ov.muted) {
                            ManualSliderRow(
                                label = strings.overlayDuckLevelLabel,
                                valueText = "${(ov.duckingLevel * 100).toInt()}%",
                                value = ov.duckingLevel,
                                range = 0.08f..0.75f,
                                onChange = { l -> onUpdateOverlayVideo { it.copy(duckingLevel = l) } }
                            )
                        }
                    }
                }

                ProToolPanel.OVERLAY_SPEED -> {
                    val ov = project.overlayVideo
                    if (ov != null) {
                        Button(
                            onClick = onSplitOverlay,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricMintContainer,
                                contentColor = ElectricMint
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.splitAtPlayhead)
                        }
                        ManualSliderRow(
                            label = strings.overlaySpeedLabel,
                            valueText = String.format(Locale.US, "%.2fx", ov.speedFactor),
                            value = ov.speedFactor,
                            range = 0.5f..2.0f,
                            onChange = { sp -> onUpdateOverlayVideo { it.copy(speedFactor = sp) } }
                        )
                        val dur = ov.sourceDurationMs.coerceAtLeast(500L).toFloat()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.overlayTrimLabel, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${formatDuration(ov.trimStartMs)} - ${formatDuration(ov.trimEndMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SelectionYellow
                            )
                        }
                        val startFrac = (ov.trimStartMs / dur).coerceIn(0f, 0.94f)
                        val endFrac = (ov.trimEndMs / dur).coerceIn((startFrac + 0.05f).coerceAtMost(1f), 1f)
                        RangeSlider(
                            value = startFrac..endFrac,
                            onValueChange = { range ->
                                val s = (range.start * dur).toLong()
                                val e = (range.endInclusive * dur).toLong().coerceAtLeast(s + 300L)
                                onTrimOverlay(s, e)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = SelectionYellow,
                                activeTrackColor = SelectionYellow,
                                inactiveTrackColor = StudioOutline
                            )
                        )
                    }
                }

                ProToolPanel.OVERLAY_CUTOUT -> {
                    OverlayCutoutAndChromaControls(
                        strings = strings,
                        overlay = project.overlayVideo,
                        onUpdateOverlayVideo = onUpdateOverlayVideo
                    )
                }

                ProToolPanel.OVERLAY_OPACITY -> {
                    val ov = project.overlayVideo
                    if (ov != null) {
                        Text(
                            text = strings.overlayDragHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = SelectionYellow
                        )
                        ManualSliderRow(
                            label = strings.overlayScaleLabel,
                            valueText = "${(ov.scale * 100).toInt()}%",
                            value = ov.scale,
                            range = 0.16f..0.95f,
                            onChange = { s -> onUpdateOverlayVideo { it.copy(scale = s) } }
                        )
                        ManualSliderRow(
                            label = strings.overlayOpacityLabel,
                            valueText = "${(ov.opacity * 100).toInt()}%",
                            value = ov.opacity,
                            range = 0.10f..1.0f,
                            onChange = { op -> onUpdateOverlayVideo { it.copy(opacity = op) } }
                        )
                        ManualSwitchRow(
                            label = strings.mirrorLabel,
                            checked = ov.mirrorHorizontal,
                            onCheckedChange = { m -> onUpdateOverlayVideo { it.copy(mirrorHorizontal = m) } }
                        )
                    }
                }

                ProToolPanel.CUTOUT_BG -> {
                    val bgModes = listOf(
                        AutoBgRemoveMode.NONE,
                        AutoBgRemoveMode.STUDIO_BLUR,
                        AutoBgRemoveMode.DARK_STUDIO,
                        AutoBgRemoveMode.GREEN_SCREEN
                    )
                    ManualChipRow(
                        title = strings.autoBgRemoveLabel,
                        items = bgModes,
                        selected = project.editConfig.autoBgRemoveMode,
                        labelFor = { mode ->
                            when (mode) {
                                AutoBgRemoveMode.NONE -> strings.bgModeNone
                                AutoBgRemoveMode.STUDIO_BLUR -> strings.bgModeStudioBlur
                                AutoBgRemoveMode.DARK_STUDIO -> strings.bgModeDarkStudio
                                AutoBgRemoveMode.GREEN_SCREEN -> strings.bgModeGreenScreen
                                AutoBgRemoveMode.TRANSPARENT_CUTOUT -> strings.bgModeNone
                            }
                        },
                        onSelect = { mode -> onUpdateConfig { it.copy(autoBgRemoveMode = mode) } }
                    )
                    OverlayPipSection(
                        strings = strings,
                        overlay = project.overlayVideo,
                        onPickOverlayVideo = onPickOverlayVideo,
                        onUpdateOverlayVideo = onUpdateOverlayVideo,
                        onTrimOverlay = onTrimOverlay,
                        onSplitOverlay = onSplitOverlay,
                        onRemoveOverlayVideo = onRemoveOverlayVideo
                    )
                }

                ProToolPanel.FILTERS_GRADE -> {
                    SimpleFilterStrip(
                        strings = strings,
                        selectedGrade = project.editConfig.colorGrade,
                        onSelectGrade = { g -> onUpdateConfig { it.copy(colorGrade = g) } }
                    )
                    ManualSliderRow(
                        label = strings.vignetteLabel,
                        valueText = "${(project.editConfig.vignetteStrength * 100).toInt()}%",
                        value = project.editConfig.vignetteStrength,
                        range = 0f..1f,
                        onChange = { v -> onUpdateConfig { it.copy(vignetteStrength = v) } }
                    )
                }

                ProToolPanel.EFFECTS_CARTOON -> {
                    val cfg = project.editConfig
                    ManualChipRow(
                        title = strings.visualStyleLabel,
                        items = VisualStylePreset.entries,
                        selected = cfg.visualStyle,
                        labelFor = { s ->
                            when (s) {
                                VisualStylePreset.NONE -> strings.styleNone
                                VisualStylePreset.CARTOON_2D -> strings.styleCartoon2D
                                VisualStylePreset.ANIME_CEL -> strings.styleAnimeCel
                                VisualStylePreset.COMIC_INK -> strings.styleComicInk
                            }
                        },
                        onSelect = { s -> onUpdateConfig { it.copy(visualStyle = s) } }
                    )
                    if (cfg.visualStyle != VisualStylePreset.NONE) {
                        ManualSliderRow(
                            label = strings.edgeStrengthLabel,
                            valueText = "${(cfg.edgeStrength * 100).toInt()}%",
                            value = cfg.edgeStrength,
                            range = 0.2f..1.2f,
                            onChange = { v -> onUpdateConfig { it.copy(edgeStrength = v) } }
                        )
                    }
                    KeyframeMotionSection(
                        strings = strings,
                        motion = project.keyframeMotion,
                        onSelectPreset = onSelectKeyframePreset,
                        onUpdateMotion = onUpdateKeyframeMotion
                    )
                    ManualSwitchRow(
                        label = strings.dynamicMotionLabel,
                        checked = cfg.dynamicZoomPulse,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(dynamicZoomPulse = c) } }
                    )
                    ManualSliderRow(
                        label = strings.vignetteLabel,
                        valueText = "${(cfg.vignetteStrength * 100).toInt()}%",
                        value = cfg.vignetteStrength,
                        range = 0f..1f,
                        onChange = { v -> onUpdateConfig { it.copy(vignetteStrength = v) } }
                    )
                }

                ProToolPanel.ADJUST_TRANSFORM -> {
                    val cfg = project.editConfig
                    ManualSwitchRow(
                        label = strings.autoCornerCropLabel,
                        checked = cfg.autoCornerCrop,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(autoCornerCrop = checked) } }
                    )
                    if (cfg.autoCornerCrop) {
                        ManualSliderRow(
                            label = strings.cornerCropMarginLabel,
                            valueText = "${(cfg.cornerCropPercent * 100).toInt()}%",
                            value = cfg.cornerCropPercent,
                            range = 0.06f..0.22f,
                            onChange = { m -> onUpdateConfig { it.copy(cornerCropPercent = m) } }
                        )
                    }
                    ManualSwitchRow(
                        label = strings.mirrorLabel,
                        checked = cfg.mirrorHorizontal,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(mirrorHorizontal = c) } }
                    )
                    ManualSliderRow(
                        label = strings.zoomLabel,
                        valueText = String.format(Locale.US, "%.2fx", cfg.zoomScale),
                        value = cfg.zoomScale,
                        range = 1.0f..1.30f,
                        onChange = { z -> onUpdateConfig { it.copy(zoomScale = z) } }
                    )
                    ManualSliderRow(
                        label = strings.tiltLabel,
                        valueText = String.format(Locale.US, "%.1f°", cfg.tiltDegrees),
                        value = cfg.tiltDegrees,
                        range = -3.0f..3.0f,
                        onChange = { t -> onUpdateConfig { it.copy(tiltDegrees = t) } }
                    )
                    ManualChipRow(
                        title = strings.audioModeLabel,
                        items = AudioTransformMode.entries,
                        selected = cfg.audioMode,
                        labelFor = { m ->
                            when (m) {
                                AudioTransformMode.PITCH_AND_SPEED -> strings.audioPitchShift
                                AudioTransformMode.MUTE_AUDIO -> strings.audioMute
                                AudioTransformMode.KEEP_AUDIO -> strings.audioOriginal
                            }
                        },
                        onSelect = { m -> onUpdateConfig { it.copy(audioMode = m) } }
                    )
                    if (cfg.audioMode == AudioTransformMode.PITCH_AND_SPEED) {
                        val pct = ((cfg.pitchFactor - 1f) * 100).toInt()
                        ManualSliderRow(
                            label = strings.pitchLabel,
                            valueText = if (pct >= 0) "+$pct%" else "$pct%",
                            value = cfg.pitchFactor,
                            range = 0.92f..1.08f,
                            onChange = { p -> onUpdateConfig { it.copy(pitchFactor = p) } }
                        )
                    }
                }

                ProToolPanel.STICKERS_LOGO -> {
                    StickerToolSection(
                        strings = strings,
                        project = project,
                        defaultLogoConfig = defaultLogoConfig,
                        onPickCustomPng = onPickCustomPngSticker,
                        onOpenOnlineGifs = onOpenOnlineGifs,
                        onPickDefaultLogo = onPickDefaultLogo,
                        onUpdateDefaultLogoCorner = onUpdateDefaultLogoCorner,
                        onUpdateDefaultLogoAutoApply = onUpdateDefaultLogoAutoApply,
                        onApplyDefaultLogoNow = onApplyDefaultLogoNow,
                        onClearDefaultLogo = onClearDefaultLogo,
                        onAddBuiltInSticker = onAddBuiltInSticker,
                        onSelectSticker = onSelectSticker,
                        onUpdateSelectedSticker = onUpdateSelectedSticker,
                        onDeleteSticker = onDeleteSticker
                    )
                }

                ProToolPanel.SFX_PACK -> {
                    SfxAndOnlineSoundSection(
                        strings = strings,
                        onAddBuiltInSfx = onAddBuiltInSfx,
                        onOpenOnlineSfx = onOpenOnlineSfx
                    )
                }

                ProToolPanel.BLUR_MASK -> {
                    val blur = project.watermarkBlur
                    ManualSwitchRow(
                        label = strings.blurEnableLabel,
                        checked = blur.enabled,
                        onCheckedChange = { enabled -> onUpdateBlur { it.copy(enabled = enabled) } }
                    )
                    if (blur.enabled) {
                        ManualSliderRow(
                            label = strings.blurPosXLabel,
                            valueText = "${(blur.centerX * 100).toInt()}%",
                            value = blur.centerX,
                            range = 0.08f..0.92f,
                            onChange = { x -> onUpdateBlur { it.copy(centerX = x) } }
                        )
                        ManualSliderRow(
                            label = strings.blurPosYLabel,
                            valueText = "${(blur.centerY * 100).toInt()}%",
                            value = blur.centerY,
                            range = 0.08f..0.92f,
                            onChange = { y -> onUpdateBlur { it.copy(centerY = y) } }
                        )
                        ManualSliderRow(
                            label = strings.blurSizeLabel,
                            valueText = "${(blur.boxWidth * 100).toInt()}%",
                            value = blur.boxWidth,
                            range = 0.08f..0.55f,
                            onChange = { w ->
                                onUpdateBlur {
                                    it.copy(boxWidth = w, boxHeight = (w * 0.55f).coerceIn(0.06f, 0.45f))
                                }
                            }
                        )
                        ManualSliderRow(
                            label = strings.blurStrengthLabel,
                            valueText = "${(blur.blurRadius * 100).toInt()}%",
                            value = blur.blurRadius,
                            range = 0.25f..1.2f,
                            onChange = { r -> onUpdateBlur { it.copy(blurRadius = r) } }
                        )
                    }
                }

                ProToolPanel.CLIP_TRIM -> {
                    val clip = project.primaryClip
                    if (clip != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSplitClip,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricMintContainer,
                                    contentColor = ElectricMint
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.splitAtPlayhead)
                            }
                            if (project.videoClips.size > 1) {
                                OutlinedButton(onClick = onDeleteVideoClip, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.deleteClipBtn, color = ErrorCrimson)
                                }
                            }
                        }
                        val dur = clip.sourceDurationMs.coerceAtLeast(500L).toFloat()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.trimRangeLabel, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${formatDuration(clip.trimStartMs)} - ${formatDuration(clip.trimEndMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SelectionYellow
                            )
                        }
                        val startFrac = (clip.trimStartMs / dur).coerceIn(0f, 0.94f)
                        val endFrac = (clip.trimEndMs / dur).coerceIn((startFrac + 0.05f).coerceAtMost(1f), 1f)
                        RangeSlider(
                            value = startFrac..endFrac,
                            onValueChange = { range ->
                                val s = (range.start * dur).toLong()
                                val e = (range.endInclusive * dur).toLong().coerceAtLeast(s + 300L)
                                onTrimClip(s, e)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = SelectionYellow,
                                activeTrackColor = SelectionYellow,
                                inactiveTrackColor = StudioOutline
                            )
                        )
                    }
                }

                ProToolPanel.CLIP_SPEED -> {
                    val clip = project.primaryClip
                    if (clip != null) {
                        ManualChipRow(
                            title = strings.speedCurveLabel,
                            items = SpeedCurvePreset.entries,
                            selected = clip.speedCurve,
                            labelFor = { curve ->
                                when (curve) {
                                    SpeedCurvePreset.CONSTANT -> strings.curveConstant
                                    SpeedCurvePreset.HERO_SLOW_MO -> strings.curveHeroSlow
                                    SpeedCurvePreset.RAMP_IN -> strings.curveRampIn
                                    SpeedCurvePreset.RAMP_OUT -> strings.curveRampOut
                                    SpeedCurvePreset.BEAT_PULSE -> strings.curveBeatPulse
                                }
                            },
                            onSelect = onSetClipSpeedCurve
                        )
                        if (clip.speedCurve == SpeedCurvePreset.CONSTANT) {
                            ManualSliderRow(
                                label = strings.speedLabel,
                                valueText = String.format(Locale.US, "%.2fx", clip.speedFactor),
                                value = clip.speedFactor,
                                range = 0.5f..2.0f,
                                onChange = onSetClipSpeed
                            )
                        }
                    }
                }

                ProToolPanel.CLIP_TRANSITION -> {
                    val clip = project.primaryClip
                    if (clip != null) {
                        ManualChipRow(
                            title = strings.transitionTitle,
                            items = TransitionType.entries,
                            selected = clip.transitionIn,
                            labelFor = { t ->
                                when (t) {
                                    TransitionType.NONE -> strings.transNone
                                    TransitionType.FADE_BLACK -> strings.transFade
                                    TransitionType.WHITE_FLASH -> strings.transFlash
                                    TransitionType.ZOOM_CUT -> strings.transZoom
                                    TransitionType.SLIDE_WIPE -> strings.transWipe
                                }
                            },
                            onSelect = { t -> onSetTransition(clip.id, t) }
                        )
                    }
                }

                ProToolPanel.FORMAT_HD -> {
                    val cfg = project.editConfig
                    ManualChipRow(
                        title = strings.aspectLabel,
                        items = AspectRatioOption.entries,
                        selected = cfg.aspectRatio,
                        labelFor = { opt ->
                            when (opt) {
                                AspectRatioOption.ORIGINAL -> strings.aspectOriginal
                                AspectRatioOption.VERTICAL_9_16 -> strings.aspectVertical
                                AspectRatioOption.LANDSCAPE_16_9 -> strings.aspectLandscape
                                AspectRatioOption.SQUARE_1_1 -> strings.aspectSquare
                            }
                        },
                        onSelect = { opt -> onUpdateConfig { it.copy(aspectRatio = opt) } }
                    )
                    ManualChipRow(
                        title = strings.renderQualityLabel,
                        items = RenderSpeedProfile.entries,
                        selected = cfg.renderProfile,
                        labelFor = { p ->
                            when (p) {
                                RenderSpeedProfile.FAST_480P -> strings.quality480p
                                RenderSpeedProfile.BALANCED_720P -> strings.quality720p
                                RenderSpeedProfile.HIGH_1080P -> strings.quality1080p
                            }
                        },
                        onSelect = onSetExportResolution
                    )
                }

                ProToolPanel.EXPORT_NEXT -> {
                    val cfg = project.editConfig
                    ManualChipRow(
                        title = strings.renderQualityLabel,
                        items = RenderSpeedProfile.entries,
                        selected = cfg.renderProfile,
                        labelFor = { p ->
                            when (p) {
                                RenderSpeedProfile.FAST_480P -> strings.quality480p
                                RenderSpeedProfile.BALANCED_720P -> strings.quality720p
                                RenderSpeedProfile.HIGH_1080P -> strings.quality1080p
                            }
                        },
                        onSelect = onSetExportResolution
                    )
                    ManualChipRow(
                        title = strings.aspectLabel,
                        items = AspectRatioOption.entries,
                        selected = cfg.aspectRatio,
                        labelFor = { opt ->
                            when (opt) {
                                AspectRatioOption.ORIGINAL -> strings.aspectOriginal
                                AspectRatioOption.VERTICAL_9_16 -> strings.aspectVertical
                                AspectRatioOption.LANDSCAPE_16_9 -> strings.aspectLandscape
                                AspectRatioOption.SQUARE_1_1 -> strings.aspectSquare
                            }
                        },
                        onSelect = { opt -> onUpdateConfig { it.copy(aspectRatio = opt) } }
                    )
                    RenderStatusCard(
                        strings = strings,
                        renderState = renderState,
                        onCancelRender = onCancelRender,
                        onPlayClip = onPlayClip,
                        onSaveToGallery = onSaveToGallery,
                        onShareClip = onShareClip,
                        onDismissOrReset = onDismissRenderResult,
                        onRetry = onStartRender
                    )
                    if (renderState is RenderState.Idle) {
                        Button(
                            onClick = onStartRender,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricMint,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_render_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (project.mode == EditorMode.AUTO) {
                                    strings.startAutoRender
                                } else {
                                    strings.startManualRender
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeOptionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ElectricMintContainer else StudioSurfaceHighlight)
            .border(1.dp, if (selected) ElectricMint else StudioOutline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) ElectricMint else Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ElectricMint else Color.White
        )
    }
}

@Composable
private fun TextOverlaySection(
    strings: UiStrings,
    project: ProjectState,
    onAddTextOverlay: (String, TextAnimationType, Int) -> Unit,
    onDeleteTextOverlay: (String) -> Unit
) {
    var draftText by rememberSaveable { mutableStateOf("") }
    var selectedAnim by rememberSaveable { mutableStateOf(TextAnimationType.FADE_IN) }
    var selectedColor by rememberSaveable { mutableIntStateOf(AndroidColor.WHITE) }

    val palette = listOf(
        AndroidColor.WHITE,
        AndroidColor.rgb(0, 229, 163),
        AndroidColor.rgb(255, 214, 0),
        AndroidColor.rgb(255, 107, 74)
    )

    OutlinedTextField(
        value = draftText,
        onValueChange = { draftText = it.take(40) },
        placeholder = { Text(strings.textInputPlaceholder) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricMint,
            unfocusedBorderColor = StudioOutline
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        palette.forEach { c ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(
                        width = if (selectedColor == c) 2.5.dp else 1.dp,
                        color = if (selectedColor == c) SelectionYellow else StudioOutline,
                        shape = CircleShape
                    )
                    .clickable { selectedColor = c }
            )
        }
    }

    ManualChipRow(
        title = strings.textAnimLabel,
        items = TextAnimationType.entries,
        selected = selectedAnim,
        labelFor = { a ->
            when (a) {
                TextAnimationType.STATIC -> strings.animStatic
                TextAnimationType.FADE_IN -> strings.animFade
                TextAnimationType.POP_ZOOM -> strings.animPop
                TextAnimationType.SLIDE_UP -> strings.animSlide
            }
        },
        onSelect = { selectedAnim = it }
    )

    Button(
        onClick = {
            if (draftText.isNotBlank()) {
                onAddTextOverlay(draftText, selectedAnim, selectedColor)
                draftText = ""
            }
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricMint,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(strings.addTextBtn)
    }

    project.textOverlays.forEach { item ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioSurfaceHighlight)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${item.text} (${formatDuration(item.startMs)}-${formatDuration(item.endMs)})",
                style = MaterialTheme.typography.bodySmall,
                color = Color(item.colorInt),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onDeleteTextOverlay(item.id) }) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteClipBtn, tint = ErrorCrimson)
            }
        }
    }
}

@Composable
private fun OverlayPipSection(
    strings: UiStrings,
    overlay: OverlayVideoConfig?,
    onPickOverlayVideo: () -> Unit,
    onUpdateOverlayVideo: ((OverlayVideoConfig) -> OverlayVideoConfig) -> Unit,
    onTrimOverlay: (Long, Long) -> Unit,
    onSplitOverlay: () -> Unit,
    onRemoveOverlayVideo: () -> Unit
) {
    if (overlay == null) {
        OutlinedButton(
            onClick = onPickOverlayVideo,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.pickOverlayVideoBtn)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = overlay.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = AmberGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.proToolReplace,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricMint,
                    modifier = Modifier
                        .clickable(onClick = onPickOverlayVideo)
                        .padding(6.dp)
                )
                Text(
                    text = strings.removeOverlayBtn,
                    style = MaterialTheme.typography.labelSmall,
                    color = ErrorCrimson,
                    modifier = Modifier
                        .clickable(onClick = onRemoveOverlayVideo)
                        .padding(6.dp)
                )
            }
        }
        Text(
            text = strings.overlayDragHint,
            style = MaterialTheme.typography.labelSmall,
            color = SelectionYellow.copy(alpha = 0.9f)
        )
        ManualSliderRow(
            label = strings.overlayScaleLabel,
            valueText = "${(overlay.scale * 100).toInt()}%",
            value = overlay.scale,
            range = 0.16f..0.95f,
            onChange = { s -> onUpdateOverlayVideo { it.copy(scale = s) } }
        )
        ManualSliderRow(
            label = strings.overlayOpacityLabel,
            valueText = "${(overlay.opacity * 100).toInt()}%",
            value = overlay.opacity,
            range = 0.10f..1.0f,
            onChange = { op -> onUpdateOverlayVideo { it.copy(opacity = op) } }
        )
        ManualSwitchRow(
            label = strings.overlayDuckingLabel,
            checked = overlay.duckBackgroundAudio && !overlay.muted,
            onCheckedChange = { enabled ->
                onUpdateOverlayVideo {
                    it.copy(duckBackgroundAudio = enabled, muted = if (enabled) false else it.muted)
                }
            }
        )
        if (!overlay.muted) {
            ManualSliderRow(
                label = strings.overlayVolumeLabel,
                valueText = "${(overlay.volume * 100).toInt()}%",
                value = overlay.volume,
                range = 0f..1.5f,
                onChange = { v -> onUpdateOverlayVideo { it.copy(volume = v) } }
            )
        }
        ManualSwitchRow(
            label = strings.mirrorLabel,
            checked = overlay.mirrorHorizontal,
            onCheckedChange = { m -> onUpdateOverlayVideo { it.copy(mirrorHorizontal = m) } }
        )
        OverlayCutoutAndChromaControls(
            strings = strings,
            overlay = overlay,
            onUpdateOverlayVideo = onUpdateOverlayVideo
        )
    }
}

@Composable
private fun OverlayCutoutAndChromaControls(
    strings: UiStrings,
    overlay: OverlayVideoConfig?,
    onUpdateOverlayVideo: ((OverlayVideoConfig) -> OverlayVideoConfig) -> Unit
) {
    if (overlay == null) return
    ManualSwitchRow(
        label = strings.overlayAutoBgLabel,
        checked = overlay.autoBgRemove,
        onCheckedChange = { enabled -> onUpdateOverlayVideo { it.copy(autoBgRemove = enabled) } }
    )
    ManualSwitchRow(
        label = strings.chromaKeyLabel,
        checked = overlay.chromaKeyEnabled,
        onCheckedChange = { enabled -> onUpdateOverlayVideo { it.copy(chromaKeyEnabled = enabled) } }
    )
    if (overlay.chromaKeyEnabled) {
        ManualChipRow(
            title = strings.chromaKeyLabel,
            items = ChromaKeyColor.entries,
            selected = overlay.chromaKeyColor,
            labelFor = { c ->
                when (c) {
                    ChromaKeyColor.GREEN -> strings.chromaColorGreen
                    ChromaKeyColor.BLUE -> strings.chromaColorBlue
                    ChromaKeyColor.BLACK -> strings.chromaColorBlack
                }
            },
            onSelect = { c -> onUpdateOverlayVideo { it.copy(chromaKeyColor = c) } }
        )
        ManualSliderRow(
            label = strings.chromaSimilarityLabel,
            valueText = "${(overlay.chromaSimilarity * 100).toInt()}%",
            value = overlay.chromaSimilarity,
            range = 0.12f..0.75f,
            onChange = { sim -> onUpdateOverlayVideo { it.copy(chromaSimilarity = sim) } }
        )
    }
}

@Composable
private fun SimpleFilterStrip(
    strings: UiStrings,
    selectedGrade: ColorGradePreset,
    onSelectGrade: (ColorGradePreset) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ColorGradePreset.entries.forEach { grade ->
            val selected = grade == selectedGrade
            val label = when (grade) {
                ColorGradePreset.NATURAL -> strings.gradeNatural
                ColorGradePreset.WARM_CINEMA -> strings.gradeWarm
                ColorGradePreset.VIVID_POP -> strings.gradeVivid
                ColorGradePreset.COOL_STUDIO -> strings.gradeCool
                ColorGradePreset.CRISP_HIGH -> strings.gradeCrisp
            }
            val swatchColors = when (grade) {
                ColorGradePreset.NATURAL -> listOf(Color(0xFF475569), Color(0xFF1E293B))
                ColorGradePreset.WARM_CINEMA -> listOf(Color(0xFFF59E0B), Color(0xFF9A3412))
                ColorGradePreset.VIVID_POP -> listOf(Color(0xFFEC4899), Color(0xFF10B981))
                ColorGradePreset.COOL_STUDIO -> listOf(Color(0xFF38BDF8), Color(0xFF1E3A8A))
                ColorGradePreset.CRISP_HIGH -> listOf(Color(0xFFE2E8F0), Color(0xFF334155))
            }
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) StudioSurfaceHighlight else Color.Transparent)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) SelectionYellow else StudioOutline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectGrade(grade) }
                    .padding(6.dp)
                    .testTag("filter_swatch_${grade.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(swatchColors)),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(SelectionYellow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = label,
                                tint = Color.Black,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) SelectionYellow else Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

