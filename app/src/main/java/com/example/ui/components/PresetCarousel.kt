package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoEditPreset
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioBlueContainer
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.WarmCoral
import com.example.ui.theme.WarmCoralContainer

private data class PresetUiModel(
    val preset: AutoEditPreset,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val accentBg: Color
)

@Composable
fun PresetCarousel(
    strings: UiStrings,
    selectedPreset: AutoEditPreset,
    onSelectPreset: (AutoEditPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemsList = listOf(
        PresetUiModel(
            preset = AutoEditPreset.NEWS_DOC,
            title = strings.presetNewsDocTitle,
            subtitle = strings.presetNewsDocDesc,
            icon = Icons.Rounded.Newspaper,
            accent = ElectricMint,
            accentBg = ElectricMintContainer
        ),
        PresetUiModel(
            preset = AutoEditPreset.AUTO_REMIX,
            title = strings.presetAutoRemixTitle,
            subtitle = strings.presetAutoRemixDesc,
            icon = Icons.Rounded.AutoAwesome,
            accent = ElectricMint,
            accentBg = ElectricMintContainer
        ),
        PresetUiModel(
            preset = AutoEditPreset.CARTOON_2D,
            title = strings.presetCartoon2DTitle,
            subtitle = strings.presetCartoon2DDesc,
            icon = Icons.Rounded.Brush,
            accent = AmberGold,
            accentBg = WarmCoralContainer
        ),
        PresetUiModel(
            preset = AutoEditPreset.REELS_VERTICAL,
            title = strings.presetReelsTitle,
            subtitle = strings.presetReelsDesc,
            icon = Icons.Rounded.CropPortrait,
            accent = WarmCoral,
            accentBg = WarmCoralContainer
        ),
        PresetUiModel(
            preset = AutoEditPreset.FAST_TURBO,
            title = strings.presetTurboTitle,
            subtitle = strings.presetTurboDesc,
            icon = Icons.Rounded.Bolt,
            accent = StudioBlue,
            accentBg = StudioBlueContainer
        ),
        PresetUiModel(
            preset = AutoEditPreset.MUTE_VISUAL,
            title = strings.presetMuteVisualTitle,
            subtitle = strings.presetMuteVisualDesc,
            icon = Icons.AutoMirrored.Rounded.VolumeOff,
            accent = WarmCoral,
            accentBg = WarmCoralContainer
        ),
        PresetUiModel(
            preset = AutoEditPreset.CUSTOM,
            title = strings.presetCustomTitle,
            subtitle = strings.presetCustomDesc,
            icon = Icons.Rounded.Tune,
            accent = ElectricMint,
            accentBg = ElectricMintContainer
        )
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = strings.presetsSectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(itemsList, key = { it.preset.id }) { item ->
                val isSelected = item.preset == selectedPreset
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) item.accent else StudioOutline,
                    label = "preset_border"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) item.accentBg.copy(alpha = 0.55f) else StudioSurfaceElevated,
                    label = "preset_bg"
                )

                Column(
                    modifier = Modifier
                        .width(192.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgColor)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelectPreset(item.preset) }
                        .padding(14.dp)
                        .testTag("preset_card_${item.preset.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(item.accentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
