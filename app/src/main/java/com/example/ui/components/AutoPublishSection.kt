package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AutoPublishSettings
import com.example.data.model.FacebookPageOption
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialUploadJobStatus
import com.example.data.model.UploadJobState
import com.example.data.model.YouTubePrivacy
import com.example.engine.MediaStoreExporter
import com.example.ui.strings.UiStrings
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.ElectricMintContainer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighlight
import com.example.ui.theme.WarmCoral

@Composable
fun BackgroundUploadStatusStrip(
    strings: UiStrings,
    jobs: List<SocialUploadJobStatus>,
    onDismissCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (jobs.isEmpty()) return

    val hasDismissable = jobs.any { it.state == UploadJobState.PUBLISHED || it.state == UploadJobState.FAILED }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBlue.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("background_upload_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (hasDismissable) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = strings.dismissJobsBtn,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ElectricMint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismissCompleted)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        jobs.take(4).forEach { job ->
            val badgeColor = when (job.platform) {
                SocialPlatform.YOUTUBE -> WarmCoral
                SocialPlatform.FACEBOOK -> StudioBlue
            }
            val badgeLabel = when (job.platform) {
                SocialPlatform.YOUTUBE -> "YT"
                SocialPlatform.FACEBOOK -> "FB"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioSurfaceHighlight)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                        Text(
                            text = job.clipTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    when (job.state) {
                        UploadJobState.QUEUED -> Text(
                            text = strings.uploadQueuedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        UploadJobState.UPLOADING -> Text(
                            text = "${strings.uploadingBadge} ${job.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricMint
                        )
                        UploadJobState.PUBLISHED -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ElectricMint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.publishedBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ElectricMint
                            )
                        }
                        UploadJobState.FAILED -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = ErrorCrimson,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.uploadFailedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorCrimson
                            )
                        }
                    }
                }

                if (job.state == UploadJobState.UPLOADING) {
                    LinearProgressIndicator(
                        progress = { (job.progressPercent / 100f).coerceIn(0.02f, 1f) },
                        color = ElectricMint,
                        trackColor = StudioOutline,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                } else if (job.state == UploadJobState.FAILED && !job.errorMessage.isNullOrBlank()) {
                    Text(
                        text = job.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorCrimson,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AutoPublishCard(
    strings: UiStrings,
    settings: AutoPublishSettings,
    onToggleQuickSendYouTube: (Boolean) -> Unit,
    onToggleQuickSendFacebook: (Boolean) -> Unit,
    onConnectYouTube: () -> Unit,
    onConnectFacebook: () -> Unit,
    onDisconnectYouTube: () -> Unit,
    onDisconnectFacebook: () -> Unit,
    onUpdateSettings: (
        autoPublishYouTube: Boolean?,
        autoPublishFacebook: Boolean?,
        skipGallerySave: Boolean?,
        youTubePrivacy: YouTubePrivacy?,
        titlePrefix: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ytAppInstalled = remember(context) { MediaStoreExporter.isYouTubeAppInstalled(context) }
    val fbAppInstalled = remember(context) { MediaStoreExporter.detectedFacebookPackage(context) != null }

    val anyActive = settings.hasAnyQuickSendTarget || settings.hasAnyAutoPublishTarget
    var expanded by rememberSaveable {
        mutableStateOf(anyActive || settings.youTubeConnected || settings.facebookConnected)
    }
    var showAdvancedApi by rememberSaveable {
        mutableStateOf(settings.youTubeConnected || settings.facebookConnected)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurfaceElevated)
            .border(
                width = 1.dp,
                color = if (anyActive) ElectricMint.copy(alpha = 0.65f) else StudioOutline,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
            .testTag("auto_publish_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (anyActive) ElectricMintContainer else StudioSurfaceHighlight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = if (anyActive) ElectricMint else StudioBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.autoPublishTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!expanded) {
                        val activeLabels = buildList {
                            if (settings.quickSendYouTubeApp || (settings.youTubeConnected && settings.autoPublishYouTube)) {
                                add("YouTube")
                            }
                            if (settings.quickSendFacebookApp || (settings.facebookConnected && settings.autoPublishFacebook)) {
                                add("FB / Page")
                            }
                        }
                        if (activeLabels.isNotEmpty()) {
                            Text(
                                text = activeLabels.joinToString(" + ") +
                                    if (settings.shouldSkipGallerySave) " • Direct" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricMint
                            )
                        }
                    }
                }
            }

            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Easy Zero-Setup Phone App Upload Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceHighlight)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            tint = ElectricMint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.easyModeTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricMint
                        )
                    }
                    Text(
                        text = strings.easyModeDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.quickSendYouTubeLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (ytAppInstalled) strings.appReadyBadge else strings.appChooserFallbackBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ytAppInstalled) WarmCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.quickSendYouTubeApp,
                            onCheckedChange = onToggleQuickSendYouTube,
                            colors = SwitchDefaults.colors(checkedThumbColor = ElectricMint),
                            modifier = Modifier.testTag("quick_send_youtube_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.quickSendFacebookLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (fbAppInstalled) strings.appReadyBadge else strings.appChooserFallbackBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fbAppInstalled) StudioBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.quickSendFacebookApp,
                            onCheckedChange = onToggleQuickSendFacebook,
                            colors = SwitchDefaults.colors(checkedThumbColor = ElectricMint),
                            modifier = Modifier.testTag("quick_send_facebook_switch")
                        )
                    }
                }

                // Skip Gallery Save Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceHighlight)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.skipGallerySaveLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.skipGallerySave,
                        onCheckedChange = { checked ->
                            onUpdateSettings(null, null, checked, null, null)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = ElectricMint),
                        modifier = Modifier.testTag("skip_gallery_switch")
                    )
                }

                // Optional Upload Title Prefix
                var localPrefix by remember(settings.titlePrefix) { mutableStateOf(settings.titlePrefix) }
                OutlinedTextField(
                    value = localPrefix,
                    onValueChange = { next ->
                        localPrefix = next
                        onUpdateSettings(null, null, null, null, next)
                    },
                    label = { Text(strings.pubTitlePrefixLabel) },
                    placeholder = { Text(strings.pubTitlePrefixPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Collapsible Advanced API OAuth Section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAdvancedApi = !showAdvancedApi }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.advancedApiSectionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (showAdvancedApi) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                AnimatedVisibility(visible = showAdvancedApi) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // YouTube OAuth API Row
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioSurfaceHighlight)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!settings.youTubeConnected) {
                                OutlinedButton(
                                    onClick = onConnectYouTube,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("connect_youtube_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = WarmCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.connectYouTubeBtn, color = MaterialTheme.colorScheme.onSurface)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.connectedPrefix} ${settings.youTubeChannelName ?: "YouTube"}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = WarmCoral,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.autoUploadYouTubeToggle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = settings.autoPublishYouTube,
                                            onCheckedChange = { checked ->
                                                onUpdateSettings(checked, null, null, null, null)
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ElectricMint)
                                        )
                                        IconButton(onClick = onDisconnectYouTube) {
                                            Icon(
                                                imageVector = Icons.Rounded.LinkOff,
                                                contentDescription = strings.disconnectBtn,
                                                tint = ErrorCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (settings.autoPublishYouTube) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.youtubePrivacyLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                        YouTubePrivacy.entries.forEach { privacy ->
                                            val label = when (privacy) {
                                                YouTubePrivacy.PUBLIC -> strings.privacyPublic
                                                YouTubePrivacy.UNLISTED -> strings.privacyUnlisted
                                                YouTubePrivacy.PRIVATE -> strings.privacyPrivate
                                            }
                                            val selected = settings.youTubePrivacy == privacy
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (selected) ElectricMintContainer else Color.Transparent)
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (selected) ElectricMint else StudioOutline,
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        onUpdateSettings(null, null, null, privacy, null)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) ElectricMint else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Facebook OAuth API Row
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioSurfaceHighlight)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!settings.facebookConnected) {
                                OutlinedButton(
                                    onClick = onConnectFacebook,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("connect_facebook_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = StudioBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.connectFacebookBtn, color = MaterialTheme.colorScheme.onSurface)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.connectedPrefix} ${settings.facebookPageName ?: "FB Page"}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = StudioBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.autoUploadFacebookToggle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = settings.autoPublishFacebook,
                                            onCheckedChange = { checked ->
                                                onUpdateSettings(null, checked, null, null, null)
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ElectricMint)
                                        )
                                        IconButton(onClick = onDisconnectFacebook) {
                                            Icon(
                                                imageVector = Icons.Rounded.LinkOff,
                                                contentDescription = strings.disconnectBtn,
                                                tint = ErrorCrimson,
                                                modifier = Modifier.size(18.dp)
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
fun FacebookPagePickerDialog(
    strings: UiStrings,
    pages: List<FacebookPageOption>,
    onSelectPage: (FacebookPageOption) -> Unit,
    onDismiss: () -> Unit
) {
    if (pages.isEmpty()) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.pickFbPageTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.forEach { page ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSurfaceHighlight)
                            .clickable { onSelectPage(page) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = page.pageName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ID: ${page.pageId.takeLast(6)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioBlue
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelAction)
            }
        }
    )
}
