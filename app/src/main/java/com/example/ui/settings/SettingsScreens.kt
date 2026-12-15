package com.example.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppSettings
import com.example.data.DownloadQuality
import com.example.ui.screens.BackTopBarScaffold
import com.example.ui.theme.BrandRed
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.AppDestination
import com.example.viewmodel.PlayTubeViewModel
import com.example.viewmodel.SettingsSection
import com.example.viewmodel.formatFileSize
import com.example.viewmodel.formatSpeed

@Composable
fun SettingsHomeScreen(
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit
) {
    BackTopBarScaffold(title = "Settings", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(SettingsSection.entries, key = { it.name }) { section ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSection(section) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_item_${section.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = sectionIcon(section),
                        contentDescription = null,
                        tint = if (section == SettingsSection.PREMIUM || section == SettingsSection.BILLING) {
                            BrandRed
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = section.subtitle,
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
        }
    }
}

private fun sectionIcon(section: SettingsSection): ImageVector = when (section) {
    SettingsSection.GENERAL -> Icons.Filled.Settings
    SettingsSection.ACCOUNT -> Icons.Filled.AccountCircle
    SettingsSection.PREMIUM -> Icons.Filled.WorkspacePremium
    SettingsSection.BACKGROUND_DOWNLOADS -> Icons.Filled.DownloadForOffline
    SettingsSection.VIDEO_QUALITY -> Icons.Filled.HighQuality
    SettingsSection.DATA_SAVING -> Icons.Filled.DataSaverOn
    SettingsSection.AUTOPLAY -> Icons.Filled.PlayCircleOutline
    SettingsSection.WATCH_ON_TV -> Icons.Filled.Tv
    SettingsSection.HISTORY_PRIVACY -> Icons.Filled.History
    SettingsSection.PRIVACY -> Icons.Filled.Lock
    SettingsSection.NOTIFICATIONS -> Icons.Filled.Notifications
    SettingsSection.CAPTIONS -> Icons.Filled.ClosedCaption
    SettingsSection.ACCESSIBILITY -> Icons.Filled.AccessibilityNew
    SettingsSection.LIVE_CHAT -> Icons.AutoMirrored.Filled.Chat
    SettingsSection.BILLING -> Icons.Filled.Verified
    SettingsSection.ABOUT -> Icons.Filled.Info
}

@Composable
fun SettingsDetailScreen(
    section: SettingsSection,
    viewModel: PlayTubeViewModel,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val lastLiveSyncLabel by viewModel.lastLiveSyncLabel.collectAsStateWithLifecycle()
    var choiceDialog by remember { mutableStateOf<ChoiceDialogState?>(null) }

    BackTopBarScaffold(title = section.title, onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            when (section) {
                SettingsSection.GENERAL -> {
                    item {
                        SettingsHeader("Appearance & Theme")
                        SettingsChoiceRow(
                            title = "Appearance",
                            subtitle = when (settings.themeMode) {
                                "DARK" -> "Dark theme"
                                "LIGHT" -> "Light theme"
                                else -> "Use device theme"
                            },
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Appearance",
                                    options = listOf("LIGHT" to "Light theme", "DARK" to "Dark theme", "SYSTEM" to "Use device theme"),
                                    selectedKey = settings.themeMode,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(themeMode = key) } }
                                )
                            }
                        )
                        SettingsToggleRow(
                            title = "AMOLED Pure Black Dark Mode",
                            subtitle = "Use true #000000 black background in Dark theme",
                            checked = settings.amoledBlack,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(amoledBlack = v) } }
                        )
                        HorizontalDivider()
                        SettingsHeader("Playback & Navigation")
                        SettingsChoiceRow(
                            title = "Double-tap to seek",
                            subtitle = "${settings.doubleTapSeekSeconds} seconds",
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Double-tap to seek",
                                    options = listOf("5", "10", "15", "20", "30", "60").map { it to "$it seconds" },
                                    selectedKey = settings.doubleTapSeekSeconds.toString(),
                                    onSelect = { key -> viewModel.updateSettings { it.copy(doubleTapSeekSeconds = key.toInt()) } }
                                )
                            }
                        )
                        SettingsToggleRow(
                            title = "Zoom to fill screen",
                            subtitle = "Always zoom videos to fill the screen in fullscreen",
                            checked = settings.zoomToFill,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(zoomToFill = v) } }
                        )
                        SettingsChoiceRow(
                            title = "Playback in feeds",
                            subtitle = settings.playbackInFeeds.replace("_", " "),
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Playback in feeds",
                                    options = listOf("ALWAYS" to "Always on", "WIFI_ONLY" to "Wi-Fi only", "OFF" to "Off"),
                                    selectedKey = settings.playbackInFeeds,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(playbackInFeeds = key) } }
                                )
                            }
                        )
                        HorizontalDivider()
                        SettingsHeader("Wellbeing & Region")
                        SettingsToggleRow(
                            title = "Remind me to take a break",
                            subtitle = if (settings.remindTakeBreak) "Every ${settings.breakIntervalMinutes} minutes" else "Off",
                            checked = settings.remindTakeBreak,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(remindTakeBreak = v) } }
                        )
                        SettingsToggleRow(
                            title = "Remind me when it's bedtime",
                            subtitle = "Show bedtime reminder at night",
                            checked = settings.remindBedtime,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(remindBedtime = v) } }
                        )
                        SettingsToggleRow(
                            title = "Restricted Mode",
                            subtitle = "Helps hide potentially mature content",
                            checked = settings.restrictedMode,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(restrictedMode = v) } }
                        )
                        SettingsChoiceRow(
                            title = "App language",
                            subtitle = settings.appLanguage,
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "App language",
                                    options = listOf("English (India)", "हिन्दी (Hindi)", "भोजपुरी (Bhojpuri)", "English (US)").map { it to it },
                                    selectedKey = settings.appLanguage,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(appLanguage = key) } }
                                )
                            }
                        )
                        SettingsChoiceRow(
                            title = "Location",
                            subtitle = settings.location,
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Location",
                                    options = listOf("India", "United States", "United Kingdom", "Canada", "Global").map { it to it },
                                    selectedKey = settings.location,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(location = key) } }
                                )
                            }
                        )
                        HorizontalDivider()
                        SettingsHeader("Live YouTube Background Auto-Update")
                        SettingsChoiceRow(
                            title = "Background live refresh interval",
                            subtitle = "Auto-updates YouTube feeds, Shorts & channel every ${settings.autoLiveRefreshMinutes} min",
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Background Live Refresh Interval",
                                    options = listOf("1", "3", "5", "10", "15").map { it to "Every $it minutes" },
                                    selectedKey = settings.autoLiveRefreshMinutes.toString(),
                                    onSelect = { key -> viewModel.updateSettings { it.copy(autoLiveRefreshMinutes = key.toInt()) } }
                                )
                            }
                        )
                        SettingsActionRow(
                            title = "Refresh Live YouTube Feed Now",
                            subtitle = lastLiveSyncLabel,
                            onClick = {
                                viewModel.refreshLiveFeeds(silent = false)
                                viewModel.showToast("Syncing latest live YouTube videos...")
                            }
                        )
                    }
                }

                SettingsSection.ACCOUNT -> {
                    item {
                        SettingsHeader(if (viewModel.isLocalMode) "Local Mode (Not Signed In)" else "Signed-In Google Account")
                        SettingsInfoCard(
                            title = viewModel.googleDisplayName,
                            body = if (viewModel.isLocalMode) {
                                "Mode: Local Offline Profile\nChannel: ${profile?.channelName?.ifBlank { "Local Channel" } ?: "Local Channel"}\nLinked Real YouTube: ${settings.linkedYouTubeHandle.ifBlank { "Not linked" }}\nSign in with Google to cloud-sync your Subscriptions, Playlists, History, and Channel."
                            } else {
                                "Email: ${viewModel.googleEmail}\nPlayTube Channel: ${profile?.channelName?.ifBlank { "Not created yet" } ?: "Not created yet"}\nHandle: ${profile?.channelHandle?.ifBlank { "—" } ?: "—"}\nLinked Real YouTube: ${settings.linkedYouTubeHandle.ifBlank { "Not linked yet" }}"
                            }
                        )
                        SettingsActionRow(
                            title = "Real YouTube Channel & YouTube Studio",
                            subtitle = if (settings.linkedYouTubeHandle.isNotBlank()) {
                                "Live-synced with ${settings.linkedYouTubeHandle}"
                            } else {
                                "Create a real youtube.com channel or link your @handle"
                            },
                            onClick = { viewModel.navigateTo(AppDestination.CreateChannel) }
                        )
                        SettingsActionRow(
                            title = "Your Videos & Uploads",
                            subtitle = "Manage videos published on your channel",
                            onClick = { viewModel.navigateTo(AppDestination.YourVideos) }
                        )
                        if (viewModel.isLocalMode) {
                            SettingsActionRow(
                                title = "Sign in with Google",
                                subtitle = "Enable Google account sync for Subscriptions, History & Playlists",
                                onClick = onSignOut
                            )
                        } else {
                            SettingsActionRow(
                                title = "Sign Out / Switch Google Account",
                                subtitle = "Safely clear session and switch account",
                                isDestructive = true,
                                onClick = onSignOut
                            )
                        }
                    }
                }

                SettingsSection.PREMIUM -> {
                    item {
                        SettingsInfoCard(
                            title = "All Premium Features Unlocked",
                            body = "Ad-free playback, 8x turbo playback speed, background & screen-off audio, Picture-in-Picture, and 4K Ultra HD offline downloads are active.",
                            highlight = true
                        )
                        SettingsToggleRow(
                            title = "Ad-Free Video & Feed Playback",
                            subtitle = "Zero video ads, zero banner ads everywhere",
                            checked = settings.adFreeEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(adFreeEnabled = v) } }
                        )
                        SettingsToggleRow(
                            title = "Skip In-Video Promos & Sponsors",
                            subtitle = "Automatically skip sponsored segments",
                            checked = settings.sponsorSkipEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(sponsorSkipEnabled = v) } }
                        )
                        SettingsToggleRow(
                            title = "Unlock 8x Turbo Speed",
                            subtitle = "Allow playback speeds from 0.25x up to 8.0x",
                            checked = settings.turboSpeed8xEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(turboSpeed8xEnabled = v) } }
                        )
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Default Playback Speed", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = formatSpeed(settings.defaultPlaybackSpeed),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BrandRed
                                )
                            }
                            Slider(
                                value = settings.defaultPlaybackSpeed.coerceIn(0.25f, 8.0f),
                                onValueChange = { raw ->
                                    val snapped = ((raw * 4).toInt() / 4f).coerceIn(0.25f, 8.0f)
                                    viewModel.updateSettings { it.copy(defaultPlaybackSpeed = snapped) }
                                },
                                valueRange = 0.25f..8.0f,
                                colors = SliderDefaults.colors(thumbColor = BrandRed, activeTrackColor = BrandRed)
                            )
                        }
                        SettingsToggleRow(
                            title = "Hold Player for 2x Speed Boost",
                            subtitle = "Press and hold on any video to fast-forward at 2x+",
                            checked = settings.holdFor2xEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(holdFor2xEnabled = v) } }
                        )
                        SettingsToggleRow(
                            title = "Ambient Mode",
                            subtitle = "Subtle cinematic lighting behind the video player",
                            checked = settings.ambientModeEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(ambientModeEnabled = v) } }
                        )
                    }
                }

                SettingsSection.BACKGROUND_DOWNLOADS -> {
                    item {
                        SettingsHeader("Background Play & PiP")
                        SettingsChoiceRow(
                            title = "Background playback",
                            subtitle = settings.backgroundPlayMode.replace("_", " "),
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Background playback",
                                    options = listOf(
                                        "ALWAYS_ON" to "Always on",
                                        "HEADPHONES_ONLY" to "Headphones or external speakers",
                                        "OFF" to "Off"
                                    ),
                                    selectedKey = settings.backgroundPlayMode,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(backgroundPlayMode = key) } }
                                )
                            }
                        )
                        SettingsToggleRow(
                            title = "Keep playing when screen is off",
                            subtitle = "Continue audio playback via foreground MediaSession when device locks",
                            checked = settings.keepPlayingScreenOff,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(keepPlayingScreenOff = v) } }
                        )
                        SettingsToggleRow(
                            title = "Picture-in-Picture (PiP)",
                            subtitle = "Automatically shrink video into floating PiP window when pressing Home",
                            checked = settings.pipAutoEnter,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(pipAutoEnter = v) } }
                        )
                        HorizontalDivider()
                        SettingsHeader("Offline Downloads (Up to 4K)")
                        val curQ = DownloadQuality.entries.firstOrNull { it.name == settings.defaultDownloadQuality }
                            ?: DownloadQuality.UHD_4K
                        SettingsChoiceRow(
                            title = "Default download quality",
                            subtitle = curQ.label,
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Default download quality",
                                    options = DownloadQuality.entries.map { it.name to it.label },
                                    selectedKey = curQ.name,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(defaultDownloadQuality = key) } }
                                )
                            }
                        )
                        SettingsToggleRow(
                            title = "Download over Wi-Fi only",
                            subtitle = "Save mobile data when downloading 4K videos",
                            checked = settings.downloadWifiOnly,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(downloadWifiOnly = v) } }
                        )
                        SettingsToggleRow(
                            title = "Smart downloads",
                            subtitle = "Automatically refresh recommended offline videos on Wi-Fi",
                            checked = settings.smartDownloads,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(smartDownloads = v) } }
                        )
                        SettingsActionRow(
                            title = "Manage Offline Downloads",
                            subtitle = "Currently using ${formatFileSize(viewModel.totalDownloadStorageBytes())}",
                            onClick = { viewModel.navigateTo(AppDestination.Downloads) }
                        )
                        SettingsActionRow(
                            title = "Delete all downloads",
                            subtitle = "Free up local device storage",
                            isDestructive = true,
                            onClick = { viewModel.clearAllDownloads() }
                        )
                    }
                }

                SettingsSection.VIDEO_QUALITY -> {
                    item {
                        SettingsHeader("Video Quality on Mobile Networks")
                        SettingsChoiceRow(
                            title = "Mobile network quality",
                            subtitle = qualityPrefLabel(settings.mobileQuality),
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "On mobile networks",
                                    options = listOf(
                                        "AUTO" to "Auto (recommended)",
                                        "HIGHER_4K" to "Higher picture quality (up to 4K)",
                                        "DATA_SAVER" to "Data saver (360p-480p)"
                                    ),
                                    selectedKey = settings.mobileQuality,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(mobileQuality = key) } }
                                )
                            }
                        )
                        SettingsHeader("Video Quality on Wi-Fi")
                        SettingsChoiceRow(
                            title = "Wi-Fi quality",
                            subtitle = qualityPrefLabel(settings.wifiQuality),
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "On Wi-Fi",
                                    options = listOf(
                                        "AUTO" to "Auto",
                                        "HIGHER_4K" to "Higher picture quality (up to 4K HDR)",
                                        "DATA_SAVER" to "Data saver"
                                    ),
                                    selectedKey = settings.wifiQuality,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(wifiQuality = key) } }
                                )
                            }
                        )
                        SettingsToggleRow(
                            title = "Prefer 4K HDR & AV1 Codec",
                            subtitle = "Use hardware-accelerated HDR/AV1 decoding when available",
                            checked = settings.preferHdrAv1,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(preferHdrAv1 = v) } }
                        )
                    }
                }

                SettingsSection.DATA_SAVING -> {
                    item {
                        SettingsToggleRow(
                            title = "Data saving mode",
                            subtitle = "Automatically adjusts settings to save mobile data",
                            checked = settings.dataSavingMaster,
                            onCheckedChange = { v ->
                                viewModel.updateSettings {
                                    it.copy(
                                        dataSavingMaster = v,
                                        reduceVideoQuality = v,
                                        reduceDownloadQuality = v,
                                        downloadWifiOnly = v
                                    )
                                }
                            }
                        )
                        HorizontalDivider()
                        SettingsToggleRow(
                            title = "Reduce video quality",
                            subtitle = "Prefer 480p/360p on cellular connections",
                            checked = settings.reduceVideoQuality,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(reduceVideoQuality = v) } }
                        )
                        SettingsToggleRow(
                            title = "Reduce download quality",
                            subtitle = "Download in 360p/480p instead of 4K",
                            checked = settings.reduceDownloadQuality,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(reduceDownloadQuality = v) } }
                        )
                        SettingsToggleRow(
                            title = "Upload over Wi-Fi only",
                            subtitle = "Only publish channel videos on Wi-Fi",
                            checked = settings.uploadWifiOnly,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(uploadWifiOnly = v) } }
                        )
                        SettingsToggleRow(
                            title = "Mobile data usage reminder",
                            subtitle = "Alert when streaming high-bitrate 4K on mobile data",
                            checked = settings.mobileDataReminder,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(mobileDataReminder = v) } }
                        )
                    }
                }

                SettingsSection.AUTOPLAY -> {
                    item {
                        SettingsToggleRow(
                            title = "Autoplay next video",
                            subtitle = "Automatically play the next recommended video when current finishes",
                            checked = settings.autoplayNext,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoplayNext = v) } }
                        )
                        SettingsToggleRow(
                            title = "Auto-loop Shorts",
                            subtitle = "Loop vertical Shorts continuously",
                            checked = settings.shortsAutoLoop,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(shortsAutoLoop = v) } }
                        )
                    }
                }

                SettingsSection.WATCH_ON_TV -> {
                    item {
                        var tvCode by remember { mutableStateOf("") }
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Link with TV code", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Open your TV app -> Settings -> Link with TV code, then enter the 12-digit code below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = tvCode,
                                onValueChange = { tvCode = it },
                                label = { Text("Enter TV code (e.g. 123-456-789)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (tvCode.isNotBlank()) {
                                        viewModel.showToast("Searching for TV with code $tvCode...")
                                        tvCode = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Link TV", color = Color.White)
                            }
                        }
                    }
                }

                SettingsSection.HISTORY_PRIVACY -> {
                    item {
                        SettingsToggleRow(
                            title = "Pause watch history",
                            subtitle = "New videos you watch won't be saved to cloud watch history",
                            checked = settings.pauseWatchHistory,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(pauseWatchHistory = v) } }
                        )
                        SettingsToggleRow(
                            title = "Pause search history",
                            subtitle = "New searches won't be saved in recent searches",
                            checked = settings.pauseSearchHistory,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(pauseSearchHistory = v) } }
                        )
                        HorizontalDivider()
                        SettingsActionRow(
                            title = "Clear watch history",
                            subtitle = "Permanently remove all watched videos from your account",
                            isDestructive = true,
                            onClick = { viewModel.clearWatchHistory() }
                        )
                        SettingsActionRow(
                            title = "Clear search history",
                            subtitle = "Delete all saved recent search queries",
                            isDestructive = true,
                            onClick = { viewModel.clearSearchHistory() }
                        )
                    }
                }

                SettingsSection.PRIVACY -> {
                    item {
                        SettingsToggleRow(
                            title = "Incognito mode",
                            subtitle = "Temporarily pause history & personalized tracking",
                            checked = settings.incognitoMode,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(incognitoMode = v) } }
                        )
                        SettingsToggleRow(
                            title = "Keep all my subscriptions private",
                            subtitle = "Other users cannot see channels you subscribe to",
                            checked = settings.keepSubscriptionsPrivate,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(keepSubscriptionsPrivate = v) } }
                        )
                        SettingsToggleRow(
                            title = "Keep all my saved playlists private",
                            subtitle = "Hide saved playlists from your public channel page",
                            checked = settings.keepPlaylistsPrivate,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(keepPlaylistsPrivate = v) } }
                        )
                    }
                }

                SettingsSection.NOTIFICATIONS -> {
                    item {
                        SettingsToggleRow(
                            title = "Subscriptions",
                            subtitle = "Notify me about activity from channels I'm subscribed to",
                            checked = settings.notifySubscriptions,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(notifySubscriptions = v) } }
                        )
                        SettingsToggleRow(
                            title = "Recommended videos",
                            subtitle = "Notify me of trending videos based on my interests",
                            checked = settings.notifyRecommended,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(notifyRecommended = v) } }
                        )
                        SettingsToggleRow(
                            title = "Activity on my channel",
                            subtitle = "Notify me about comments and subscribers on my channel",
                            checked = settings.notifyChannelActivity,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(notifyChannelActivity = v) } }
                        )
                        SettingsToggleRow(
                            title = "Replies to my comments",
                            subtitle = "Notify me about replies to my comments",
                            checked = settings.notifyCommentReplies,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(notifyCommentReplies = v) } }
                        )
                        SettingsToggleRow(
                            title = "Mentions",
                            subtitle = "Notify me when someone @mentions my channel",
                            checked = settings.notifyMentions,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(notifyMentions = v) } }
                        )
                        SettingsToggleRow(
                            title = "Scheduled digest",
                            subtitle = "Bundle daily notifications into a single evening digest",
                            checked = settings.notifyScheduledDigest,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(notifyScheduledDigest = v) } }
                        )
                        SettingsToggleRow(
                            title = "Disable sounds & vibrations",
                            subtitle = "Deliver notifications silently",
                            checked = settings.disableNotificationSounds,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(disableNotificationSounds = v) } }
                        )
                    }
                }

                SettingsSection.CAPTIONS -> {
                    item {
                        SettingsToggleRow(
                            title = "Show captions",
                            subtitle = "Display live subtitles on the video player",
                            checked = settings.captionsEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(captionsEnabled = v) } }
                        )
                        SettingsChoiceRow(
                            title = "Caption language",
                            subtitle = settings.captionLanguage,
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Caption language",
                                    options = listOf(
                                        "Hindi / English (Auto)",
                                        "English",
                                        "हिन्दी (Hindi)",
                                        "Bhojpuri"
                                    ).map { it to it },
                                    selectedKey = settings.captionLanguage,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(captionLanguage = key) } }
                                )
                            }
                        )
                        SettingsChoiceRow(
                            title = "Text size",
                            subtitle = settings.captionSize.replace("_", " "),
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Caption text size",
                                    options = listOf(
                                        "SMALL" to "Small",
                                        "NORMAL" to "Normal",
                                        "LARGE" to "Large",
                                        "EXTRA_LARGE" to "Extra Large"
                                    ),
                                    selectedKey = settings.captionSize,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(captionSize = key) } }
                                )
                            }
                        )
                        SettingsChoiceRow(
                            title = "Caption style",
                            subtitle = settings.captionStyle.replace("_", " "),
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Caption style",
                                    options = listOf(
                                        "WHITE_ON_BLACK" to "White on Black",
                                        "YELLOW_ON_BLACK" to "Yellow on Black",
                                        "BLACK_ON_WHITE" to "Black on White"
                                    ),
                                    selectedKey = settings.captionStyle,
                                    onSelect = { key -> viewModel.updateSettings { it.copy(captionStyle = key) } }
                                )
                            }
                        )
                    }
                }

                SettingsSection.ACCESSIBILITY -> {
                    item {
                        SettingsToggleRow(
                            title = "Accessibility player",
                            subtitle = "Keep playback controls visible on screen at all times",
                            checked = settings.accessibilityPlayerEnabled,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(accessibilityPlayerEnabled = v) } }
                        )
                        SettingsChoiceRow(
                            title = "Hide player controls",
                            subtitle = "After ${settings.hideControlsTimeoutSec} seconds",
                            onClick = {
                                choiceDialog = ChoiceDialogState(
                                    title = "Hide player controls after",
                                    options = listOf("3", "5", "10", "30").map { it to "$it seconds" },
                                    selectedKey = settings.hideControlsTimeoutSec.toString(),
                                    onSelect = { key -> viewModel.updateSettings { it.copy(hideControlsTimeoutSec = key.toInt()) } }
                                )
                            }
                        )
                    }
                }

                SettingsSection.LIVE_CHAT -> {
                    item {
                        SettingsToggleRow(
                            title = "Hold potentially inappropriate chat messages",
                            subtitle = "Filter spam during live streams",
                            checked = settings.holdInappropriateChat,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(holdInappropriateChat = v) } }
                        )
                        SettingsToggleRow(
                            title = "Show live chat replay",
                            subtitle = "Display live chat messages when replaying past streams",
                            checked = settings.showLiveChatReplay,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(showLiveChatReplay = v) } }
                        )
                    }
                }

                SettingsSection.BILLING -> {
                    item {
                        SettingsInfoCard(
                            title = "PlayTube Premium — Active (Unlocked)",
                            body = "• 100% Ad-free videos & music\n• Background & Screen-Off Playback\n• Offline Downloads up to 2160p 4K\n• Up to 8x Turbo Playback Speed\n• Picture-in-Picture (PiP) Mode\n• Unlimited Playlists & Channel Creation",
                            highlight = true
                        )
                    }
                }

                SettingsSection.ABOUT -> {
                    item {
                        val ytEngineStatus = if (viewModel.hasOfficialYouTubeApiKey) {
                            "Official YouTube Data API v3 Active"
                        } else {
                            "Built-In Live YouTube Engine Active (Optional YOUTUBE_API_KEY supported in Secrets)"
                        }
                        SettingsInfoCard(
                            title = "PlayTube Live for Android",
                            body = "Version: 3.0.0 (Live YouTube + Compact Build)\nLive Feed Engine: $ytEngineStatus\nBackground Sync: Auto-refresh every ${settings.autoLiveRefreshMinutes} min ($lastLiveSyncLabel)\nMedia Engines: Official YouTube Embedded Player + Jetpack Media3 ExoPlayer\nCloud Sync: Firebase Auth & Firestore\nOffline Downloads: Local 4K/HD Engine with Auto-Failover"
                        )
                        SettingsActionRow(
                            title = "Refresh Live YouTube Now",
                            subtitle = "Pull fresh trending videos, Shorts, and linked channel updates immediately",
                            onClick = {
                                viewModel.refreshLiveFeeds(silent = false)
                                viewModel.showToast("Live YouTube refresh started!")
                            }
                        )
                        SettingsActionRow(
                            title = "Help & Feedback",
                            subtitle = "Every screen & setting includes Back button + system Back gesture",
                            onClick = { viewModel.showToast("PlayTube v3.0.0 — Live YouTube & ExoPlayer healthy!") }
                        )
                    }
                }
            }
        }
    }

    choiceDialog?.let { dlg ->
        AlertDialog(
            onDismissRequest = { choiceDialog = null },
            title = { Text(dlg.title) },
            text = {
                Column {
                    dlg.options.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dlg.onSelect(key)
                                    choiceDialog = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = dlg.selectedKey == key,
                                onClick = {
                                    dlg.onSelect(key)
                                    choiceDialog = null
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { choiceDialog = null }) {
                    Text("Close")
                }
            }
        )
    }
}

private data class ChoiceDialogState(
    val title: String,
    val options: List<Pair<String, String>>,
    val selectedKey: String,
    val onSelect: (String) -> Unit
)

private fun qualityPrefLabel(code: String): String = when (code) {
    "HIGHER_4K" -> "Higher picture quality (up to 4K)"
    "DATA_SAVER" -> "Data saver"
    else -> "Auto"
}

@Composable
private fun SettingsHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = BrandRed,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BrandRed)
        )
    }
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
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

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDestructive) BrandRed else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (isDestructive) FontWeight.SemiBold else FontWeight.Normal
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsInfoCard(
    title: String,
    body: String,
    highlight: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) SuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (highlight) SuccessGreen else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
