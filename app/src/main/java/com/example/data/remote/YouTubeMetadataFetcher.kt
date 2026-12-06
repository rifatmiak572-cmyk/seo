package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PublicYouTubeMetadata(
    val url: String,
    val title: String = "",
    val authorName: String = "",
    val thumbnailUrl: String = "",
    val descriptionSnippet: String = "",
    val fetchNote: String = ""
)

class YouTubeMetadataFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetchPublicMetadata(rawUrl: String): PublicYouTubeMetadata = withContext(Dispatchers.IO) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isBlank()) {
            return@withContext PublicYouTubeMetadata(url = "", fetchNote = "No URL provided.")
        }

        var title = ""
        var author = ""
        var thumb = ""
        var descSnippet = ""
        val notes = mutableListOf<String>()

        // 1. Try YouTube official public oEmbed endpoint (works for public video URLs without private API keys)
        try {
            val encoded = URLEncoder.encode(cleanUrl, "UTF-8")
            val oembedReq = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", "KawsarSEO-Android/1.0")
                .build()
            client.newCall(oembedReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        title = json.optString("title", "")
                        author = json.optString("author_name", "")
                        thumb = json.optString("thumbnail_url", "")
                        notes.add("Public oEmbed metadata retrieved.")
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to HTML meta tag extraction
        }

        // 2. Try lightweight HTML <title> / <meta name="description"> extraction for channel or video URLs
        if (title.isBlank() || descSnippet.isBlank()) {
            try {
                val pageReq = Request.Builder()
                    .url(cleanUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) KawsarSEO/1.0")
                    .build()
                client.newCall(pageReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val html = resp.body?.string().orEmpty().take(120_000)
                        if (title.isBlank()) {
                            val titleMatch = Regex("<meta\\s+property=\"og:title\"\\s+content=\"([^\"]+)\"")
                                .find(html)?.groupValues?.getOrNull(1)
                                ?: Regex("<title>([^<]+)</title>").find(html)?.groupValues?.getOrNull(1)
                            if (!titleMatch.isNullOrBlank()) {
                                title = titleMatch.replace(" - YouTube", "").trim()
                            }
                        }
                        val descMatch = Regex("<meta\\s+name=\"description\"\\s+content=\"([^\"]+)\"")
                            .find(html)?.groupValues?.getOrNull(1)
                            ?: Regex("<meta\\s+property=\"og:description\"\\s+content=\"([^\"]+)\"")
                                .find(html)?.groupValues?.getOrNull(1)
                        if (!descMatch.isNullOrBlank()) {
                            descSnippet = descMatch.trim()
                        }
                        if (thumb.isBlank()) {
                            thumb = Regex("<meta\\s+property=\"og:image\"\\s+content=\"([^\"]+)\"")
                                .find(html)?.groupValues?.getOrNull(1).orEmpty()
                        }
                        if (title.isNotBlank() || descSnippet.isNotBlank()) {
                            notes.add("Public page meta tags extracted.")
                        }
                    }
                }
            } catch (_: Exception) {
                notes.add("Could not fetch live page HTML; Gemini will analyze URL/context with explicit limitations disclosed.")
            }
        }

        if (notes.isEmpty()) {
            notes.add("Public metadata unavailable for this URL format; no private YouTube analytics accessed.")
        }

        PublicYouTubeMetadata(
            url = cleanUrl,
            title = title,
            authorName = author,
            thumbnailUrl = thumb,
            descriptionSnippet = descSnippet,
            fetchNote = notes.joinToString(" ")
        )
    }
}
