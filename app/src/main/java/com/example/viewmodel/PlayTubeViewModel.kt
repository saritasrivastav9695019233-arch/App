package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ChannelInfo
import com.example.data.CommentRecord
import com.example.data.DownloadManagerRepository
import com.example.data.DownloadQuality
import com.example.data.DownloadedVideo
import com.example.data.HistoryRecord
import com.example.data.LikedVideoRecord
import com.example.data.NotificationItem
import com.example.data.PlayTubeRepository
import com.example.data.PlaylistRecord
import com.example.data.SampleComment
import com.example.data.SettingsDataStore
import com.example.data.SubscriptionRecord
import com.example.data.UploadedVideoRecord
import com.example.data.UserProfile
import com.example.data.VideoCatalog
import com.example.data.VideoItem
import com.example.data.YouTubeApiService
import com.example.player.PlayTubePlayerManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MainTab {
    HOME,
    SHORTS,
    SUBSCRIPTIONS,
    YOU
}

enum class SettingsSection(val title: String, val subtitle: String) {
    GENERAL("General", "Appearance (Dark/Light), double-tap seek, language"),
    ACCOUNT("Account & Channel", "Google account, Real YouTube channel & handle"),
    PREMIUM("Premium & Ad-Free (Unlocked)", "Ad-free, 8x turbo speed, sponsor skip, ambient mode"),
    BACKGROUND_DOWNLOADS("Background & Downloads", "Screen-off audio, PiP, 4K download quality, storage"),
    VIDEO_QUALITY("Video quality preferences", "Mobile & Wi-Fi resolution up to 4K HDR"),
    DATA_SAVING("Data saving", "Reduce quality, Wi-Fi only downloads & uploads"),
    AUTOPLAY("Autoplay", "Autoplay next video & Shorts loop"),
    WATCH_ON_TV("Watch on TV", "Link with TV code & casting"),
    HISTORY_PRIVACY("Manage all history", "Pause or clear watch & search history"),
    PRIVACY("Privacy & Incognito", "Private subscriptions, playlists & incognito"),
    NOTIFICATIONS("Notifications", "Live YouTube alerts, subscriptions, uploads & replies"),
    CAPTIONS("Captions", "Subtitles toggle, language, size & color style"),
    ACCESSIBILITY("Accessibility", "Accessibility player & control timeout"),
    LIVE_CHAT("Live chat", "Chat moderation & live chat replay"),
    BILLING("Purchases & memberships", "PlayTube Premium Unlocked status"),
    ABOUT("About", "Live YouTube API status, ExoPlayer engine & cache")
}

sealed interface AppDestination {
    data object MainTabs : AppDestination
    data object Search : AppDestination
    data object Notifications : AppDestination
    data object SettingsHome : AppDestination
    data class SettingsDetail(val section: SettingsSection) : AppDestination
    data class ChannelPage(val channelId: String) : AppDestination
    data object CreateChannel : AppDestination
    data object UploadVideo : AppDestination
    data object Downloads : AppDestination
    data object History : AppDestination
    data object LikedVideos : AppDestination
    data class PlaylistDetail(val playlistId: String) : AppDestination
    data object YourVideos : AppDestination
    data object CustomUrlPlayer : AppDestination
}

data class ActivePlayerUi(
    val video: VideoItem? = null,
    val isExpanded: Boolean = false,
    val isFullscreen: Boolean = false,
    val isInPip: Boolean = false,
    val selectedQuality: String = "2160p 4K",
    val isAudioOnlyMode: Boolean = false,
    val isOfflinePlayback: Boolean = false,
    val is2xBoostHeld: Boolean = false,
    val speedBeforeHold: Float = 1.0f,
    val youtubePlaybackSpeed: Float = 1.0f
)

class PlayTubeViewModel(
    private val repository: PlayTubeRepository?,
    private val settingsStore: SettingsDataStore,
    private val downloadRepo: DownloadManagerRepository,
    val playerManager: PlayTubePlayerManager,
    val currentUserId: String,
    val googleDisplayName: String,
    val googleEmail: String,
    val googleAvatarUrl: String,
    private val youtubeApi: YouTubeApiService = YouTubeApiService()
) : ViewModel() {

    val isLocalMode: Boolean get() = repository == null
    val hasOfficialYouTubeApiKey: Boolean get() = youtubeApi.hasOfficialApiKey

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    // Explicit navigation stack so EVERY screen & sub-setting pops back cleanly!
    private val _backStack = MutableStateFlow<List<AppDestination>>(listOf(AppDestination.MainTabs))
    val backStack: StateFlow<List<AppDestination>> = _backStack.asStateFlow()

    private val _playerUi = MutableStateFlow(ActivePlayerUi())
    val playerUi: StateFlow<ActivePlayerUi> = _playerUi.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _notifications = MutableStateFlow(VideoCatalog.notifications)
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _showCreateSheet = MutableStateFlow(false)
    val showCreateSheet: StateFlow<Boolean> = _showCreateSheet.asStateFlow()

    private val _downloadDialogVideo = MutableStateFlow<VideoItem?>(null)
    val downloadDialogVideo: StateFlow<VideoItem?> = _downloadDialogVideo.asStateFlow()

    private val _playlistSheetVideo = MutableStateFlow<VideoItem?>(null)
    val playlistSheetVideo: StateFlow<VideoItem?> = _playlistSheetVideo.asStateFlow()

    private val _firestoreErrorBanner = MutableStateFlow<String?>(null)
    val firestoreErrorBanner: StateFlow<String?> = _firestoreErrorBanner.asStateFlow()

    // ---------------- Live YouTube Real-Time Feeds & Search State ----------------

    private val _homeFeedVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val homeFeedVideos: StateFlow<List<VideoItem>> = _homeFeedVideos.asStateFlow()

    private val _isHomeFeedLoading = MutableStateFlow(true)
    val isHomeFeedLoading: StateFlow<Boolean> = _isHomeFeedLoading.asStateFlow()

    private val _isLiveYouTubeConnected = MutableStateFlow(false)
    val isLiveYouTubeConnected: StateFlow<Boolean> = _isLiveYouTubeConnected.asStateFlow()

    private val _lastLiveSyncLabel = MutableStateFlow("Connecting to live YouTube...")
    val lastLiveSyncLabel: StateFlow<String> = _lastLiveSyncLabel.asStateFlow()

    private val _shortsVideos = MutableStateFlow<List<VideoItem>>(VideoCatalog.shorts)
    val shortsVideos: StateFlow<List<VideoItem>> = _shortsVideos.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    private val _searchResults = MutableStateFlow<List<VideoItem>>(emptyList())
    val searchResults: StateFlow<List<VideoItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _liveVideoComments = MutableStateFlow<List<SampleComment>>(emptyList())
    val liveVideoComments: StateFlow<List<SampleComment>> = _liveVideoComments.asStateFlow()

    // Dynamic real YouTube channel lookup (for tapped channels & linked user YouTube channel)
    private val _activeChannelInfo = MutableStateFlow<ChannelInfo?>(null)
    val activeChannelInfo: StateFlow<ChannelInfo?> = _activeChannelInfo.asStateFlow()

    private val _activeChannelVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val activeChannelVideos: StateFlow<List<VideoItem>> = _activeChannelVideos.asStateFlow()

    private val _isChannelLoading = MutableStateFlow(false)
    val isChannelLoading: StateFlow<Boolean> = _isChannelLoading.asStateFlow()

    private val _linkedYouTubeChannel = MutableStateFlow<ChannelInfo?>(null)
    val linkedYouTubeChannel: StateFlow<ChannelInfo?> = _linkedYouTubeChannel.asStateFlow()

    private val _linkedYouTubeVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val linkedYouTubeVideos: StateFlow<List<VideoItem>> = _linkedYouTubeVideos.asStateFlow()

    // In-memory cache of every live YouTube video fetched so History/Playlists/Notifications always find it
    private val knownVideosCache = LinkedHashMap<String, VideoItem>()
    private val knownChannelsCache = LinkedHashMap<String, ChannelInfo>()

    // Local fallback stores used ONLY when repository == null (Offline / Local Mode — zero Firestore calls)
    private val _localProfile = MutableStateFlow<UserProfile?>(
        UserProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = googleDisplayName,
            channelName = googleDisplayName,
            channelHandle = "@playtube_local",
            channelDescription = "",
            avatarUrl = googleAvatarUrl,
            channelCreated = false,
            subscriberCount = 0L
        )
    )
    private val _localSubscriptions = MutableStateFlow<List<SubscriptionRecord>>(emptyList())
    private val _localHistory = MutableStateFlow<List<HistoryRecord>>(emptyList())
    private val _localPlaylists = MutableStateFlow<List<PlaylistRecord>>(emptyList())
    private val _localLikedVideos = MutableStateFlow<List<LikedVideoRecord>>(emptyList())
    private val _localUploads = MutableStateFlow<List<UploadedVideoRecord>>(emptyList())
    private val _localComments = MutableStateFlow<List<CommentRecord>>(emptyList())

    // Streams
    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val downloads: StateFlow<List<DownloadedVideo>> = downloadRepo.downloads

    val userProfile: StateFlow<UserProfile?> = if (repository != null) {
        repository.observeUserProfile(currentUserId)
            .safeFirestoreCatch("profile", null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    } else {
        _localProfile.asStateFlow()
    }

    val subscriptions: StateFlow<List<SubscriptionRecord>> = if (repository != null) {
        repository.observeSubscriptions(currentUserId)
            .safeFirestoreCatch("subscriptions", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        _localSubscriptions.asStateFlow()
    }

    val history: StateFlow<List<HistoryRecord>> = if (repository != null) {
        repository.observeHistory(currentUserId)
            .safeFirestoreCatch("history", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        _localHistory.asStateFlow()
    }

    val playlists: StateFlow<List<PlaylistRecord>> = if (repository != null) {
        repository.observePlaylists(currentUserId)
            .safeFirestoreCatch("playlists", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        _localPlaylists.asStateFlow()
    }

    val likedVideos: StateFlow<List<LikedVideoRecord>> = if (repository != null) {
        repository.observeLikedVideos(currentUserId)
            .safeFirestoreCatch("likedVideos", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        _localLikedVideos.asStateFlow()
    }

    val uploads: StateFlow<List<UploadedVideoRecord>> = if (repository != null) {
        repository.observeUploads(currentUserId)
            .safeFirestoreCatch("uploads", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        _localUploads.asStateFlow()
    }

    val comments: StateFlow<List<CommentRecord>> = if (repository != null) {
        repository.observeComments(currentUserId)
            .safeFirestoreCatch("comments", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        _localComments.asStateFlow()
    }

    private var positionPollerJob: Job? = null
    private var liveSyncJob: Job? = null
    private var suggestionsJob: Job? = null
    private var categoryFetchJob: Job? = null

    private fun <T> Flow<T>.safeFirestoreCatch(label: String, fallback: T): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("PlayTubeVM", "Error observing $label", root)
        _firestoreErrorBanner.value = root.localizedMessage ?: "Cloud sync error"
        emit(fallback)
    }

    init {
        VideoCatalog.allItems.forEach { cacheVideo(it) }
        VideoCatalog.channels.forEach { knownChannelsCache[it.id] = it }

        playerManager.connect()
        if (repository != null) {
            viewModelScope.launch {
                repository.ensureUserProfileExists(googleDisplayName, googleAvatarUrl)
            }
        }
        viewModelScope.launch {
            var lastLinkedHandle = ""
            settings.collect { s ->
                val bgAllowed = s.backgroundPlayMode != "OFF" && s.keepPlayingScreenOff
                playerManager.setBackgroundPlaybackAllowed(bgAllowed)
                if (s.linkedYouTubeHandle.isNotBlank() && s.linkedYouTubeHandle != lastLinkedHandle) {
                    lastLinkedHandle = s.linkedYouTubeHandle
                    refreshLinkedYouTubeChannel(s.linkedYouTubeHandle, silent = true)
                }
            }
        }
        startPositionPoller()
        startBackgroundLiveYouTubeSync()
    }

    private fun cacheVideo(video: VideoItem) {
        synchronized(knownVideosCache) {
            knownVideosCache[video.id] = video
            if (!video.youtubeVideoId.isNullOrBlank()) {
                knownVideosCache[video.youtubeVideoId] = video
            }
        }
        synchronized(knownChannelsCache) {
            if (!knownChannelsCache.containsKey(video.channelId)) {
                knownChannelsCache[video.channelId] = ChannelInfo(
                    id = video.channelId,
                    name = video.channelName,
                    handle = video.channelHandle,
                    avatarUrl = video.channelAvatarUrl,
                    subscriberText = video.subscriberCountText,
                    bannerColorHex = 0xFFC62828,
                    bio = "Live YouTube Creator"
                )
            }
        }
    }

    private fun cacheVideos(videos: List<VideoItem>) {
        videos.forEach { cacheVideo(it) }
    }

    fun findVideoById(id: String): VideoItem? {
        synchronized(knownVideosCache) {
            knownVideosCache[id]?.let { return it }
        }
        return allPlayableVideos().firstOrNull { it.id == id || it.youtubeVideoId == id }
            ?: VideoCatalog.findById(id)
    }

    /**
     * Background live server/YouTube auto-sync loop:
     * Fetches fresh YouTube trending videos, Shorts, notifications & linked channel updates
     * automatically on launch and continuously in the background every few minutes.
     */
    private fun startBackgroundLiveYouTubeSync() {
        liveSyncJob?.cancel()
        liveSyncJob = viewModelScope.launch {
            while (isActive) {
                refreshLiveFeeds(silent = _homeFeedVideos.value.isNotEmpty())
                val intervalMinutes = settings.value.autoLiveRefreshMinutes.coerceIn(1, 30)
                delay(intervalMinutes * 60_000L)
            }
        }
    }

    fun refreshLiveFeeds(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _isHomeFeedLoading.value = true
            try {
                val category = _selectedCategory.value
                val liveHome = youtubeApi.fetchCategoryFeed(category)
                if (liveHome.isNotEmpty()) {
                    cacheVideos(liveHome)
                    _homeFeedVideos.value = liveHome
                    _isLiveYouTubeConnected.value = true
                    val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                    _lastLiveSyncLabel.value = "Live YouTube • Updated $timeStr"

                    // Auto-refresh live notifications from fresh YouTube uploads
                    val freshNotifs = liveHome.take(6).mapIndexed { idx, v ->
                        NotificationItem(
                            id = "live_n_${v.id}",
                            channelName = v.channelName,
                            channelAvatarUrl = v.channelAvatarUrl,
                            title = "${v.channelName}: ${v.title}",
                            timeAgo = v.publishedAgo.ifBlank { "Live" },
                            thumbnailUrl = v.thumbnailUrl,
                            videoId = v.id,
                            unread = idx < 3
                        )
                    }
                    _notifications.value = freshNotifs
                } else if (_homeFeedVideos.value.isEmpty()) {
                    _homeFeedVideos.value = VideoCatalog.videos
                    _lastLiveSyncLabel.value = "Offline Catalog • Tap Refresh"
                }

                // Refresh live Shorts in parallel
                val liveShorts = youtubeApi.fetchShortsFeed()
                if (liveShorts.isNotEmpty()) {
                    cacheVideos(liveShorts)
                    _shortsVideos.value = liveShorts
                }

                // Refresh linked real YouTube channel if configured
                val linkedHandle = settings.value.linkedYouTubeHandle
                if (linkedHandle.isNotBlank()) {
                    refreshLinkedYouTubeChannel(linkedHandle, silent = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("PlayTubeVM", "Live YouTube sync warning: ${e.message}")
                if (_homeFeedVideos.value.isEmpty()) {
                    _homeFeedVideos.value = VideoCatalog.videos
                }
                _lastLiveSyncLabel.value = "Tap refresh for live YouTube"
            } finally {
                _isHomeFeedLoading.value = false
            }
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        categoryFetchJob?.cancel()
        categoryFetchJob = viewModelScope.launch {
            _isHomeFeedLoading.value = true
            try {
                val fetched = youtubeApi.fetchCategoryFeed(category)
                if (fetched.isNotEmpty()) {
                    cacheVideos(fetched)
                    _homeFeedVideos.value = fetched
                    _isLiveYouTubeConnected.value = true
                    val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                    _lastLiveSyncLabel.value = "Live YouTube • $category • $timeStr"
                } else {
                    _homeFeedVideos.value = if (category == "All") {
                        VideoCatalog.videos
                    } else {
                        VideoCatalog.videos.filter { it.category.equals(category, ignoreCase = true) }
                            .ifEmpty { VideoCatalog.videos }
                    }
                }
            } finally {
                _isHomeFeedLoading.value = false
            }
        }
    }

    // ---------------- Real-Time YouTube Search & Autocomplete ----------------

    fun onSearchInputChanged(input: String) {
        suggestionsJob?.cancel()
        if (input.trim().length < 2) {
            _searchSuggestions.value = emptyList()
            return
        }
        suggestionsJob = viewModelScope.launch {
            delay(180L)
            val suggestions = youtubeApi.fetchSearchSuggestions(input)
            _searchSuggestions.value = suggestions
        }
    }

    fun performLiveSearch(query: String, shortsOnly: Boolean = false) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        addSearchQuery(clean)
        _searchSuggestions.value = emptyList()
        viewModelScope.launch {
            _isSearching.value = true
            try {
                val results = youtubeApi.searchVideos(
                    query = clean,
                    categoryHint = "Search",
                    shortsOnly = shortsOnly,
                    maxResults = 24
                )
                if (results.isNotEmpty()) {
                    cacheVideos(results)
                    _searchResults.value = results
                    _isLiveYouTubeConnected.value = true
                } else {
                    // Fallback to local filter if offline
                    _searchResults.value = allPlayableVideos().filter { v ->
                        v.title.contains(clean, true) ||
                            v.channelName.contains(clean, true) ||
                            v.category.contains(clean, true)
                    }
                }
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
        _searchSuggestions.value = emptyList()
    }

    // ---------------- Real YouTube Channel Lookup & User Channel Linking ----------------

    fun loadChannelPage(channelId: String) {
        viewModelScope.launch {
            _isChannelLoading.value = true
            val cached = synchronized(knownChannelsCache) { knownChannelsCache[channelId] }
                ?: VideoCatalog.findChannelById(channelId)
            _activeChannelInfo.value = cached
            val localMatches = allPlayableVideos().filter { it.channelId == channelId }
            _activeChannelVideos.value = localMatches

            try {
                val queryName = cached?.name ?: channelId
                val (liveInfo, liveVideos) = youtubeApi.fetchChannelVideos(queryName, channelIdHint = channelId)
                if (liveVideos.isNotEmpty()) {
                    cacheVideos(liveVideos)
                    _activeChannelVideos.value = liveVideos
                    if (liveInfo != null) {
                        _activeChannelInfo.value = cached?.copy(
                            avatarUrl = cached.avatarUrl.ifBlank { liveInfo.avatarUrl }
                        ) ?: liveInfo
                    }
                }
            } finally {
                _isChannelLoading.value = false
            }
        }
    }

    fun linkRealYouTubeChannel(handleInput: String) {
        val clean = handleInput.trim().let {
            if (it.isBlank()) "" else if (it.startsWith("@")) it else "@$it"
        }
        if (clean.isBlank()) {
            showToast("Please enter your YouTube @handle (e.g. @YourChannel)")
            return
        }
        updateSettings { it.copy(linkedYouTubeHandle = clean) }
        refreshLinkedYouTubeChannel(clean, silent = false)
    }

    fun unlinkRealYouTubeChannel() {
        updateSettings { it.copy(linkedYouTubeHandle = "") }
        _linkedYouTubeChannel.value = null
        _linkedYouTubeVideos.value = emptyList()
        showToast("Real YouTube channel unlinked")
    }

    private fun refreshLinkedYouTubeChannel(handle: String, silent: Boolean) {
        viewModelScope.launch {
            val (info, videos) = youtubeApi.fetchChannelVideos(handle)
            if (videos.isNotEmpty()) {
                cacheVideos(videos)
                _linkedYouTubeChannel.value = info
                _linkedYouTubeVideos.value = videos
                if (!silent) {
                    showToast("Linked live YouTube channel $handle (${videos.size} videos loaded)")
                }
            } else if (!silent) {
                showToast("Saved $handle — open YouTube Studio to publish videos so they appear here")
            }
        }
    }

    private fun startPositionPoller() {
        positionPollerJob?.cancel()
        positionPollerJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                playerManager.pollPosition()
                val currentVid = _playerUi.value.video
                val pState = playerManager.playbackState.value
                if (currentVid != null && !currentVid.isYouTubeVideo && pState.isEnded && settings.value.autoplayNext) {
                    playNextRecommended()
                }
                if (currentVid != null && !currentVid.isYouTubeVideo && pState.isPlaying && tick % 16 == 0) {
                    val s = settings.value
                    if (!s.pauseWatchHistory && !s.incognitoMode) {
                        recordHistoryInternal(currentVid, pState.positionMs, pState.durationMs)
                    }
                }
                tick++
                delay(500L)
            }
        }
    }

    private suspend fun recordHistoryInternal(video: VideoItem, positionMs: Long, durationMs: Long) {
        val repo = repository
        if (repo != null) {
            repo.recordWatchHistory(video, positionMs, durationMs)
        } else {
            val entry = HistoryRecord(
                id = video.id,
                videoId = video.id,
                title = video.title,
                channelName = video.channelName,
                channelId = video.channelId,
                thumbnailUrl = video.thumbnailUrl,
                durationText = video.durationText,
                positionMs = positionMs,
                durationMs = durationMs
            )
            _localHistory.update { list -> listOf(entry) + list.filterNot { it.videoId == video.id } }
        }
    }

    // ---------------- Navigation (Guaranteed Back Stack) ----------------

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        _backStack.value = listOf(AppDestination.MainTabs)
        if (_playerUi.value.isExpanded) {
            _playerUi.update { it.copy(isExpanded = false, isFullscreen = false) }
        }
    }

    fun navigateTo(destination: AppDestination) {
        if (_playerUi.value.isExpanded) {
            _playerUi.update { it.copy(isExpanded = false, isFullscreen = false) }
        }
        if (destination is AppDestination.ChannelPage) {
            loadChannelPage(destination.channelId)
        }
        _backStack.update { stack ->
            if (stack.lastOrNull() == destination) stack else stack + destination
        }
    }

    fun navigateBack(): Boolean {
        val currentPlayer = _playerUi.value
        if (currentPlayer.isFullscreen) {
            _playerUi.update { it.copy(isFullscreen = false) }
            return true
        }
        if (currentPlayer.isExpanded) {
            _playerUi.update { it.copy(isExpanded = false) }
            return true
        }
        val stack = _backStack.value
        if (stack.size > 1) {
            _backStack.value = stack.dropLast(1)
            return true
        }
        if (_selectedTab.value != MainTab.HOME) {
            _selectedTab.value = MainTab.HOME
            return true
        }
        return false
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissErrorBanner() {
        _firestoreErrorBanner.value = null
    }

    // ---------------- Video Playback, 8x Speed, PiP, Offline ----------------

    fun allPlayableVideos(): List<VideoItem> {
        val profile = userProfile.value
        val chName = profile?.channelName?.ifBlank { profile.displayName } ?: googleDisplayName
        val chHandle = profile?.channelHandle?.ifBlank { "@you" } ?: "@you"
        val userUploads = uploads.value.map { up ->
            VideoItem(
                id = up.id.ifBlank { "upload_${up.title.hashCode()}" },
                title = up.title,
                description = up.description,
                channelId = "user_$currentUserId",
                channelName = chName,
                channelHandle = chHandle,
                channelAvatarUrl = googleAvatarUrl,
                subscriberCountText = "${profile?.subscriberCount ?: 1}",
                thumbnailUrl = up.thumbnailUrl.ifBlank { "https://images.unsplash.com/photo-1611162617474-5b21e879e113?w=960&q=80" },
                streamUrl = up.videoUri,
                durationText = if (up.shortVideo) "0:45" else "4:20",
                durationMs = 260_000L,
                viewsText = "${up.views} views",
                publishedAgo = "Uploaded by you",
                category = up.category,
                likesCount = 1L,
                isShort = up.shortVideo
            )
        }
        val liveFeed = _homeFeedVideos.value
        val base = if (liveFeed.isNotEmpty()) liveFeed else VideoCatalog.videos
        return (userUploads + base).distinctBy { it.id }
    }

    fun playVideo(video: VideoItem, startPositionMs: Long = 0L, forceAudioOnly: Boolean = false) {
        cacheVideo(video)
        val localUri = downloadRepo.getLocalFileUriIfCompleted(video.id)
        val defaultSpeed = settings.value.defaultPlaybackSpeed
        val defaultQualityLabel = when (settings.value.wifiQuality) {
            "HIGHER_4K" -> "2160p 4K"
            "DATA_SAVER" -> "480p SD"
            else -> "1080p HD"
        }

        val useOfficialYouTubePlayer = video.isYouTubeVideo && localUri == null

        _playerUi.value = ActivePlayerUi(
            video = video,
            isExpanded = true,
            isFullscreen = false,
            isInPip = false,
            selectedQuality = if (localUri != null) "Offline HD" else defaultQualityLabel,
            isAudioOnlyMode = forceAudioOnly && !useOfficialYouTubePlayer,
            isOfflinePlayback = localUri != null,
            youtubePlaybackSpeed = defaultSpeed.coerceIn(0.25f, 2.0f)
        )

        if (useOfficialYouTubePlayer) {
            // Stop ExoPlayer so audio never overlaps with official YouTube embed
            playerManager.stopAndClear()
            _liveVideoComments.value = emptyList()
            val ytId = video.youtubeVideoId.orEmpty()
            if (ytId.isNotBlank()) {
                viewModelScope.launch {
                    _liveVideoComments.value = youtubeApi.fetchLiveComments(ytId)
                }
            }
        } else {
            val uriToPlay = localUri ?: video.streamUrl
            playerManager.playMedia(
                uriString = uriToPlay,
                title = video.title,
                artist = video.channelName,
                artworkUrl = video.thumbnailUrl,
                speed = defaultSpeed,
                startPositionMs = startPositionMs
            )
        }

        val currentSettings = settings.value
        if (!currentSettings.pauseWatchHistory && !currentSettings.incognitoMode) {
            viewModelScope.launch {
                recordHistoryInternal(video, startPositionMs, video.durationMs)
            }
        }
    }

    fun playCustomUrl(url: String, title: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            showToast("Please enter a valid video or YouTube URL")
            return
        }
        // Auto-detect YouTube links (youtube.com/watch?v=... or youtu.be/...)
        val ytMatch = Regex("(?:youtube\\.com/(?:watch\\?v=|shorts/|embed/)|youtu\\.be/)([a-zA-Z0-9_-]{11})")
            .find(cleanUrl)
        val extractedYtId = ytMatch?.groupValues?.getOrNull(1)

        val customVideo = VideoItem(
            id = if (extractedYtId != null) "yt_$extractedYtId" else "custom_${cleanUrl.hashCode().toString().replace("-", "n")}",
            title = title.trim().ifBlank { if (extractedYtId != null) "Live YouTube Video" else "Custom Ad-Free Stream" },
            description = "Played directly in PlayTube.",
            channelId = "ch_custom",
            channelName = if (extractedYtId != null) "YouTube" else "Direct Stream",
            channelHandle = "@DirectStream",
            channelAvatarUrl = "",
            subscriberCountText = "Live",
            thumbnailUrl = if (extractedYtId != null) "https://i.ytimg.com/vi/$extractedYtId/hqdefault.jpg"
            else "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=960&q=80",
            streamUrl = cleanUrl,
            durationText = "HD",
            durationMs = 600_000L,
            viewsText = "Direct link",
            publishedAgo = "Now",
            category = "All",
            likesCount = 0L,
            youtubeVideoId = extractedYtId
        )
        navigateBack()
        playVideo(customVideo)
    }

    fun playNextRecommended() {
        val current = _playerUi.value.video ?: return
        val list = allPlayableVideos()
        val idx = list.indexOfFirst { it.id == current.id }
        val next = if (idx >= 0 && idx + 1 < list.size) list[idx + 1] else list.firstOrNull()
        if (next != null) playVideo(next)
    }

    fun playPreviousVideo() {
        val current = _playerUi.value.video ?: return
        val list = allPlayableVideos()
        val idx = list.indexOfFirst { it.id == current.id }
        val prev = if (idx > 0) list[idx - 1] else list.lastOrNull()
        if (prev != null) playVideo(prev)
    }

    fun expandPlayer() {
        _playerUi.update { it.copy(isExpanded = true) }
    }

    fun minimizePlayer() {
        _playerUi.update { it.copy(isExpanded = false, isFullscreen = false) }
    }

    fun closePlayer() {
        playerManager.stopAndClear()
        _playerUi.value = ActivePlayerUi()
    }

    fun toggleFullscreen() {
        _playerUi.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun setInPipMode(inPip: Boolean) {
        _playerUi.update { it.copy(isInPip = inPip) }
    }

    fun setPlaybackQuality(quality: String) {
        _playerUi.update { it.copy(selectedQuality = quality) }
        showToast("Quality set to $quality")
    }

    fun toggleAudioOnlyMode() {
        _playerUi.update { it.copy(isAudioOnlyMode = !it.isAudioOnlyMode) }
        val enabled = _playerUi.value.isAudioOnlyMode
        showToast(if (enabled) "Background Audio Mode active (screen-off ready)" else "Video playback restored")
    }

    fun setPlaybackSpeed(speed: Float) {
        val active = _playerUi.value.video
        if (active != null && active.isYouTubeVideo && !_playerUi.value.isOfflinePlayback) {
            val ytSpeed = speed.coerceIn(0.25f, 2.0f)
            _playerUi.update { it.copy(youtubePlaybackSpeed = ytSpeed) }
            showToast(
                if (speed > 2.0f) "YouTube embed max speed is 2x (up to 8x on offline/direct videos)"
                else "Playback speed: ${formatSpeed(ytSpeed)}"
            )
        } else {
            playerManager.setSpeed(speed)
            showToast("Playback speed: ${formatSpeed(speed)}")
        }
    }

    fun onHoldBoostStart() {
        if (!settings.value.holdFor2xEnabled) return
        val currentSpeed = playerManager.playbackState.value.playbackSpeed
        if (!_playerUi.value.is2xBoostHeld) {
            _playerUi.update { it.copy(is2xBoostHeld = true, speedBeforeHold = currentSpeed) }
            val boostSpeed = if (currentSpeed < 2.0f) 2.0f else (currentSpeed * 1.5f).coerceAtMost(8.0f)
            playerManager.setSpeed(boostSpeed)
        }
    }

    fun onHoldBoostEnd() {
        if (_playerUi.value.is2xBoostHeld) {
            val prev = _playerUi.value.speedBeforeHold
            _playerUi.update { it.copy(is2xBoostHeld = false) }
            playerManager.setSpeed(prev)
        }
    }

    // ---------------- Downloads (Up to 4K Real Offline Files) ----------------

    fun openDownloadDialog(video: VideoItem) {
        _downloadDialogVideo.value = video
    }

    fun dismissDownloadDialog() {
        _downloadDialogVideo.value = null
    }

    fun startDownload(video: VideoItem, quality: DownloadQuality) {
        _downloadDialogVideo.value = null
        showToast("Downloading ${quality.badge}: ${video.title.take(28)}...")
        viewModelScope.launch {
            val res = downloadRepo.downloadVideo(video, quality)
            if (res.isSuccess) {
                showToast("Saved offline (${quality.badge})")
            } else {
                showToast("Download failed: ${res.exceptionOrNull()?.localizedMessage ?: "Network error"}")
            }
        }
    }

    fun deleteDownload(videoId: String) {
        downloadRepo.deleteDownload(videoId)
        showToast("Removed from offline downloads")
    }

    fun clearAllDownloads() {
        downloadRepo.clearAllDownloads()
        showToast("All offline downloads cleared")
    }

    fun totalDownloadStorageBytes(): Long = downloadRepo.totalStorageBytes()

    // ---------------- Subscriptions, Likes, Playlists, History, Channel, Uploads ----------------

    fun isSubscribed(channelId: String): Boolean =
        subscriptions.value.any { it.channelId == channelId }

    fun toggleSubscribe(channel: ChannelInfo) {
        val currentlySub = isSubscribed(channel.id)
        val repo = repository
        if (repo == null) {
            _localSubscriptions.update { list ->
                if (currentlySub) {
                    list.filterNot { it.channelId == channel.id }
                } else {
                    listOf(
                        SubscriptionRecord(
                            id = channel.id,
                            channelId = channel.id,
                            channelName = channel.name,
                            handle = channel.handle,
                            avatarUrl = channel.avatarUrl,
                            subscriberText = channel.subscriberText,
                            notificationLevel = "PERSONALIZED"
                        )
                    ) + list
                }
            }
            showToast(if (!currentlySub) "Subscribed to ${channel.name}" else "Unsubscribed from ${channel.name}")
            return
        }
        viewModelScope.launch {
            val res = repo.toggleSubscription(channel, currentlySub)
            if (res.isSuccess) {
                showToast(if (!currentlySub) "Subscribed to ${channel.name}" else "Unsubscribed from ${channel.name}")
            } else {
                showToast("Could not update subscription")
            }
        }
    }

    fun cycleSubscriptionBell(sub: SubscriptionRecord) {
        val next = when (sub.notificationLevel) {
            "ALL" -> "PERSONALIZED"
            "PERSONALIZED" -> "NONE"
            else -> "ALL"
        }
        val repo = repository
        if (repo == null) {
            _localSubscriptions.update { list ->
                list.map { if (it.channelId == sub.channelId) it.copy(notificationLevel = next) else it }
            }
            showToast("Notifications for ${sub.channelName}: $next")
            return
        }
        viewModelScope.launch {
            repo.updateSubscriptionBell(sub.channelId, next)
            showToast("Notifications for ${sub.channelName}: $next")
        }
    }

    fun isLiked(videoId: String): Boolean = likedVideos.value.any { it.videoId == videoId }

    fun toggleLike(video: VideoItem) {
        cacheVideo(video)
        val liked = isLiked(video.id)
        val repo = repository
        if (repo == null) {
            _localLikedVideos.update { list ->
                if (liked) {
                    list.filterNot { it.videoId == video.id }
                } else {
                    listOf(
                        LikedVideoRecord(
                            id = video.id,
                            videoId = video.id,
                            title = video.title,
                            channelName = video.channelName,
                            thumbnailUrl = video.thumbnailUrl
                        )
                    ) + list
                }
            }
            showToast(if (!liked) "Added to Liked Videos" else "Removed from Liked Videos")
            return
        }
        viewModelScope.launch {
            val res = repo.toggleLikeVideo(video, liked)
            if (res.isSuccess) {
                showToast(if (!liked) "Added to Liked Videos" else "Removed from Liked Videos")
            }
        }
    }

    fun openPlaylistSheet(video: VideoItem) {
        cacheVideo(video)
        _playlistSheetVideo.value = video
    }

    fun dismissPlaylistSheet() {
        _playlistSheetVideo.value = null
    }

    fun saveToWatchLater(video: VideoItem) {
        cacheVideo(video)
        val repo = repository
        if (repo == null) {
            _localPlaylists.update { list ->
                val existing = list.firstOrNull { it.id == "watch_later" }
                if (existing != null) {
                    val updatedIds = (existing.videoIds + video.id).distinct()
                    list.map {
                        if (it.id == "watch_later") it.copy(videoIds = updatedIds, thumbnailUrl = video.thumbnailUrl) else it
                    }
                } else {
                    listOf(
                        PlaylistRecord(
                            id = "watch_later",
                            name = "Watch Later",
                            description = "Saved videos to watch later",
                            visibility = "PRIVATE",
                            videoIds = listOf(video.id),
                            thumbnailUrl = video.thumbnailUrl
                        )
                    ) + list
                }
            }
            showToast("Saved to Watch Later")
            return
        }
        viewModelScope.launch {
            val res = repo.saveToWatchLater(video)
            if (res.isSuccess) showToast("Saved to Watch Later")
        }
    }

    fun createPlaylist(name: String, description: String, visibility: String, initialVideo: VideoItem? = null) {
        if (initialVideo != null) cacheVideo(initialVideo)
        val repo = repository
        if (repo == null) {
            val newId = "pl_${System.currentTimeMillis()}"
            _localPlaylists.update { list ->
                listOf(
                    PlaylistRecord(
                        id = newId,
                        name = name.trim().ifBlank { "My Playlist" },
                        description = description,
                        visibility = visibility,
                        videoIds = if (initialVideo != null) listOf(initialVideo.id) else emptyList(),
                        thumbnailUrl = initialVideo?.thumbnailUrl.orEmpty()
                    )
                ) + list
            }
            showToast("Playlist \"$name\" created")
            _playlistSheetVideo.value = null
            return
        }
        viewModelScope.launch {
            val res = repo.createPlaylist(name, description, visibility, initialVideo)
            if (res.isSuccess) {
                showToast("Playlist \"$name\" created")
                _playlistSheetVideo.value = null
            } else {
                showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to create playlist")
            }
        }
    }

    fun toggleVideoInPlaylist(playlist: PlaylistRecord, video: VideoItem) {
        cacheVideo(video)
        val repo = repository
        if (repo == null) {
            val exists = playlist.videoIds.contains(video.id)
            _localPlaylists.update { list ->
                list.map { pl ->
                    if (pl.id == playlist.id) {
                        val nextIds = if (exists) pl.videoIds.filterNot { it == video.id } else (pl.videoIds + video.id).distinct()
                        pl.copy(
                            videoIds = nextIds,
                            thumbnailUrl = if (!exists) video.thumbnailUrl else pl.thumbnailUrl
                        )
                    } else pl
                }
            }
            showToast(if (exists) "Removed from ${playlist.name}" else "Saved to ${playlist.name}")
            return
        }
        viewModelScope.launch {
            if (playlist.videoIds.contains(video.id)) {
                repo.removeVideoFromPlaylist(playlist, video.id)
                showToast("Removed from ${playlist.name}")
            } else {
                repo.addVideoToPlaylist(playlist, video)
                showToast("Saved to ${playlist.name}")
            }
        }
    }

    fun renamePlaylist(playlistId: String, newName: String, visibility: String) {
        val repo = repository
        if (repo == null) {
            _localPlaylists.update { list ->
                list.map { if (it.id == playlistId) it.copy(name = newName.trim().ifBlank { it.name }, visibility = visibility) else it }
            }
            showToast("Playlist updated")
            return
        }
        viewModelScope.launch {
            val res = repo.renamePlaylist(playlistId, newName, visibility)
            if (res.isSuccess) showToast("Playlist updated")
        }
    }

    fun deletePlaylist(playlistId: String) {
        val repo = repository
        if (repo == null) {
            _localPlaylists.update { list -> list.filterNot { it.id == playlistId } }
            showToast("Playlist deleted")
            navigateBack()
            return
        }
        viewModelScope.launch {
            val res = repo.deletePlaylist(playlistId)
            if (res.isSuccess) {
                showToast("Playlist deleted")
                navigateBack()
            }
        }
    }

    fun removeHistoryItem(videoId: String) {
        val repo = repository
        if (repo == null) {
            _localHistory.update { list -> list.filterNot { it.videoId == videoId } }
            showToast("Removed from watch history")
            return
        }
        viewModelScope.launch {
            repo.removeHistoryItem(videoId)
            showToast("Removed from watch history")
        }
    }

    fun clearWatchHistory() {
        val repo = repository
        if (repo == null) {
            _localHistory.value = emptyList()
            showToast("Watch history cleared")
            return
        }
        viewModelScope.launch {
            val res = repo.clearAllHistory()
            if (res.isSuccess) showToast("Watch history cleared")
        }
    }

    fun createOrUpdateChannel(name: String, handle: String, description: String) {
        val cleanName = name.trim().ifBlank { "My Channel" }
        val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
        val repo = repository
        if (repo == null) {
            _localProfile.update { current ->
                (current ?: UserProfile(id = currentUserId, userId = currentUserId)).copy(
                    displayName = cleanName,
                    channelName = cleanName,
                    channelHandle = cleanHandle,
                    channelDescription = description.trim(),
                    channelCreated = true
                )
            }
            showToast("Channel \"$cleanName\" saved!")
            navigateBack()
            return
        }
        viewModelScope.launch {
            val res = repo.createOrUpdateChannel(cleanName, cleanHandle, description)
            if (res.isSuccess) {
                showToast("Channel \"$cleanName\" saved!")
                navigateBack()
            } else {
                showToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to save channel")
            }
        }
    }

    fun publishVideoUpload(
        title: String,
        description: String,
        category: String,
        videoUri: String,
        thumbnailUrl: String,
        shortVideo: Boolean,
        visibility: String
    ) {
        val repo = repository
        if (repo == null) {
            val id = "up_${System.currentTimeMillis()}"
            _localUploads.update { list ->
                listOf(
                    UploadedVideoRecord(
                        id = id,
                        title = title.trim().ifBlank { "Untitled Video" },
                        description = description.trim(),
                        category = category,
                        videoUri = videoUri,
                        thumbnailUrl = thumbnailUrl,
                        shortVideo = shortVideo,
                        visibility = visibility,
                        views = 1L
                    )
                ) + list
            }
            showToast(if (shortVideo) "Short published to your channel!" else "Video uploaded to your channel!")
            navigateBack()
            return
        }
        viewModelScope.launch {
            val res = repo.publishUpload(
                title = title,
                description = description,
                category = category,
                videoUri = videoUri,
                thumbnailUrl = thumbnailUrl,
                shortVideo = shortVideo,
                visibility = visibility
            )
            if (res.isSuccess) {
                showToast(if (shortVideo) "Short published to your channel!" else "Video uploaded to your channel!")
                navigateBack()
            } else {
                showToast(res.exceptionOrNull()?.localizedMessage ?: "Upload failed")
            }
        }
    }

    fun deleteUpload(uploadId: String) {
        val repo = repository
        if (repo == null) {
            _localUploads.update { list -> list.filterNot { it.id == uploadId } }
            showToast("Video deleted from your channel")
            return
        }
        viewModelScope.launch {
            val res = repo.deleteUpload(uploadId)
            if (res.isSuccess) showToast("Video deleted from your channel")
        }
    }

    fun postComment(videoId: String, text: String) {
        if (text.isBlank()) return
        val author = userProfile.value?.channelName?.ifBlank { userProfile.value?.displayName } ?: googleDisplayName
        val repo = repository
        if (repo == null) {
            _localComments.update { list ->
                listOf(
                    CommentRecord(
                        id = "cmt_${System.currentTimeMillis()}",
                        videoId = videoId,
                        authorName = author,
                        authorAvatar = googleAvatarUrl,
                        text = text.trim(),
                        likes = 1L
                    )
                ) + list
            }
            showToast("Comment posted")
            return
        }
        viewModelScope.launch {
            val res = repo.addComment(videoId, author, googleAvatarUrl, text)
            if (res.isSuccess) showToast("Comment posted")
        }
    }

    // ---------------- Settings & Search ----------------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
        }
    }

    fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank() || settings.value.pauseSearchHistory || settings.value.incognitoMode) return
        updateSettings { s ->
            s.copy(recentSearches = (listOf(clean) + s.recentSearches).distinct().take(15))
        }
    }

    fun removeSearchQuery(query: String) {
        updateSettings { s ->
            s.copy(recentSearches = s.recentSearches.filterNot { it == query })
        }
    }

    fun clearSearchHistory() {
        updateSettings { s -> s.copy(recentSearches = emptyList()) }
        showToast("Search history cleared")
    }

    fun markAllNotificationsRead() {
        _notifications.update { list -> list.map { it.copy(unread = false) } }
    }

    fun toggleCreateSheet(show: Boolean) {
        _showCreateSheet.value = show
    }

    override fun onCleared() {
        super.onCleared()
        positionPollerJob?.cancel()
        liveSyncJob?.cancel()
        suggestionsJob?.cancel()
        categoryFetchJob?.cancel()
    }
}

fun formatSpeed(speed: Float): String {
    return if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"
}

fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return if (hrs > 0) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824L -> String.format("%.2f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
