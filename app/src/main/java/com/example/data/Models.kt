package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- Firestore Cloud Models (1:1 parity with firestore.rules) ----------------

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val channelName: String = "",
    val channelHandle: String = "",
    val channelDescription: String = "",
    val avatarUrl: String = "",
    val channelCreated: Boolean = false,
    val subscriberCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelName: String = "",
    val handle: String = "",
    val avatarUrl: String = "",
    val subscriberText: String = "",
    val notificationLevel: String = "PERSONALIZED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoryRecord(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val channelName: String = "",
    val channelId: String = "",
    val thumbnailUrl: String = "",
    val durationText: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlaylistRecord(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val visibility: String = "PRIVATE",
    val videoIds: List<String> = emptyList(),
    val thumbnailUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedVideoRecord(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val channelName: String = "",
    val thumbnailUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UploadedVideoRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Entertainment",
    val videoUri: String = "",
    val thumbnailUrl: String = "",
    val shortVideo: Boolean = false,
    val visibility: String = "PUBLIC",
    val views: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommentRecord(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorName: String = "",
    val authorAvatar: String = "",
    val text: String = "",
    val likes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------- Local App & Streaming Catalog Models ----------------

data class VideoItem(
    val id: String,
    val title: String,
    val description: String,
    val channelId: String,
    val channelName: String,
    val channelHandle: String,
    val channelAvatarUrl: String,
    val subscriberCountText: String,
    val thumbnailUrl: String,
    val streamUrl: String,
    val durationText: String,
    val durationMs: Long,
    val viewsText: String,
    val publishedAgo: String,
    val category: String,
    val likesCount: Long,
    val isMusic: Boolean = false,
    val isLive: Boolean = false,
    val isShort: Boolean = false,
    val isHyped: Boolean = false,
    val is4KAvailable: Boolean = true,
    val captionBadge: String? = null,
    val sampleCaptions: List<String> = emptyList(),
    val sampleComments: List<SampleComment> = emptyList(),
    val youtubeVideoId: String? = null
) {
    val isYouTubeVideo: Boolean get() = !youtubeVideoId.isNullOrBlank()
}

data class SampleComment(
    val id: String,
    val authorName: String,
    val timeAgo: String,
    val text: String,
    val likes: Long
)

data class ChannelInfo(
    val id: String,
    val name: String,
    val handle: String,
    val avatarUrl: String,
    val subscriberText: String,
    val bannerColorHex: Long,
    val bio: String
)

enum class DownloadQuality(val label: String, val badge: String, val estimatedSizeMultiplier: Float) {
    UHD_4K("2160p (4K Ultra HD)", "4K", 3.5f),
    QHD_2K("1440p (2K QHD)", "2K", 2.2f),
    FHD_1080("1080p (Full HD)", "1080p", 1.4f),
    HD_720("720p (HD)", "720p", 1.0f),
    SD_480("480p (SD)", "480p", 0.65f),
    LOW_360("360p (Data Saver)", "360p", 0.4f),
    AUDIO_ONLY("Audio Only (320kbps)", "MP3", 0.2f)
}

enum class DownloadStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class DownloadedVideo(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelId: String,
    val thumbnailUrl: String,
    val durationText: String,
    val qualityLabel: String,
    val qualityBadge: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val progress: Float,
    val status: DownloadStatus,
    val downloadedAtMillis: Long
)

data class NotificationItem(
    val id: String,
    val channelName: String,
    val channelAvatarUrl: String,
    val title: String,
    val timeAgo: String,
    val thumbnailUrl: String,
    val videoId: String,
    val unread: Boolean = true
)

data class AppSettings(
    // Appearance
    val themeMode: String = "LIGHT", // LIGHT, DARK, SYSTEM
    val amoledBlack: Boolean = false,
    // General
    val remindTakeBreak: Boolean = false,
    val breakIntervalMinutes: Int = 60,
    val remindBedtime: Boolean = false,
    val doubleTapSeekSeconds: Int = 10,
    val zoomToFill: Boolean = false,
    val playbackInFeeds: String = "WIFI_ONLY", // ALWAYS, WIFI_ONLY, OFF
    val restrictedMode: Boolean = false,
    val appLanguage: String = "English (India)",
    val location: String = "India",
    // Premium & Ad-Free (All Unlocked)
    val adFreeEnabled: Boolean = true,
    val sponsorSkipEnabled: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val turboSpeed8xEnabled: Boolean = true,
    val holdFor2xEnabled: Boolean = true,
    val ambientModeEnabled: Boolean = true,
    // Background & PiP
    val backgroundPlayMode: String = "ALWAYS_ON", // ALWAYS_ON, HEADPHONES_ONLY, OFF
    val keepPlayingScreenOff: Boolean = true,
    val pipAutoEnter: Boolean = true,
    // Downloads
    val defaultDownloadQuality: String = DownloadQuality.UHD_4K.name,
    val downloadWifiOnly: Boolean = false,
    val smartDownloads: Boolean = false,
    // Video Quality
    val mobileQuality: String = "AUTO", // AUTO, HIGHER_4K, DATA_SAVER
    val wifiQuality: String = "HIGHER_4K",
    val preferHdrAv1: Boolean = true,
    // Data Saving
    val dataSavingMaster: Boolean = false,
    val reduceVideoQuality: Boolean = false,
    val reduceDownloadQuality: Boolean = false,
    val uploadWifiOnly: Boolean = true,
    val mobileDataReminder: Boolean = false,
    // Autoplay
    val autoplayNext: Boolean = true,
    val shortsAutoLoop: Boolean = true,
    // History & Privacy
    val pauseWatchHistory: Boolean = false,
    val pauseSearchHistory: Boolean = false,
    val keepSubscriptionsPrivate: Boolean = true,
    val keepPlaylistsPrivate: Boolean = true,
    val incognitoMode: Boolean = false,
    // Captions
    val captionsEnabled: Boolean = false,
    val captionLanguage: String = "Hindi / English (Auto)",
    val captionSize: String = "NORMAL", // SMALL, NORMAL, LARGE, EXTRA_LARGE
    val captionStyle: String = "WHITE_ON_BLACK", // WHITE_ON_BLACK, YELLOW_ON_BLACK, BLACK_ON_WHITE
    // Notifications
    val notifySubscriptions: Boolean = true,
    val notifyRecommended: Boolean = true,
    val notifyChannelActivity: Boolean = true,
    val notifyCommentReplies: Boolean = true,
    val notifyMentions: Boolean = true,
    val notifyScheduledDigest: Boolean = false,
    val disableNotificationSounds: Boolean = false,
    // Accessibility
    val accessibilityPlayerEnabled: Boolean = false,
    val hideControlsTimeoutSec: Int = 5,
    // Live Chat
    val holdInappropriateChat: Boolean = true,
    val showLiveChatReplay: Boolean = true,
    // Search History & Live YouTube Sync
    val recentSearches: List<String> = emptyList(),
    val linkedYouTubeHandle: String = "",
    val autoLiveRefreshMinutes: Int = 5
)
