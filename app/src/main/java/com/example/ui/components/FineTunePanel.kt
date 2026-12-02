package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AspectRatioOption
import com.example.data.model.AudioTransformMode
import com.example.data.model.AutoBgRemoveMode
import com.example.data.model.AutoEditConfig
import com.example.data.model.ColorGradePreset
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.VisualStylePreset
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral
import java.util.Locale

@Composable
fun FineTunePanel(
    strings: UiStrings,
    config: AutoEditConfig,
    sourceDurationMs: Long,
    onUpdateConfig: ((AutoEditConfig) -> AutoEditConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutline, RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("fine_tune_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = ElectricMint
                )
                Column {
                    Text(
                        text = strings.fineTuneTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = config.summaryString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Auto Corner-Logo Crop toggle + margin slider
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceHighlight)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Crop,
                            contentDescription = null,
                            tint = ElectricMint
                        )
                        Text(
                            text = strings.autoCornerCropLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = config.autoCornerCrop,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(autoCornerCrop = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = ElectricMint
                        ),
                        modifier = Modifier.testTag("auto_corner_crop_switch")
                    )
                }

                if (config.autoCornerCrop) {
                    SliderControlRow(
                        label = strings.cornerCropMarginLabel,
                        valueText = "${(config.cornerCropPercent * 100).toInt()}%",
                        value = config.cornerCropPercent,
                        valueRange = 0.06f..0.22f,
                        onValueChange = { margin ->
                            onUpdateConfig { it.copy(cornerCropPercent = margin) }
                        }
                    )
                }

                // Auto Background Remove selector (Studio Blur / Dark Studio / Green BG)
                val bgModes = listOf(
                    AutoBgRemoveMode.NONE,
                    AutoBgRemoveMode.STUDIO_BLUR,
                    AutoBgRemoveMode.DARK_STUDIO,
                    AutoBgRemoveMode.GREEN_SCREEN
                )
                ChipGroupRow(
                    title = strings.autoBgRemoveLabel,
                    items = bgModes,
                    selectedItem = config.autoBgRemoveMode,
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

                // Visual Style (2D Cartoon / Anime / Comic / Normal)
                ChipGroupRow(
                    title = strings.visualStyleLabel,
                    items = VisualStylePreset.entries,
                    selectedItem = config.visualStyle,
                    labelFor = { style ->
                        when (style) {
                            VisualStylePreset.NONE -> strings.styleNone
                            VisualStylePreset.CARTOON_2D -> strings.styleCartoon2D
                            VisualStylePreset.ANIME_CEL -> strings.styleAnimeCel
                            VisualStylePreset.COMIC_INK -> strings.styleComicInk
                        }
                    },
                    onSelect = { style -> onUpdateConfig { it.copy(visualStyle = style) } }
                )

                if (config.visualStyle != VisualStylePreset.NONE) {
                    SliderControlRow(
                        label = strings.edgeStrengthLabel,
                        valueText = "${(config.edgeStrength * 100).toInt()}%",
                        value = config.edgeStrength,
                        valueRange = 0.2f..1.2f,
                        onValueChange = { strength ->
                            onUpdateConfig { it.copy(edgeStrength = strength) }
                        }
                    )
                }

                // Vignette Slider
                SliderControlRow(
                    label = strings.vignetteLabel,
                    valueText = "${(config.vignetteStrength * 100).toInt()}%",
                    value = config.vignetteStrength,
                    valueRange = 0f..1f,
                    onValueChange = { vig ->
                        onUpdateConfig { it.copy(vignetteStrength = vig) }
                    }
                )

                // Trim Start/End Range Slider
                if (sourceDurationMs > 1500L) {
                    val startMs = (sourceDurationMs * config.trimStartRatio).toLong()
                    val endMs = (sourceDurationMs * config.trimEndRatio).toLong()
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.trimRangeLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${formatDuration(startMs)} - ${formatDuration(endMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricMint
                            )
                        }
                        RangeSlider(
                            value = config.trimStartRatio..config.trimEndRatio,
                            onValueChange = { range ->
                                val s = range.start.coerceIn(0f, 0.90f)
                                val e = range.endInclusive.coerceAtLeast(s + 0.08f).coerceIn(0.1f, 1f)
                                onUpdateConfig { it.copy(trimStartRatio = s, trimEndRatio = e) }
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricMint,
                                activeTrackColor = ElectricMint,
                                inactiveTrackColor = StudioOutline
                            ),
                            modifier = Modifier.testTag("trim_range_slider")
                        )
                    }
                }

                // Mirror toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceHighlight)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = null,
                            tint = WarmCoral
                        )
                        Text(
                            text = strings.mirrorLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = config.mirrorHorizontal,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(mirrorHorizontal = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = ElectricMint
                        ),
                        modifier = Modifier.testTag("mirror_switch")
                    )
                }

                // Dynamic Motion Pulse toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceHighlight)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Animation,
                            contentDescription = null,
                            tint = AmberGold
                        )
                        Text(
                            text = strings.dynamicMotionLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = config.dynamicZoomPulse,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(dynamicZoomPulse = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = ElectricMint
                        ),
                        modifier = Modifier.testTag("dynamic_motion_switch")
                    )
                }

                // Zoom Slider
                SliderControlRow(
                    label = strings.zoomLabel,
                    valueText = String.format(Locale.US, "%.2fx", config.zoomScale),
                    value = config.zoomScale,
                    valueRange = 1.0f..1.30f,
                    onValueChange = { valRounded ->
                        onUpdateConfig { it.copy(zoomScale = valRounded) }
                    }
                )

                // Speed Slider
                SliderControlRow(
                    label = strings.speedLabel,
                    valueText = String.format(Locale.US, "%.2fx", config.speedFactor),
                    value = config.speedFactor,
                    valueRange = 0.85f..1.30f,
                    onValueChange = { valSpeed ->
                        onUpdateConfig { it.copy(speedFactor = valSpeed) }
                    }
                )

                // Micro Tilt Slider
                SliderControlRow(
                    label = strings.tiltLabel,
                    valueText = String.format(Locale.US, "%.1f°", config.tiltDegrees),
                    value = config.tiltDegrees,
                    valueRange = -3.0f..3.0f,
                    onValueChange = { valTilt ->
                        onUpdateConfig { it.copy(tiltDegrees = valTilt) }
                    }
                )

                // Aspect Ratio Chips
                ChipGroupRow(
                    title = strings.aspectLabel,
                    items = AspectRatioOption.entries,
                    selectedItem = config.aspectRatio,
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

                // Color Grade Chips
                ChipGroupRow(
                    title = strings.colorGradeLabel,
                    items = ColorGradePreset.entries,
                    selectedItem = config.colorGrade,
                    labelFor = { grade ->
                        when (grade) {
                            ColorGradePreset.NATURAL -> strings.gradeNatural
                            ColorGradePreset.WARM_CINEMA -> strings.gradeWarm
                            ColorGradePreset.VIVID_POP -> strings.gradeVivid
                            ColorGradePreset.COOL_STUDIO -> strings.gradeCool
                            ColorGradePreset.CRISP_HIGH -> strings.gradeCrisp
                        }
                    },
                    onSelect = { grade -> onUpdateConfig { it.copy(colorGrade = grade) } }
                )

                // Audio Engine Chips
                ChipGroupRow(
                    title = strings.audioModeLabel,
                    items = AudioTransformMode.entries,
                    selectedItem = config.audioMode,
                    labelFor = { mode ->
                        when (mode) {
                            AudioTransformMode.PITCH_AND_SPEED -> strings.audioPitchShift
                            AudioTransformMode.MUTE_AUDIO -> strings.audioMute
                            AudioTransformMode.KEEP_AUDIO -> strings.audioOriginal
                        }
                    },
                    onSelect = { mode -> onUpdateConfig { it.copy(audioMode = mode) } }
                )

                // Pitch Slider (visible when Pitch Shift enabled)
                if (config.audioMode == AudioTransformMode.PITCH_AND_SPEED) {
                    val pct = ((config.pitchFactor - 1f) * 100).toInt()
                    SliderControlRow(
                        label = strings.pitchLabel,
                        valueText = if (pct >= 0) "+$pct%" else "$pct%",
                        value = config.pitchFactor,
                        valueRange = 0.92f..1.08f,
                        onValueChange = { valPitch ->
                            onUpdateConfig { it.copy(pitchFactor = valPitch) }
                        }
                    )
                }

                // Render Speed Profile
                ChipGroupRow(
                    title = strings.renderQualityLabel,
                    items = RenderSpeedProfile.entries,
                    selectedItem = config.renderProfile,
                    labelFor = { profile ->
                        when (profile) {
                            RenderSpeedProfile.FAST_480P -> strings.quality480p
                            RenderSpeedProfile.BALANCED_720P -> strings.quality720p
                            RenderSpeedProfile.HIGH_1080P -> strings.quality1080p
                        }
                    },
                    onSelect = { profile -> onUpdateConfig { it.copy(renderProfile = profile) } }
                )

                // Optional Creator Watermark Text
                Column {
                    Text(
                        text = strings.overlayTextLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = config.overlayText,
                        onValueChange = { text ->
                            onUpdateConfig { it.copy(overlayText = text.take(28)) }
                        },
                        placeholder = {
                            Text(
                                text = strings.overlayTextPlaceholder,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricMint,
                            unfocusedBorderColor = StudioOutline,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overlay_text_input")
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderControlRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricMint
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ElectricMint,
                activeTrackColor = ElectricMint,
                inactiveTrackColor = StudioOutline
            )
        )
    }
}

@Composable
private fun <T> ChipGroupRow(
    title: String,
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(item) },
                    label = {
                        Text(
                            text = labelFor(item),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricMintContainer,
                        selectedLabelColor = ElectricMint,
                        containerColor = StudioSurfaceHighlight,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = ElectricMint
                    )
                )
            }
        }
    }
}
