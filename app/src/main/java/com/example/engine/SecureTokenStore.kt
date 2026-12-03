package com.example.engine

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts OAuth access/refresh tokens at rest using Android Keystore AES-256-GCM
 * before persisting ciphertext in app-private SharedPreferences.
 */
object SecureTokenStore {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "ClipShiftSocialOAuthKey_v1"
    private const val PREFS_NAME = "clipshift_encrypted_social_tokens"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private const val KEY_YT_ACCESS = "yt_access_token"
    private const val KEY_YT_REFRESH = "yt_refresh_token"
    private const val KEY_YT_EXPIRY = "yt_expires_at"
    private const val KEY_FB_USER_TOKEN = "fb_user_token"
    private const val KEY_FB_PAGE_TOKEN = "fb_page_token"

    // Transient single-session OAuth CSRF state & PKCE verifier
    @Volatile var pendingYouTubeState: String? = null
    @Volatile var pendingYouTubeVerifier: String? = null
    @Volatile var pendingFacebookState: String? = null

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val cipherB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        return "$ivB64:$cipherB64"
    }

    private fun decrypt(payload: String?): String? {
        if (payload.isNullOrBlank() || !payload.contains(":")) return null
        return runCatching {
            val parts = payload.split(":", limit = 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveYouTubeTokens(context: Context, accessToken: String, refreshToken: String?, expiresInSec: Long) {
        val expiresAtMs = System.currentTimeMillis() + (expiresInSec.coerceAtLeast(60L) * 1000L)
        val editor = prefs(context).edit()
            .putString(KEY_YT_ACCESS, encrypt(accessToken))
            .putLong(KEY_YT_EXPIRY, expiresAtMs)
        if (!refreshToken.isNullOrBlank()) {
            editor.putString(KEY_YT_REFRESH, encrypt(refreshToken))
        }
        editor.apply()
    }

    fun getYouTubeAccessToken(context: Context): String? =
        decrypt(prefs(context).getString(KEY_YT_ACCESS, null))

    fun getYouTubeRefreshToken(context: Context): String? =
        decrypt(prefs(context).getString(KEY_YT_REFRESH, null))

    fun getYouTubeExpiryMs(context: Context): Long =
        prefs(context).getLong(KEY_YT_EXPIRY, 0L)

    fun clearYouTubeTokens(context: Context) {
        prefs(context).edit()
            .remove(KEY_YT_ACCESS)
            .remove(KEY_YT_REFRESH)
            .remove(KEY_YT_EXPIRY)
            .apply()
    }

    fun saveFacebookTokens(context: Context, userToken: String, pageAccessToken: String?) {
        val editor = prefs(context).edit()
            .putString(KEY_FB_USER_TOKEN, encrypt(userToken))
        if (!pageAccessToken.isNullOrBlank()) {
            editor.putString(KEY_FB_PAGE_TOKEN, encrypt(pageAccessToken))
        }
        editor.apply()
    }

    fun saveFacebookPageToken(context: Context, pageAccessToken: String) {
        prefs(context).edit()
            .putString(KEY_FB_PAGE_TOKEN, encrypt(pageAccessToken))
            .apply()
    }

    fun getFacebookPageToken(context: Context): String? =
        decrypt(prefs(context).getString(KEY_FB_PAGE_TOKEN, null))

    fun clearFacebookTokens(context: Context) {
        prefs(context).edit()
            .remove(KEY_FB_USER_TOKEN)
            .remove(KEY_FB_PAGE_TOKEN)
            .apply()
    }
}
