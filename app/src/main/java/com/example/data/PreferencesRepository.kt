package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AutoPublishSettings
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayMotionPreset
import com.example.data.model.YouTubePrivacy
import com.example.engine.SecureTokenStore
import com.example.ui.strings.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clipshift_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("ui_language")
    private val keyLogoPath = stringPreferencesKey("default_logo_path")
    private val keyLogoAutoApply = booleanPreferencesKey("default_logo_auto_apply")
    private val keyLogoAnchorX = floatPreferencesKey("default_logo_anchor_x")
    private val keyLogoAnchorY = floatPreferencesKey("default_logo_anchor_y")
    private val keyLogoScale = floatPreferencesKey("default_logo_scale")
    private val keyLogoOpacity = floatPreferencesKey("default_logo_opacity")
    private val keyLogoMotion = stringPreferencesKey("default_logo_motion")

    // Direct Social Auto-Publish Settings (metadata only; tokens live encrypted in SecureTokenStore)
    private val keyQuickSendYt = booleanPreferencesKey("pub_quick_send_yt")
    private val keyQuickSendFb = booleanPreferencesKey("pub_quick_send_fb")
    private val keyYtConnected = booleanPreferencesKey("pub_yt_connected")
    private val keyYtChannelName = stringPreferencesKey("pub_yt_channel_name")
    private val keyYtChannelId = stringPreferencesKey("pub_yt_channel_id")
    private val keyFbConnected = booleanPreferencesKey("pub_fb_connected")
    private val keyFbPageName = stringPreferencesKey("pub_fb_page_name")
    private val keyFbPageId = stringPreferencesKey("pub_fb_page_id")
    private val keyAutoPubYt = booleanPreferencesKey("pub_auto_yt")
    private val keyAutoPubFb = booleanPreferencesKey("pub_auto_fb")
    private val keySkipGallery = booleanPreferencesKey("pub_skip_gallery")
    private val keyDeleteTempAfterPub = booleanPreferencesKey("pub_delete_temp_after")
    private val keyYtPrivacy = stringPreferencesKey("pub_yt_privacy")
    private val keyPubTitlePrefix = stringPreferencesKey("pub_title_prefix")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        when (prefs[keyLanguage]) {
            AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
            else -> AppLanguage.BENGALI
        }
    }

    val defaultLogoFlow: Flow<DefaultLogoConfig> = context.dataStore.data.map { prefs ->
        val rawPath = prefs[keyLogoPath]?.takeIf { it.isNotBlank() && File(it).exists() }
        val motionId = prefs[keyLogoMotion]
        val motion = OverlayMotionPreset.entries.firstOrNull { it.id == motionId } ?: OverlayMotionPreset.NONE
        DefaultLogoConfig(
            logoPath = rawPath,
            autoApply = prefs[keyLogoAutoApply] ?: true,
            anchorX = prefs[keyLogoAnchorX] ?: LogoCornerPreset.TOP_RIGHT.anchorX,
            anchorY = prefs[keyLogoAnchorY] ?: LogoCornerPreset.TOP_RIGHT.anchorY,
            scale = prefs[keyLogoScale] ?: 0.24f,
            opacity = prefs[keyLogoOpacity] ?: 0.92f,
            motionPreset = motion
        )
    }

    val autoPublishFlow: Flow<AutoPublishSettings> = context.dataStore.data.map { prefs ->
        val privacyVal = prefs[keyYtPrivacy]
        val privacy = YouTubePrivacy.entries.firstOrNull { it.apiValue == privacyVal } ?: YouTubePrivacy.PUBLIC
        val ytHasToken = !SecureTokenStore.getYouTubeAccessToken(context).isNullOrBlank() ||
            !SecureTokenStore.getYouTubeRefreshToken(context).isNullOrBlank()
        val fbHasToken = !SecureTokenStore.getFacebookPageToken(context).isNullOrBlank()

        AutoPublishSettings(
            quickSendYouTubeApp = prefs[keyQuickSendYt] ?: false,
            quickSendFacebookApp = prefs[keyQuickSendFb] ?: false,
            youTubeConnected = (prefs[keyYtConnected] ?: false) && ytHasToken,
            youTubeChannelName = prefs[keyYtChannelName],
            youTubeChannelId = prefs[keyYtChannelId],
            facebookConnected = (prefs[keyFbConnected] ?: false) && fbHasToken,
            facebookPageName = prefs[keyFbPageName],
            facebookPageId = prefs[keyFbPageId],
            autoPublishYouTube = prefs[keyAutoPubYt] ?: false,
            autoPublishFacebook = prefs[keyAutoPubFb] ?: false,
            skipGallerySave = prefs[keySkipGallery] ?: false,
            deleteTempAfterPublish = prefs[keyDeleteTempAfterPub] ?: true,
            youTubePrivacy = privacy,
            titlePrefix = prefs[keyPubTitlePrefix] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun copyLogoToInternalStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "brand").apply { mkdirs() }
            val dest = File(dir, "default_channel_logo.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun saveDefaultLogoConfig(config: DefaultLogoConfig) {
        context.dataStore.edit { prefs ->
            if (config.logoPath != null) {
                prefs[keyLogoPath] = config.logoPath
            } else {
                prefs.remove(keyLogoPath)
            }
            prefs[keyLogoAutoApply] = config.autoApply
            prefs[keyLogoAnchorX] = config.anchorX
            prefs[keyLogoAnchorY] = config.anchorY
            prefs[keyLogoScale] = config.scale
            prefs[keyLogoOpacity] = config.opacity
            prefs[keyLogoMotion] = config.motionPreset.id
        }
    }

    suspend fun clearDefaultLogo() {
        withContext(Dispatchers.IO) {
            runCatching {
                File(context.filesDir, "brand/default_channel_logo.png").delete()
            }
        }
        context.dataStore.edit { prefs ->
            prefs.remove(keyLogoPath)
        }
    }

    suspend fun saveYouTubeChannel(channelId: String, channelName: String) {
        context.dataStore.edit { prefs ->
            prefs[keyYtConnected] = true
            prefs[keyYtChannelId] = channelId
            prefs[keyYtChannelName] = channelName
            prefs[keyAutoPubYt] = true
        }
    }

    suspend fun disconnectYouTube() {
        SecureTokenStore.clearYouTubeTokens(context)
        context.dataStore.edit { prefs ->
            prefs[keyYtConnected] = false
            prefs[keyAutoPubYt] = false
            prefs.remove(keyYtChannelId)
            prefs.remove(keyYtChannelName)
        }
    }

    suspend fun saveFacebookPage(pageId: String, pageName: String) {
        context.dataStore.edit { prefs ->
            prefs[keyFbConnected] = true
            prefs[keyFbPageId] = pageId
            prefs[keyFbPageName] = pageName
            prefs[keyAutoPubFb] = true
        }
    }

    suspend fun disconnectFacebook() {
        SecureTokenStore.clearFacebookTokens(context)
        context.dataStore.edit { prefs ->
            prefs[keyFbConnected] = false
            prefs[keyAutoPubFb] = false
            prefs.remove(keyFbPageId)
            prefs.remove(keyFbPageName)
        }
    }

    suspend fun updateAutoPublishSettings(
        quickSendYouTubeApp: Boolean? = null,
        quickSendFacebookApp: Boolean? = null,
        autoPublishYouTube: Boolean? = null,
        autoPublishFacebook: Boolean? = null,
        skipGallerySave: Boolean? = null,
        deleteTempAfterPublish: Boolean? = null,
        youTubePrivacy: YouTubePrivacy? = null,
        titlePrefix: String? = null
    ) {
        context.dataStore.edit { prefs ->
            quickSendYouTubeApp?.let { prefs[keyQuickSendYt] = it }
            quickSendFacebookApp?.let { prefs[keyQuickSendFb] = it }
            autoPublishYouTube?.let { prefs[keyAutoPubYt] = it }
            autoPublishFacebook?.let { prefs[keyAutoPubFb] = it }
            skipGallerySave?.let { prefs[keySkipGallery] = it }
            deleteTempAfterPublish?.let { prefs[keyDeleteTempAfterPub] = it }
            youTubePrivacy?.let { prefs[keyYtPrivacy] = it.apiValue }
            titlePrefix?.let { prefs[keyPubTitlePrefix] = it.take(48) }
        }
    }
}
