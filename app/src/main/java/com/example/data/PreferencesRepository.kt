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
import com.example.data.model.DefaultLogoConfig
import com.example.data.model.LogoCornerPreset
import com.example.data.model.OverlayMotionPreset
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
}
