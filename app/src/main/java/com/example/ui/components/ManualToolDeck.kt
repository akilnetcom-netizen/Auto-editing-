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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoBgRemoveMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.BuiltInStickerType
import com.example.data.model.ChromaKeyColor
import com.example.data.model.ColorGradePreset
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.RenderSpeedProfile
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
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral
import com.example.ui.theme.WarmCoralContainer
import java.util.Locale

enum class ManualToolTab(val index: Int) {
    CUT_TRANS(0),
    AUDIO_MIC(1),
    FX_CARTOON(2),
    TEXT_ANIM(3),
    STICKER_PNG(4),
    BLUR_CHROMA(5),
    FORMAT_RATIO(6)
}

@Composable
fun ManualToolDeck(
    strings: UiStrings,
    project: ProjectState,
    defaultLogoConfig: DefaultLogoConfig,
    voiceState: VoiceRecordingState,
    activeTab: ManualToolTab,
    onSelectTab: (ManualToolTab) -> Unit,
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
    onUpdateConfig: ((AutoEditConfig) -> AutoEditConfig) -> Unit,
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
    onRemoveOverlayVideo: () -> Unit,
    onSetExportResolution: (RenderSpeedProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutline, RoundedCornerShape(18.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val tabs = listOf(
            Triple(ManualToolTab.CUT_TRANS, Icons.Rounded.ContentCut, strings.toolCutTrans),
            Triple(ManualToolTab.AUDIO_MIC, Icons.Rounded.Mic, strings.toolAudioMic),
            Triple(ManualToolTab.FX_CARTOON, Icons.Rounded.AutoAwesome, strings.toolFxCartoon),
            Triple(ManualToolTab.TEXT_ANIM, Icons.Rounded.TextFields, strings.toolTextAnim),
            Triple(ManualToolTab.STICKER_PNG, Icons.Rounded.AddPhotoAlternate, strings.toolStickerPng),
            Triple(ManualToolTab.BLUR_CHROMA, Icons.Rounded.BlurOn, strings.toolBlurChroma),
            Triple(ManualToolTab.FORMAT_RATIO, Icons.Rounded.AspectRatio, strings.toolFormat)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { (tab, icon, label) ->
                ToolTabChip(
                    icon = icon,
                    label = label,
                    selected = activeTab == tab,
                    onClick = { onSelectTab(tab) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                ManualToolTab.CUT_TRANS -> {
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
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("split_clip_button")
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.splitAtPlayhead)
                            }

                            if (project.videoClips.size > 1) {
                                OutlinedButton(
                                    onClick = onDeleteVideoClip,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("delete_clip_button")
                                ) {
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
                                color = ElectricMint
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
                                thumbColor = ElectricMint,
                                activeTrackColor = ElectricMint,
                                inactiveTrackColor = StudioOutline
                            )
                        )

                        // Speed Curve (Slow-Mo Ramp)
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

                        val clipIndex = project.videoClips.indexOfFirst { it.id == clip.id }
                        if (clipIndex > 0) {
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
                }

                ManualToolTab.AUDIO_MIC -> {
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
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addAudioTrack1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { onPickAudioTrack(1) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = WarmCoral, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addAudioTrack2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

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

                    SfxAndOnlineSoundSection(
                        strings = strings,
                        onAddBuiltInSfx = onAddBuiltInSfx,
                        onOpenOnlineSfx = onOpenOnlineSfx
                    )

                    ManualSliderRow(
                        label = strings.origAudioVolLabel,
                        valueText = "${(project.editConfig.originalAudioVolume * 100).toInt()}%",
                        value = project.editConfig.originalAudioVolume,
                        range = 0f..1.5f,
                        onChange = { vol -> onUpdateConfig { it.copy(originalAudioVolume = vol) } }
                    )

                    AudioCleanAndDuckingSection(
                        strings = strings,
                        config = project.editConfig,
                        selectedAudioClip = project.primaryAudioClip,
                        onUpdateConfig = onUpdateConfig,
                        onToggleSelectedClipNoiseClean = onToggleAudioNoiseClean
                    )

                    val audioClip = project.primaryAudioClip
                    if (audioClip != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioSurfaceHighlight)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${audioClip.displayName} (T${audioClip.trackIndex + 1})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(onClick = { onToggleAudioTrack(audioClip.id) }) {
                                        Icon(Icons.Rounded.SwapVert, contentDescription = strings.switchTrackBtn, tint = StudioBlue)
                                    }
                                    IconButton(onClick = { onDeleteAudioClip(audioClip.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteClipBtn, tint = ErrorCrimson)
                                    }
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
                    }
                }

                ManualToolTab.FX_CARTOON -> {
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

                    // Keyframe Motion (Pan / Zoom Tracking)
                    KeyframeMotionSection(
                        strings = strings,
                        motion = project.keyframeMotion,
                        onSelectPreset = onSelectKeyframePreset,
                        onUpdateMotion = onUpdateKeyframeMotion
                    )

                    ManualChipRow(
                        title = strings.colorGradeLabel,
                        items = ColorGradePreset.entries,
                        selected = cfg.colorGrade,
                        labelFor = { g ->
                            when (g) {
                                ColorGradePreset.NATURAL -> strings.gradeNatural
                                ColorGradePreset.WARM_CINEMA -> strings.gradeWarm
                                ColorGradePreset.VIVID_POP -> strings.gradeVivid
                                ColorGradePreset.COOL_STUDIO -> strings.gradeCool
                                ColorGradePreset.CRISP_HIGH -> strings.gradeCrisp
                            }
                        },
                        onSelect = { g -> onUpdateConfig { it.copy(colorGrade = g) } }
                    )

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
                            onChange = { margin -> onUpdateConfig { it.copy(cornerCropPercent = margin) } }
                        )
                    }

                    ManualSwitchRow(
                        label = strings.mirrorLabel,
                        checked = cfg.mirrorHorizontal,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(mirrorHorizontal = c) } }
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

                    ManualSliderRow(
                        label = strings.zoomLabel,
                        valueText = String.format(Locale.US, "%.2fx", cfg.zoomScale),
                        value = cfg.zoomScale,
                        range = 1.0f..1.30f,
                        onChange = { z -> onUpdateConfig { it.copy(zoomScale = z) } }
                    )
                }

                ManualToolTab.TEXT_ANIM -> {
                    var draftText by rememberSaveable { mutableStateOf("") }
                    var selectedAnim by rememberSaveable { mutableStateOf(TextAnimationType.FADE_IN) }
                    var selectedColor by rememberSaveable { mutableIntStateOf(AndroidColor.WHITE) }

                    val palette = listOf(
                        AndroidColor.WHITE,
                        AndroidColor.rgb(0, 229, 163),
                        AndroidColor.rgb(255, 193, 69),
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
                                        color = if (selectedColor == c) ElectricMint else StudioOutline,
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

                ManualToolTab.STICKER_PNG -> {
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

                ManualToolTab.BLUR_CHROMA -> {
                    Text(
                        text = strings.watermarkBlurTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = WarmCoral
                    )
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
                            onChange = { w -> onUpdateBlur { it.copy(boxWidth = w, boxHeight = (w * 0.55f).coerceIn(0.06f, 0.45f)) } }
                        )
                        ManualSliderRow(
                            label = strings.blurStrengthLabel,
                            valueText = "${(blur.blurRadius * 100).toInt()}%",
                            value = blur.blurRadius,
                            range = 0.25f..1.2f,
                            onChange = { r -> onUpdateBlur { it.copy(blurRadius = r) } }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Auto Background Remove (Main Video Studio Blur / Dark Studio / Green BG)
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

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = strings.overlayVideoTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = AmberGold
                    )
                    val overlay = project.overlayVideo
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
                            Text(
                                text = strings.removeOverlayBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorCrimson,
                                modifier = Modifier
                                    .clickable(onClick = onRemoveOverlayVideo)
                                    .padding(6.dp)
                            )
                        }
                        ManualSliderRow(
                            label = strings.overlayScaleLabel,
                            valueText = "${(overlay.scale * 100).toInt()}%",
                            value = overlay.scale,
                            range = 0.2f..1.0f,
                            onChange = { s -> onUpdateOverlayVideo { it.copy(scale = s) } }
                        )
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
                }

                ManualToolTab.FORMAT_RATIO -> {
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
                }
            }
        }
    }
}

@Composable
private fun ToolTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ElectricMintContainer else StudioSurfaceHighlight)
            .border(1.dp, if (selected) ElectricMint else StudioOutline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) ElectricMint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) ElectricMint else MaterialTheme.colorScheme.onSurface
        )
    }
}
