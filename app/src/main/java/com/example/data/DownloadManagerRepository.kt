package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class DownloadManagerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val downloadsDir = File(appContext.filesDir, "playtube_downloads").apply { mkdirs() }
    private val indexFile = File(downloadsDir, "downloads_index.json")

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloads = MutableStateFlow<List<DownloadedVideo>>(loadIndex())
    val downloads: StateFlow<List<DownloadedVideo>> = _downloads.asStateFlow()

    private fun loadIndex(): List<DownloadedVideo> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val json = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until json.length()) {
                    val obj = json.getJSONObject(i)
                    val path = obj.optString("localFilePath")
                    val statusStr = obj.optString("status", DownloadStatus.COMPLETED.name)
                    val status = DownloadStatus.entries.firstOrNull { it.name == statusStr }
                        ?: DownloadStatus.COMPLETED
                    val file = File(path)
                    if (status == DownloadStatus.COMPLETED && !file.exists()) continue
                    add(
                        DownloadedVideo(
                            videoId = obj.optString("videoId"),
                            title = obj.optString("title"),
                            channelName = obj.optString("channelName"),
                            channelId = obj.optString("channelId"),
                            thumbnailUrl = obj.optString("thumbnailUrl"),
                            durationText = obj.optString("durationText"),
                            qualityLabel = obj.optString("qualityLabel"),
                            qualityBadge = obj.optString("qualityBadge"),
                            localFilePath = path,
                            fileSizeBytes = obj.optLong("fileSizeBytes"),
                            progress = obj.optDouble("progress", 1.0).toFloat(),
                            status = status,
                            downloadedAtMillis = obj.optLong("downloadedAtMillis")
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w("DownloadManager", "Failed to read downloads index", e)
            emptyList()
        }
    }

    private fun saveIndex(list: List<DownloadedVideo>) {
        try {
            val arr = JSONArray()
            list.forEach { d ->
                arr.put(
                    JSONObject().apply {
                        put("videoId", d.videoId)
                        put("title", d.title)
                        put("channelName", d.channelName)
                        put("channelId", d.channelId)
                        put("thumbnailUrl", d.thumbnailUrl)
                        put("durationText", d.durationText)
                        put("qualityLabel", d.qualityLabel)
                        put("qualityBadge", d.qualityBadge)
                        put("localFilePath", d.localFilePath)
                        put("fileSizeBytes", d.fileSizeBytes)
                        put("progress", d.progress.toDouble())
                        put("status", d.status.name)
                        put("downloadedAtMillis", d.downloadedAtMillis)
                    }
                )
            }
            indexFile.writeText(arr.toString())
        } catch (e: Exception) {
            Log.w("DownloadManager", "Failed to save downloads index", e)
        }
    }

    suspend fun downloadVideo(video: VideoItem, quality: DownloadQuality): Result<DownloadedVideo> =
        withContext(Dispatchers.IO) {
            val safeFileName = "${video.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}_${quality.badge}.mp4"
            val targetFile = File(downloadsDir, safeFileName)
            val initialEntry = DownloadedVideo(
                videoId = video.id,
                title = video.title,
                channelName = video.channelName,
                channelId = video.channelId,
                thumbnailUrl = video.thumbnailUrl,
                durationText = video.durationText,
                qualityLabel = quality.label,
                qualityBadge = quality.badge,
                localFilePath = targetFile.absolutePath,
                fileSizeBytes = 0L,
                progress = 0.02f,
                status = DownloadStatus.DOWNLOADING,
                downloadedAtMillis = System.currentTimeMillis()
            )
            upsertEntry(initialEntry)

            val candidateUrls = (listOf(video.streamUrl) + VideoCatalog.FALLBACK_STREAM_URLS).distinct()

            try {
                var lastError: Throwable? = null
                for (url in candidateUrls) {
                    val request = Request.Builder()
                        .url(url)
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        )
                        .build()
                    try {
                        client.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) {
                                lastError = IllegalStateException("HTTP ${response.code}")
                                return@use
                            }
                            val body = response.body ?: run {
                                lastError = IllegalStateException("Empty response body")
                                return@use
                            }
                            val totalBytes = body.contentLength()
                            var downloadedBytes = 0L
                            var lastEmit = 0L

                            body.byteStream().use { input ->
                                FileOutputStream(targetFile).use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        output.write(buffer, 0, read)
                                        downloadedBytes += read
                                        val now = System.currentTimeMillis()
                                        if (now - lastEmit > 150L) {
                                            lastEmit = now
                                            val prog = if (totalBytes > 0L) {
                                                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.99f)
                                            } else {
                                                0.5f
                                            }
                                            upsertEntry(
                                                initialEntry.copy(
                                                    fileSizeBytes = downloadedBytes,
                                                    progress = prog,
                                                    status = DownloadStatus.DOWNLOADING
                                                ),
                                                persist = false
                                            )
                                        }
                                    }
                                    output.flush()
                                }
                            }

                            val completed = initialEntry.copy(
                                fileSizeBytes = targetFile.length(),
                                progress = 1f,
                                status = DownloadStatus.COMPLETED,
                                downloadedAtMillis = System.currentTimeMillis()
                            )
                            upsertEntry(completed, persist = true)
                            return@withContext Result.success(completed)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                    }
                }
                throw (lastError ?: IllegalStateException("Download failed"))
            } catch (e: CancellationException) {
                targetFile.delete()
                removeEntry(video.id)
                throw e
            } catch (e: Exception) {
                Log.e("DownloadManager", "Download failed for ${video.id}", e)
                targetFile.delete()
                upsertEntry(
                    initialEntry.copy(
                        progress = 0f,
                        status = DownloadStatus.FAILED
                    ),
                    persist = true
                )
                Result.failure(e)
            }
        }

    fun deleteDownload(videoId: String) {
        val current = _downloads.value.firstOrNull { it.videoId == videoId }
        if (current != null) {
            File(current.localFilePath).delete()
        }
        removeEntry(videoId)
    }

    fun clearAllDownloads() {
        _downloads.value.forEach { File(it.localFilePath).delete() }
        _downloads.value = emptyList()
        saveIndex(emptyList())
    }

    fun getLocalFileUriIfCompleted(videoId: String): String? {
        val item = _downloads.value.firstOrNull {
            it.videoId == videoId && it.status == DownloadStatus.COMPLETED
        } ?: return null
        val f = File(item.localFilePath)
        return if (f.exists() && f.length() > 0L) f.toURI().toString() else null
    }

    fun totalStorageBytes(): Long = _downloads.value
        .filter { it.status == DownloadStatus.COMPLETED }
        .sumOf { it.fileSizeBytes }

    private fun upsertEntry(entry: DownloadedVideo, persist: Boolean = true) {
        _downloads.update { list ->
            val updated = list.filterNot { it.videoId == entry.videoId } + entry
            val sorted = updated.sortedByDescending { it.downloadedAtMillis }
            if (persist) saveIndex(sorted)
            sorted
        }
    }

    private fun removeEntry(videoId: String) {
        _downloads.update { list ->
            val updated = list.filterNot { it.videoId == videoId }
            saveIndex(updated)
            updated
        }
    }
}
