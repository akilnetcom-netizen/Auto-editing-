package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoEditConfig
import com.example.data.model.BuiltInStickerType
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayMotionPreset
import com.example.data.model.ProjectState
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TimelineAudioClip
import com.example.engine.BuiltInSfxType
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioBlueContainer
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral
import com.example.ui.theme.WarmCoralContainer
import java.io.File
import java.util.Locale

@Composable
fun KeyframeMotionSection(
    strings: UiStrings,
    motion: KeyframeMotionConfig,
    onSelectPreset: (KeyframeMotionPreset) -> Unit,
    onUpdateMotion: ((KeyframeMotionConfig) -> KeyframeMotionConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ManualChipRow(
            title = strings.keyframeMotionTitle,
            items = KeyframeMotionPreset.entries,
            selected = motion.preset,
            labelFor = { p ->
                when (p) {
                    KeyframeMotionPreset.NONE -> strings.motionNone
                    KeyframeMotionPreset.ZOOM_IN -> strings.motionZoomIn
                    KeyframeMotionPreset.ZOOM_OUT -> strings.motionZoomOut
                    KeyframeMotionPreset.PAN_LEFT_RIGHT -> strings.motionPanLR
                    KeyframeMotionPreset.PAN_UP_DOWN -> strings.motionPanUD
                    KeyframeMotionPreset.KEN_BURNS_DOC -> strings.motionKenBurns
                    KeyframeMotionPreset.CUSTOM -> strings.motionCustom
                }
            },
            onSelect = onSelectPreset
        )

        if (motion.preset != KeyframeMotionPreset.NONE) {
            ManualSliderRow(
                label = strings.motionStartZoom,
                valueText = String.format(Locale.US, "%.2fx", motion.startZoom),
                value = motion.startZoom,
                range = 1.0f..1.6f,
                onChange = { z -> onUpdateMotion { it.copy(preset = KeyframeMotionPreset.CUSTOM, startZoom = z) } }
            )
            ManualSliderRow(
                label = strings.motionEndZoom,
                valueText = String.format(Locale.US, "%.2fx", motion.endZoom),
                value = motion.endZoom,
                range = 1.0f..1.6f,
                onChange = { z -> onUpdateMotion { it.copy(preset = KeyframeMotionPreset.CUSTOM, endZoom = z) } }
            )
            if (motion.preset == KeyframeMotionPreset.CUSTOM) {
                ManualSliderRow(
                    label = strings.motionStartPanX,
                    valueText = String.format(Locale.US, "%.2f", motion.startPanX),
                    value = motion.startPanX,
                    range = -1.0f..1.0f,
                    onChange = { x -> onUpdateMotion { it.copy(startPanX = x) } }
                )
                ManualSliderRow(
                    label = strings.motionEndPanX,
                    valueText = String.format(Locale.US, "%.2f", motion.endPanX),
                    value = motion.endPanX,
                    range = -1.0f..1.0f,
                    onChange = { x -> onUpdateMotion { it.copy(endPanX = x) } }
                )
            }
        }
    }
}

@Composable
fun SfxAndOnlineSoundSection(
    strings: UiStrings,
    onAddBuiltInSfx: (BuiltInSfxType, String) -> Unit,
    onOpenOnlineSfx: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = strings.sfxSectionTitle,
            style = MaterialTheme.typography.labelSmall,
            color = AmberGold
        )
        val builtInSfx = listOf(
            BuiltInSfxType.NEWS_ALERT to strings.sfxNewsAlert,
            BuiltInSfxType.WHOOSH to strings.sfxWhoosh,
            BuiltInSfxType.POP_CLICK to strings.sfxPopClick,
            BuiltInSfxType.CAMERA_SHUTTER to strings.sfxShutter,
            BuiltInSfxType.BASS_HIT to strings.sfxBassHit,
            BuiltInSfxType.RISER_SWISH to strings.sfxRiser
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            builtInSfx.forEach { (type, label) ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioBlueContainer)
                        .border(1.dp, StudioBlue.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable { onAddBuiltInSfx(type, label) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioBlue, modifier = Modifier.size(14.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenOnlineSfx,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_online_sfx_button")
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.openOnlineSfxBtn)
        }
    }
}

@Composable
fun AudioCleanAndDuckingSection(
    strings: UiStrings,
    config: AutoEditConfig,
    selectedAudioClip: TimelineAudioClip?,
    onUpdateConfig: ((AutoEditConfig) -> AutoEditConfig) -> Unit,
    onToggleSelectedClipNoiseClean: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ManualSwitchRow(
            label = strings.audioDuckingLabel,
            checked = config.audioDuckingEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(audioDuckingEnabled = enabled) } }
        )
        if (config.audioDuckingEnabled) {
            ManualSliderRow(
                label = strings.audioDuckLevelLabel,
                valueText = "${(config.audioDuckingLevel * 100).toInt()}%",
                value = config.audioDuckingLevel,
                range = 0.10f..0.75f,
                onChange = { level -> onUpdateConfig { it.copy(audioDuckingLevel = level) } }
            )
        }

        ManualSwitchRow(
            label = strings.noiseReductionLabel,
            checked = config.noiseReductionEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(noiseReductionEnabled = enabled) } }
        )
        if (config.noiseReductionEnabled || selectedAudioClip?.noiseReduction == true) {
            ManualSliderRow(
                label = strings.noiseStrengthLabel,
                valueText = "${(config.noiseReductionStrength * 100).toInt()}%",
                value = config.noiseReductionStrength,
                range = 0.2f..1.0f,
                onChange = { s -> onUpdateConfig { it.copy(noiseReductionStrength = s) } }
            )
        }

        if (selectedAudioClip != null) {
            ManualSwitchRow(
                label = "${strings.clipNoiseCleanLabel} (${selectedAudioClip.displayName.take(14)})",
                checked = selectedAudioClip.noiseReduction,
                onCheckedChange = { onToggleSelectedClipNoiseClean(selectedAudioClip.id) }
            )
        }
    }
}

@Composable
fun StickerToolSection(
    strings: UiStrings,
    project: ProjectState,
    defaultLogoConfig: DefaultLogoConfig,
    onPickCustomPng: () -> Unit,
    onOpenOnlineGifs: () -> Unit,
    onPickDefaultLogo: () -> Unit,
    onUpdateDefaultLogoCorner: (LogoCornerPreset) -> Unit,
    onUpdateDefaultLogoAutoApply: (Boolean) -> Unit,
    onApplyDefaultLogoNow: () -> Unit,
    onClearDefaultLogo: () -> Unit,
    onAddBuiltInSticker: (BuiltInStickerType) -> Unit,
    onSelectSticker: (String) -> Unit,
    onUpdateSelectedSticker: ((StickerOverlayItem) -> StickerOverlayItem) -> Unit,
    onDeleteSticker: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = strings.stickerSectionTitle,
            style = MaterialTheme.typography.titleSmall,
            color = ElectricMint
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickCustomPng,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricMint),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pick_custom_png_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.pickCustomPngBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onOpenOnlineGifs,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGold),
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_online_gif_button")
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.onlineGifSectionBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Persistent Default Channel Logo Setup Card
        val hasSavedLogo = defaultLogoConfig.logoPath != null && File(defaultLogoConfig.logoPath).exists()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioSurfaceHighlight)
                .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = WarmCoral, modifier = Modifier.size(16.dp))
                Text(
                    text = strings.defaultLogoTitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = WarmCoral
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickDefaultLogo,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("set_default_logo_button")
                ) {
                    Text(strings.setDefaultLogoBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (hasSavedLogo) {
                    OutlinedButton(
                        onClick = onApplyDefaultLogoNow,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricMint)
                    ) {
                        Text(strings.applyDefaultLogoBtn, maxLines = 1)
                    }
                    IconButton(onClick = onClearDefaultLogo) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.clearDefaultLogoBtn, tint = ErrorCrimson)
                    }
                }
            }

            if (hasSavedLogo) {
                ManualSwitchRow(
                    label = strings.autoApplyLogoLabel,
                    checked = defaultLogoConfig.autoApply,
                    onCheckedChange = onUpdateDefaultLogoAutoApply
                )
                val selectedCorner = LogoCornerPreset.entries.minByOrNull { c ->
                    kotlin.math.abs(c.anchorX - defaultLogoConfig.anchorX) + kotlin.math.abs(c.anchorY - defaultLogoConfig.anchorY)
                } ?: LogoCornerPreset.TOP_RIGHT
                ManualChipRow(
                    title = strings.defaultLogoTitle,
                    items = LogoCornerPreset.entries,
                    selected = selectedCorner,
                    labelFor = { c ->
                        when (c) {
                            LogoCornerPreset.TOP_RIGHT -> strings.cornerTopRight
                            LogoCornerPreset.TOP_LEFT -> strings.cornerTopLeft
                            LogoCornerPreset.BOTTOM_RIGHT -> strings.cornerBottomRight
                            LogoCornerPreset.BOTTOM_LEFT -> strings.cornerBottomLeft
                        }
                    },
                    onSelect = onUpdateDefaultLogoCorner
                )
            }
        }

        Text(
            text = strings.builtinStickersLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BuiltInStickerType.entries.forEach { badge ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(badge.badgeColorInt).copy(alpha = 0.22f))
                        .border(1.dp, Color(badge.badgeColorInt), RoundedCornerShape(10.dp))
                        .clickable { onAddBuiltInSticker(badge) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("builtin_sticker_${badge.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badge.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        val activeSticker = project.primarySticker
        if (activeSticker != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = AmberGold, modifier = Modifier.size(14.dp))
                Text(
                    text = strings.stickerDragHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold
                )
            }

            // Sticker / Logo Keyframe Motion Animation
            ManualChipRow(
                title = strings.overlayMotionLabel,
                items = OverlayMotionPreset.entries,
                selected = activeSticker.motionPreset,
                labelFor = { anim ->
                    when (anim) {
                        OverlayMotionPreset.NONE -> strings.overlayAnimNone
                        OverlayMotionPreset.PULSE_HEARTBEAT -> strings.overlayAnimPulse
                        OverlayMotionPreset.FLOAT_DRIFT -> strings.overlayAnimFloat
                        OverlayMotionPreset.SLIDE_IN -> strings.overlayAnimSlide
                        OverlayMotionPreset.POP_BOUNCE -> strings.overlayAnimBounce
                    }
                },
                onSelect = { anim -> onUpdateSelectedSticker { it.copy(motionPreset = anim) } }
            )

            ManualSliderRow(
                label = strings.stickerScaleLabel,
                valueText = "${(activeSticker.scale * 100).toInt()}%",
                value = activeSticker.scale,
                range = 0.12f..0.95f,
                onChange = { s -> onUpdateSelectedSticker { it.copy(scale = s) } }
            )
            ManualSliderRow(
                label = strings.stickerOpacityLabel,
                valueText = "${(activeSticker.opacity * 100).toInt()}%",
                value = activeSticker.opacity,
                range = 0.15f..1.0f,
                onChange = { o -> onUpdateSelectedSticker { it.copy(opacity = o) } }
            )
        }

        project.stickerOverlays.forEach { sticker ->
            val isSelected = sticker.id == project.primarySticker?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) ElectricMintContainer else StudioSurfaceHighlight)
                    .border(
                        1.dp,
                        if (isSelected) ElectricMint else StudioOutline,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectSticker(sticker.id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        if (sticker.isDefaultLogo) Icons.Rounded.Verified else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isSelected) ElectricMint else StudioBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${sticker.displayName} (${formatDuration(sticker.startMs)}-${formatDuration(sticker.endMs)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onDeleteSticker(sticker.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteClipBtn, tint = ErrorCrimson)
                }
            }
        }
    }
}

@Composable
fun ManualSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurfaceHighlight)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = ElectricMint
            )
        )
    }
}

@Composable
fun ManualSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = ElectricMint)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ElectricMint,
                activeTrackColor = ElectricMint,
                inactiveTrackColor = StudioOutline
            )
        )
    }
}

@Composable
fun <T> ManualChipRow(
    title: String,
    items: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val isSel = item == selected
                FilterChip(
                    selected = isSel,
                    onClick = { onSelect(item) },
                    label = { Text(labelFor(item), style = MaterialTheme.typography.bodySmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricMintContainer,
                        selectedLabelColor = ElectricMint,
                        containerColor = StudioSurfaceHighlight,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSel,
                        borderColor = StudioOutline,
                        selectedBorderColor = ElectricMint
                    )
                )
            }
        }
    }
}
