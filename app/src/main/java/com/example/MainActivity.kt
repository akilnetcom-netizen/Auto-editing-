package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.RenderState
import com.example.ui.ClipShiftViewModel
import com.example.ui.components.FacebookPagePickerDialog
import com.example.ui.components.StudioHeader
import com.example.ui.screens.ExportsScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.strings.stringsFor
import com.example.ui.theme.ClipShiftTheme
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NavRoutes {
    const val STUDIO = "studio"
    const val EXPORTS = "exports"
    const val PLAYER = "player/{clipId}"
    fun playerRoute(clipId: Long): String = "player/$clipId"
}

class MainActivity : ComponentActivity() {

    private val _pendingOAuthUri = MutableStateFlow<Uri?>(null)
    private val pendingOAuthUri: StateFlow<Uri?> = _pendingOAuthUri.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _pendingOAuthUri.value = intent?.data
        enableEdgeToEdge()
        setContent {
            ClipShiftTheme {
                ClipShiftApp(
                    pendingOAuthUriFlow = pendingOAuthUri,
                    onConsumeOAuthUri = { _pendingOAuthUri.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        _pendingOAuthUri.value = intent.data
    }
}

@Composable
fun ClipShiftApp(
    pendingOAuthUriFlow: StateFlow<Uri?>,
    onConsumeOAuthUri: () -> Unit,
    viewModel: ClipShiftViewModel = viewModel()
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }
    val projectState by viewModel.projectState.collectAsStateWithLifecycle()
    val defaultLogoConfig by viewModel.defaultLogoConfig.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val isInspecting by viewModel.isInspectingVideo.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadPositionMs.collectAsStateWithLifecycle()
    val previewWithEffects by viewModel.previewWithEffects.collectAsStateWithLifecycle()
    val renderState by viewModel.renderState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceRecordingState.collectAsStateWithLifecycle()
    val onlineStickersState by viewModel.onlineStickersState.collectAsStateWithLifecycle()
    val onlineSfxState by viewModel.onlineSfxState.collectAsStateWithLifecycle()
    val downloadingAssetId by viewModel.downloadingAssetId.collectAsStateWithLifecycle()
    val renderedClips by viewModel.renderedClips.collectAsStateWithLifecycle()
    val autoPublishSettings by viewModel.autoPublishSettings.collectAsStateWithLifecycle()
    val uploadJobs by viewModel.uploadJobs.collectAsStateWithLifecycle()
    val pendingFacebookPages by viewModel.pendingFacebookPages.collectAsStateWithLifecycle()
    val pendingOAuthUri by pendingOAuthUriFlow.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(pendingOAuthUri) {
        val uri = pendingOAuthUri
        if (uri != null) {
            viewModel.handleOAuthRedirectUri(uri)
            onConsumeOAuthUri()
        }
    }

    LaunchedEffect(renderState) {
        val done = renderState as? RenderState.Completed
        if (done != null) {
            viewModel.maybeAutoQuickSendOnRenderComplete(done.clip)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val newProjectVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onVideosPicked(uris, replaceProject = true)
        }
    }

    val appendVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onVideosPicked(uris, replaceProject = false)
        }
    }

    val overlayVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onOverlayVideoPicked(uri)
        }
    }

    val stickerPngPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onCustomPngStickerPicked(uri)
        }
    }

    val defaultLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveDefaultLogoFromUri(uri)
        }
    }

    var pendingAudioTrackIndex by remember { mutableIntStateOf(0) }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onAudioPicked(uri, pendingAudioTrackIndex)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            viewModel.showMessage(strings.micPermissionDenied)
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Start background foreground service regardless; notification shows if permission granted
        viewModel.startBackgroundRender()
    }

    val requestVoiceRecord = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val launchBackgroundRender = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startBackgroundRender()
            } else {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.startBackgroundRender()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavRoutes.STUDIO
    val showTopLevelNav = currentRoute == NavRoutes.STUDIO || currentRoute == NavRoutes.EXPORTS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = StudioBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == NavRoutes.STUDIO,
                            onClick = {
                                navController.navigate(NavRoutes.STUDIO) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == NavRoutes.STUDIO) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = null
                                )
                            },
                            label = { Text(strings.navStudio) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricMint,
                                selectedTextColor = ElectricMint,
                                indicatorColor = ElectricMintContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_studio")
                        )

                        NavigationBarItem(
                            selected = currentRoute == NavRoutes.EXPORTS,
                            onClick = {
                                navController.navigate(NavRoutes.EXPORTS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (renderedClips.isNotEmpty()) {
                                            Badge(containerColor = ElectricMint, contentColor = MaterialTheme.colorScheme.onPrimary) {
                                                Text("${renderedClips.size}")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (currentRoute == NavRoutes.EXPORTS) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary,
                                        contentDescription = null
                                    )
                                }
                            },
                            label = { Text(strings.navExports) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricMint,
                                selectedTextColor = ElectricMint,
                                indicatorColor = ElectricMintContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_exports")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        NavigationRailItem(
                            selected = currentRoute == NavRoutes.STUDIO,
                            onClick = {
                                navController.navigate(NavRoutes.STUDIO) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == NavRoutes.STUDIO) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = null
                                )
                            },
                            label = { Text(strings.navStudio) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricMint,
                                selectedTextColor = ElectricMint,
                                indicatorColor = ElectricMintContainer
                            )
                        )
                        NavigationRailItem(
                            selected = currentRoute == NavRoutes.EXPORTS,
                            onClick = {
                                navController.navigate(NavRoutes.EXPORTS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == NavRoutes.EXPORTS) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary,
                                    contentDescription = null
                                )
                            },
                            label = { Text(strings.navExports) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricMint,
                                selectedTextColor = ElectricMint,
                                indicatorColor = ElectricMintContainer
                            )
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    if (showTopLevelNav) {
                        StudioHeader(
                            strings = strings,
                            language = language,
                            showUndoRedo = currentRoute == NavRoutes.STUDIO && projectState.videoClips.isNotEmpty(),
                            canUndo = canUndo,
                            canRedo = canRedo,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onToggleLanguage = viewModel::toggleLanguage
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.STUDIO,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(NavRoutes.STUDIO) {
                            StudioScreen(
                                strings = strings,
                                project = projectState,
                                defaultLogoConfig = defaultLogoConfig,
                                playheadMs = playheadMs,
                                isInspecting = isInspecting,
                                previewWithEffects = previewWithEffects,
                                renderState = renderState,
                                voiceState = voiceState,
                                onlineStickersState = onlineStickersState,
                                onlineSfxState = onlineSfxState,
                                downloadingAssetId = downloadingAssetId,
                                autoPublishSettings = autoPublishSettings,
                                uploadJobs = uploadJobs,
                                onToggleQuickSendYouTube = viewModel::setQuickSendYouTubeApp,
                                onToggleQuickSendFacebook = viewModel::setQuickSendFacebookApp,
                                onConnectYouTube = viewModel::connectYouTube,
                                onConnectFacebook = viewModel::connectFacebook,
                                onDisconnectYouTube = viewModel::disconnectYouTube,
                                onDisconnectFacebook = viewModel::disconnectFacebook,
                                onUpdateAutoPublish = viewModel::updateAutoPublishSettings,
                                onDismissUploadJobs = viewModel::dismissCompletedUploadJobs,
                                onDirectPublishClip = viewModel::publishClipDirectly,
                                onSetEditorMode = viewModel::setEditorMode,
                                onPickNewProjectVideos = {
                                    newProjectVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onAddMoreVideos = {
                                    appendVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onPickOverlayVideo = {
                                    overlayVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onPickAudioForTrack = { trackIdx ->
                                    pendingAudioTrackIndex = trackIdx
                                    audioPicker.launch(arrayOf("audio/*"))
                                },
                                onAddBuiltInSfx = { type, label ->
                                    viewModel.addBuiltInSfx(type, label, trackIndex = 0)
                                },
                                onLoadOnlineStickers = viewModel::loadOnlineStickers,
                                onLoadOnlineSfx = viewModel::loadOnlineSfx,
                                onSelectOnlineSticker = viewModel::downloadAndAddOnlineSticker,
                                onSelectOnlineSfx = { sfx ->
                                    viewModel.downloadAndAddOnlineSfx(sfx, trackIndex = 0)
                                },
                                onPickDefaultLogo = {
                                    defaultLogoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onUpdateDefaultLogoCorner = viewModel::updateDefaultLogoCorner,
                                onUpdateDefaultLogoAutoApply = { enabled ->
                                    viewModel.updateDefaultLogoSettings(autoApply = enabled)
                                },
                                onApplyDefaultLogoNow = viewModel::applyDefaultLogoToTimeline,
                                onClearDefaultLogo = viewModel::clearDefaultLogo,
                                onStartVoiceRecord = requestVoiceRecord,
                                onStopVoiceRecord = { viewModel.stopAndAddVoiceRecording(targetTrack = 1) },
                                onSelectPreset = viewModel::selectPreset,
                                onUpdateConfig = viewModel::updateConfig,
                                onTogglePreviewEffects = viewModel::setPreviewWithEffects,
                                onUpdatePlayhead = viewModel::updatePlayhead,
                                onSelectVideoClip = viewModel::selectVideoClip,
                                onSplitClip = viewModel::splitClipAtPlayhead,
                                onTrimClip = viewModel::trimSelectedVideoClip,
                                onSetClipSpeed = viewModel::setSelectedVideoSpeed,
                                onSetClipSpeedCurve = viewModel::setSelectedVideoSpeedCurve,
                                onSetTransition = viewModel::setClipTransition,
                                onDeleteVideoClip = viewModel::deleteSelectedVideoClip,
                                onSelectAudioClip = viewModel::selectAudioClip,
                                onDragAudioClip = viewModel::moveAudioClipTimelineOffset,
                                onToggleAudioTrack = viewModel::toggleAudioClipTrack,
                                onToggleAudioNoiseClean = viewModel::toggleAudioNoiseReduction,
                                onUpdateAudioVolume = viewModel::updateSelectedAudioVolume,
                                onDeleteAudioClip = viewModel::deleteAudioClip,
                                onSelectKeyframePreset = viewModel::selectKeyframeMotionPreset,
                                onUpdateKeyframeMotion = viewModel::updateKeyframeMotion,
                                onAddTextOverlay = viewModel::addTextOverlay,
                                onDeleteTextOverlay = viewModel::deleteTextOverlay,
                                onPickCustomPngSticker = {
                                    stickerPngPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onAddBuiltInSticker = viewModel::addBuiltInSticker,
                                onSelectSticker = viewModel::selectSticker,
                                onUpdateSelectedSticker = viewModel::updateSelectedSticker,
                                onDragSelectedSticker = viewModel::dragSelectedSticker,
                                onDeleteSticker = viewModel::deleteSticker,
                                onUpdateBlur = viewModel::updateWatermarkBlur,
                                onUpdateOverlayVideo = viewModel::updateOverlayVideo,
                                onRemoveOverlayVideo = viewModel::removeOverlayVideo,
                                onSetExportResolution = viewModel::setExportResolution,
                                onStartRender = launchBackgroundRender,
                                onCancelRender = viewModel::cancelRender,
                                onPlayClip = { clip ->
                                    if (clip.id > 0L) {
                                        navController.navigate(NavRoutes.playerRoute(clip.id))
                                    } else {
                                        val latest = renderedClips.firstOrNull { it.outputPath == clip.outputPath }
                                        if (latest != null) {
                                            navController.navigate(NavRoutes.playerRoute(latest.id))
                                        }
                                    }
                                },
                                onSaveToGallery = viewModel::saveClipToGallery,
                                onShareClip = viewModel::shareClip,
                                onDismissRenderResult = viewModel::dismissRenderResult
                            )
                        }

                        composable(NavRoutes.EXPORTS) {
                            ExportsScreen(
                                strings = strings,
                                clips = renderedClips,
                                autoPublishSettings = autoPublishSettings,
                                uploadJobs = uploadJobs,
                                onPlayClip = { clip ->
                                    navController.navigate(NavRoutes.playerRoute(clip.id))
                                },
                                onSaveToGallery = viewModel::saveClipToGallery,
                                onShareClip = viewModel::shareClip,
                                onDirectPublishClip = viewModel::publishClipDirectly,
                                onDismissUploadJobs = viewModel::dismissCompletedUploadJobs,
                                onDeleteClip = viewModel::deleteClip
                            )
                        }

                        composable(
                            route = NavRoutes.PLAYER,
                            arguments = listOf(navArgument("clipId") { type = NavType.LongType })
                        ) { entry ->
                            val clipId = entry.arguments?.getLong("clipId") ?: -1L
                            val clip = renderedClips.firstOrNull { it.id == clipId }
                            if (clip != null) {
                                PlayerScreen(
                                    strings = strings,
                                    clip = clip,
                                    onBack = { navController.popBackStack() },
                                    onSaveToGallery = viewModel::saveClipToGallery,
                                    onShareClip = viewModel::shareClip
                                )
                            } else {
                                LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pendingFacebookPages.isNotEmpty()) {
            FacebookPagePickerDialog(
                strings = strings,
                pages = pendingFacebookPages,
                onSelectPage = viewModel::selectFacebookPage,
                onDismiss = viewModel::dismissFacebookPagePicker
            )
        }
    }
}
