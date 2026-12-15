package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playTubeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "playtube_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val REMIND_BREAK = booleanPreferencesKey("remind_break")
        val BREAK_INTERVAL = intPreferencesKey("break_interval")
        val REMIND_BEDTIME = booleanPreferencesKey("remind_bedtime")
        val DOUBLE_TAP_SEEK = intPreferencesKey("double_tap_seek")
        val ZOOM_TO_FILL = booleanPreferencesKey("zoom_to_fill")
        val PLAYBACK_IN_FEEDS = stringPreferencesKey("playback_in_feeds")
        val RESTRICTED_MODE = booleanPreferencesKey("restricted_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LOCATION = stringPreferencesKey("location")
        val AD_FREE = booleanPreferencesKey("ad_free")
        val SPONSOR_SKIP = booleanPreferencesKey("sponsor_skip")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val TURBO_8X = booleanPreferencesKey("turbo_8x")
        val HOLD_2X = booleanPreferencesKey("hold_2x")
        val AMBIENT_MODE = booleanPreferencesKey("ambient_mode")
        val BG_PLAY_MODE = stringPreferencesKey("bg_play_mode")
        val SCREEN_OFF_AUDIO = booleanPreferencesKey("screen_off_audio")
        val PIP_AUTO = booleanPreferencesKey("pip_auto")
        val DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val SMART_DOWNLOADS = booleanPreferencesKey("smart_downloads")
        val MOBILE_QUALITY = stringPreferencesKey("mobile_quality")
        val WIFI_QUALITY = stringPreferencesKey("wifi_quality")
        val PREFER_HDR_AV1 = booleanPreferencesKey("prefer_hdr_av1")
        val DATA_SAVING_MASTER = booleanPreferencesKey("data_saving_master")
        val REDUCE_VIDEO_Q = booleanPreferencesKey("reduce_video_q")
        val REDUCE_DOWNLOAD_Q = booleanPreferencesKey("reduce_download_q")
        val UPLOAD_WIFI_ONLY = booleanPreferencesKey("upload_wifi_only")
        val MOBILE_DATA_REMINDER = booleanPreferencesKey("mobile_data_reminder")
        val AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
        val SHORTS_LOOP = booleanPreferencesKey("shorts_loop")
        val PAUSE_WATCH_HISTORY = booleanPreferencesKey("pause_watch_history")
        val PAUSE_SEARCH_HISTORY = booleanPreferencesKey("pause_search_history")
        val PRIVATE_SUBS = booleanPreferencesKey("private_subs")
        val PRIVATE_PLAYLISTS = booleanPreferencesKey("private_playlists")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val CAPTIONS_ENABLED = booleanPreferencesKey("captions_enabled")
        val CAPTION_LANG = stringPreferencesKey("caption_lang")
        val CAPTION_SIZE = stringPreferencesKey("caption_size")
        val CAPTION_STYLE = stringPreferencesKey("caption_style")
        val NOTIFY_SUBS = booleanPreferencesKey("notify_subs")
        val NOTIFY_REC = booleanPreferencesKey("notify_rec")
        val NOTIFY_ACTIVITY = booleanPreferencesKey("notify_activity")
        val NOTIFY_REPLIES = booleanPreferencesKey("notify_replies")
        val NOTIFY_MENTIONS = booleanPreferencesKey("notify_mentions")
        val NOTIFY_DIGEST = booleanPreferencesKey("notify_digest")
        val DISABLE_NOTIF_SOUNDS = booleanPreferencesKey("disable_notif_sounds")
        val ACCESSIBILITY_PLAYER = booleanPreferencesKey("accessibility_player")
        val HIDE_CONTROLS_SEC = intPreferencesKey("hide_controls_sec")
        val HOLD_CHAT = booleanPreferencesKey("hold_chat")
        val SHOW_CHAT_REPLAY = booleanPreferencesKey("show_chat_replay")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val LINKED_YT_HANDLE = stringPreferencesKey("linked_yt_handle")
        val AUTO_LIVE_REFRESH_MIN = intPreferencesKey("auto_live_refresh_min")
    }

    val settingsFlow: Flow<AppSettings> = context.playTubeSettingsDataStore.data.map { p ->
        val searchesRaw = p[Keys.RECENT_SEARCHES].orEmpty()
        val searches = if (searchesRaw.isBlank()) {
            listOf("Suta Rajau Bhojpuri", "4K Nature", "Lo-Fi Beats", "Android Compose", "Cricket Highlights")
        } else {
            searchesRaw.split("||").filter { it.isNotBlank() }
        }
        AppSettings(
            themeMode = p[Keys.THEME_MODE] ?: "LIGHT",
            amoledBlack = p[Keys.AMOLED_BLACK] ?: false,
            remindTakeBreak = p[Keys.REMIND_BREAK] ?: false,
            breakIntervalMinutes = p[Keys.BREAK_INTERVAL] ?: 60,
            remindBedtime = p[Keys.REMIND_BEDTIME] ?: false,
            doubleTapSeekSeconds = p[Keys.DOUBLE_TAP_SEEK] ?: 10,
            zoomToFill = p[Keys.ZOOM_TO_FILL] ?: false,
            playbackInFeeds = p[Keys.PLAYBACK_IN_FEEDS] ?: "WIFI_ONLY",
            restrictedMode = p[Keys.RESTRICTED_MODE] ?: false,
            appLanguage = p[Keys.APP_LANGUAGE] ?: "English (India)",
            location = p[Keys.LOCATION] ?: "India",
            adFreeEnabled = p[Keys.AD_FREE] ?: true,
            sponsorSkipEnabled = p[Keys.SPONSOR_SKIP] ?: true,
            defaultPlaybackSpeed = p[Keys.DEFAULT_SPEED] ?: 1.0f,
            turboSpeed8xEnabled = p[Keys.TURBO_8X] ?: true,
            holdFor2xEnabled = p[Keys.HOLD_2X] ?: true,
            ambientModeEnabled = p[Keys.AMBIENT_MODE] ?: true,
            backgroundPlayMode = p[Keys.BG_PLAY_MODE] ?: "ALWAYS_ON",
            keepPlayingScreenOff = p[Keys.SCREEN_OFF_AUDIO] ?: true,
            pipAutoEnter = p[Keys.PIP_AUTO] ?: true,
            defaultDownloadQuality = p[Keys.DOWNLOAD_QUALITY] ?: DownloadQuality.UHD_4K.name,
            downloadWifiOnly = p[Keys.DOWNLOAD_WIFI_ONLY] ?: false,
            smartDownloads = p[Keys.SMART_DOWNLOADS] ?: false,
            mobileQuality = p[Keys.MOBILE_QUALITY] ?: "AUTO",
            wifiQuality = p[Keys.WIFI_QUALITY] ?: "HIGHER_4K",
            preferHdrAv1 = p[Keys.PREFER_HDR_AV1] ?: true,
            dataSavingMaster = p[Keys.DATA_SAVING_MASTER] ?: false,
            reduceVideoQuality = p[Keys.REDUCE_VIDEO_Q] ?: false,
            reduceDownloadQuality = p[Keys.REDUCE_DOWNLOAD_Q] ?: false,
            uploadWifiOnly = p[Keys.UPLOAD_WIFI_ONLY] ?: true,
            mobileDataReminder = p[Keys.MOBILE_DATA_REMINDER] ?: false,
            autoplayNext = p[Keys.AUTOPLAY_NEXT] ?: true,
            shortsAutoLoop = p[Keys.SHORTS_LOOP] ?: true,
            pauseWatchHistory = p[Keys.PAUSE_WATCH_HISTORY] ?: false,
            pauseSearchHistory = p[Keys.PAUSE_SEARCH_HISTORY] ?: false,
            keepSubscriptionsPrivate = p[Keys.PRIVATE_SUBS] ?: true,
            keepPlaylistsPrivate = p[Keys.PRIVATE_PLAYLISTS] ?: true,
            incognitoMode = p[Keys.INCOGNITO_MODE] ?: false,
            captionsEnabled = p[Keys.CAPTIONS_ENABLED] ?: false,
            captionLanguage = p[Keys.CAPTION_LANG] ?: "Hindi / English (Auto)",
            captionSize = p[Keys.CAPTION_SIZE] ?: "NORMAL",
            captionStyle = p[Keys.CAPTION_STYLE] ?: "WHITE_ON_BLACK",
            notifySubscriptions = p[Keys.NOTIFY_SUBS] ?: true,
            notifyRecommended = p[Keys.NOTIFY_REC] ?: true,
            notifyChannelActivity = p[Keys.NOTIFY_ACTIVITY] ?: true,
            notifyCommentReplies = p[Keys.NOTIFY_REPLIES] ?: true,
            notifyMentions = p[Keys.NOTIFY_MENTIONS] ?: true,
            notifyScheduledDigest = p[Keys.NOTIFY_DIGEST] ?: false,
            disableNotificationSounds = p[Keys.DISABLE_NOTIF_SOUNDS] ?: false,
            accessibilityPlayerEnabled = p[Keys.ACCESSIBILITY_PLAYER] ?: false,
            hideControlsTimeoutSec = p[Keys.HIDE_CONTROLS_SEC] ?: 5,
            holdInappropriateChat = p[Keys.HOLD_CHAT] ?: true,
            showLiveChatReplay = p[Keys.SHOW_CHAT_REPLAY] ?: true,
            recentSearches = searches,
            linkedYouTubeHandle = p[Keys.LINKED_YT_HANDLE] ?: "",
            autoLiveRefreshMinutes = p[Keys.AUTO_LIVE_REFRESH_MIN] ?: 5
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.playTubeSettingsDataStore.edit { p ->
            val current = AppSettings(
                themeMode = p[Keys.THEME_MODE] ?: "LIGHT",
                amoledBlack = p[Keys.AMOLED_BLACK] ?: false,
                remindTakeBreak = p[Keys.REMIND_BREAK] ?: false,
                breakIntervalMinutes = p[Keys.BREAK_INTERVAL] ?: 60,
                remindBedtime = p[Keys.REMIND_BEDTIME] ?: false,
                doubleTapSeekSeconds = p[Keys.DOUBLE_TAP_SEEK] ?: 10,
                zoomToFill = p[Keys.ZOOM_TO_FILL] ?: false,
                playbackInFeeds = p[Keys.PLAYBACK_IN_FEEDS] ?: "WIFI_ONLY",
                restrictedMode = p[Keys.RESTRICTED_MODE] ?: false,
                appLanguage = p[Keys.APP_LANGUAGE] ?: "English (India)",
                location = p[Keys.LOCATION] ?: "India",
                adFreeEnabled = p[Keys.AD_FREE] ?: true,
                sponsorSkipEnabled = p[Keys.SPONSOR_SKIP] ?: true,
                defaultPlaybackSpeed = p[Keys.DEFAULT_SPEED] ?: 1.0f,
                turboSpeed8xEnabled = p[Keys.TURBO_8X] ?: true,
                holdFor2xEnabled = p[Keys.HOLD_2X] ?: true,
                ambientModeEnabled = p[Keys.AMBIENT_MODE] ?: true,
                backgroundPlayMode = p[Keys.BG_PLAY_MODE] ?: "ALWAYS_ON",
                keepPlayingScreenOff = p[Keys.SCREEN_OFF_AUDIO] ?: true,
                pipAutoEnter = p[Keys.PIP_AUTO] ?: true,
                defaultDownloadQuality = p[Keys.DOWNLOAD_QUALITY] ?: DownloadQuality.UHD_4K.name,
                downloadWifiOnly = p[Keys.DOWNLOAD_WIFI_ONLY] ?: false,
                smartDownloads = p[Keys.SMART_DOWNLOADS] ?: false,
                mobileQuality = p[Keys.MOBILE_QUALITY] ?: "AUTO",
                wifiQuality = p[Keys.WIFI_QUALITY] ?: "HIGHER_4K",
                preferHdrAv1 = p[Keys.PREFER_HDR_AV1] ?: true,
                dataSavingMaster = p[Keys.DATA_SAVING_MASTER] ?: false,
                reduceVideoQuality = p[Keys.REDUCE_VIDEO_Q] ?: false,
                reduceDownloadQuality = p[Keys.REDUCE_DOWNLOAD_Q] ?: false,
                uploadWifiOnly = p[Keys.UPLOAD_WIFI_ONLY] ?: true,
                mobileDataReminder = p[Keys.MOBILE_DATA_REMINDER] ?: false,
                autoplayNext = p[Keys.AUTOPLAY_NEXT] ?: true,
                shortsAutoLoop = p[Keys.SHORTS_LOOP] ?: true,
                pauseWatchHistory = p[Keys.PAUSE_WATCH_HISTORY] ?: false,
                pauseSearchHistory = p[Keys.PAUSE_SEARCH_HISTORY] ?: false,
                keepSubscriptionsPrivate = p[Keys.PRIVATE_SUBS] ?: true,
                keepPlaylistsPrivate = p[Keys.PRIVATE_PLAYLISTS] ?: true,
                incognitoMode = p[Keys.INCOGNITO_MODE] ?: false,
                captionsEnabled = p[Keys.CAPTIONS_ENABLED] ?: false,
                captionLanguage = p[Keys.CAPTION_LANG] ?: "Hindi / English (Auto)",
                captionSize = p[Keys.CAPTION_SIZE] ?: "NORMAL",
                captionStyle = p[Keys.CAPTION_STYLE] ?: "WHITE_ON_BLACK",
                notifySubscriptions = p[Keys.NOTIFY_SUBS] ?: true,
                notifyRecommended = p[Keys.NOTIFY_REC] ?: true,
                notifyChannelActivity = p[Keys.NOTIFY_ACTIVITY] ?: true,
                notifyCommentReplies = p[Keys.NOTIFY_REPLIES] ?: true,
                notifyMentions = p[Keys.NOTIFY_MENTIONS] ?: true,
                notifyScheduledDigest = p[Keys.NOTIFY_DIGEST] ?: false,
                disableNotificationSounds = p[Keys.DISABLE_NOTIF_SOUNDS] ?: false,
                accessibilityPlayerEnabled = p[Keys.ACCESSIBILITY_PLAYER] ?: false,
                hideControlsTimeoutSec = p[Keys.HIDE_CONTROLS_SEC] ?: 5,
                holdInappropriateChat = p[Keys.HOLD_CHAT] ?: true,
                showLiveChatReplay = p[Keys.SHOW_CHAT_REPLAY] ?: true,
                recentSearches = (p[Keys.RECENT_SEARCHES].orEmpty()).split("||").filter { it.isNotBlank() },
                linkedYouTubeHandle = p[Keys.LINKED_YT_HANDLE] ?: "",
                autoLiveRefreshMinutes = p[Keys.AUTO_LIVE_REFRESH_MIN] ?: 5
            )
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode
            p[Keys.AMOLED_BLACK] = next.amoledBlack
            p[Keys.REMIND_BREAK] = next.remindTakeBreak
            p[Keys.BREAK_INTERVAL] = next.breakIntervalMinutes
            p[Keys.REMIND_BEDTIME] = next.remindBedtime
            p[Keys.DOUBLE_TAP_SEEK] = next.doubleTapSeekSeconds
            p[Keys.ZOOM_TO_FILL] = next.zoomToFill
            p[Keys.PLAYBACK_IN_FEEDS] = next.playbackInFeeds
            p[Keys.RESTRICTED_MODE] = next.restrictedMode
            p[Keys.APP_LANGUAGE] = next.appLanguage
            p[Keys.LOCATION] = next.location
            p[Keys.AD_FREE] = next.adFreeEnabled
            p[Keys.SPONSOR_SKIP] = next.sponsorSkipEnabled
            p[Keys.DEFAULT_SPEED] = next.defaultPlaybackSpeed
            p[Keys.TURBO_8X] = next.turboSpeed8xEnabled
            p[Keys.HOLD_2X] = next.holdFor2xEnabled
            p[Keys.AMBIENT_MODE] = next.ambientModeEnabled
            p[Keys.BG_PLAY_MODE] = next.backgroundPlayMode
            p[Keys.SCREEN_OFF_AUDIO] = next.keepPlayingScreenOff
            p[Keys.PIP_AUTO] = next.pipAutoEnter
            p[Keys.DOWNLOAD_QUALITY] = next.defaultDownloadQuality
            p[Keys.DOWNLOAD_WIFI_ONLY] = next.downloadWifiOnly
            p[Keys.SMART_DOWNLOADS] = next.smartDownloads
            p[Keys.MOBILE_QUALITY] = next.mobileQuality
            p[Keys.WIFI_QUALITY] = next.wifiQuality
            p[Keys.PREFER_HDR_AV1] = next.preferHdrAv1
            p[Keys.DATA_SAVING_MASTER] = next.dataSavingMaster
            p[Keys.REDUCE_VIDEO_Q] = next.reduceVideoQuality
            p[Keys.REDUCE_DOWNLOAD_Q] = next.reduceDownloadQuality
            p[Keys.UPLOAD_WIFI_ONLY] = next.uploadWifiOnly
            p[Keys.MOBILE_DATA_REMINDER] = next.mobileDataReminder
            p[Keys.AUTOPLAY_NEXT] = next.autoplayNext
            p[Keys.SHORTS_LOOP] = next.shortsAutoLoop
            p[Keys.PAUSE_WATCH_HISTORY] = next.pauseWatchHistory
            p[Keys.PAUSE_SEARCH_HISTORY] = next.pauseSearchHistory
            p[Keys.PRIVATE_SUBS] = next.keepSubscriptionsPrivate
            p[Keys.PRIVATE_PLAYLISTS] = next.keepPlaylistsPrivate
            p[Keys.INCOGNITO_MODE] = next.incognitoMode
            p[Keys.CAPTIONS_ENABLED] = next.captionsEnabled
            p[Keys.CAPTION_LANG] = next.captionLanguage
            p[Keys.CAPTION_SIZE] = next.captionSize
            p[Keys.CAPTION_STYLE] = next.captionStyle
            p[Keys.NOTIFY_SUBS] = next.notifySubscriptions
            p[Keys.NOTIFY_REC] = next.notifyRecommended
            p[Keys.NOTIFY_ACTIVITY] = next.notifyChannelActivity
            p[Keys.NOTIFY_REPLIES] = next.notifyCommentReplies
            p[Keys.NOTIFY_MENTIONS] = next.notifyMentions
            p[Keys.NOTIFY_DIGEST] = next.notifyScheduledDigest
            p[Keys.DISABLE_NOTIF_SOUNDS] = next.disableNotificationSounds
            p[Keys.ACCESSIBILITY_PLAYER] = next.accessibilityPlayerEnabled
            p[Keys.HIDE_CONTROLS_SEC] = next.hideControlsTimeoutSec
            p[Keys.HOLD_CHAT] = next.holdInappropriateChat
            p[Keys.SHOW_CHAT_REPLAY] = next.showLiveChatReplay
            p[Keys.RECENT_SEARCHES] = next.recentSearches.distinct().take(15).joinToString("||")
            p[Keys.LINKED_YT_HANDLE] = next.linkedYouTubeHandle
            p[Keys.AUTO_LIVE_REFRESH_MIN] = next.autoLiveRefreshMinutes
        }
    }
}
