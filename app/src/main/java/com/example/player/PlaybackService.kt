package com.example.player

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.example.MainActivity
import com.example.data.VideoCatalog
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PLAYER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

/**
 * Foreground MediaSessionService powering real background audio & screen-off playback
 * with lock-screen / notification media controls and up to 8x playback speed.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(PLAYER_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)

        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null,
    val isEnded: Boolean = false
)

/**
 * Connects Compose UI to PlaybackService's MediaSession via MediaController so video/audio
 * transitions smoothly between Foreground, Background, Screen-Off, Mini-Player, and PiP.
 */
class PlayTubePlayerManager(context: Context) {
    private val appContext = context.applicationContext
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _playerFlow = MutableStateFlow<Player?>(null)
    val playerFlow: StateFlow<Player?> = _playerFlow.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private var pendingMediaItem: MediaItem? = null
    private var pendingSpeed: Float = 1.0f
    private var pendingStartPosMs: Long = 0L
    private var shouldKeepPlayingInBackground: Boolean = true

    // Active metadata & failover tracking so an HTTP 403/404 never stalls playback
    private var lastTitle: String = ""
    private var lastArtist: String = ""
    private var lastArtworkUrl: String = ""
    private var lastRequestedUri: String = ""
    private var fallbackAttemptIndex: Int = 0

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncState()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _playbackState.value = _playbackState.value.copy(playbackSpeed = playbackParameters.speed)
        }

        override fun onPlayerError(error: PlaybackException) {
            val isLocalFile = lastRequestedUri.startsWith("file://") || lastRequestedUri.startsWith("content://")
            val fallbacks = VideoCatalog.FALLBACK_STREAM_URLS.filterNot { it == lastRequestedUri }
            if (!isLocalFile && fallbackAttemptIndex < fallbacks.size) {
                val nextUrl = fallbacks[fallbackAttemptIndex]
                fallbackAttemptIndex++
                Log.w("PlayTubePlayer", "Primary stream failed (${error.errorCodeName}), switching to fallback: $nextUrl")
                loadStreamIntoController(
                    uriString = nextUrl,
                    title = lastTitle,
                    artist = lastArtist,
                    artworkUrl = lastArtworkUrl,
                    speed = pendingSpeed,
                    startPositionMs = 0L
                )
                return
            }

            Log.e("PlayTubePlayer", "Playback error: ${error.errorCodeName}", error)
            _playbackState.value = _playbackState.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "Playback error (${error.errorCodeName}). Tap retry."
            )
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(listener)
                    _playerFlow.value = controller
                    val pending = pendingMediaItem
                    if (pending != null) {
                        controller.setMediaItem(pending, pendingStartPosMs)
                        controller.playbackParameters = PlaybackParameters(pendingSpeed)
                        controller.prepare()
                        controller.play()
                        pendingMediaItem = null
                    }
                    syncState()
                } catch (e: Exception) {
                    Log.e("PlayTubePlayer", "Failed to connect MediaController", e)
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    fun playMedia(
        uriString: String,
        title: String,
        artist: String,
        artworkUrl: String,
        speed: Float = 1.0f,
        startPositionMs: Long = 0L
    ) {
        lastTitle = title
        lastArtist = artist
        lastArtworkUrl = artworkUrl
        lastRequestedUri = uriString
        fallbackAttemptIndex = 0
        pendingSpeed = speed.coerceIn(0.25f, 8.0f)

        loadStreamIntoController(
            uriString = uriString,
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
            speed = pendingSpeed,
            startPositionMs = startPositionMs
        )
    }

    private fun loadStreamIntoController(
        uriString: String,
        title: String,
        artist: String,
        artworkUrl: String,
        speed: Float,
        startPositionMs: Long
    ) {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .apply {
                if (artworkUrl.isNotBlank()) {
                    setArtworkUri(Uri.parse(artworkUrl))
                }
            }
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(uriString)
            .setMediaMetadata(metadata)
            .build()

        val controller = mediaController
        if (controller != null) {
            _playbackState.value = _playbackState.value.copy(errorMessage = null, isEnded = false)
            controller.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
            controller.playbackParameters = PlaybackParameters(speed.coerceIn(0.25f, 8.0f))
            controller.prepare()
            controller.play()
            syncState()
        } else {
            pendingMediaItem = mediaItem
            pendingSpeed = speed.coerceIn(0.25f, 8.0f)
            pendingStartPosMs = startPositionMs.coerceAtLeast(0L)
            connect()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.playbackState == Player.STATE_ENDED) {
            controller.seekTo(0L)
            controller.play()
        } else if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
        syncState()
    }

    fun pause() {
        mediaController?.pause()
        syncState()
    }

    fun play() {
        mediaController?.play()
        syncState()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val maxDur = controller.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        controller.seekTo(positionMs.coerceIn(0L, maxDur))
        syncState()
    }

    fun seekBy(deltaMs: Long) {
        val controller = mediaController ?: return
        seekTo(controller.currentPosition + deltaMs)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 8.0f)
        pendingSpeed = clamped
        mediaController?.playbackParameters = PlaybackParameters(clamped)
        _playbackState.value = _playbackState.value.copy(playbackSpeed = clamped)
    }

    fun setBackgroundPlaybackAllowed(allowed: Boolean) {
        shouldKeepPlayingInBackground = allowed
    }

    fun onAppBackgrounded(isInPictureInPicture: Boolean) {
        if (!shouldKeepPlayingInBackground && !isInPictureInPicture) {
            mediaController?.pause()
        }
    }

    fun stopAndClear() {
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _playbackState.value = PlaybackUiState()
    }

    fun pollPosition() {
        val controller = mediaController ?: return
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = controller.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
        _playbackState.value = _playbackState.value.copy(
            positionMs = pos,
            durationMs = dur,
            isPlaying = controller.isPlaying,
            isBuffering = controller.playbackState == Player.STATE_BUFFERING,
            isEnded = controller.playbackState == Player.STATE_ENDED
        )
    }

    private fun syncState() {
        val controller = mediaController ?: return
        _playbackState.value = _playbackState.value.copy(
            isPlaying = controller.isPlaying,
            isBuffering = controller.playbackState == Player.STATE_BUFFERING,
            positionMs = controller.currentPosition.coerceAtLeast(0L),
            durationMs = controller.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs,
            playbackSpeed = controller.playbackParameters.speed,
            isEnded = controller.playbackState == Player.STATE_ENDED
        )
    }

    fun releaseController() {
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        _playerFlow.value = null
    }
}
