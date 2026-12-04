package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.RenderedClipEntity
import com.example.data.model.AutoEditConfig
import com.example.data.model.AutoEditPreset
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
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.StickerOverlayItem
import com.example.data.model.TextAnimationType
import com.example.data.model.TransitionType
import com.example.data.model.WatermarkBlurConfig
import com.example.engine.BuiltInSfxType
import com.example.engine.OnlineSfxAsset
import com.example.engine.OnlineStickerAsset
import com.example.engine.VoiceRecordingState
import com.example.ui.OnlineAssetUiState
import com.example.ui.components.CompositionPreviewPlayer
import com.example.ui.components.OnlineAssetSheet
import com.example.ui.components.OnlinePackSheetMode
import com.example.ui.components.PresetCarousel
import com.example.ui.components.ProBottomToolbar
import com.example.ui.components.ProToolPanel
import com.example.ui.components.ProToolPanelOverlay
import com.example.ui.components.TimelineEditorPanel
import com.example.ui.components.TimelineSelectionFocus
import com.example.ui.components.formatDuration
import com.example.ui.strings.UiStrings
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ProBackground
import com.example.ui.theme.SelectionYellow
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.WarmCoral

@Composable
fun StudioScreen(
    strings: UiStrings,
    project: ProjectState,
    defaultLogoConfig: DefaultLogoConfig,
    playheadMs: Long,
    isInspecting: Boolean,
    previewWithEffects: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    renderState: RenderState,
    voiceState: VoiceRecordingState,
    onlineStickersState: OnlineAssetUiState<OnlineStickerAsset>,
    onlineSfxState: OnlineAssetUiState<OnlineSfxAsset>,
    downloadingAssetId: String?,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCloseProjectToHome: () -> Unit,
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
    onDuplicateVideoClip: () -> Unit,
    onTrimClip: (Long, Long) -> Unit,
    onSetClipSpeed: (Float) -> Unit,
    onSetClipSpeedCurve: (SpeedCurvePreset) -> Unit,
    onSetTransition: (String, TransitionType) -> Unit,
    onDeleteVideoClip: () -> Unit,
    onSelectAudioClip: (String) -> Unit,
    onSplitAudioClip: () -> Unit,
    onDuplicateAudioClip: () -> Unit,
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
    onDragOverlayTimeline: (Long, Boolean) -> Unit,
    onDragOverlayBox: (Float, Float) -> Unit,
    onScaleOverlayBox: (Float) -> Unit,
    onTrimOverlay: (Long, Long) -> Unit,
    onSplitOverlay: () -> Unit,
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
    val isBusy = renderState is RenderState.Preparing || renderState is RenderState.Rendering
    var seekSignalMs by remember { mutableStateOf<Long?>(null) }
    var onlinePackSheetMode by remember { mutableStateOf<OnlinePackSheetMode?>(null) }
    var selectionFocus by rememberSaveable { mutableStateOf(TimelineSelectionFocus.NONE) }
    var activePanel by rememberSaveable { mutableStateOf(ProToolPanel.NONE) }
    var isPlaying by rememberSaveable { mutableStateOf(true) }
    var showCloseConfirmDialog by remember { mutableStateOf(false) }

    // Open export sheet automatically when a render begins/completes/fails
    LaunchedEffect(renderState) {
        if (renderState !is RenderState.Idle && project.videoClips.isNotEmpty()) {
            activePanel = ProToolPanel.EXPORT_NEXT
        }
    }

    // Hierarchical Back Button Protection — NEVER kicks the user out of the app mid-edit!
    BackHandler(
        enabled = onlinePackSheetMode != null ||
            activePanel != ProToolPanel.NONE ||
            selectionFocus != TimelineSelectionFocus.NONE ||
            project.videoClips.isNotEmpty()
    ) {
        when {
            onlinePackSheetMode != null -> onlinePackSheetMode = null
            activePanel != ProToolPanel.NONE -> activePanel = ProToolPanel.NONE
            selectionFocus != TimelineSelectionFocus.NONE -> selectionFocus = TimelineSelectionFocus.NONE
            project.videoClips.isNotEmpty() -> showCloseConfirmDialog = true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isInspecting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ProBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricMint)
            }
        } else if (project.videoClips.isEmpty()) {
            // Home Picker & Presets Screen (No active project loaded)
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                        modifier = Modifier.weight(1f).testTag("mode_auto_pill")
                    )
                    ModeTogglePill(
                        icon = Icons.Rounded.Tune,
                        label = strings.modeManual,
                        selected = project.mode == EditorMode.MANUAL,
                        onClick = { onSetEditorMode(EditorMode.MANUAL) },
                        modifier = Modifier.weight(1f).testTag("mode_manual_pill")
                    )
                }

                EmptyStudioHeroCard(strings = strings, onPickVideo = onPickNewProjectVideos)
                WorkflowStepsStrip(strings = strings)
                PresetCarousel(
                    strings = strings,
                    selectedPreset = project.editConfig.preset,
                    onSelectPreset = onSelectPreset
                )
            }
        } else {
            // Active Pro Dark OLED Timeline Editor Workspace (Matches Reference Screenshots)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ProBackground)
            ) {
                // 1. Pro Top Bar: [X] [New project v] .......... [HD] [Next >]
                ProTopEditorBar(
                    strings = strings,
                    project = project,
                    renderState = renderState,
                    previewWithEffects = previewWithEffects,
                    onCloseClick = {
                        if (activePanel != ProToolPanel.NONE) {
                            activePanel = ProToolPanel.NONE
                        } else {
                            showCloseConfirmDialog = true
                        }
                    },
                    onProjectMenuClick = {
                        activePanel = if (activePanel == ProToolPanel.PROJECT_MODE) {
                            ProToolPanel.NONE
                        } else {
                            ProToolPanel.PROJECT_MODE
                        }
                    },
                    onTogglePreviewEffects = { onTogglePreviewEffects(!previewWithEffects) },
                    onResolutionClick = {
                        activePanel = if (activePanel == ProToolPanel.FORMAT_HD) {
                            ProToolPanel.NONE
                        } else {
                            ProToolPanel.FORMAT_HD
                        }
                    },
                    onNextClick = {
                        activePanel = if (activePanel == ProToolPanel.EXPORT_NEXT) {
                            ProToolPanel.NONE
                        } else {
                            ProToolPanel.EXPORT_NEXT
                        }
                    }
                )

                // 2. Centered Dark Video Preview Stage (Full height & natural aspect like InShot)
                val previewAspect = project.editConfig.aspectRatio.ratio ?: run {
                    val c = project.primaryClip
                    if (c != null && c.height > 0) {
                        (c.width.toFloat() / c.height.toFloat()).coerceIn(0.45f, 2.2f)
                    } else {
                        9f / 16f
                    }
                }
                val showOverlayGuide = project.overlayVideo != null && (
                    selectionFocus == TimelineSelectionFocus.OVERLAY ||
                        activePanel in listOf(
                            ProToolPanel.OVERLAY_PIP,
                            ProToolPanel.OVERLAY_OPACITY,
                            ProToolPanel.OVERLAY_CUTOUT
                        )
                    )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionPreviewPlayer(
                        project = project,
                        applyEffects = previewWithEffects,
                        isRendering = isBusy,
                        seekSignalMs = seekSignalMs,
                        onSeekConsumed = { seekSignalMs = null },
                        onPositionChanged = onUpdatePlayhead,
                        showBlurGuide = activePanel == ProToolPanel.BLUR_MASK,
                        onUpdateBlurBox = onUpdateBlur,
                        showStickerGuide = activePanel == ProToolPanel.STICKERS_LOGO,
                        onDragSelectedSticker = onDragSelectedSticker,
                        showOverlayGuide = showOverlayGuide,
                        onDragOverlayBox = onDragOverlayBox,
                        onScaleOverlayBox = onScaleOverlayBox,
                        currentPlayheadMs = playheadMs,
                        isPlaying = isPlaying,
                        onTogglePlayPause = { isPlaying = !isPlaying },
                        showSelectionFrame = selectionFocus == TimelineSelectionFocus.VIDEO,
                        aspectRatio = previewAspect
                    )

                    // Bottom-Center Toggle Chevron Pill ('v' matching screenshots)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .clickable {
                                if (activePanel != ProToolPanel.NONE) {
                                    activePanel = ProToolPanel.NONE
                                } else {
                                    onTogglePreviewEffects(!previewWithEffects)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("preview_chevron_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (activePanel != ProToolPanel.NONE) {
                                Icons.Rounded.KeyboardArrowDown
                            } else if (previewWithEffects) {
                                Icons.Rounded.KeyboardArrowDown
                            } else {
                                Icons.Rounded.KeyboardArrowUp
                            },
                            contentDescription = strings.toggleEffectPreview,
                            tint = if (previewWithEffects) Color.White else SelectionYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 3. Middle Transport Row: [Play/Pause] [Overlay]   00:02 / 00:45   [Undo] [Redo]
                ProTransportControlRow(
                    playheadMs = playheadMs,
                    totalDurationMs = project.totalVideoDurationMs.coerceAtLeast(1000L),
                    isPlaying = isPlaying,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    hasOverlay = project.overlayVideo != null,
                    onTogglePlayPause = { isPlaying = !isPlaying },
                    onOverlayQuickClick = {
                        if (project.overlayVideo != null) {
                            selectionFocus = if (selectionFocus == TimelineSelectionFocus.OVERLAY) {
                                TimelineSelectionFocus.NONE
                            } else {
                                TimelineSelectionFocus.OVERLAY
                            }
                            activePanel = ProToolPanel.NONE
                        } else {
                            onPickOverlayVideo()
                        }
                    },
                    onUndo = onUndo,
                    onRedo = onRedo
                )

                // 4. Center-Playhead Scrollable Multi-Track Timeline
                TimelineEditorPanel(
                    strings = strings,
                    project = project,
                    playheadMs = playheadMs,
                    selectionFocus = selectionFocus,
                    onSelectionFocusChange = { focus ->
                        selectionFocus = focus
                        if (focus == TimelineSelectionFocus.NONE) {
                            activePanel = ProToolPanel.NONE
                        }
                    },
                    onScrubPlayhead = { ms ->
                        isPlaying = false
                        onUpdatePlayhead(ms)
                        seekSignalMs = ms
                    },
                    onSelectVideoClip = onSelectVideoClip,
                    onCycleTransition = onSetTransition,
                    onAddVideoClip = onAddMoreVideos,
                    onSelectAudioClip = onSelectAudioClip,
                    onDragAudioClip = onDragAudioClip,
                    onPickAudioTrack = onPickAudioForTrack,
                    onDragOverlayTimeline = onDragOverlayTimeline,
                    onToggleOverlayMute = {
                        onUpdateOverlayVideo { it.copy(muted = !it.muted) }
                    }
                )

                // 5. Slide-Above-Toolbar Contextual Tool Overlay Panel
                AnimatedVisibility(visible = activePanel != ProToolPanel.NONE) {
                    ProToolPanelOverlay(
                        panel = activePanel,
                        strings = strings,
                        project = project,
                        defaultLogoConfig = defaultLogoConfig,
                        voiceState = voiceState,
                        renderState = renderState,
                        onClosePanel = { activePanel = ProToolPanel.NONE },
                        onSetEditorMode = onSetEditorMode,
                        onPickNewProjectVideos = onPickNewProjectVideos,
                        onSelectPreset = onSelectPreset,
                        onUpdateConfig = onUpdateConfig,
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
                        onTrimOverlay = onTrimOverlay,
                        onSplitOverlay = onSplitOverlay,
                        onRemoveOverlayVideo = {
                            onRemoveOverlayVideo()
                            selectionFocus = TimelineSelectionFocus.NONE
                            activePanel = ProToolPanel.NONE
                        },
                        onSetExportResolution = onSetExportResolution,
                        onStartRender = onStartRender,
                        onCancelRender = onCancelRender,
                        onPlayClip = onPlayClip,
                        onSaveToGallery = onSaveToGallery,
                        onShareClip = onShareClip,
                        onDismissRenderResult = onDismissRenderResult
                    )
                }

                // 6. Docked Contextual Bottom Toolbar (Switches Root / Overlay / Audio / Video tools)
                ProBottomToolbar(
                    strings = strings,
                    project = project,
                    selectionFocus = selectionFocus,
                    activePanel = activePanel,
                    onClearSelectionFocus = {
                        selectionFocus = TimelineSelectionFocus.NONE
                        activePanel = ProToolPanel.NONE
                    },
                    onTogglePanel = { target ->
                        activePanel = if (activePanel == target) ProToolPanel.NONE else target
                    },
                    onSplitVideo = onSplitClip,
                    onDuplicateVideo = onDuplicateVideoClip,
                    onDeleteVideo = {
                        onDeleteVideoClip()
                        selectionFocus = TimelineSelectionFocus.NONE
                    },
                    onSplitAudio = onSplitAudioClip,
                    onToggleAudioTrack = {
                        project.primaryAudioClip?.id?.let(onToggleAudioTrack)
                    },
                    onToggleSelectedAudioNoiseClean = {
                        project.primaryAudioClip?.id?.let(onToggleAudioNoiseClean)
                    },
                    onDuplicateAudio = onDuplicateAudioClip,
                    onDeleteAudio = {
                        project.primaryAudioClip?.id?.let(onDeleteAudioClip)
                        selectionFocus = TimelineSelectionFocus.NONE
                    },
                    onOverlayRootClick = {
                        if (project.overlayVideo != null) {
                            selectionFocus = TimelineSelectionFocus.OVERLAY
                            activePanel = ProToolPanel.NONE
                        } else {
                            activePanel = if (activePanel == ProToolPanel.OVERLAY_PIP) {
                                ProToolPanel.NONE
                            } else {
                                ProToolPanel.OVERLAY_PIP
                            }
                        }
                    },
                    onSplitOverlay = onSplitOverlay,
                    onFlipOverlay = {
                        onUpdateOverlayVideo { it.copy(mirrorHorizontal = !it.mirrorHorizontal) }
                    },
                    onReplaceOverlay = onPickOverlayVideo,
                    onDeleteOverlay = {
                        onRemoveOverlayVideo()
                        selectionFocus = TimelineSelectionFocus.NONE
                        activePanel = ProToolPanel.NONE
                    }
                )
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

        if (showCloseConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showCloseConfirmDialog = false },
                containerColor = StudioSurfaceElevated,
                title = { Text(strings.closeProjectConfirmTitle, color = Color.White) },
                text = { Text(strings.closeProjectConfirmBody, color = Color.White.copy(alpha = 0.78f)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showCloseConfirmDialog = false
                            activePanel = ProToolPanel.NONE
                            selectionFocus = TimelineSelectionFocus.NONE
                            onCloseProjectToHome()
                        }
                    ) {
                        Text(strings.closeProjectLeaveBtn, color = WarmCoral, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCloseConfirmDialog = false }) {
                        Text(strings.closeProjectStayBtn, color = ElectricMint, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    }
}

@Composable
private fun ProTopEditorBar(
    strings: UiStrings,
    project: ProjectState,
    renderState: RenderState,
    previewWithEffects: Boolean,
    onCloseClick: () -> Unit,
    onProjectMenuClick: () -> Unit,
    onTogglePreviewEffects: () -> Unit,
    onResolutionClick: () -> Unit,
    onNextClick: () -> Unit
) {
    val hdLabel = when (project.editConfig.renderProfile) {
        com.example.data.model.RenderSpeedProfile.FAST_480P -> "SD"
        com.example.data.model.RenderSpeedProfile.BALANCED_720P -> "HD"
        com.example.data.model.RenderSpeedProfile.HIGH_1080P -> "FHD"
    }
    val nextLabel = when (renderState) {
        is RenderState.Rendering -> "${renderState.progressPercent}%"
        is RenderState.Preparing -> "…"
        else -> strings.nextButton
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(ProBackground)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.size(44.dp).testTag("close_project_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.cancelAction,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onProjectMenuClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("project_mode_dropdown"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (project.mode == EditorMode.AUTO) strings.modeAuto else strings.newProjectDropdown,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onTogglePreviewEffects,
                modifier = Modifier.size(40.dp).testTag("fx_preview_top_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = strings.toggleEffectPreview,
                    tint = if (previewWithEffects) SelectionYellow else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onResolutionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("top_hd_pill"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = hdLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .clickable(onClick = onNextClick)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("top_next_export_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = nextLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                if (renderState is RenderState.Idle || renderState is RenderState.Completed) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProTransportControlRow(
    playheadMs: Long,
    totalDurationMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    hasOverlay: Boolean,
    onTogglePlayPause: () -> Unit,
    onOverlayQuickClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(ProBackground)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(48.dp).testTag("transport_play_pause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            IconButton(
                onClick = onOverlayQuickClick,
                modifier = Modifier.size(44.dp).testTag("transport_overlay_quick")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = "Overlay",
                    tint = if (hasOverlay) SelectionYellow else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatDuration(playheadMs),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Text(
                text = formatDuration(totalDurationMs),
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.50f)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.size(44.dp).testTag("undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.cd_undo),
                    tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onRedo,
                enabled = canRedo,
                modifier = Modifier.size(44.dp).testTag("redo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = stringResource(R.string.cd_redo),
                    tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.size(20.dp)
                )
            }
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
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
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
        StepChip(Icons.Rounded.VideoLibrary, strings.stepPick, StudioBlue, Modifier.weight(1f))
        StepChip(Icons.Rounded.AutoAwesome, strings.stepAutoEdit, WarmCoral, Modifier.weight(1f))
        StepChip(Icons.Rounded.Bolt, strings.stepFastRender, ElectricMint, Modifier.weight(1f))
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
