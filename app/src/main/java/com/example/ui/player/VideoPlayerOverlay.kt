package com.example.ui.player

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbDownOffAlt
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbUpOffAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.ChannelInfo
import com.example.data.CommentRecord
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.ui.components.CompactVideoRow
import com.example.ui.theme.BrandRed
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ActivePlayerUi
import com.example.viewmodel.PlayTubeViewModel
import com.example.viewmodel.formatMillis
import com.example.viewmodel.formatSpeed
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoWatchScreen(
    viewModel: PlayTubeViewModel,
    playerUi: ActivePlayerUi,
    settings: AppSettings,
    onEnterPip: () -> Unit,
    onOpenChannel: (String) -> Unit
) {
    val video = playerUi.video ?: return
    val player by viewModel.playerManager.playerFlow.collectAsStateWithLifecycle()
    val playbackState by viewModel.playerManager.playbackState.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val userComments by viewModel.comments.collectAsStateWithLifecycle()
    val liveYouTubeComments by viewModel.liveVideoComments.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val isUsingYouTubeEmbed = video.isYouTubeVideo && !playerUi.isOfflinePlayback
    val effectiveSpeed = if (isUsingYouTubeEmbed) playerUi.youtubePlaybackSpeed else playbackState.playbackSpeed
    val bgPlayEnabled = settings.backgroundPlayMode != "OFF" && settings.keepPlayingScreenOff

    var controlsVisible by remember { mutableStateOf(true) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showDescription by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }

    val isSubscribed = subscriptions.any { it.channelId == video.channelId }
    val isLiked = likedVideos.any { it.videoId == video.id }
    val isDownloaded = downloads.any { it.videoId == video.id }
    val videoUserComments = remember(userComments, video.id) {
        userComments.filter { it.videoId == video.id }
    }

    // Auto-hide controls unless accessibility mode keeps them visible
    LaunchedEffect(controlsVisible, playbackState.isPlaying, settings.accessibilityPlayerEnabled) {
        if (controlsVisible && playbackState.isPlaying && !settings.accessibilityPlayerEnabled && !playerUi.isAudioOnlyMode) {
            delay(settings.hideControlsTimeoutSec * 1000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFeedbackText) {
        if (seekFeedbackText != null) {
            delay(800L)
            seekFeedbackText = null
        }
    }

    BackHandler {
        if (playerUi.isFullscreen) {
            viewModel.toggleFullscreen()
        } else {
            viewModel.minimizePlayer()
        }
    }

    // Picture-in-Picture renders pure edge-to-edge video surface
    if (playerUi.isInPip) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (isUsingYouTubeEmbed) {
                YouTubeWebPlayer(
                    youtubeVideoId = video.youtubeVideoId.orEmpty(),
                    playbackSpeed = effectiveSpeed,
                    backgroundPlayEnabled = bgPlayEnabled,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                VideoSurfaceView(
                    player = player,
                    zoomToFill = settings.zoomToFill,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    val playerBoxModifier = if (playerUi.isFullscreen) {
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(Color.Black)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (!playerUi.isFullscreen) Modifier.statusBarsPadding() else Modifier)
    ) {
        if (isUsingYouTubeEmbed) {
            // Compact Top Header bar above live YouTube player for instant Minimize / Fullscreen / PiP / Speed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (playerUi.isFullscreen) viewModel.toggleFullscreen()
                        else viewModel.minimizePlayer()
                    },
                    modifier = Modifier.testTag("player_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = BrandRed) {
                    Text(
                        text = "LIVE YOUTUBE",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showSpeedSheet = true }
                        .testTag("player_speed_button")
                ) {
                    Text(
                        text = formatSpeed(effectiveSpeed),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onEnterPip) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = stringResource(R.string.cd_pip),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = { viewModel.toggleFullscreen() }) {
                    Icon(
                        imageVector = if (playerUi.isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = stringResource(R.string.cd_fullscreen),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Box(
                modifier = if (playerUi.isFullscreen) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black)
                } else {
                    playerBoxModifier
                }
            ) {
                YouTubeWebPlayer(
                    youtubeVideoId = video.youtubeVideoId.orEmpty(),
                    playbackSpeed = effectiveSpeed,
                    backgroundPlayEnabled = bgPlayEnabled,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
        // Video Player Surface + Custom YouTube Premium Controls
        Box(
            modifier = playerBoxModifier
                .pointerInput(settings.doubleTapSeekSeconds, settings.holdFor2xEnabled) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            val deltaMs = settings.doubleTapSeekSeconds * 1000L
                            if (offset.x < size.width / 2f) {
                                viewModel.playerManager.seekBy(-deltaMs)
                                seekFeedbackText = "-${settings.doubleTapSeekSeconds}s"
                            } else {
                                viewModel.playerManager.seekBy(deltaMs)
                                seekFeedbackText = "+${settings.doubleTapSeekSeconds}s"
                            }
                        },
                        onLongPress = { viewModel.onHoldBoostStart() },
                        onPress = {
                            tryAwaitRelease()
                            viewModel.onHoldBoostEnd()
                        }
                    )
                }
        ) {
            if (playerUi.isAudioOnlyMode) {
                // Lush Background Audio Mode visualiser cover
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(BrandRed.copy(alpha = 0.45f), Color(0xFF0D0D14))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        AsyncImage(
                            model = video.thumbnailUrl,
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BrandRed
                            ) {
                                Text(
                                    text = "BACKGROUND AUDIO • SCREEN-OFF READY",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = video.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = video.channelName,
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                VideoSurfaceView(
                    player = player,
                    zoomToFill = settings.zoomToFill,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Live Caption Overlay (honors Captions settings!)
            if (settings.captionsEnabled && video.sampleCaptions.isNotEmpty()) {
                val capIndex = ((playbackState.positionMs / 4000L) % video.sampleCaptions.size).toInt()
                val capBg = when (settings.captionStyle) {
                    "BLACK_ON_WHITE" -> Color.White.copy(alpha = 0.9f)
                    else -> Color.Black.copy(alpha = 0.78f)
                }
                val capFg = when (settings.captionStyle) {
                    "YELLOW_ON_BLACK" -> Color(0xFFFFEB3B)
                    "BLACK_ON_WHITE" -> Color.Black
                    else -> Color.White
                }
                val capSize = when (settings.captionSize) {
                    "SMALL" -> 11.sp
                    "LARGE" -> 16.sp
                    "EXTRA_LARGE" -> 19.sp
                    else -> 13.sp
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = capBg,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (controlsVisible) 48.dp else 14.dp, start = 16.dp, end = 16.dp)
                ) {
                    Text(
                        text = video.sampleCaptions[capIndex],
                        color = capFg,
                        fontSize = capSize,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 2x Hold Boost Pill or Double-Tap Seek Feedback
            if (playerUi.is2xBoostHeld) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Text(
                        text = "Playing at ${formatSpeed(playbackState.playbackSpeed)} >>",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            } else if (seekFeedbackText != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = seekFeedbackText ?: "",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            // Buffering indicator
            if (playbackState.isBuffering) {
                CircularProgressIndicator(
                    color = BrandRed,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                )
            }

            // Interactive Overlay Controls
            if (controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                ) {
                    // Top bar: Minimize, Ad-free pill, PiP, Captions, Speed, Quality
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (playerUi.isFullscreen) viewModel.toggleFullscreen()
                                else viewModel.minimizePlayer()
                            },
                            modifier = Modifier.testTag("player_minimize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Minimize player",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        if (playerUi.isOfflinePlayback) {
                            Surface(shape = RoundedCornerShape(6.dp), color = SuccessGreen) {
                                Text(
                                    text = "OFFLINE",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(6.dp), color = BrandRed.copy(alpha = 0.9f)) {
                                Text(
                                    text = "AD-FREE",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Speed pill (0.25x .. 8x)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showSpeedSheet = true }
                                .testTag("player_speed_button")
                        ) {
                            Text(
                                text = formatSpeed(playbackState.playbackSpeed),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                viewModel.updateSettings { it.copy(captionsEnabled = !it.captionsEnabled) }
                            },
                            modifier = Modifier.testTag("player_cc_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ClosedCaption,
                                contentDescription = "Toggle Captions",
                                tint = if (settings.captionsEnabled) BrandRed else Color.White
                            )
                        }

                        IconButton(
                            onClick = onEnterPip,
                            modifier = Modifier.testTag("player_pip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.cd_pip),
                                tint = Color.White
                            )
                        }

                        IconButton(
                            onClick = { showQualitySheet = true },
                            modifier = Modifier.testTag("player_quality_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HighQuality,
                                contentDescription = "Video Quality",
                                tint = Color.White
                            )
                        }
                    }

                    // Center Transport Controls: Prev, Rewind, Play/Pause, Forward, Next
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.playPreviousVideo() }) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous video",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.playerManager.seekBy(-settings.doubleTapSeekSeconds * 1000L)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FastRewind,
                                contentDescription = "Rewind",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .clickable { viewModel.playerManager.togglePlayPause() }
                                .testTag("player_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.playerManager.seekBy(settings.doubleTapSeekSeconds * 1000L)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FastForward,
                                contentDescription = "Fast forward",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.playNextRecommended() }) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next video",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // Bottom scrub bar, timestamps, audio-only & fullscreen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatMillis(playbackState.positionMs)} / ${formatMillis(playbackState.durationMs.coerceAtLeast(video.durationMs))}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = playerUi.selectedQuality,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                IconButton(
                                    onClick = { viewModel.toggleAudioOnlyMode() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Headphones,
                                        contentDescription = "Background Audio Mode",
                                        tint = if (playerUi.isAudioOnlyMode) BrandRed else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleFullscreen() },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("player_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (playerUi.isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                        contentDescription = stringResource(R.string.cd_fullscreen),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        val total = playbackState.durationMs.coerceAtLeast(video.durationMs).coerceAtLeast(1L)
                        val fraction = (playbackState.positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Slider(
                            value = fraction,
                            onValueChange = { nextFrac ->
                                viewModel.playerManager.seekTo((nextFrac * total).toLong())
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = BrandRed,
                                activeTrackColor = BrandRed,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                        )
                    }
                }
            }
        }
        }

        // Details, Channel, Actions, Comments & Up Next (hidden in Fullscreen)
        if (!playerUi.isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        if (settings.ambientModeEnabled) {
                            Brush.verticalGradient(
                                listOf(
                                    BrandRed.copy(alpha = 0.08f),
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                            )
                        }
                    ),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // Title & Description accordion
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDescription = !showDescription }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${video.viewsText}  •  ${video.publishedAgo}  •  ${if (showDescription) "Hide" else "...more"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (showDescription) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = video.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // Channel row + Subscribe button
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenChannel(video.channelId) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = video.channelAvatarUrl,
                                contentDescription = video.channelName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "${video.subscriberCountText} subscribers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSubscribed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    val ch = VideoCatalog.findChannelById(video.channelId) ?: ChannelInfo(
                                        id = video.channelId,
                                        name = video.channelName,
                                        handle = video.channelHandle,
                                        avatarUrl = video.channelAvatarUrl,
                                        subscriberText = video.subscriberCountText,
                                        bannerColorHex = 0xFFC62828,
                                        bio = ""
                                    )
                                    viewModel.toggleSubscribe(ch)
                                }
                                .testTag("player_subscribe_button")
                        ) {
                            Text(
                                text = if (isSubscribed) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSubscribed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                // Scrollable Action Pills (Like, Share, Download 4K, Speed 8x, Bg Audio, PiP, Save)
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            ActionPill(
                                icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Filled.ThumbUpOffAlt,
                                label = if (isLiked) "Liked" else "${(video.likesCount / 1000).coerceAtLeast(1)}K",
                                active = isLiked,
                                onClick = { viewModel.toggleLike(video) }
                            )
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.ThumbDownOffAlt,
                                label = "Dislike",
                                onClick = { viewModel.showToast("Feedback noted") }
                            )
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.Download,
                                label = if (isDownloaded) "Downloaded" else "Download 4K",
                                active = isDownloaded,
                                onClick = { viewModel.openDownloadDialog(video) }
                            )
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.Speed,
                                label = "Speed ${formatSpeed(effectiveSpeed)}",
                                active = effectiveSpeed != 1.0f,
                                onClick = { showSpeedSheet = true }
                            )
                        }
                        if (video.isYouTubeVideo) {
                            item {
                                ActionPill(
                                    icon = Icons.Filled.OpenInNew,
                                    label = "YouTube",
                                    onClick = {
                                        val ytUrl = "https://www.youtube.com/watch?v=${video.youtubeVideoId}"
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl)))
                                        }
                                    }
                                )
                            }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.Headphones,
                                label = "Bg Audio",
                                active = playerUi.isAudioOnlyMode,
                                onClick = { viewModel.toggleAudioOnlyMode() }
                            )
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.PictureInPictureAlt,
                                label = "PiP",
                                onClick = onEnterPip
                            )
                        }
                        item {
                            ActionPill(
                                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                label = "Save",
                                onClick = { viewModel.openPlaylistSheet(video) }
                            )
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.Share,
                                label = "Share",
                                onClick = {
                                    val shareLink = if (video.isYouTubeVideo) {
                                        "https://youtu.be/${video.youtubeVideoId}"
                                    } else {
                                        video.streamUrl
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Watch \"${video.title}\": $shareLink")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share video"))
                                }
                            )
                        }
                    }
                }

                // Comments Card (interactive, persisted to Firestore!)
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            val totalComments = video.sampleComments.size + liveYouTubeComments.size + videoUserComments.size
                            Text(
                                text = "Comments ($totalComments)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = commentDraft,
                                    onValueChange = { commentDraft = it },
                                    placeholder = { Text("Add a comment...", style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (commentDraft.isNotBlank()) {
                                            viewModel.postComment(video.id, commentDraft)
                                            commentDraft = ""
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Post comment",
                                        tint = BrandRed
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            videoUserComments.forEach { c ->
                                CommentItemRow(c.authorName, "Just now", c.text)
                            }
                            liveYouTubeComments.forEach { c ->
                                CommentItemRow(c.authorName, c.timeAgo, c.text)
                            }
                            video.sampleComments.forEach { c ->
                                CommentItemRow(c.authorName, c.timeAgo, c.text)
                            }
                        }
                    }
                }

                // Up Next section
                item {
                    Text(
                        text = "Up next",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 6.dp)
                    )
                }

                val upNext = viewModel.allPlayableVideos().filter { it.id != video.id }
                items(upNext, key = { it.id }) { nextVid ->
                    CompactVideoRow(
                        title = nextVid.title,
                        subtitle = "${nextVid.channelName} • ${nextVid.viewsText} • ${nextVid.publishedAgo}",
                        thumbnailUrl = nextVid.thumbnailUrl,
                        durationText = nextVid.durationText,
                        onClick = { viewModel.playVideo(nextVid) },
                        onMoreClick = { viewModel.openDownloadDialog(nextVid) }
                    )
                }
            }
        }
    }

    // Up to 8x Playback Speed Bottom Sheet
    if (showSpeedSheet) {
        PlaybackSpeedBottomSheet(
            currentSpeed = effectiveSpeed,
            turbo8xEnabled = settings.turboSpeed8xEnabled,
            onDismiss = { showSpeedSheet = false },
            onSelectSpeed = { speed ->
                viewModel.setPlaybackSpeed(speed)
                showSpeedSheet = false
            }
        )
    }

    // Video Resolution Quality Bottom Sheet (144p to 4K 2160p)
    if (showQualitySheet) {
        VideoQualityBottomSheet(
            selectedQuality = playerUi.selectedQuality,
            onDismiss = { showQualitySheet = false },
            onSelectQuality = { q ->
                viewModel.setPlaybackQuality(q)
                showQualitySheet = false
            }
        )
    }
}

@Composable
private fun CommentItemRow(author: String, timeAgo: String, text: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = "$author  •  $timeAgo",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (active) BrandRed.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 13.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) BrandRed else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) BrandRed else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoSurfaceView(
    player: Player?,
    zoomToFill: Boolean,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = if (zoomToFill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                this.player = player
            }
        },
        update = { view ->
            if (view.player != player) {
                view.player = player
            }
            view.resizeMode = if (zoomToFill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
        },
        modifier = modifier
    )
}

@Composable
fun MiniPlayerBar(
    video: VideoItem,
    isPlaying: Boolean,
    progressFraction: Float,
    speed: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                color = BrandRed,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(104.dp)
                        .height(60.dp)
                        .background(Color.Black)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.channelName} • ${formatSpeed(speed)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause)
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close mini player"
                    )
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSpeedBottomSheet(
    currentSpeed: Float,
    turbo8xEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    val maxSpeed = if (turbo8xEnabled) 8.0f else 2.0f
    val presets = if (turbo8xEnabled) {
        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f, 5.0f, 6.0f, 8.0f)
    } else {
        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    }
    var sliderVal by remember(currentSpeed) { mutableStateOf(currentSpeed.coerceIn(0.25f, maxSpeed)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playback speed (up to 8x)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = formatSpeed((sliderVal * 4).toInt() / 4f),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandRed,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = sliderVal,
                onValueChange = { sliderVal = it },
                onValueChangeFinished = {
                    val snapped = ((sliderVal * 4).toInt() / 4f).coerceIn(0.25f, maxSpeed)
                    onSelectSpeed(snapped)
                },
                valueRange = 0.25f..maxSpeed,
                colors = SliderDefaults.colors(thumbColor = BrandRed, activeTrackColor = BrandRed)
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { speed ->
                    val active = kotlin.math.abs(currentSpeed - speed) < 0.05f
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) BrandRed else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectSpeed(speed) }
                    ) {
                        Text(
                            text = if (speed == 1.0f) "Normal" else formatSpeed(speed),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoQualityBottomSheet(
    selectedQuality: String,
    onDismiss: () -> Unit,
    onSelectQuality: (String) -> Unit
) {
    val qualities = listOf(
        "2160p 4K HDR",
        "1440p 2K QHD",
        "1080p60 Full HD",
        "720p HD",
        "480p SD",
        "360p",
        "144p Data Saver"
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Quality for current video",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            HorizontalDivider()
            qualities.forEach { q ->
                val isSelected = q == selectedQuality
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectQuality(q) }
                        .padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = q,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) BrandRed else MaterialTheme.colorScheme.onSurface
                    )
                    if (q.contains("4K")) {
                        Surface(shape = RoundedCornerShape(4.dp), color = BrandRed.copy(alpha = 0.14f)) {
                            Text(
                                text = "PREMIUM",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
