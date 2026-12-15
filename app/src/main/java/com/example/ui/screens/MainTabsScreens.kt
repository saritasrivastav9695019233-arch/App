package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChannelInfo
import com.example.data.DownloadStatus
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.ui.components.CategoryChipRow
import com.example.ui.components.PlayTubeTopBar
import com.example.ui.components.VideoFeedCard
import com.example.ui.components.VideoOptionsBottomSheet
import com.example.ui.theme.BrandRed
import com.example.viewmodel.AppDestination
import com.example.viewmodel.MainTab
import com.example.viewmodel.PlayTubeViewModel
import com.example.viewmodel.formatFileSize

@Composable
fun HomeFeedScreen(
    viewModel: PlayTubeViewModel,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val uploads by viewModel.uploads.collectAsStateWithLifecycle()
    val homeFeedVideos by viewModel.homeFeedVideos.collectAsStateWithLifecycle()
    val isHomeFeedLoading by viewModel.isHomeFeedLoading.collectAsStateWithLifecycle()
    val isLiveConnected by viewModel.isLiveYouTubeConnected.collectAsStateWithLifecycle()
    val lastSyncLabel by viewModel.lastLiveSyncLabel.collectAsStateWithLifecycle()
    val shortsVideos by viewModel.shortsVideos.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var sheetVideo by remember { mutableStateOf<VideoItem?>(null) }

    val displayVideos = remember(homeFeedVideos, uploads, selectedCategory) {
        if (homeFeedVideos.isNotEmpty()) {
            val userUploads = viewModel.allPlayableVideos().filter { it.publishedAgo == "Uploaded by you" }
            if (selectedCategory == "All") (userUploads + homeFeedVideos).distinctBy { it.id }
            else homeFeedVideos
        } else {
            val fallback = viewModel.allPlayableVideos()
            if (selectedCategory == "All") fallback
            else fallback.filter { it.category.equals(selectedCategory, ignoreCase = true) }.ifEmpty { fallback }
        }
    }

    val unreadCount = notifications.count { it.unread }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PlayTubeTopBar(
            unreadNotificationsCount = if (unreadCount > 0) 9 else 0,
            onNotificationsClick = onOpenNotifications,
            onSearchClick = onOpenSearch,
            onLogoClick = {
                viewModel.selectCategory("All")
                viewModel.refreshLiveFeeds(silent = false)
            }
        )

        if (isHomeFeedLoading) {
            LinearProgressIndicator(
                color = BrandRed,
                trackColor = BrandRed.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "categories") {
                CategoryChipRow(
                    categories = VideoCatalog.categories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { viewModel.selectCategory(it) }
                )
            }

            // Live YouTube Auto-Sync Status Strip with manual instant Refresh
            item(key = "live_sync_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isLiveConnected) Color(0xFF22C55E) else BrandRed)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = lastSyncLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.refreshLiveFeeds(silent = false) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("home_live_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh live YouTube feed",
                            tint = BrandRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Refresh",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // First hero video (matching screenshot top video)
            val firstVideo = displayVideos.firstOrNull()
            if (firstVideo != null) {
                item(key = "hero_${firstVideo.id}") {
                    VideoFeedCard(
                        video = firstVideo,
                        downloadState = downloads.firstOrNull { it.videoId == firstVideo.id },
                        onVideoClick = { viewModel.playVideo(firstVideo) },
                        onChannelClick = { viewModel.navigateTo(AppDestination.ChannelPage(firstVideo.channelId)) },
                        onMoreClick = { sheetVideo = firstVideo }
                    )
                }
            }

            // Live Shorts horizontal shelf just like authentic YouTube Home
            if (selectedCategory == "All" && shortsVideos.isNotEmpty()) {
                item(key = "shorts_shelf") {
                    ShortsHomeShelf(
                        shorts = shortsVideos.take(10),
                        onOpenShort = { shortItem -> viewModel.playVideo(shortItem) },
                        onSeeAllShorts = { viewModel.selectTab(MainTab.SHORTS) }
                    )
                }
            }

            // Remaining live videos feed (100% Ad-Free!)
            items(displayVideos.drop(1), key = { it.id }) { video ->
                VideoFeedCard(
                    video = video,
                    downloadState = downloads.firstOrNull { it.videoId == video.id },
                    onVideoClick = { viewModel.playVideo(video) },
                    onChannelClick = { viewModel.navigateTo(AppDestination.ChannelPage(video.channelId)) },
                    onMoreClick = { sheetVideo = video }
                )
            }
        }
    }

    sheetVideo?.let { vid ->
        VideoOptionsBottomSheet(
            video = vid,
            onDismiss = { sheetVideo = null },
            onPlayBackgroundAudio = {
                sheetVideo = null
                viewModel.playVideo(vid, forceAudioOnly = true)
            },
            onSaveWatchLater = {
                sheetVideo = null
                viewModel.saveToWatchLater(vid)
            },
            onSavePlaylist = {
                sheetVideo = null
                viewModel.openPlaylistSheet(vid)
            },
            onDownload4K = {
                sheetVideo = null
                viewModel.openDownloadDialog(vid)
            },
            onShare = {
                sheetVideo = null
                val shareLink = if (vid.isYouTubeVideo) "https://youtu.be/${vid.youtubeVideoId}" else vid.streamUrl
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Watch \"${vid.title}\": $shareLink")
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share video"))
            }
        )
    }
}

@Composable
private fun ShortsHomeShelf(
    shorts: List<VideoItem>,
    onOpenShort: (VideoItem) -> Unit,
    onSeeAllShorts: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Whatshot,
                    contentDescription = null,
                    tint = BrandRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Shorts",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            TextButton(onClick = onSeeAllShorts) {
                Text("View all", color = BrandRed)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(shorts, key = { it.id }) { item ->
                Box(
                    modifier = Modifier
                        .width(142.dp)
                        .height(238.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1A1A24))
                        .clickable { onOpenShort(item) }
                ) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.viewsText,
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
fun ShortsFeedScreen(
    viewModel: PlayTubeViewModel
) {
    val uploads by viewModel.uploads.collectAsStateWithLifecycle()
    val liveShorts by viewModel.shortsVideos.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val shortsList = remember(uploads, liveShorts) {
        val userShorts = uploads.filter { it.shortVideo }.map { up ->
            VideoItem(
                id = up.id.ifBlank { "short_up_${up.title.hashCode()}" },
                title = up.title,
                description = up.description,
                channelId = "user_${viewModel.currentUserId}",
                channelName = viewModel.userProfile.value?.channelName?.ifBlank { viewModel.googleDisplayName } ?: viewModel.googleDisplayName,
                channelHandle = viewModel.userProfile.value?.channelHandle?.ifBlank { "@you" } ?: "@you",
                channelAvatarUrl = viewModel.googleAvatarUrl,
                subscriberCountText = "1",
                thumbnailUrl = up.thumbnailUrl.ifBlank { "https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=720&q=80" },
                streamUrl = up.videoUri,
                durationText = "0:45",
                durationMs = 45_000L,
                viewsText = "${up.views} views",
                publishedAgo = "Just now",
                category = up.category,
                likesCount = 1L,
                isShort = true
            )
        }
        (userShorts + liveShorts).distinctBy { it.id }
    }

    val pagerState = rememberPagerState(pageCount = { shortsList.size })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val shortVideo = shortsList[page]
            val isLiked = likedVideos.any { it.videoId == shortVideo.id }
            val isSub = subscriptions.any { it.channelId == shortVideo.channelId }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { viewModel.playVideo(shortVideo) }
            ) {
                AsyncImage(
                    model = shortVideo.thumbnailUrl,
                    contentDescription = shortVideo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )

                // Center Play button to open instant ExoPlayer stream with 8x speed & audio
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { viewModel.playVideo(shortVideo) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play Short",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                // Top header inside Shorts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Shorts",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = { viewModel.navigateTo(AppDestination.Search) }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.White)
                    }
                }

                // Right vertical action bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ShortActionButton(
                        icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Filled.ThumbUpOffAlt,
                        label = if (isLiked) "Liked" else "${(shortVideo.likesCount / 1000).coerceAtLeast(1)}K",
                        tint = if (isLiked) BrandRed else Color.White,
                        onClick = { viewModel.toggleLike(shortVideo) }
                    )
                    ShortActionButton(
                        icon = Icons.Filled.DownloadForOffline,
                        label = "4K Save",
                        onClick = { viewModel.openDownloadDialog(shortVideo) }
                    )
                    ShortActionButton(
                        icon = Icons.Filled.Share,
                        label = "Share",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shortVideo.title)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Short"))
                        }
                    )
                }

                // Bottom-left channel + title
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 80.dp, bottom = 24.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = shortVideo.channelAvatarUrl,
                            contentDescription = shortVideo.channelName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.DarkGray)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = shortVideo.channelHandle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSub) Color.White.copy(alpha = 0.25f) else BrandRed,
                            modifier = Modifier.clickable {
                                val ch = VideoCatalog.findChannelById(shortVideo.channelId) ?: ChannelInfo(
                                    id = shortVideo.channelId,
                                    name = shortVideo.channelName,
                                    handle = shortVideo.channelHandle,
                                    avatarUrl = shortVideo.channelAvatarUrl,
                                    subscriberText = shortVideo.subscriberCountText,
                                    bannerColorHex = 0xFFC62828,
                                    bio = ""
                                )
                                viewModel.toggleSubscribe(ch)
                            }
                        ) {
                            Text(
                                text = if (isSub) "Subscribed" else "Subscribe",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = shortVideo.title,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun SubscriptionsScreen(
    viewModel: PlayTubeViewModel,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    var selectedChannelFilter by remember { mutableStateOf<String?>(null) }

    val subscribedChannelIds = remember(subscriptions) { subscriptions.map { it.channelId }.toSet() }
    val feedVideos = remember(subscriptions, selectedChannelFilter) {
        val base = if (subscribedChannelIds.isEmpty()) {
            VideoCatalog.videos.take(8)
        } else {
            VideoCatalog.videos.filter { it.channelId in subscribedChannelIds }
        }
        if (selectedChannelFilter != null) base.filter { it.channelId == selectedChannelFilter } else base
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PlayTubeTopBar(
            unreadNotificationsCount = 0,
            onNotificationsClick = onOpenNotifications,
            onSearchClick = onOpenSearch,
            onLogoClick = { viewModel.selectTab(MainTab.HOME) }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            if (subscriptions.isNotEmpty()) {
                item(key = "sub_strip") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(subscriptions, key = { it.channelId }) { sub ->
                            val active = selectedChannelFilter == sub.channelId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(64.dp)
                                    .clickable {
                                        selectedChannelFilter = if (active) null else sub.channelId
                                    }
                            ) {
                                AsyncImage(
                                    model = sub.avatarUrl,
                                    contentDescription = sub.channelName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) BrandRed else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sub.channelName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }

                // Manage bell alerts row
                item(key = "manage_subs") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selectedChannelFilter == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { selectedChannelFilter = null }
                            ) {
                                Text(
                                    text = "All (${subscriptions.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selectedChannelFilter == null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        items(subscriptions, key = { "bell_${it.channelId}" }) { sub ->
                            val bellIcon = when (sub.notificationLevel) {
                                "ALL" -> Icons.Filled.NotificationsActive
                                "NONE" -> Icons.Filled.NotificationsOff
                                else -> Icons.Filled.NotificationsNone
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { viewModel.cycleSubscriptionBell(sub) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(bellIcon, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = sub.channelName.take(12),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Discover & subscribe card when no channels subscribed yet
                item(key = "discover_channels") {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Popular channels to subscribe", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Subscribe on any channel below to sync it to your Google account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(VideoCatalog.channels, key = { it.id }) { ch ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.width(150.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        AsyncImage(
                                            model = ch.avatarUrl,
                                            contentDescription = ch.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.navigateTo(AppDestination.ChannelPage(ch.id)) }
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = ch.subscriberText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = BrandRed,
                                            modifier = Modifier.clickable { viewModel.toggleSubscribe(ch) }
                                        ) {
                                            Text(
                                                text = "Subscribe",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }

            items(feedVideos, key = { "sub_${it.id}" }) { video ->
                VideoFeedCard(
                    video = video,
                    downloadState = downloads.firstOrNull { it.videoId == video.id },
                    onVideoClick = { viewModel.playVideo(video) },
                    onChannelClick = { viewModel.navigateTo(AppDestination.ChannelPage(video.channelId)) },
                    onMoreClick = { viewModel.openDownloadDialog(video) }
                )
            }
        }
    }
}

@Composable
fun YouProfileScreen(
    viewModel: PlayTubeViewModel,
    onSignOutClick: () -> Unit
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val uploads by viewModel.uploads.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val linkedYtVideos by viewModel.linkedYouTubeVideos.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val completedDownloads = downloads.filter { it.status == DownloadStatus.COMPLETED }
    val isDark = settings.themeMode == "DARK"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Top bar with Settings gear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.navigateTo(AppDestination.Notifications) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.NotificationsNone, contentDescription = stringResource(R.string.cd_notifications))
            }
            IconButton(
                onClick = { viewModel.navigateTo(AppDestination.Search) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
            }
            IconButton(
                onClick = { viewModel.navigateTo(AppDestination.SettingsHome) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("you_settings_button")
            ) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.cd_settings))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // User Profile & Channel Header
            item(key = "profile_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(BrandRed),
                        contentAlignment = Alignment.Center
                    ) {
                        if (viewModel.googleAvatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = viewModel.googleAvatarUrl,
                                contentDescription = "Your profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = viewModel.googleDisplayName.take(1).uppercase(),
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.channelName?.ifBlank { viewModel.googleDisplayName } ?: viewModel.googleDisplayName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val handleText = profile?.channelHandle?.ifBlank { viewModel.googleEmail } ?: viewModel.googleEmail
                        Text(
                            text = handleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.navigateTo(AppDestination.CreateChannel) }
                                .testTag("create_or_view_channel_button")
                        ) {
                            Text(
                                text = if (profile?.channelCreated == true) "Manage your channel" else "Create a channel",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandRed
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = BrandRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Quick account & theme pills
            item(key = "quick_pills") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ProfileQuickChip(
                            icon = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            label = if (isDark) "Light Mode" else "Dark Mode",
                            onClick = {
                                viewModel.updateSettings {
                                    it.copy(themeMode = if (isDark) "LIGHT" else "DARK")
                                }
                            }
                        )
                    }
                    item {
                        ProfileQuickChip(
                            icon = Icons.Filled.VisibilityOff,
                            label = if (settings.incognitoMode) "Incognito ON" else "Turn on Incognito",
                            onClick = {
                                viewModel.updateSettings { it.copy(incognitoMode = !it.incognitoMode) }
                                viewModel.showToast(
                                    if (!settings.incognitoMode) "Incognito mode enabled" else "Incognito mode off"
                                )
                            }
                        )
                    }
                    item {
                        ProfileQuickChip(
                            icon = Icons.Filled.Link,
                            label = "Play URL",
                            onClick = { viewModel.navigateTo(AppDestination.CustomUrlPlayer) }
                        )
                    }
                    item {
                        ProfileQuickChip(
                            icon = if (viewModel.isLocalMode) Icons.Filled.AccountCircle else Icons.AutoMirrored.Filled.ExitToApp,
                            label = if (viewModel.isLocalMode) "Sign in with Google" else "Sign out",
                            onClick = onSignOutClick
                        )
                    }
                }
            }

            // Watch History Carousel
            item(key = "history_section") {
                SectionHeaderRow(
                    title = "History",
                    actionLabel = "View all",
                    onAction = { viewModel.navigateTo(AppDestination.History) }
                )
                if (history.isEmpty()) {
                    Text(
                        text = "Videos you watch will automatically appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(history.take(10), key = { it.videoId }) { h ->
                            Column(
                                modifier = Modifier
                                    .width(150.dp)
                                    .clickable {
                                        val vid = viewModel.findVideoById(h.videoId)
                                        if (vid != null) viewModel.playVideo(vid, startPositionMs = h.positionMs)
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    AsyncImage(
                                        model = h.thumbnailUrl,
                                        contentDescription = h.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = h.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = h.channelName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Playlists Carousel
            item(key = "playlists_section") {
                SectionHeaderRow(
                    title = "Playlists",
                    actionLabel = "New playlist",
                    onAction = {
                        viewModel.createPlaylist(
                            name = "My Playlist #${playlists.size + 1}",
                            description = "Created on PlayTube",
                            visibility = "PRIVATE"
                        )
                    }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Built-in Liked Videos card
                    item(key = "pl_liked") {
                        PlaylistCardTile(
                            title = "Liked videos",
                            subtitle = "${likedVideos.size} videos • Private",
                            thumbnailUrl = likedVideos.firstOrNull()?.thumbnailUrl.orEmpty(),
                            icon = Icons.Filled.ThumbUp,
                            onClick = { viewModel.navigateTo(AppDestination.LikedVideos) }
                        )
                    }
                    items(playlists, key = { it.id }) { pl ->
                        PlaylistCardTile(
                            title = pl.name,
                            subtitle = "${pl.videoIds.size} videos • ${pl.visibility}",
                            thumbnailUrl = pl.thumbnailUrl,
                            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                            onClick = { viewModel.navigateTo(AppDestination.PlaylistDetail(pl.id)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
            }

                // Real YouTube Channel & YouTube Studio Section
                item(key = "real_youtube_studio_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (settings.linkedYouTubeHandle.isNotBlank()) {
                                        "Linked YouTube: ${settings.linkedYouTubeHandle}"
                                    } else {
                                        "Connect Real YouTube Channel"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BrandRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = BrandRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (settings.linkedYouTubeHandle.isNotBlank()) {
                                    "Your real YouTube channel videos auto-sync here in the background."
                                } else {
                                    "Create your real channel on YouTube Studio with your Gmail, then link your @handle to display your live YouTube videos here."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { viewModel.navigateTo(AppDestination.CreateChannel) },
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = if (settings.linkedYouTubeHandle.isNotBlank()) "Change @handle" else "Link @handle",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://studio.youtube.com"))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "YouTube Studio",
                                        color = BrandRed,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            if (linkedYtVideos.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(linkedYtVideos.take(8), key = { "linked_${it.id}" }) { vid ->
                                        Column(
                                            modifier = Modifier
                                                .width(140.dp)
                                                .clickable { viewModel.playVideo(vid) }
                                        ) {
                                            AsyncImage(
                                                model = vid.thumbnailUrl,
                                                contentDescription = vid.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = vid.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Library Menu List (Your Videos, Downloads 4K, Premium Status, Settings)
                item(key = "library_menu") {
                YouMenuRow(
                    icon = Icons.Filled.VideoLibrary,
                    title = "Your videos",
                    subtitle = "${uploads.size} uploaded videos & Shorts",
                    onClick = { viewModel.navigateTo(AppDestination.YourVideos) }
                )
                YouMenuRow(
                    icon = Icons.Filled.DownloadForOffline,
                    title = "Downloads (Offline up to 4K)",
                    subtitle = "${completedDownloads.size} videos • ${formatFileSize(viewModel.totalDownloadStorageBytes())}",
                    onClick = { viewModel.navigateTo(AppDestination.Downloads) },
                    testTag = "you_downloads_row"
                )
                YouMenuRow(
                    icon = Icons.Filled.Upload,
                    title = "Upload a video or Short",
                    subtitle = "Publish to your channel",
                    onClick = { viewModel.navigateTo(AppDestination.UploadVideo) }
                )
                YouMenuRow(
                    icon = Icons.Filled.History,
                    title = "Watch history",
                    subtitle = "${history.size} watched videos synced",
                    onClick = { viewModel.navigateTo(AppDestination.History) }
                )
                YouMenuRow(
                    icon = Icons.Filled.Verified,
                    title = "PlayTube Premium Benefits",
                    subtitle = "Ad-free • 8x Speed • Background Audio • 4K Downloads",
                    tint = BrandRed,
                    onClick = {
                        viewModel.navigateTo(
                            AppDestination.SettingsDetail(com.example.viewmodel.SettingsSection.PREMIUM)
                        )
                    }
                )
                YouMenuRow(
                    icon = Icons.Filled.Settings,
                    title = "All Settings",
                    subtitle = "Appearance, Background play, Downloads, Privacy & more",
                    onClick = { viewModel.navigateTo(AppDestination.SettingsHome) },
                    testTag = "you_all_settings_row"
                )
            }
        }
    }
}

@Composable
private fun ProfileQuickChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        OutlinedButton(
            onClick = onAction,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            modifier = Modifier.height(32.dp)
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PlaylistCardTile(
    title: String,
    subtitle: String,
    thumbnailUrl: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(150.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(icon, contentDescription = null, tint = BrandRed, modifier = Modifier.size(34.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun YouMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
