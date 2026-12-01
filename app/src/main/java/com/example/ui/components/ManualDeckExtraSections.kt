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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenWith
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
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.ProjectState
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TimelineAudioClip
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral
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
    onPickCustomPng: () -> Unit,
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

        OutlinedButton(
            onClick = onPickCustomPng,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricMint),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_custom_png_button")
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.pickCustomPngBtn)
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

            ManualSliderRow(
                label = strings.stickerScaleLabel,
                valueText = "${(activeSticker.scale * 100).toInt()}%",
                value = activeSticker.scale,
                range = 0.14f..0.95f,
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
                        Icons.Rounded.GraphicEq,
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
