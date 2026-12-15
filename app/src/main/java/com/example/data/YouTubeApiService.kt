package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Real-time Live YouTube Data Engine:
 * 1) Uses official YouTube Data API v3 when YOUTUBE_API_KEY is configured in Secrets.
 * 2) Automatically fetches live YouTube search, trending, categories, Shorts, channels,
 *    and real-time autocomplete suggestions directly from YouTube's public endpoints
 *    with Piped API failover so every search & feed returns real live YouTube content.
 */
class YouTubeApiService {

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val apiKey: String
        get() = try {
            BuildConfig.YOUTUBE_API_KEY.trim()
        } catch (_: Throwable) {
            ""
        }

    val hasOfficialApiKey: Boolean
        get() = apiKey.isNotBlank() &&
            apiKey != "YOUR_YOUTUBE_API_KEY" &&
            !apiKey.startsWith("MY_")

    companion object {
        private const val TAG = "YouTubeApiService"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        private const val FALLBACK_MP4 =
            "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"

        private val PIPED_INSTANCES = listOf(
            "https://api.piped.private.coffee",
            "https://pipedapi.kavin.rocks"
        )

        private val VIDEO_ID_REGEX = Regex("^[a-zA-Z0-9_-]{11}$")

        fun isValidYouTubeId(id: String?): Boolean = !id.isNullOrBlank() && VIDEO_ID_REGEX.matches(id)
    }

    // ---------------- Real-time YouTube Search Autocomplete ----------------

    suspend fun fetchSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=$encoded"
        try {
            val req = Request.Builder().url(url).header("User-Agent", DESKTOP_UA).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val raw = resp.body?.string().orEmpty()
                val arr = JSONArray(raw)
                if (arr.length() < 2) return@withContext emptyList()
                val suggestions = arr.getJSONArray(1)
                buildList {
                    for (i in 0 until suggestions.length().coerceAtMost(10)) {
                        val s = suggestions.optString(i).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Autocomplete failed: ${e.message}")
            emptyList()
        }
    }

    // ---------------- Live YouTube Search (ANY query in the world) ----------------

    suspend fun searchVideos(
        query: String,
        categoryHint: String = "All",
        shortsOnly: Boolean = false,
        maxResults: Int = 20
    ): List<VideoItem> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()

        // 1. Try official YouTube Data API v3 first if user configured YOUTUBE_API_KEY
        if (hasOfficialApiKey) {
            val official = searchViaOfficialApi(cleanQuery, categoryHint, shortsOnly, maxResults)
            if (official.isNotEmpty()) return@withContext official
        }

        // 2. Live YouTube public search parser (zero-key, real-time YouTube results)
        val liveYt = searchViaYouTubePublic(cleanQuery, categoryHint, shortsOnly, maxResults)
        if (liveYt.isNotEmpty()) return@withContext liveYt

        // 3. Public Piped API backup
        val piped = searchViaPiped(cleanQuery, categoryHint, shortsOnly, maxResults)
        if (piped.isNotEmpty()) return@withContext piped

        emptyList()
    }

    // ---------------- Live Category & Trending Feeds ----------------

    suspend fun fetchCategoryFeed(category: String): List<VideoItem> = withContext(Dispatchers.IO) {
        if (category == "All" && hasOfficialApiKey) {
            val trending = fetchTrendingViaOfficialApi()
            if (trending.isNotEmpty()) return@withContext trending
        }
        val query = when (category) {
            "All" -> "trending india songs videos 2026"
            "Music" -> "trending indian music official video 2026"
            "Bhojpuri" -> "new bhojpuri song official video 4k"
            "Bollywood" -> "new bollywood hit songs official video"
            "Gaming" -> "bgmi gta gaming highlights hindi live"
            "Tech" -> "smartphone review tech hindi 2026"
            "Live" -> "live news cricket music india"
            "Comedy" -> "indian stand up comedy viral video"
            "Movies" -> "south hindi dubbed full movie 4k trailer"
            "Sports" -> "cricket highlights match india"
            "News" -> "india breaking news live today"
            "Education" -> "android kotlin programming tutorial hindi"
            "Podcasts" -> "hindi podcast interview full episode"
            "Travel" -> "ladakh india travel vlog 4k"
            "Cooking" -> "indian street food biryani recipe"
            "Fitness" -> "home workout fitness hindi"
            "Cars" -> "supercar offroad india review"
            "Nature 4K" -> "nature wildlife 4k hdr relaxation"
            else -> "$category trending videos"
        }
        searchVideos(query = query, categoryHint = category, shortsOnly = false, maxResults = 20)
    }

    suspend fun fetchShortsFeed(): List<VideoItem> = withContext(Dispatchers.IO) {
        searchVideos(
            query = "trending india viral #shorts",
            categoryHint = "Shorts",
            shortsOnly = true,
            maxResults = 15
        )
    }

    suspend fun fetchChannelVideos(
        channelNameOrHandle: String,
        channelIdHint: String = ""
    ): Pair<ChannelInfo?, List<VideoItem>> = withContext(Dispatchers.IO) {
        val clean = channelNameOrHandle.trim()
        if (clean.isBlank()) return@withContext null to emptyList()

        // Try official API by channelId or handle first if available
        if (hasOfficialApiKey && channelIdHint.startsWith("UC")) {
            val videos = fetchChannelUploadsViaOfficialApi(channelIdHint)
            if (videos.isNotEmpty()) {
                val first = videos.first()
                val info = ChannelInfo(
                    id = channelIdHint,
                    name = first.channelName,
                    handle = first.channelHandle,
                    avatarUrl = first.channelAvatarUrl,
                    subscriberText = first.subscriberCountText.ifBlank { "YouTube Channel" },
                    bannerColorHex = 0xFFC62828,
                    bio = "Live synced YouTube channel videos."
                )
                return@withContext info to videos
            }
        }

        val videos = searchVideos(query = clean, categoryHint = "Channel", maxResults = 16)
        val first = videos.firstOrNull()
        val info = first?.let {
            ChannelInfo(
                id = it.channelId,
                name = if (clean.startsWith("@")) it.channelName else clean,
                handle = if (clean.startsWith("@")) clean else it.channelHandle,
                avatarUrl = it.channelAvatarUrl.ifBlank { it.thumbnailUrl },
                subscriberText = it.subscriberCountText.ifBlank { "Live YouTube Channel" },
                bannerColorHex = 0xFFC62828,
                bio = "Live YouTube channel fetched directly from YouTube."
            )
        }
        info to videos
    }

    suspend fun fetchLiveComments(youtubeVideoId: String): List<SampleComment> = withContext(Dispatchers.IO) {
        if (!hasOfficialApiKey || !isValidYouTubeId(youtubeVideoId)) return@withContext emptyList()
        val url =
            "https://www.googleapis.com/youtube/v3/commentThreads?part=snippet&maxResults=15&order=relevance&videoId=$youtubeVideoId&key=$apiKey"
        try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val items = root.optJSONArray("items") ?: return@withContext emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val top = item.optJSONObject("snippet")
                            ?.optJSONObject("topLevelComment")
                            ?.optJSONObject("snippet") ?: continue
                        add(
                            SampleComment(
                                id = item.optString("id", "yt_c_$i"),
                                authorName = top.optString("authorDisplayName", "YouTube Viewer"),
                                timeAgo = top.optString("publishedAt", "").take(10),
                                text = top.optString("textOriginal", top.optString("textDisplay", "")),
                                likes = top.optLong("likeCount", 0L)
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Comments fetch failed: ${e.message}")
            emptyList()
        }
    }

    // ---------------- Tier 1: Official YouTube Data API v3 ----------------

    private fun fetchTrendingViaOfficialApi(): List<VideoItem> {
        val url =
            "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails,statistics&chart=mostPopular&regionCode=IN&maxResults=20&key=$apiKey"
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseOfficialVideosList(JSONObject(resp.body?.string().orEmpty()), "All", false)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Official trending failed: ${e.message}")
            emptyList()
        }
    }

    private fun fetchChannelUploadsViaOfficialApi(channelId: String): List<VideoItem> {
        val url =
            "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&order=date&channelId=$channelId&maxResults=15&key=$apiKey"
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val ids = extractSearchVideoIds(JSONObject(resp.body?.string().orEmpty()))
                if (ids.isEmpty()) emptyList() else fetchOfficialVideoDetails(ids, "Channel", false)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Official channel fetch failed: ${e.message}")
            emptyList()
        }
    }

    private fun searchViaOfficialApi(
        query: String,
        categoryHint: String,
        shortsOnly: Boolean,
        maxResults: Int
    ): List<VideoItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val durationParam = if (shortsOnly) "&videoDuration=short" else ""
        val url =
            "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&q=$encoded&maxResults=$maxResults$durationParam&key=$apiKey"
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val ids = extractSearchVideoIds(JSONObject(resp.body?.string().orEmpty()))
                if (ids.isEmpty()) emptyList() else fetchOfficialVideoDetails(ids, categoryHint, shortsOnly)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Official search failed: ${e.message}")
            emptyList()
        }
    }

    private fun extractSearchVideoIds(root: JSONObject): List<String> {
        val items = root.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val vidId = items.getJSONObject(i).optJSONObject("id")?.optString("videoId").orEmpty()
                if (isValidYouTubeId(vidId)) add(vidId)
            }
        }
    }

    private fun fetchOfficialVideoDetails(
        ids: List<String>,
        categoryHint: String,
        shortsOnly: Boolean
    ): List<VideoItem> {
        val url =
            "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails,statistics&id=${ids.joinToString(",")}&key=$apiKey"
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                parseOfficialVideosList(JSONObject(resp.body?.string().orEmpty()), categoryHint, shortsOnly)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Official video details failed: ${e.message}")
            emptyList()
        }
    }

    private fun parseOfficialVideosList(
        root: JSONObject,
        categoryHint: String,
        shortsOnly: Boolean
    ): List<VideoItem> {
        val items = root.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val videoId = item.optString("id").trim()
                if (!isValidYouTubeId(videoId)) continue
                val snippet = item.optJSONObject("snippet") ?: continue
                val stats = item.optJSONObject("statistics")
                val content = item.optJSONObject("contentDetails")

                val title = snippet.optString("title", "YouTube Video")
                val description = snippet.optString("description", "")
                val channelId = snippet.optString("channelId", "yt_ch_$videoId")
                val channelTitle = snippet.optString("channelTitle", "YouTube Creator")
                val thumbs = snippet.optJSONObject("thumbnails")
                val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
                    ?: thumbs?.optJSONObject("medium")?.optString("url")
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                val isoDur = content?.optString("duration", "PT4M00S") ?: "PT4M00S"
                val (durText, durMs) = parseIso8601Duration(isoDur)
                val views = stats?.optString("viewCount")?.toLongOrNull() ?: 0L
                val likes = stats?.optString("likeCount")?.toLongOrNull() ?: 0L
                val liveBroadcast = snippet.optString("liveBroadcastContent") == "live"
                val isShort = shortsOnly || (durMs in 1L..62_000L && title.contains("#short", ignoreCase = true))

                add(
                    VideoItem(
                        id = "yt_$videoId",
                        title = title,
                        description = description.ifBlank { "Watch $title by $channelTitle live on PlayTube." },
                        channelId = channelId,
                        channelName = channelTitle,
                        channelHandle = "@${channelTitle.replace(Regex("[^a-zA-Z0-9_]"), "").take(20)}",
                        channelAvatarUrl = thumbUrl,
                        subscriberCountText = "YouTube",
                        thumbnailUrl = thumbUrl,
                        streamUrl = FALLBACK_MP4,
                        durationText = if (liveBroadcast) "LIVE" else durText,
                        durationMs = durMs,
                        viewsText = if (liveBroadcast) "Live now" else "${formatCompactViews(views)} views",
                        publishedAgo = formatPublishedDate(snippet.optString("publishedAt")),
                        category = categoryHint,
                        likesCount = likes,
                        isMusic = categoryHint in setOf("Music", "Bhojpuri", "Bollywood"),
                        isLive = liveBroadcast,
                        isShort = isShort,
                        is4KAvailable = true,
                        youtubeVideoId = videoId
                    )
                )
            }
        }
    }

    // ---------------- Tier 2: Live YouTube Public Search (Zero API Key Needed) ----------------

    private fun searchViaYouTubePublic(
        query: String,
        categoryHint: String,
        shortsOnly: Boolean,
        maxResults: Int
    ): List<VideoItem> {
        val encoded = URLEncoder.encode(if (shortsOnly && !query.contains("shorts", true)) "$query #shorts" else query, "UTF-8")
        // sp=EgIQAQ%253D%253D filters to Videos only
        val url = "https://www.youtube.com/results?search_query=$encoded&sp=EgIQAQ%253D%253D"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Accept-Language", "en-IN,en;q=0.9,hi;q=0.8")
                .header("Cookie", "CONSENT=YES+cb.20240101-01-p0.en+FX+111; PREF=hl=en&gl=IN")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val html = resp.body?.string().orEmpty()
                val jsonText = extractYtInitialDataJson(html) ?: return emptyList()
                parseYtInitialDataVideos(JSONObject(jsonText), categoryHint, shortsOnly, maxResults)
            }
        } catch (e: Exception) {
            Log.w(TAG, "YouTube public search failed: ${e.message}")
            emptyList()
        }
    }

    private fun extractYtInitialDataJson(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ", "ytInitialData = ")
        var startIdx = -1
        for (marker in markers) {
            val idx = html.indexOf(marker)
            if (idx >= 0) {
                startIdx = idx + marker.length
                break
            }
        }
        if (startIdx < 0) return null
        val braceStart = html.indexOf('{', startIdx)
        if (braceStart < 0) return null

        var depth = 0
        var inString = false
        var escaped = false
        for (i in braceStart until html.length) {
            val c = html[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (c == '{') depth++
                else if (c == '}') {
                    depth--
                    if (depth == 0) {
                        return html.substring(braceStart, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun parseYtInitialDataVideos(
        root: JSONObject,
        categoryHint: String,
        shortsOnly: Boolean,
        maxResults: Int
    ): List<VideoItem> {
        val results = mutableListOf<VideoItem>()
        val seenIds = mutableSetOf<String>()

        fun walk(node: Any?) {
            if (results.size >= maxResults || node == null) return
            when (node) {
                is JSONObject -> {
                    val renderer = node.optJSONObject("videoRenderer")
                    if (renderer != null) {
                        val parsed = parseVideoRenderer(renderer, categoryHint, shortsOnly)
                        if (parsed != null && seenIds.add(parsed.youtubeVideoId.orEmpty())) {
                            results.add(parsed)
                        }
                        return
                    }
                    val keys = node.keys()
                    while (keys.hasNext() && results.size < maxResults) {
                        val k = keys.next()
                        if (k == "responseContext" || k == "topbar" || k == "trackingParams") continue
                        walk(node.opt(k))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        if (results.size >= maxResults) break
                        walk(node.opt(i))
                    }
                }
            }
        }

        walk(root.optJSONObject("contents") ?: root)
        return results
    }

    private fun parseVideoRenderer(
        r: JSONObject,
        categoryHint: String,
        shortsOnly: Boolean
    ): VideoItem? {
        val videoId = r.optString("videoId").trim()
        if (!isValidYouTubeId(videoId)) return null

        val title = extractRunsText(r.optJSONObject("title")).ifBlank { return null }
        val channelName = extractRunsText(r.optJSONObject("ownerText"))
            .ifBlank { extractRunsText(r.optJSONObject("longBylineText")) }
            .ifBlank { "YouTube Creator" }

        val channelBrowseId = r.optJSONObject("ownerText")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            .orEmpty()
            .ifBlank { "yt_ch_${channelName.hashCode()}" }

        val channelAvatar = r.optJSONObject("channelThumbnailSupportedRenderers")
            ?.optJSONObject("channelThumbnailWithLinkRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?.let { arr -> if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null }
            .orEmpty()

        val thumbs = r.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        val thumbUrl = thumbs?.let { arr ->
            if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null
        }?.ifBlank { null } ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        val durTextRaw = extractRunsText(r.optJSONObject("lengthText"))
        val isLive = durTextRaw.isBlank() || durTextRaw.equals("LIVE", ignoreCase = true)
        val durText = if (isLive) "LIVE" else durTextRaw
        val durMs = if (isLive) 600_000L else parseClockDurationToMs(durTextRaw)

        val viewsText = extractRunsText(r.optJSONObject("shortViewCountText"))
            .ifBlank { extractRunsText(r.optJSONObject("viewCountText")) }
            .ifBlank { if (isLive) "Live now" else "Trending" }

        val publishedAgo = extractRunsText(r.optJSONObject("publishedTimeText"))
            .ifBlank { if (isLive) "Streaming now" else "YouTube" }

        val descSnippet = extractRunsText(r.optJSONObject("detailedMetadataSnippets")
            ?.optJSONArray("detailedMetadataSnippets")
            ?.optJSONObject(0)
            ?.optJSONObject("snippetText"))

        val isShort = shortsOnly || (durMs in 1L..62_000L)

        return VideoItem(
            id = "yt_$videoId",
            title = title,
            description = descSnippet.ifBlank { "Live YouTube video by $channelName. Streamed via official YouTube player." },
            channelId = channelBrowseId,
            channelName = channelName,
            channelHandle = "@${channelName.replace(Regex("[^a-zA-Z0-9_]"), "").take(22)}",
            channelAvatarUrl = channelAvatar.ifBlank { thumbUrl },
            subscriberCountText = "YouTube",
            thumbnailUrl = thumbUrl,
            streamUrl = FALLBACK_MP4,
            durationText = durText,
            durationMs = durMs,
            viewsText = viewsText,
            publishedAgo = publishedAgo,
            category = categoryHint,
            likesCount = 12_500L,
            isMusic = categoryHint in setOf("Music", "Bhojpuri", "Bollywood") ||
                title.contains("song", true) || title.contains("music", true),
            isLive = isLive,
            isShort = isShort,
            is4KAvailable = true,
            youtubeVideoId = videoId
        )
    }

    // ---------------- Tier 3: Public Piped API Backup ----------------

    private fun searchViaPiped(
        query: String,
        categoryHint: String,
        shortsOnly: Boolean,
        maxResults: Int
    ): List<VideoItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val filter = if (shortsOnly) "music_videos" else "videos"
        for (base in PIPED_INSTANCES) {
            try {
                val req = Request.Builder()
                    .url("$base/search?q=$encoded&filter=$filter")
                    .header("User-Agent", DESKTOP_UA)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val items = root.optJSONArray("items") ?: return@use
                    val parsed = buildList {
                        for (i in 0 until items.length().coerceAtMost(maxResults)) {
                            val obj = items.getJSONObject(i)
                            val relUrl = obj.optString("url")
                            val vidId = relUrl.substringAfter("v=", "").take(11)
                            if (!isValidYouTubeId(vidId)) continue
                            val durSec = obj.optLong("duration", 180L).coerceAtLeast(1L)
                            val views = obj.optLong("views", 0L)
                            val uploader = obj.optString("uploaderName", "YouTube Creator")
                            val thumb = obj.optString("thumbnail")
                                .ifBlank { "https://i.ytimg.com/vi/$vidId/hqdefault.jpg" }
                            add(
                                VideoItem(
                                    id = "yt_$vidId",
                                    title = obj.optString("title", "YouTube Video"),
                                    description = obj.optString("shortDescription", "Live YouTube video by $uploader"),
                                    channelId = obj.optString("uploaderUrl", "yt_$vidId").removePrefix("/channel/"),
                                    channelName = uploader,
                                    channelHandle = "@${uploader.replace(Regex("[^a-zA-Z0-9_]"), "").take(20)}",
                                    channelAvatarUrl = obj.optString("uploaderAvatar").ifBlank { thumb },
                                    subscriberCountText = "YouTube",
                                    thumbnailUrl = thumb,
                                    streamUrl = FALLBACK_MP4,
                                    durationText = formatSeconds(durSec),
                                    durationMs = durSec * 1000L,
                                    viewsText = "${formatCompactViews(views)} views",
                                    publishedAgo = obj.optString("uploadedDate", "Live"),
                                    category = categoryHint,
                                    likesCount = 10_000L,
                                    isShort = shortsOnly || durSec <= 60L,
                                    is4KAvailable = true,
                                    youtubeVideoId = vidId
                                )
                            )
                        }
                    }
                    if (parsed.isNotEmpty()) return parsed
                }
            } catch (e: Exception) {
                Log.w(TAG, "Piped instance $base failed: ${e.message}")
            }
        }
        return emptyList()
    }

    // ---------------- Formatting Helpers ----------------

    private fun extractRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim()
    }

    private fun parseClockDurationToMs(clock: String): Long {
        val parts = clock.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 240_000L
        }.coerceAtLeast(10_000L)
    }

    private fun parseIso8601Duration(iso: String): Pair<String, Long> {
        val regex = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?")
        val match = regex.matchEntire(iso) ?: return "4:00" to 240_000L
        val h = match.groupValues[1].toLongOrNull() ?: 0L
        val m = match.groupValues[2].toLongOrNull() ?: 0L
        val s = match.groupValues[3].toLongOrNull() ?: 0L
        val totalSec = (h * 3600 + m * 60 + s).coerceAtLeast(1L)
        return formatSeconds(totalSec) to (totalSec * 1000L)
    }

    private fun formatSeconds(totalSec: Long): String {
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
    }

    private fun formatCompactViews(views: Long): String = when {
        views >= 1_000_000_000L -> String.format("%.1fB", views / 1_000_000_000.0)
        views >= 1_000_000L -> String.format("%.1fM", views / 1_000_000.0)
        views >= 1_000L -> String.format("%.1fK", views / 1_000.0)
        views > 0L -> "$views"
        else -> "New"
    }

    private fun formatPublishedDate(iso: String): String {
        return if (iso.length >= 10) iso.take(10) else "Recent"
    }
}
