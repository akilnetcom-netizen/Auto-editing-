package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.example.BuildConfig
import com.example.data.model.FacebookPageOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class YouTubeAccountInfo(
    val channelId: String,
    val channelName: String
)

sealed interface OAuthCallbackResult {
    data class YouTubeConnected(val account: YouTubeAccountInfo) : OAuthCallbackResult
    data class FacebookPagesLoaded(val pages: List<FacebookPageOption>) : OAuthCallbackResult
    data class Failed(val message: String) : OAuthCallbackResult
    data object Ignored : OAuthCallbackResult
}

object SocialAuthManager {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private const val YT_AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
    private const val YT_TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
    private const val YT_CHANNELS_URL = "https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true"
    private const val YT_SCOPE = "https://www.googleapis.com/auth/youtube.upload https://www.googleapis.com/auth/youtube.readonly"

    private const val FB_AUTH_ENDPOINT = "https://www.facebook.com/v21.0/dialog/oauth"
    private const val FB_ACCOUNTS_URL = "https://graph.facebook.com/v21.0/me/accounts"
    private const val FB_SCOPE = "pages_show_list,pages_read_engagement,pages_manage_posts,publish_video"

    fun isYouTubeOAuthConfigured(): Boolean = isConfigured(BuildConfig.YOUTUBE_OAUTH_CLIENT_ID)

    fun isFacebookOAuthConfigured(): Boolean = isConfigured(BuildConfig.FACEBOOK_APP_ID)

    private fun isConfigured(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val trimmed = raw.trim()
        return !trimmed.startsWith("YOUR_") && !trimmed.startsWith("MY_")
    }

    fun youTubeRedirectUri(): String = "${BuildConfig.APPLICATION_ID}:/oauth2/youtube"

    fun facebookRedirectUri(): String {
        val appId = BuildConfig.FACEBOOK_APP_ID.trim()
        return if (isConfigured(appId)) {
            "fb$appId://authorize"
        } else {
            "${BuildConfig.APPLICATION_ID}://oauth2/facebook"
        }
    }

    /**
     * Launches Google OAuth 2.0 PKCE flow in a Chrome Custom Tab (no client secret stored in APK).
     * Returns false if YOUTUBE_OAUTH_CLIENT_ID is not yet configured in Secrets.
     */
    fun launchYouTubeConnect(context: Context): Boolean {
        val clientId = BuildConfig.YOUTUBE_OAUTH_CLIENT_ID.trim()
        if (!isConfigured(clientId)) return false

        val state = randomUrlSafe(24)
        val codeVerifier = randomUrlSafe(64)
        val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        val codeChallenge = Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        SecureTokenStore.pendingYouTubeState = state
        SecureTokenStore.pendingYouTubeVerifier = codeVerifier

        val authUri = Uri.parse(YT_AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", youTubeRedirectUri())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", YT_SCOPE)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "consent")
            .appendQueryParameter("state", state)
            .build()

        openBrowserAuth(context, authUri)
        return true
    }

    /**
     * Launches Facebook Login OAuth flow in Chrome Custom Tab requesting Page video publishing permissions.
     */
    fun launchFacebookConnect(context: Context): Boolean {
        val appId = BuildConfig.FACEBOOK_APP_ID.trim()
        if (!isConfigured(appId)) return false

        val state = randomUrlSafe(24)
        SecureTokenStore.pendingFacebookState = state

        val authUri = Uri.parse(FB_AUTH_ENDPOINT).buildUpon()
            .appendQueryParameter("client_id", appId)
            .appendQueryParameter("redirect_uri", facebookRedirectUri())
            .appendQueryParameter("response_type", "token")
            .appendQueryParameter("scope", FB_SCOPE)
            .appendQueryParameter("state", state)
            .build()

        openBrowserAuth(context, authUri)
        return true
    }

    private fun openBrowserAuth(context: Context, uri: Uri) {
        val launchedCustomTab = runCatching {
            val customTabs = CustomTabsIntent.Builder().setShowTitle(true).build()
            customTabs.intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            customTabs.launchUrl(context, uri)
            true
        }.getOrDefault(false)

        if (!launchedCustomTab) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    suspend fun handleOAuthRedirect(context: Context, uri: Uri?): OAuthCallbackResult =
        withContext(Dispatchers.IO) {
            if (uri == null) return@withContext OAuthCallbackResult.Ignored

            val fbAppId = BuildConfig.FACEBOOK_APP_ID.trim()
            val isFacebookNativeRedirect = isConfigured(fbAppId) &&
                uri.scheme == "fb$fbAppId" && uri.host == "authorize"
            val isLegacyFacebookRedirect = uri.scheme == BuildConfig.APPLICATION_ID &&
                uri.host == "oauth2" && uri.path == "/facebook"

            if (isFacebookNativeRedirect || isLegacyFacebookRedirect) {
                return@withContext handleFacebookCallback(context, uri)
            }

            val isYouTubeSingleSlash = uri.scheme == BuildConfig.APPLICATION_ID &&
                uri.host.isNullOrEmpty() && uri.path == "/oauth2/youtube"
            val isYouTubeDoubleSlash = uri.scheme == BuildConfig.APPLICATION_ID &&
                uri.host == "oauth2" && uri.path == "/youtube"

            if (isYouTubeSingleSlash || isYouTubeDoubleSlash) {
                return@withContext handleYouTubeCallback(context, uri)
            }

            OAuthCallbackResult.Ignored
        }

    private fun handleYouTubeCallback(context: Context, uri: Uri): OAuthCallbackResult {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            return OAuthCallbackResult.Failed("YouTube auth cancelled: $error")
        }
        val state = uri.getQueryParameter("state")
        val expectedState = SecureTokenStore.pendingYouTubeState
        val verifier = SecureTokenStore.pendingYouTubeVerifier
        SecureTokenStore.pendingYouTubeState = null
        SecureTokenStore.pendingYouTubeVerifier = null

        if (expectedState.isNullOrBlank() || state != expectedState || verifier.isNullOrBlank()) {
            return OAuthCallbackResult.Failed("OAuth security check failed")
        }
        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank()) {
            return OAuthCallbackResult.Failed("Missing authorization code")
        }

        val clientId = BuildConfig.YOUTUBE_OAUTH_CLIENT_ID.trim()
        val formBody = FormBody.Builder()
            .add("client_id", clientId)
            .add("code", code)
            .add("code_verifier", verifier)
            .add("redirect_uri", youTubeRedirectUri())
            .add("grant_type", "authorization_code")
            .build()

        val tokenReq = Request.Builder().url(YT_TOKEN_ENDPOINT).post(formBody).build()
        val tokenJson = runCatching {
            httpClient.newCall(tokenReq).execute().use { resp ->
                val str = resp.body?.string() ?: ""
                if (!resp.isSuccessful) throw IllegalStateException("Token HTTP ${resp.code}")
                JSONObject(str)
            }
        }.getOrElse { err ->
            return OAuthCallbackResult.Failed(err.localizedMessage ?: "YouTube token exchange failed")
        }

        val accessToken = tokenJson.optString("access_token")
        if (accessToken.isBlank()) {
            return OAuthCallbackResult.Failed("Missing YouTube access token")
        }
        val refreshToken = tokenJson.optString("refresh_token").takeIf { it.isNotBlank() }
        val expiresIn = tokenJson.optLong("expires_in", 3600L)
        SecureTokenStore.saveYouTubeTokens(context, accessToken, refreshToken, expiresIn)

        // Fetch connected YouTube channel metadata
        val channelReq = Request.Builder()
            .url(YT_CHANNELS_URL)
            .header("Authorization", "Bearer $accessToken")
            .build()
        val channelInfo = runCatching {
            httpClient.newCall(channelReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Channel lookup HTTP ${resp.code}")
                val json = JSONObject(resp.body?.string() ?: "{}")
                val items = json.optJSONArray("items")
                val first = items?.optJSONObject(0)
                val id = first?.optString("id") ?: "mine"
                val title = first?.optJSONObject("snippet")?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: "My YouTube Channel"
                YouTubeAccountInfo(channelId = id, channelName = title)
            }
        }.getOrElse {
            YouTubeAccountInfo(channelId = "mine", channelName = "Connected Channel")
        }

        return OAuthCallbackResult.YouTubeConnected(channelInfo)
    }

    private fun handleFacebookCallback(context: Context, uri: Uri): OAuthCallbackResult {
        // Facebook implicit grant returns token in URL fragment (#access_token=...&state=...)
        val fragmentParams = parseParams(uri.fragment.orEmpty())
        val queryError = uri.getQueryParameter("error") ?: fragmentParams["error"]
        if (!queryError.isNullOrBlank()) {
            return OAuthCallbackResult.Failed("Facebook auth cancelled: $queryError")
        }

        val state = fragmentParams["state"] ?: uri.getQueryParameter("state")
        val expectedState = SecureTokenStore.pendingFacebookState
        SecureTokenStore.pendingFacebookState = null
        if (expectedState.isNullOrBlank() || state != expectedState) {
            return OAuthCallbackResult.Failed("Facebook state validation failed")
        }

        val userAccessToken = fragmentParams["access_token"] ?: uri.getQueryParameter("access_token")
        if (userAccessToken.isNullOrBlank()) {
            return OAuthCallbackResult.Failed("Missing Facebook access token")
        }

        val pagesUri = Uri.parse(FB_ACCOUNTS_URL).buildUpon()
            .appendQueryParameter("fields", "id,name,access_token,picture{url}")
            .appendQueryParameter("access_token", userAccessToken)
            .build()
            .toString()

        val pages = runCatching {
            httpClient.newCall(Request.Builder().url(pagesUri).build()).execute().use { resp ->
                val str = resp.body?.string() ?: ""
                if (!resp.isSuccessful) throw IllegalStateException("Pages HTTP ${resp.code}")
                val dataArr = JSONObject(str).optJSONArray("data") ?: return@use emptyList()
                buildList {
                    for (i in 0 until dataArr.length()) {
                        val obj = dataArr.optJSONObject(i) ?: continue
                        val pageId = obj.optString("id")
                        val pageName = obj.optString("name")
                        val pageToken = obj.optString("access_token")
                        val pic = obj.optJSONObject("picture")?.optJSONObject("data")?.optString("url")
                        if (pageId.isNotBlank() && pageToken.isNotBlank()) {
                            add(
                                FacebookPageOption(
                                    pageId = pageId,
                                    pageName = pageName.ifBlank { "Facebook Page" },
                                    pageAccessToken = pageToken,
                                    pictureUrl = pic
                                )
                            )
                        }
                    }
                }
            }
        }.getOrElse { err ->
            return OAuthCallbackResult.Failed(err.localizedMessage ?: "Failed to load Facebook Pages")
        }

        if (pages.isEmpty()) {
            return OAuthCallbackResult.Failed("No managed Facebook Pages found on this account")
        }

        val firstPage = pages.first()
        SecureTokenStore.saveFacebookTokens(context, userAccessToken, firstPage.pageAccessToken)
        return OAuthCallbackResult.FacebookPagesLoaded(pages)
    }

    /**
     * Silently returns a valid YouTube access token, refreshing via stored refresh_token if near expiry.
     */
    suspend fun getValidYouTubeAccessToken(context: Context): String? = withContext(Dispatchers.IO) {
        val currentToken = SecureTokenStore.getYouTubeAccessToken(context)
        val expiry = SecureTokenStore.getYouTubeExpiryMs(context)
        if (!currentToken.isNullOrBlank() && System.currentTimeMillis() < (expiry - 60_000L)) {
            return@withContext currentToken
        }

        val refreshToken = SecureTokenStore.getYouTubeRefreshToken(context) ?: return@withContext currentToken
        val clientId = BuildConfig.YOUTUBE_OAUTH_CLIENT_ID.trim()
        if (!isConfigured(clientId)) return@withContext null

        val body = FormBody.Builder()
            .add("client_id", clientId)
            .add("refresh_token", refreshToken)
            .add("grant_type", "refresh_token")
            .build()

        val req = Request.Builder().url(YT_TOKEN_ENDPOINT).post(body).build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string() ?: "{}")
                val newAccess = json.optString("access_token")
                if (newAccess.isBlank()) return@use null
                val expiresIn = json.optLong("expires_in", 3600L)
                SecureTokenStore.saveYouTubeTokens(context, newAccess, null, expiresIn)
                newAccess
            }
        }.getOrNull()
    }

    private fun parseParams(encoded: String): Map<String, String> {
        if (encoded.isBlank()) return emptyMap()
        return encoded.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else Uri.decode(pair.substring(0, idx)) to Uri.decode(pair.substring(idx + 1))
        }.toMap()
    }

    private fun randomUrlSafe(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
