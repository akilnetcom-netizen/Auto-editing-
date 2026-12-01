package com.example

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.ClipShiftViewModel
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

object NavRoutes {
    const val STUDIO = "studio"
    const val EXPORTS = "exports"
    const val PLAYER = "player/{clipId}"
    fun playerRoute(clipId: Long): String = "player/$clipId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClipShiftTheme {
                ClipShiftApp()
            }
        }
    }
}

@Composable
fun ClipShiftApp(
    viewModel: ClipShiftViewModel = viewModel()
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }
    val sourceVideo by viewModel.sourceVideo.collectAsStateWithLifecycle()
    val isInspecting by viewModel.isInspectingVideo.collectAsStateWithLifecycle()
    val editConfig by viewModel.editConfig.collectAsStateWithLifecycle()
    val previewWithEffects by viewModel.previewWithEffects.collectAsStateWithLifecycle()
    val renderState by viewModel.renderState.collectAsStateWithLifecycle()
    val renderedClips by viewModel.renderedClips.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onVideoPicked(uri)
        }
    }

    val launchPicker = {
        videoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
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
                                sourceVideo = sourceVideo,
                                isInspecting = isInspecting,
                                editConfig = editConfig,
                                previewWithEffects = previewWithEffects,
                                renderState = renderState,
                                onPickVideo = launchPicker,
                                onSelectPreset = viewModel::selectPreset,
                                onUpdateConfig = viewModel::updateConfig,
                                onTogglePreviewEffects = viewModel::setPreviewWithEffects,
                                onStartRender = viewModel::startAutoRender,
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
                                onPlayClip = { clip ->
                                    navController.navigate(NavRoutes.playerRoute(clip.id))
                                },
                                onSaveToGallery = viewModel::saveClipToGallery,
                                onShareClip = viewModel::shareClip,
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
    }
}
