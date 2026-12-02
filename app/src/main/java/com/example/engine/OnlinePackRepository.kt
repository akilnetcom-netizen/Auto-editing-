package com.example.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class OnlineStickerAsset(
    val id: String,
    val title: String,
    val previewUrl: String,
    val downloadUrl: String,
    val isGif: Boolean,
    val category: String
)

data class OnlineSfxAsset(
    val id: String,
    val title: String,
    val downloadUrl: String,
    val mimeType: String,
    val sizeBytes: Long
)

object OnlinePackRepository {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private const val NOTO_API_URL = "https://googlefonts.github.io/noto-emoji-animation/data/api.json"
    private const val USER_AGENT = "ClipShiftVideoStudio/1.0 (Android; offline-first-editor)"

    @Volatile
    private var cachedNotoStickers: List<OnlineStickerAsset>? = null

    /**
     * Loads animated GIF packs from Google's open-source Noto Animated Emoji CDN (no API key required).
     * Supports category filtering ("all", "news", "reaction", "arrows", "tech") and keyword search,
     * plus optional Wikimedia Commons GIF/PNG fallback when user searches custom topics.
     */
    suspend fun fetchAnimatedStickers(
        category: String = "all",
        query: String = ""
    ): Result<List<OnlineStickerAsset>> = withContext(Dispatchers.IO) {
        runCatching {
            val catalog = cachedNotoStickers ?: loadNotoCatalog().also { cachedNotoStickers = it }
            val trimmedQuery = query.trim().lowercase()

            val filteredNoto = catalog.filter { item ->
                val matchesCat = when (category) {
                    "all" -> true
                    else -> item.category.equals(category, ignoreCase = true)
                }
                val matchesQuery = trimmedQuery.isBlank() ||
                    item.title.lowercase().contains(trimmedQuery) ||
                    item.category.lowercase().contains(trimmedQuery)
                matchesCat && matchesQuery
            }

            if (trimmedQuery.isNotBlank() && filteredNoto.size < 8) {
                val wikiExtra = runCatching { searchWikimediaStickers(trimmedQuery) }.getOrDefault(emptyList())
                (filteredNoto + wikiExtra).distinctBy { it.id }.take(40)
            } else {
                filteredNoto.take(48)
            }
        }
    }

    private fun loadNotoCatalog(): List<OnlineStickerAsset> {
        val request = Request.Builder()
            .url(NOTO_API_URL)
            .header("User-Agent", USER_AGENT)
            .build()

        val jsonStr = client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IllegalStateException("Empty GIF catalog")
        }

        val root = JSONObject(jsonStr)
        val icons = root.optJSONArray("icons") ?: JSONArray()
        val list = ArrayList<OnlineStickerAsset>(icons.length().coerceAtMost(240))

        for (i in 0 until icons.length()) {
            val obj = icons.optJSONObject(i) ?: continue
            val codepoint = obj.optString("codepoint").trim()
            if (codepoint.isBlank()) continue
            val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
            val tags = buildList {
                for (t in 0 until tagsArr.length()) {
                    val v = tagsArr.optString(t)
                    if (v.isNotBlank()) add(v.trim())
                }
            }
            val joinedTags = tags.joinToString(" ").lowercase()
            val mappedCategory = when {
                listOf("news", "camera", "mic", "tv", "radio", "globe", "megaphone", "bell", "alarm", "newspaper", "video", "movie", "record").any { joinedTags.contains(it) } -> "news"
                listOf("arrow", "point", "up", "down", "check", "cross", "star", "sparkle", "fire", "100", "warning", "alert").any { joinedTags.contains(it) } -> "arrows"
                listOf("clap", "laugh", "heart", "thumb", "smile", "cry", "shock", "wow", "love", "party", "celebrate").any { joinedTags.contains(it) } -> "reaction"
                else -> "general"
            }

            val title = tags.firstOrNull()?.replaceFirstChar { it.uppercase() }
                ?: "Animated Sticker"
            val gifUrl = "https://fonts.gstatic.com/s/e/notoemoji/latest/${codepoint}/512.gif"

            list.add(
                OnlineStickerAsset(
                    id = "noto_$codepoint",
                    title = title,
                    previewUrl = gifUrl,
                    downloadUrl = gifUrl,
                    isGif = true,
                    category = mappedCategory
                )
            )
        }

        // Prioritize news, reaction, and arrows items first so documentary creators see helpful packs immediately
        return list.sortedBy {
            when (it.category) {
                "news" -> 0
                "arrows" -> 1
                "reaction" -> 2
                else -> 3
            }
        }
    }

    private fun searchWikimediaStickers(query: String): List<OnlineStickerAsset> {
        val encoded = URLEncoder.encode("$query ext:gif", "UTF-8")
        val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=14&gsrsearch=$encoded&prop=imageinfo&iiprop=url|mime|size"
        val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        val bodyStr = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            resp.body?.string() ?: return emptyList()
        }
        val root = JSONObject(bodyStr)
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val results = mutableListOf<OnlineStickerAsset>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val page = pages.optJSONObject(k) ?: continue
            val title = page.optString("title").removePrefix("File:").substringBeforeLast('.')
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val fileUrl = info.optString("url")
            val mime = info.optString("mime")
            val size = info.optLong("size", 0L)
            if (fileUrl.isBlank() || size > 4_000_000L) continue
            if (mime == "image/gif" || mime == "image/png" || mime == "image/webp") {
                results.add(
                    OnlineStickerAsset(
                        id = "wiki_$k",
                        title = title.take(28),
                        previewUrl = fileUrl,
                        downloadUrl = fileUrl,
                        isGif = mime == "image/gif",
                        category = "search"
                    )
                )
            }
        }
        return results
    }

    /**
     * Searches Wikimedia Commons free audio sound effects (OGG / WAV / MP3 under 3 MB).
     */
    suspend fun searchOnlineSfx(query: String): Result<List<OnlineSfxAsset>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim().ifBlank { "whoosh sound effect" }
            val encoded = URLEncoder.encode("$q filetype:audio", "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=20&gsrsearch=$encoded&prop=imageinfo&iiprop=url|mime|size"
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            val bodyStr = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.string() ?: throw IllegalStateException("Empty response")
            }

            val root = JSONObject(bodyStr)
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching emptyList()
            val list = mutableListOf<OnlineSfxAsset>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val page = pages.optJSONObject(k) ?: continue
                val title = page.optString("title").removePrefix("File:").substringBeforeLast('.')
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val fileUrl = info.optString("url")
                val mime = info.optString("mime")
                val size = info.optLong("size", 0L)
                if (fileUrl.isBlank() || size <= 0L || size > 3_500_000L) continue
                if (mime.startsWith("audio/")) {
                    list.add(
                        OnlineSfxAsset(
                            id = "sfx_$k",
                            title = title.replace('_', ' ').take(34),
                            downloadUrl = fileUrl,
                            mimeType = mime,
                            sizeBytes = size
                        )
                    )
                }
            }
            list.take(20)
        }
    }

    /**
     * Downloads any remote GIF, PNG sticker, or SFX audio into local persistent cache so it works offline afterwards.
     */
    suspend fun downloadAssetToCache(
        context: Context,
        url: String,
        subDir: String,
        extension: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "packs/$subDir").apply { mkdirs() }
            val hash = sha256Short(url)
            val safeExt = extension.trimStart('.').ifBlank { "bin" }
            val dest = File(dir, "$hash.$safeExt")
            if (dest.exists() && dest.length() > 128L) {
                return@runCatching dest
            }
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Download failed HTTP ${resp.code}")
                val body = resp.body ?: throw IllegalStateException("Empty download body")
                val tmp = File(dir, "$hash.$safeExt.tmp")
                body.byteStream().use { input ->
                    FileOutputStream(tmp).use { output ->
                        input.copyTo(output)
                    }
                }
                if (dest.exists()) dest.delete()
                tmp.renameTo(dest)
            }
            dest
        }
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
