package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChannelInfo
import com.example.data.DownloadStatus
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.data.YouTubeApiService
import com.example.ui.components.CompactVideoRow
import com.example.ui.theme.BrandRed
import com.example.viewmodel.AppDestination
import com.example.viewmodel.PlayTubeViewModel
import com.example.viewmodel.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBarScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("screen_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        content = content
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val suggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    var shortsOnly by remember { mutableStateOf(false) }

    val trendingTopics = remember {
        listOf(
            "Bhojpuri New Song",
            "Bollywood Hits 2025",
            "Live Cricket Match",
            "Hindi News Live",
            "Arijit Singh Songs",
            "Android Tech Review",
            "Comedy Shorts",
            "Coding Tutorial"
        )
    }

    fun triggerSearch(q: String, onlyShorts: Boolean = shortsOnly) {
        val clean = q.trim()
        if (clean.isBlank()) return
        query = clean
        submitted = true
        viewModel.performLiveSearch(clean, shortsOnly = onlyShorts)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("search_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    submitted = false
                    viewModel.onSearchInputChanged(it)
                    if (it.isBlank()) viewModel.clearSearchResults()
                },
                placeholder = { Text("Search anything on YouTube...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                submitted = false
                                viewModel.clearSearchResults()
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                        IconButton(
                            onClick = { triggerSearch(query) },
                            modifier = Modifier.testTag("search_submit_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search YouTube", tint = BrandRed)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { triggerSearch(query) }
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .testTag("search_input_field")
            )
        }

        // All / Shorts filter row when searching
        if (submitted || results.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(false to "All YouTube", true to "Shorts Only").forEach { (isShortsTab, label) ->
                    val active = shortsOnly == isShortsTab
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) BrandRed else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            shortsOnly = isShortsTab
                            if (query.isNotBlank()) triggerSearch(query, onlyShorts = isShortsTab)
                        }
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (isSearching) {
            LinearProgressIndicator(
                color = BrandRed,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick link to YouTube Link / Custom Stream URL Player
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.navigateTo(AppDestination.CustomUrlPlayer) }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Link, contentDescription = null, tint = BrandRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Paste a YouTube link or MP4 URL? Tap to play directly",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        HorizontalDivider()

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (!submitted && query.isNotBlank() && suggestions.isNotEmpty()) {
                items(suggestions, key = { "sug_$it" }) { sug ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { triggerSearch(sug) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = sug,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (query.isBlank() && !submitted) {
                if (settings.recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent searches", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                Text("Clear all", color = BrandRed)
                            }
                        }
                    }
                    items(settings.recentSearches, key = { "rec_$it" }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { triggerSearch(item) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(item, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.removeSearchQuery(item) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Trending YouTube Searches",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            trendingTopics.forEach { topic ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.clickable { triggerSearch(topic) }
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (!submitted && query.isNotBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { triggerSearch(query) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = BrandRed)
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Search YouTube for \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else if (results.isEmpty() && !isSearching) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No YouTube results for \"$query\"", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Check your internet connection or try another keyword.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(results, key = { it.id }) { vid ->
                    CompactVideoRow(
                        title = vid.title,
                        subtitle = "${vid.channelName} • ${vid.viewsText} • ${vid.publishedAgo}",
                        thumbnailUrl = vid.thumbnailUrl,
                        durationText = vid.durationText,
                        onClick = { viewModel.playVideo(vid) },
                        onMoreClick = { viewModel.openDownloadDialog(vid) }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.markAllNotificationsRead()
    }

    BackTopBarScaffold(
        title = "Notifications (Live)",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { viewModel.refreshLiveFeeds(silent = false) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh live notifications")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(notifications, key = { it.id }) { notif ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.findVideoById(notif.videoId)?.let { viewModel.playVideo(it) }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = notif.channelAvatarUrl,
                        contentDescription = notif.channelName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = notif.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = notif.timeAgo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    AsyncImage(
                        model = notif.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(72.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val totalBytes = viewModel.totalDownloadStorageBytes()

    BackTopBarScaffold(
        title = "Downloads (Offline 4K)",
        onBack = onBack,
        actions = {
            if (downloads.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearAllDownloads() }) {
                    Text("Clear all", color = BrandRed)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Offline storage used", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = formatFileSize(totalBytes),
                                style = MaterialTheme.typography.titleSmall,
                                color = BrandRed
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Downloaded videos play 100% offline with 8x speed & screen-off audio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (downloads.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DownloadForOffline,
                            contentDescription = null,
                            tint = BrandRed,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No offline videos yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap Download on any video to save it up to 4K Ultra HD for offline viewing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(downloads, key = { it.videoId }) { dl ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val vid = viewModel.findVideoById(dl.videoId) ?: VideoItem(
                                        id = dl.videoId,
                                        title = dl.title,
                                        channelId = "offline_dl",
                                        channelName = dl.channelName,
                                        channelHandle = "@offline",
                                        channelAvatarUrl = "",
                                        subscriberCountText = "Offline",
                                        thumbnailUrl = dl.thumbnailUrl,
                                        streamUrl = dl.localFilePath,
                                        durationText = "Offline",
                                        durationMs = 0L,
                                        viewsText = "Offline",
                                        publishedAgo = "Downloaded",
                                        category = "Downloads",
                                        description = "Saved offline on device",
                                        likesCount = 0L
                                    )
                                    viewModel.playVideo(vid)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = dl.thumbnailUrl,
                                contentDescription = dl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dl.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val statusText = when (dl.status) {
                                    DownloadStatus.DOWNLOADING -> "Downloading ${(dl.progress * 100).toInt()}% • ${dl.qualityBadge}"
                                    DownloadStatus.COMPLETED -> "${dl.qualityBadge} • ${formatFileSize(dl.fileSizeBytes)} • Offline"
                                    DownloadStatus.FAILED -> "Failed • Tap retry"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (dl.status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (dl.status == DownloadStatus.DOWNLOADING) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { dl.progress },
                                        color = BrandRed,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.deleteDownload(dl.videoId) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete download")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    BackTopBarScaffold(
        title = "Watch History",
        onBack = onBack,
        actions = {
            if (history.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearWatchHistory() }) {
                    Text("Clear all", color = BrandRed)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (settings.pauseWatchHistory) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Watch history is paused", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { viewModel.updateSettings { it.copy(pauseWatchHistory = false) } }) {
                                Text("Resume", color = BrandRed)
                            }
                        }
                    }
                }
            }
            if (history.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Your watch history is empty", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                items(history, key = { it.videoId }) { h ->
                    val progress = if (h.durationMs > 0) h.positionMs.toFloat() / h.durationMs.toFloat() else null
                    CompactVideoRow(
                        title = h.title,
                        subtitle = h.channelName,
                        thumbnailUrl = h.thumbnailUrl,
                        durationText = h.durationText,
                        progressFraction = progress,
                        onClick = {
                            val vid = viewModel.findVideoById(h.videoId) ?: if (YouTubeApiService.isValidYouTubeId(h.videoId)) {
                                VideoItem(
                                    id = h.videoId,
                                    title = h.title,
                                    channelId = h.channelId.ifBlank { "yt_${h.channelName.hashCode()}" },
                                    channelName = h.channelName,
                                    channelHandle = "@${h.channelName.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                                    channelAvatarUrl = "",
                                    subscriberCountText = "YouTube",
                                    thumbnailUrl = h.thumbnailUrl,
                                    streamUrl = VideoCatalog.FALLBACK_STREAM_URLS.first(),
                                    durationText = h.durationText,
                                    durationMs = h.durationMs,
                                    viewsText = "YouTube",
                                    publishedAgo = "Watched",
                                    category = "History",
                                    description = "Previously watched YouTube video",
                                    likesCount = 0L,
                                    youtubeVideoId = h.videoId
                                )
                            } else null
                            if (vid != null) viewModel.playVideo(vid, startPositionMs = h.positionMs)
                        },
                        onMoreClick = { viewModel.removeHistoryItem(h.videoId) }
                    )
                }
            }
        }
    }
}

@Composable
fun LikedVideosScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    val liked by viewModel.likedVideos.collectAsStateWithLifecycle()
    BackTopBarScaffold(title = "Liked Videos (${liked.size})", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (liked.isEmpty()) {
                item {
                    Text(
                        text = "Videos you like will show up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                items(liked, key = { it.videoId }) { item ->
                    val vid = viewModel.findVideoById(item.videoId) ?: if (YouTubeApiService.isValidYouTubeId(item.videoId)) {
                        VideoItem(
                            id = item.videoId,
                            title = item.title,
                            channelId = "yt_${item.channelName.hashCode()}",
                            channelName = item.channelName,
                            channelHandle = "@${item.channelName.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                            channelAvatarUrl = "",
                            subscriberCountText = "YouTube",
                            thumbnailUrl = item.thumbnailUrl,
                            streamUrl = VideoCatalog.FALLBACK_STREAM_URLS.first(),
                            durationText = "HD",
                            durationMs = 0L,
                            viewsText = "YouTube",
                            publishedAgo = "Liked",
                            category = "Liked",
                            description = "Liked YouTube video",
                            likesCount = 0L,
                            youtubeVideoId = item.videoId
                        )
                    } else null
                    CompactVideoRow(
                        title = item.title,
                        subtitle = item.channelName,
                        thumbnailUrl = item.thumbnailUrl,
                        durationText = vid?.durationText ?: "HD",
                        onClick = { if (vid != null) viewModel.playVideo(vid) }
                    )
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    viewModel: PlayTubeViewModel,
    playlistId: String,
    onBack: () -> Unit
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    var showEditDialog by remember { mutableStateOf(false) }

    BackTopBarScaffold(
        title = playlist?.name ?: "Playlist",
        onBack = onBack,
        actions = {
            if (playlist != null) {
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit playlist")
                }
                IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete playlist")
                }
            }
        }
    ) { padding ->
        if (playlist == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Playlist not found")
            }
        } else {
            val itemsInPlaylist = playlist.videoIds.mapNotNull { id ->
                viewModel.findVideoById(id) ?: if (YouTubeApiService.isValidYouTubeId(id)) {
                    VideoItem(
                        id = id,
                        title = "Saved YouTube Video ($id)",
                        channelId = "yt_saved",
                        channelName = "YouTube",
                        channelHandle = "@youtube",
                        channelAvatarUrl = "",
                        subscriberCountText = "YouTube",
                        thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
                        streamUrl = VideoCatalog.FALLBACK_STREAM_URLS.first(),
                        durationText = "HD",
                        durationMs = 0L,
                        viewsText = "YouTube",
                        publishedAgo = "Saved",
                        category = "Playlist",
                        description = "Saved in playlist",
                        likesCount = 0L,
                        youtubeVideoId = id
                    )
                } else null
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(playlist.name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${itemsInPlaylist.size} videos • ${playlist.visibility}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (itemsInPlaylist.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.playVideo(itemsInPlaylist.first()) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play all")
                            }
                        }
                    }
                    HorizontalDivider()
                }
                items(itemsInPlaylist, key = { it.id }) { vid ->
                    CompactVideoRow(
                        title = vid.title,
                        subtitle = "${vid.channelName} • ${vid.viewsText}",
                        thumbnailUrl = vid.thumbnailUrl,
                        durationText = vid.durationText,
                        onClick = { viewModel.playVideo(vid) },
                        onMoreClick = { viewModel.toggleVideoInPlaylist(playlist, vid) }
                    )
                }
            }
        }
    }

    if (showEditDialog && playlist != null) {
        var name by remember(playlist.id) { mutableStateOf(playlist.name) }
        var vis by remember(playlist.id) { mutableStateOf(playlist.visibility) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Playlist Name") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PRIVATE", "UNLISTED", "PUBLIC").forEach { v ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (vis == v) BrandRed else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { vis = v }
                            ) {
                                Text(
                                    text = v,
                                    color = if (vis == v) Color.White else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renamePlaylist(playlist.id, name, vis)
                    showEditDialog = false
                }) { Text("Save", color = BrandRed) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ChannelPageScreen(
    viewModel: PlayTubeViewModel,
    channelId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val liveChannel by viewModel.activeChannelInfo.collectAsStateWithLifecycle()
    val liveVideos by viewModel.activeChannelVideos.collectAsStateWithLifecycle()
    val isLoading by viewModel.isChannelLoading.collectAsStateWithLifecycle()

    val channel = liveChannel ?: VideoCatalog.findChannelById(channelId) ?: ChannelInfo(
        id = channelId,
        name = "Creator Channel",
        handle = "@creator",
        avatarUrl = "",
        subscriberText = "YouTube Channel",
        bannerColorHex = 0xFFC62828,
        bio = "Official creator channel on PlayTube."
    )
    val isSub = subscriptions.any { it.channelId == channel.id }

    BackTopBarScaffold(
        title = channel.name,
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { viewModel.loadChannelPage(channelId) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh channel")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                if (isLoading) {
                    LinearProgressIndicator(
                        color = BrandRed,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(Color(channel.bannerColorHex))
                )
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = channel.avatarUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(channel.name, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "${channel.handle} • ${channel.subscriberText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = channel.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleSubscribe(channel) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSub) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.onBackground,
                                contentColor = if (isSub) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isSub) "Subscribed" else "Subscribe", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val targetUrl = if (channel.handle.startsWith("@") && channel.handle != "@creator") {
                                    "https://www.youtube.com/${channel.handle}"
                                } else {
                                    "https://www.youtube.com/results?search_query=${Uri.encode(channel.name)}"
                                }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                }
                            },
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("YouTube")
                        }
                    }
                }
                HorizontalDivider()
            }
            if (liveVideos.isEmpty() && !isLoading) {
                item {
                    Text(
                        text = "No videos loaded yet. Tap refresh to fetch live videos from YouTube.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                items(liveVideos, key = { it.id }) { vid ->
                    CompactVideoRow(
                        title = vid.title,
                        subtitle = "${vid.viewsText} • ${vid.publishedAgo}",
                        thumbnailUrl = vid.thumbnailUrl,
                        durationText = vid.durationText,
                        onClick = { viewModel.playVideo(vid) },
                        onMoreClick = { viewModel.openDownloadDialog(vid) }
                    )
                }
            }
        }
    }
}

@Composable
fun CreateChannelScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val linkedChannel by viewModel.linkedYouTubeChannel.collectAsStateWithLifecycle()
    val linkedVideos by viewModel.linkedYouTubeVideos.collectAsStateWithLifecycle()

    var name by remember(profile) {
        mutableStateOf(profile?.channelName?.ifBlank { viewModel.googleDisplayName } ?: viewModel.googleDisplayName)
    }
    var handle by remember(profile) {
        mutableStateOf(
            profile?.channelHandle?.ifBlank {
                "@${viewModel.googleDisplayName.lowercase().replace(Regex("[^a-z0-9]"), "")}"
            } ?: "@playtubecreator"
        )
    }
    var description by remember(profile) {
        mutableStateOf(profile?.channelDescription.orEmpty())
    }
    var realYtHandle by remember(settings.linkedYouTubeHandle) {
        mutableStateOf(settings.linkedYouTubeHandle)
    }

    BackTopBarScaffold(
        title = if (profile?.channelCreated == true) "Your Channel & YouTube Sync" else "Create & Connect Channel",
        onBack = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Real YouTube.com Channel & YouTube Studio Sync
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            tint = BrandRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Real YouTube.com Channel & Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Google allows creating & uploading to public youtube.com channels only through official YouTube Studio with your Gmail (${viewModel.googleEmail.ifBlank { "Google Account" }}). Create your real channel on YouTube below, then enter your @handle to live-sync your real YouTube videos right inside PlayTube!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com/create_channel"))
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_real_yt_channel_button")
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create on YouTube", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://studio.youtube.com"))
                                    )
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_yt_studio_button")
                        ) {
                            Text("YouTube Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = realYtHandle,
                        onValueChange = { realYtHandle = it },
                        label = { Text("Link Real YouTube @handle (e.g. @YourChannel)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("link_yt_handle_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.linkRealYouTubeChannel(realYtHandle) },
                            enabled = realYtHandle.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onBackground),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_real_yt_channel_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Live YouTube Channel", fontWeight = FontWeight.SemiBold)
                        }
                        if (settings.linkedYouTubeHandle.isNotBlank()) {
                            OutlinedButton(
                                onClick = { viewModel.unlinkRealYouTubeChannel() },
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Unlink", color = BrandRed)
                            }
                        }
                    }

                    if (settings.linkedYouTubeHandle.isNotBlank()) {
                        Text(
                            text = "Connected: ${linkedChannel?.name ?: settings.linkedYouTubeHandle} • ${linkedVideos.size} live videos synced automatically in background.",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandRed
                        )
                    }
                }
            }

            HorizontalDivider()

            // Section 2: In-App PlayTube Cloud Channel
            Text(
                text = "PlayTube Cloud Profile & Channel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Customize your PlayTube creator profile synced with your Google account to upload videos & Shorts inside the app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Channel Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it },
                label = { Text("Handle (e.g. @yourname)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Channel Description / Bio") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { viewModel.createOrUpdateChannel(name, handle, description) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_channel_button")
            ) {
                Text(
                    text = if (profile?.channelCreated == true) "Save PlayTube Channel" else "Create PlayTube Channel",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun UploadVideoScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Music") }
    var videoUri by remember { mutableStateOf("") }
    var isShort by remember { mutableStateOf(false) }
    var visibility by remember { mutableStateOf("PUBLIC") }

    // Zero-permission Android Photo Picker for selecting video files!
    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoUri = uri.toString()
        }
    }

    BackTopBarScaffold(title = "Upload Video / Short", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedButton(
                onClick = {
                    pickVideoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Filled.VideoFile, contentDescription = null, tint = BrandRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (videoUri.isBlank()) "Pick video from gallery (Photo Picker)" else "Video selected ✓")
            }

            OutlinedTextField(
                value = videoUri,
                onValueChange = { videoUri = it },
                label = { Text("Or paste direct MP4 stream URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Video Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Publish as Short", style = MaterialTheme.typography.bodyLarge)
                    Text("Appears in the vertical Shorts feed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isShort, onCheckedChange = { isShort = it })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PUBLIC", "UNLISTED", "PRIVATE").forEach { vis ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (visibility == vis) BrandRed else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { visibility = vis }
                    ) {
                        Text(
                            text = vis,
                            color = if (visibility == vis) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.publishVideoUpload(
                        title = title,
                        description = description,
                        category = category,
                        videoUri = videoUri,
                        thumbnailUrl = "https://images.unsplash.com/photo-1611162617474-5b21e879e113?w=960&q=80",
                        shortVideo = isShort,
                        visibility = visibility
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Publish to Channel", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun YourVideosScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    val uploads by viewModel.uploads.collectAsStateWithLifecycle()
    val playable = remember(uploads) { viewModel.allPlayableVideos() }

    BackTopBarScaffold(
        title = "Your Videos (${uploads.size})",
        onBack = onBack,
        actions = {
            TextButton(onClick = { viewModel.navigateTo(AppDestination.UploadVideo) }) {
                Text("Upload", color = BrandRed)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (uploads.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No uploaded videos yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.UploadVideo) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                        ) {
                            Text("Upload your first video", color = Color.White)
                        }
                    }
                }
            } else {
                items(uploads, key = { it.id }) { up ->
                    CompactVideoRow(
                        title = up.title,
                        subtitle = "${up.visibility} • ${if (up.shortVideo) "Short" else "Video"} • ${up.views} views",
                        thumbnailUrl = up.thumbnailUrl.ifBlank { "https://images.unsplash.com/photo-1611162617474-5b21e879e113?w=960&q=80" },
                        durationText = if (up.shortVideo) "Short" else "HD",
                        onClick = {
                            playable.firstOrNull { it.id == up.id }?.let { viewModel.playVideo(it) }
                        },
                        onMoreClick = { viewModel.deleteUpload(up.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomUrlPlayerScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }

    BackTopBarScaffold(title = "Play YouTube Link or Stream URL", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Paste any YouTube video/Shorts URL (youtube.com/watch?v=..., youtu.be/...) or direct HTTPS MP4 stream link to play inside PlayTube with background playback & PiP.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("YouTube Link or Direct MP4 URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Custom Title (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { viewModel.playCustomUrl(url, title) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Play Now", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
