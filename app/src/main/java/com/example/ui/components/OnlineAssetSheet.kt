package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.example.engine.OnlineSfxAsset
import com.example.engine.OnlineStickerAsset
import com.example.ui.OnlineAssetUiState
import com.example.ui.strings.UiStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight

enum class OnlinePackSheetMode {
    GIF_STICKERS,
    ONLINE_SFX
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineAssetSheet(
    mode: OnlinePackSheetMode,
    strings: UiStrings,
    stickersState: OnlineAssetUiState<OnlineStickerAsset>,
    sfxState: OnlineAssetUiState<OnlineSfxAsset>,
    downloadingAssetId: String?,
    onLoadStickers: (category: String, query: String) -> Unit,
    onLoadSfx: (query: String) -> Unit,
    onSelectSticker: (OnlineStickerAsset) -> Unit,
    onSelectSfx: (OnlineSfxAsset) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by rememberSaveable(mode) { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("all") }

    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    LaunchedEffect(mode) {
        if (mode == OnlinePackSheetMode.GIF_STICKERS) {
            if (stickersState is OnlineAssetUiState.Idle || stickersState is OnlineAssetUiState.Error) {
                onLoadStickers(selectedCategory, searchQuery)
            }
        } else {
            if (sfxState is OnlineAssetUiState.Idle || sfxState is OnlineAssetUiState.Error) {
                onLoadSfx(searchQuery.ifBlank { "whoosh" })
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (mode == OnlinePackSheetMode.GIF_STICKERS) strings.onlineGifTitle else strings.onlineSfxTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Search bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchOnlineHint, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (mode == OnlinePackSheetMode.GIF_STICKERS) {
                                onLoadStickers(selectedCategory, searchQuery)
                            } else {
                                onLoadSfx(searchQuery)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricMint,
                        unfocusedBorderColor = StudioOutline
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (mode == OnlinePackSheetMode.GIF_STICKERS) {
                            onLoadStickers(selectedCategory, searchQuery)
                        } else {
                            onLoadSfx(searchQuery)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElectricMintContainer)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = strings.searchOnlineHint, tint = ElectricMint)
                }
            }

            if (mode == OnlinePackSheetMode.GIF_STICKERS) {
                val categories = listOf(
                    "all" to strings.catAll,
                    "news" to strings.catNews,
                    "reaction" to strings.catReaction,
                    "arrows" to strings.catArrows
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (catId, label) ->
                        val isSel = selectedCategory == catId
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedCategory = catId
                                onLoadStickers(catId, searchQuery)
                            },
                            label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricMintContainer,
                                selectedLabelColor = ElectricMint,
                                containerColor = StudioSurfaceHighlight
                            )
                        )
                    }
                }

                when (stickersState) {
                    is OnlineAssetUiState.Idle, is OnlineAssetUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = ElectricMint)
                                Text(strings.loadingPack, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    is OnlineAssetUiState.Error -> {
                        OnlinePackErrorBox(
                            message = stickersState.message,
                            retryLabel = strings.retryPackLoad,
                            onRetry = { onLoadStickers(selectedCategory, searchQuery) }
                        )
                    }

                    is OnlineAssetUiState.Success -> {
                        if (stickersState.items.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(strings.emptyOnlineResults, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 200.dp, max = 380.dp)
                            ) {
                                items(stickersState.items, key = { it.id }) { asset ->
                                    val isDownloading = downloadingAssetId == asset.id
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(StudioSurfaceElevated)
                                            .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                                            .clickable(enabled = downloadingAssetId == null) {
                                                onSelectSticker(asset)
                                            }
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(64.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = asset.previewUrl,
                                                imageLoader = gifImageLoader,
                                                contentDescription = asset.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(62.dp)
                                            )
                                            if (isDownloading) {
                                                CircularProgressIndicator(
                                                    color = ElectricMint,
                                                    modifier = Modifier.size(26.dp),
                                                    strokeWidth = 2.5.dp
                                                )
                                            }
                                        }
                                        Text(
                                            text = asset.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Quick SFX topic chips
                val sfxTopics = listOf("whoosh", "news", "applause", "bell", "explosion", "click")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sfxTopics.forEach { topic ->
                        FilterChip(
                            selected = searchQuery.equals(topic, ignoreCase = true),
                            onClick = {
                                searchQuery = topic
                                onLoadSfx(topic)
                            },
                            label = { Text(topic.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricMintContainer,
                                selectedLabelColor = ElectricMint,
                                containerColor = StudioSurfaceHighlight
                            )
                        )
                    }
                }

                when (sfxState) {
                    is OnlineAssetUiState.Idle, is OnlineAssetUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = StudioBlue)
                                Text(strings.loadingPack, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    is OnlineAssetUiState.Error -> {
                        OnlinePackErrorBox(
                            message = sfxState.message,
                            retryLabel = strings.retryPackLoad,
                            onRetry = { onLoadSfx(searchQuery.ifBlank { "whoosh" }) }
                        )
                    }

                    is OnlineAssetUiState.Success -> {
                        if (sfxState.items.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(strings.emptyOnlineResults, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 360.dp)
                            ) {
                                items(sfxState.items, key = { it.id }) { sfx ->
                                    val isDownloading = downloadingAssetId == sfx.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(StudioSurfaceElevated)
                                            .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                                            .clickable(enabled = downloadingAssetId == null) {
                                                onSelectSfx(sfx)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AudioFile,
                                                contentDescription = null,
                                                tint = AmberGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = sfx.title,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${(sfx.sizeBytes / 1024L).coerceAtLeast(1)} KB • ${sfx.mimeType.substringAfter('/')}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (isDownloading) {
                                            CircularProgressIndicator(
                                                color = ElectricMint,
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = null,
                                                tint = ElectricMint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlinePackErrorBox(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, ErrorCrimson.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = ErrorCrimson
        )
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricMint)
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(retryLabel)
        }
    }
}
