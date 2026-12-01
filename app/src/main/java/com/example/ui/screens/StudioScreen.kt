package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RenderedClipEntity
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
import com.example.data.model.RenderState
import com.example.data.model.SourceVideoInfo
import com.example.ui.components.FineTunePanel
import com.example.ui.components.PresetCarousel
import com.example.ui.components.RenderStatusCard
import com.example.ui.components.VideoPreviewPlayer
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import com.example.ui.strings.UiStrings
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral

@Composable
fun StudioScreen(
    strings: UiStrings,
    sourceVideo: SourceVideoInfo?,
    isInspecting: Boolean,
    editConfig: AutoEditConfig,
    previewWithEffects: Boolean,
    renderState: RenderState,
    onPickVideo: () -> Unit,
    onSelectPreset: (AutoEditPreset) -> Unit,
    onUpdateConfig: ((AutoEditConfig) -> AutoEditConfig) -> Unit,
    onTogglePreviewEffects: (Boolean) -> Unit,
    onStartRender: () -> Unit,
    onCancelRender: () -> Unit,
    onPlayClip: (RenderedClipEntity) -> Unit,
    onSaveToGallery: (RenderedClipEntity) -> Unit,
    onShareClip: (RenderedClipEntity) -> Unit,
    onDismissRenderResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isBusy = renderState is RenderState.Preparing || renderState is RenderState.Rendering

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (isInspecting) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(StudioSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricMint)
                }
            } else if (sourceVideo == null) {
                EmptyStudioHeroCard(
                    strings = strings,
                    onPickVideo = onPickVideo
                )
                WorkflowStepsStrip(strings = strings)
            } else {
                // Active Video Preview + Metadata
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VideoPreviewPlayer(
                        videoUri = sourceVideo.uri,
                        editConfig = editConfig,
                        applyEffects = previewWithEffects,
                        durationMs = sourceVideo.durationMs,
                        aspectRatio = 16f / 9f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioSurfaceElevated)
                                .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PreviewModePill(
                                label = strings.previewWithEffects,
                                selected = previewWithEffects,
                                onClick = { onTogglePreviewEffects(true) }
                            )
                            PreviewModePill(
                                label = strings.originalPreview,
                                selected = !previewWithEffects,
                                onClick = { onTogglePreviewEffects(false) }
                            )
                        }

                        OutlinedButton(
                            onClick = onPickVideo,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("change_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.changeVideoButton, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // Metadata info bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioSurfaceElevated)
                            .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sourceVideo.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${sourceVideo.width}×${sourceVideo.height} • ${formatDuration(sourceVideo.durationMs)} • ${formatFileSize(sourceVideo.fileSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricMint
                        )
                    }
                }
            }

            // Presets Carousel (always visible so users can inspect or pick)
            PresetCarousel(
                strings = strings,
                selectedPreset = editConfig.preset,
                onSelectPreset = onSelectPreset
            )

            // Fine-tune panel when video is selected
            if (sourceVideo != null) {
                FineTunePanel(
                    strings = strings,
                    config = editConfig,
                    sourceDurationMs = sourceVideo.durationMs,
                    onUpdateConfig = onUpdateConfig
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
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(58.dp)
                            .testTag("start_render_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.startAutoRender,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStudioHeroCard(
    strings: UiStrings,
    onPickVideo: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, StudioOutline, RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero_banner),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            StudioBackground.copy(alpha = 0.55f),
                            StudioBackground.copy(alpha = 0.90f),
                            StudioBackground.copy(alpha = 0.97f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElectricMintContainer)
                    .border(1.dp, ElectricMint.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = ElectricMint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = strings.heroTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = strings.heroSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onPickVideo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricMint,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("select_video_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = strings.selectVideoButton,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun WorkflowStepsStrip(strings: UiStrings) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StepChip(
            icon = Icons.Rounded.VideoLibrary,
            label = strings.stepPick,
            tint = StudioBlue,
            modifier = Modifier.weight(1f)
        )
        StepChip(
            icon = Icons.Rounded.AutoAwesome,
            label = strings.stepAutoEdit,
            tint = WarmCoral,
            modifier = Modifier.weight(1f)
        )
        StepChip(
            icon = Icons.Rounded.Bolt,
            label = strings.stepFastRender,
            tint = ElectricMint,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StepChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PreviewModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) ElectricMintContainer else StudioSurfaceHighlight.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) ElectricMint else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
