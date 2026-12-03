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
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.data.model.AutoPublishSettings
import com.example.data.model.BuiltInStickerType
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.EditorMode
import com.example.data.model.KeyframeMotionConfig
import com.example.data.model.KeyframeMotionPreset
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayVideoConfig
import com.example.data.model.ProjectState
import com.example.data.model.RenderSpeedProfile
import com.example.data.model.RenderState
import com.example.data.model.SocialUploadJobStatus
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TransitionType
import com.example.data.model.WatermarkBlurConfig
import com.example.data.model.YouTubePrivacy
import com.example.engine.BuiltInSfxType
import com.example.engine.OnlineSfxAsset
import com.example.engine.OnlineStickerAsset
import com.example.engine.VoiceRecordingState
import com.example.ui.OnlineAssetUiState
import com.example.ui.components.AutoPublishCard
import com.example.ui.components.BackgroundUploadStatusStrip
import com.example.ui.components.CompositionPreviewPlayer
import com.example.ui.components.FineTunePanel
import com.example.ui.components.ManualToolDeck
import com.example.ui.components.ManualToolTab
import com.example.ui.components.OnlineAssetSheet
import com.example.ui.components.OnlinePackSheetMode
import com.example.ui.components.PresetCarousel
import com.example.ui.components.RenderStatusCard
import com.example.ui.components.TimelineEditorPanel
import com.example.ui.components.formatDuration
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
    project: ProjectState,
    defaultLogoConfig: DefaultLogoConfig,
    playheadMs: Long,
    isInspecting: Boolean,
    previewWithEffects: Boolean,
    renderState: RenderState,
    voiceState: VoiceRecordingState,
    onlineStickersState: OnlineAssetUiState<OnlineStickerAsset>,
    onlineSfxState: OnlineAssetUiState<OnlineSfxAsset>,
    downloadingAssetId: String?,
    autoPublishSettings: AutoPublishSettings,
    uploadJobs: List<SocialUploadJobStatus>,
    onToggleQuickSendYouTube: (Boolean) -> Unit,
    onToggleQuickSendFacebook: (Boolean) -> Unit,
    onConnectYouTube: () -> Unit,
    onConnectFacebook: () -> Unit,
    onDisconnectYouTube: () -> Unit,
    onDisconnectFacebook: () -> Unit,
    onUpdateAutoPublish: (Boolean?, Boolean?, Boolean?, YouTubePrivacy?, String?) -> Unit,
    onDismissUploadJobs: () -> Unit,
    onDirectPublishClip: (RenderedClipEntity, Boolean, Boolean) -> Unit,
    onSetEditorMode: (EditorMode) -> Unit,
    onPickNewProjectVideos: () -> Unit,
    onAddMoreVideos: () -> Unit,
    onPickOverlayVideo: () -> Unit,
    onPickAudioForTrack: (Int) -> Unit,
    onAddBuiltInSfx: (BuiltInSfxType, String) -> Unit,
    onLoadOnlineStickers: (String, String) -> Unit,
    onLoadOnlineSfx: (String) -> Unit,
    onSelectOnlineSticker: (OnlineStickerAsset) -> Unit,
    onSelectOnlineSfx: (OnlineSfxAsset) -> Unit,
    onPickDefaultLogo: () -> Unit,
    onUpdateDefaultLogoCorner: (LogoCornerPreset) -> Unit,
    onUpdateDefaultLogoAutoApply: (Boolean) -> Unit,
    onApplyDefaultLogoNow: () -> Unit,
    onClearDefaultLogo: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: () -> Unit,
    onSelectPreset: (AutoEditPreset) -> Unit,
    onUpdateConfig: ((AutoEditConfig) -> AutoEditConfig) -> Unit,
    onTogglePreviewEffects: (Boolean) -> Unit,
    onUpdatePlayhead: (Long) -> Unit,
    onSelectVideoClip: (String) -> Unit,
    onSplitClip: () -> Unit,
    onTrimClip: (Long, Long) -> Unit,
    onSetClipSpeed: (Float) -> Unit,
    onSetClipSpeedCurve: (SpeedCurvePreset) -> Unit,
    onSetTransition: (String, TransitionType) -> Unit,
    onDeleteVideoClip: () -> Unit,
    onSelectAudioClip: (String) -> Unit,
    onDragAudioClip: (String, Long, Boolean) -> Unit,
    onToggleAudioTrack: (String) -> Unit,
    onToggleAudioNoiseClean: (String) -> Unit,
    onUpdateAudioVolume: (Float) -> Unit,
    onDeleteAudioClip: (String) -> Unit,
    onSelectKeyframePreset: (KeyframeMotionPreset) -> Unit,
    onUpdateKeyframeMotion: ((KeyframeMotionConfig) -> KeyframeMotionConfig) -> Unit,
    onAddTextOverlay: (String, TextAnimationType, Int) -> Unit,
    onDeleteTextOverlay: (String) -> Unit,
    onPickCustomPngSticker: () -> Unit,
    onAddBuiltInSticker: (BuiltInStickerType) -> Unit,
    onSelectSticker: (String) -> Unit,
    onUpdateSelectedSticker: ((StickerOverlayItem) -> StickerOverlayItem) -> Unit,
    onDragSelectedSticker: (Float, Float) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onUpdateBlur: ((WatermarkBlurConfig) -> WatermarkBlurConfig) -> Unit,
    onUpdateOverlayVideo: ((OverlayVideoConfig) -> OverlayVideoConfig) -> Unit,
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
    val scrollState = rememberScrollState()
    val isBusy = renderState is RenderState.Preparing || renderState is RenderState.Rendering
    var activeManualTab by rememberSaveable { mutableStateOf(ManualToolTab.CUT_TRANS) }
    var seekSignalMs by remember { mutableStateOf<Long?>(null) }
    var onlinePackSheetMode by remember { mutableStateOf<OnlinePackSheetMode?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Dual Mode Switcher: Auto Edit vs Manual Pro
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ModeTogglePill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = strings.modeAuto,
                    selected = project.mode == EditorMode.AUTO,
                    onClick = { onSetEditorMode(EditorMode.AUTO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_auto_pill")
                )
                ModeTogglePill(
                    icon = Icons.Rounded.Tune,
                    label = strings.modeManual,
                    selected = project.mode == EditorMode.MANUAL,
                    onClick = { onSetEditorMode(EditorMode.MANUAL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_manual_pill")
                )
            }

            if (uploadJobs.isNotEmpty()) {
                BackgroundUploadStatusStrip(
                    strings = strings,
                    jobs = uploadJobs,
                    onDismissCompleted = onDismissUploadJobs
                )
            }

            if (isInspecting) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(StudioSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricMint)
                }
            } else if (project.videoClips.isEmpty()) {
                EmptyStudioHeroCard(
                    strings = strings,
                    onPickVideo = onPickNewProjectVideos
                )
                WorkflowStepsStrip(strings = strings)
                PresetCarousel(
                    strings = strings,
                    selectedPreset = project.editConfig.preset,
                    onSelectPreset = onSelectPreset
                )
                AutoPublishCard(
                    strings = strings,
                    settings = autoPublishSettings,
                    onToggleQuickSendYouTube = onToggleQuickSendYouTube,
                    onToggleQuickSendFacebook = onToggleQuickSendFacebook,
                    onConnectYouTube = onConnectYouTube,
                    onConnectFacebook = onConnectFacebook,
                    onDisconnectYouTube = onDisconnectYouTube,
                    onDisconnectFacebook = onDisconnectFacebook,
                    onUpdateSettings = onUpdateAutoPublish
                )
            } else {
                // Live Composition Preview Player
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompositionPreviewPlayer(
                        project = project,
                        applyEffects = previewWithEffects,
                        isRendering = isBusy,
                        seekSignalMs = seekSignalMs,
                        onSeekConsumed = { seekSignalMs = null },
                        onPositionChanged = onUpdatePlayhead,
                        showBlurGuide = project.mode == EditorMode.MANUAL &&
                            activeManualTab == ManualToolTab.BLUR_CHROMA,
                        onUpdateBlurBox = onUpdateBlur,
                        showStickerGuide = project.mode == EditorMode.MANUAL &&
                            activeManualTab == ManualToolTab.STICKER_PNG,
                        onDragSelectedSticker = onDragSelectedSticker,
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
                            onClick = onPickNewProjectVideos,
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
                            Text(strings.changeVideoButton, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    val primary = project.primaryClip
                    if (primary != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioSurfaceElevated)
                                .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = primary.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${primary.width}×${primary.height} • ${formatDuration(project.totalVideoDurationMs)} • ${project.editConfig.renderProfile.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricMint
                            )
                        }
                    }
                }

                if (project.mode == EditorMode.AUTO) {
                    PresetCarousel(
                        strings = strings,
                        selectedPreset = project.editConfig.preset,
                        onSelectPreset = onSelectPreset
                    )
                    FineTunePanel(
                        strings = strings,
                        config = project.editConfig,
                        sourceDurationMs = project.totalVideoDurationMs,
                        onUpdateConfig = onUpdateConfig
                    )
                } else {
                    TimelineEditorPanel(
                        strings = strings,
                        project = project,
                        playheadMs = playheadMs,
                        onScrubPlayhead = { ms ->
                            onUpdatePlayhead(ms)
                            seekSignalMs = ms
                        },
                        onSelectVideoClip = onSelectVideoClip,
                        onCycleTransition = onSetTransition,
                        onAddVideoClip = onAddMoreVideos,
                        onSelectAudioClip = onSelectAudioClip,
                        onDragAudioClip = onDragAudioClip,
                        onToggleAudioTrack = onToggleAudioTrack,
                        onPickAudioTrack = onPickAudioForTrack,
                        onPickOverlayVideo = onPickOverlayVideo
                    )

                    ManualToolDeck(
                        strings = strings,
                        project = project,
                        defaultLogoConfig = defaultLogoConfig,
                        voiceState = voiceState,
                        activeTab = activeManualTab,
                        onSelectTab = { activeManualTab = it },
                        onSplitClip = onSplitClip,
                        onTrimClip = onTrimClip,
                        onSetClipSpeed = onSetClipSpeed,
                        onSetClipSpeedCurve = onSetClipSpeedCurve,
                        onSetTransition = onSetTransition,
                        onDeleteVideoClip = onDeleteVideoClip,
                        onPickAudioTrack = onPickAudioForTrack,
                        onAddBuiltInSfx = onAddBuiltInSfx,
                        onOpenOnlineSfx = { onlinePackSheetMode = OnlinePackSheetMode.ONLINE_SFX },
                        onStartVoiceRecord = onStartVoiceRecord,
                        onStopVoiceRecord = onStopVoiceRecord,
                        onUpdateAudioVolume = onUpdateAudioVolume,
                        onToggleAudioTrack = onToggleAudioTrack,
                        onToggleAudioNoiseClean = onToggleAudioNoiseClean,
                        onDeleteAudioClip = onDeleteAudioClip,
                        onUpdateConfig = onUpdateConfig,
                        onSelectKeyframePreset = onSelectKeyframePreset,
                        onUpdateKeyframeMotion = onUpdateKeyframeMotion,
                        onAddTextOverlay = onAddTextOverlay,
                        onDeleteTextOverlay = onDeleteTextOverlay,
                        onPickCustomPngSticker = onPickCustomPngSticker,
                        onOpenOnlineGifs = { onlinePackSheetMode = OnlinePackSheetMode.GIF_STICKERS },
                        onPickDefaultLogo = onPickDefaultLogo,
                        onUpdateDefaultLogoCorner = onUpdateDefaultLogoCorner,
                        onUpdateDefaultLogoAutoApply = onUpdateDefaultLogoAutoApply,
                        onApplyDefaultLogoNow = onApplyDefaultLogoNow,
                        onClearDefaultLogo = onClearDefaultLogo,
                        onAddBuiltInSticker = onAddBuiltInSticker,
                        onSelectSticker = onSelectSticker,
                        onUpdateSelectedSticker = onUpdateSelectedSticker,
                        onDeleteSticker = onDeleteSticker,
                        onUpdateBlur = onUpdateBlur,
                        onPickOverlayVideo = onPickOverlayVideo,
                        onUpdateOverlayVideo = onUpdateOverlayVideo,
                        onRemoveOverlayVideo = onRemoveOverlayVideo,
                        onSetExportResolution = onSetExportResolution
                    )
                }

                AutoPublishCard(
                    strings = strings,
                    settings = autoPublishSettings,
                    onToggleQuickSendYouTube = onToggleQuickSendYouTube,
                    onToggleQuickSendFacebook = onToggleQuickSendFacebook,
                    onConnectYouTube = onConnectYouTube,
                    onConnectFacebook = onConnectFacebook,
                    onDisconnectYouTube = onDisconnectYouTube,
                    onDisconnectFacebook = onDisconnectFacebook,
                    onUpdateSettings = onUpdateAutoPublish
                )

                RenderStatusCard(
                    strings = strings,
                    renderState = renderState,
                    autoPublishSettings = autoPublishSettings,
                    onCancelRender = onCancelRender,
                    onPlayClip = onPlayClip,
                    onSaveToGallery = onSaveToGallery,
                    onShareClip = onShareClip,
                    onDirectPublishClip = onDirectPublishClip,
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
                            .padding(horizontal = 16.dp)
                            .height(56.dp)
                            .testTag("start_render_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (project.mode == EditorMode.AUTO) {
                                strings.startAutoRender
                            } else {
                                strings.startManualRender
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        val activeSheetMode = onlinePackSheetMode
        if (activeSheetMode != null) {
            OnlineAssetSheet(
                mode = activeSheetMode,
                strings = strings,
                stickersState = onlineStickersState,
                sfxState = onlineSfxState,
                downloadingAssetId = downloadingAssetId,
                onLoadStickers = onLoadOnlineStickers,
                onLoadSfx = onLoadOnlineSfx,
                onSelectSticker = { asset ->
                    onSelectOnlineSticker(asset)
                    onlinePackSheetMode = null
                },
                onSelectSfx = { sfx ->
                    onSelectOnlineSfx(sfx)
                    onlinePackSheetMode = null
                },
                onDismiss = { onlinePackSheetMode = null }
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ElectricMintContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) ElectricMint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ElectricMint else MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, StudioOutline, RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero_banner),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElectricMintContainer)
                    .border(1.dp, ElectricMint.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = ElectricMint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = strings.heroTitle,
                style = MaterialTheme.typography.headlineSmall,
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
                    .height(54.dp)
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
            .padding(horizontal = 16.dp),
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
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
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
