package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.data.AppSettings
import com.example.data.DownloadManagerRepository
import com.example.data.PlayTubeRepository
import com.example.data.SettingsDataStore
import com.example.player.PlayTubePlayerManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.components.DownloadQualityDialog
import com.example.ui.components.SaveToPlaylistSheet
import com.example.ui.player.MiniPlayerBar
import com.example.ui.player.VideoWatchScreen
import com.example.ui.screens.ChannelPageScreen
import com.example.ui.screens.CreateChannelScreen
import com.example.ui.screens.CustomUrlPlayerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.LikedVideosScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ShortsFeedScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.UploadVideoScreen
import com.example.ui.screens.YouProfileScreen
import com.example.ui.screens.YourVideosScreen
import com.example.ui.settings.SettingsDetailScreen
import com.example.ui.settings.SettingsHomeScreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.PlayTubeTheme
import com.example.viewmodel.AppDestination
import com.example.viewmodel.MainTab
import com.example.viewmodel.PlayTubeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private lateinit var playerManager: PlayTubePlayerManager
    private lateinit var settingsStore: SettingsDataStore
    private lateinit var downloadRepo: DownloadManagerRepository
    private val inPipModeFlow = MutableStateFlow(false)
    private var activeVideoPlayingForPip: Boolean = false
    private var pipAutoEnterSetting: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        playerManager = PlayTubePlayerManager(applicationContext)
        settingsStore = SettingsDataStore(applicationContext)
        downloadRepo = DownloadManagerRepository(applicationContext)

        setContent {
            val globalSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            pipAutoEnterSetting = globalSettings.pipAutoEnter

            PlayTubeTheme(
                themeMode = globalSettings.themeMode,
                amoledBlack = globalSettings.amoledBlack
            ) {
                PlayTubeRoot(
                    playerManager = playerManager,
                    settingsStore = settingsStore,
                    downloadRepo = downloadRepo,
                    inPipModeFlow = inPipModeFlow,
                    onActivePlaybackChanged = { isActive -> activeVideoPlayingForPip = isActive },
                    onRequestEnterPip = { enterPlayTubePip() }
                )
            }
        }
    }

    private fun enterPlayTubePip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            try {
                enterPictureInPictureMode(params)
            } catch (_: Exception) {
                // Device may not support PiP
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipAutoEnterSetting && activeVideoPlayingForPip) {
            enterPlayTubePip()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipModeFlow.value = isInPictureInPictureMode
    }

    override fun onStop() {
        super.onStop()
        val isPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) isInPictureInPictureMode else false
        playerManager.onAppBackgrounded(isPip)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            playerManager.releaseController()
        }
    }
}

@Composable
private fun PlayTubeRoot(
    playerManager: PlayTubePlayerManager,
    settingsStore: SettingsDataStore,
    downloadRepo: DownloadManagerRepository,
    inPipModeFlow: MutableStateFlow<Boolean>,
    onActivePlaybackChanged: (Boolean) -> Unit,
    onRequestEnterPip: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var useLocalMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                useLocalMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null && !useLocalMode) {
        AuthScreen(
            onAuthSuccess = {
                useLocalMode = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueLocalMode = {
                useLocalMode = true
            }
        )
    } else if (user == null) {
        key("local_mode") {
            val vm: PlayTubeViewModel = viewModel(
                key = "local_mode",
                factory = viewModelFactory {
                    initializer {
                        PlayTubeViewModel(
                            repository = null,
                            settingsStore = settingsStore,
                            downloadRepo = downloadRepo,
                            playerManager = playerManager,
                            currentUserId = "local_user",
                            googleDisplayName = "PlayTube Local",
                            googleEmail = "Local Mode • Tap to Sign in with Google",
                            googleAvatarUrl = ""
                        )
                    }
                }
            )
            MainPlayTubeShell(
                viewModel = vm,
                inPipModeFlow = inPipModeFlow,
                onActivePlaybackChanged = onActivePlaybackChanged,
                onRequestEnterPip = onRequestEnterPip,
                onOpenGoogleSignIn = { useLocalMode = false }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            val vm: PlayTubeViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        PlayTubeViewModel(
                            repository = PlayTubeRepository(db),
                            settingsStore = settingsStore,
                            downloadRepo = downloadRepo,
                            playerManager = playerManager,
                            currentUserId = uid,
                            googleDisplayName = user.displayName ?: "PlayTube Creator",
                            googleEmail = user.email ?: "",
                            googleAvatarUrl = user.photoUrl?.toString() ?: ""
                        )
                    }
                }
            )
            MainPlayTubeShell(
                viewModel = vm,
                inPipModeFlow = inPipModeFlow,
                onActivePlaybackChanged = onActivePlaybackChanged,
                onRequestEnterPip = onRequestEnterPip,
                onOpenGoogleSignIn = {}
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainPlayTubeShell(
    viewModel: PlayTubeViewModel,
    inPipModeFlow: MutableStateFlow<Boolean>,
    onActivePlaybackChanged: (Boolean) -> Unit,
    onRequestEnterPip: () -> Unit,
    onOpenGoogleSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val backStack by viewModel.backStack.collectAsStateWithLifecycle()
    val playerUi by viewModel.playerUi.collectAsStateWithLifecycle()
    val playbackState by viewModel.playerManager.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val showCreateSheet by viewModel.showCreateSheet.collectAsStateWithLifecycle()
    val downloadDialogVideo by viewModel.downloadDialogVideo.collectAsStateWithLifecycle()
    val playlistSheetVideo by viewModel.playlistSheetVideo.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val inPip by inPipModeFlow.collectAsStateWithLifecycle()

    // Request POST_NOTIFICATIONS gracefully on Android 13+ for background media notification controls
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(inPip) {
        viewModel.setInPipMode(inPip)
    }

    LaunchedEffect(playerUi.video, playbackState.isPlaying) {
        onActivePlaybackChanged(playerUi.video != null && playbackState.isPlaying)
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val currentDestination = backStack.lastOrNull() ?: AppDestination.MainTabs
    val onSignOut: () -> Unit = {
        viewModel.closePlayer()
        if (viewModel.isLocalMode) {
            onOpenGoogleSignIn()
        } else {
            signOutFromGoogle(context = context, scope = scope)
        }
    }

    // Intercept system back whenever there is a sub-screen, non-Home tab, or expanded player
    BackHandler(enabled = currentDestination != AppDestination.MainTabs || selectedTab != MainTab.HOME || playerUi.isExpanded) {
        viewModel.navigateBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (playerUi.video != null && (playerUi.isExpanded || playerUi.isInPip)) {
            VideoWatchScreen(
                viewModel = viewModel,
                playerUi = playerUi,
                settings = settings,
                onEnterPip = onRequestEnterPip,
                onOpenChannel = { chId ->
                    viewModel.minimizePlayer()
                    viewModel.navigateTo(AppDestination.ChannelPage(chId))
                }
            )
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (currentDestination == AppDestination.MainTabs) {
                        Column {
                            val miniVid = playerUi.video
                            if (miniVid != null) {
                                val total = playbackState.durationMs.coerceAtLeast(miniVid.durationMs).coerceAtLeast(1L)
                                MiniPlayerBar(
                                    video = miniVid,
                                    isPlaying = playbackState.isPlaying,
                                    progressFraction = playbackState.positionMs.toFloat() / total.toFloat(),
                                    speed = playbackState.playbackSpeed,
                                    onExpand = { viewModel.expandPlayer() },
                                    onTogglePlayPause = { viewModel.playerManager.togglePlayPause() },
                                    onClose = { viewModel.closePlayer() }
                                )
                            }
                            PlayTubeBottomBar(
                                selectedTab = selectedTab,
                                userAvatarUrl = viewModel.googleAvatarUrl,
                                userInitial = viewModel.googleDisplayName.take(1).uppercase(),
                                onSelectTab = { viewModel.selectTab(it) },
                                onCreateClick = { viewModel.toggleCreateSheet(true) }
                            )
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    when (val dest = currentDestination) {
                        AppDestination.MainTabs -> {
                            when (selectedTab) {
                                MainTab.HOME -> HomeFeedScreen(
                                    viewModel = viewModel,
                                    onOpenNotifications = { viewModel.navigateTo(AppDestination.Notifications) },
                                    onOpenSearch = { viewModel.navigateTo(AppDestination.Search) }
                                )
                                MainTab.SHORTS -> ShortsFeedScreen(viewModel = viewModel)
                                MainTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                                    viewModel = viewModel,
                                    onOpenNotifications = { viewModel.navigateTo(AppDestination.Notifications) },
                                    onOpenSearch = { viewModel.navigateTo(AppDestination.Search) }
                                )
                                MainTab.YOU -> YouProfileScreen(
                                    viewModel = viewModel,
                                    onSignOutClick = onSignOut
                                )
                            }
                        }
                        AppDestination.Search -> SearchScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.Notifications -> NotificationsScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.SettingsHome -> SettingsHomeScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBack() },
                            onOpenSection = { sec -> viewModel.navigateTo(AppDestination.SettingsDetail(sec)) }
                        )
                        is AppDestination.SettingsDetail -> SettingsDetailScreen(
                            section = dest.section,
                            viewModel = viewModel,
                            onBack = { viewModel.navigateBack() },
                            onSignOut = onSignOut
                        )
                        is AppDestination.ChannelPage -> ChannelPageScreen(
                            viewModel = viewModel,
                            channelId = dest.channelId,
                            onBack = { viewModel.navigateBack() }
                        )
                        AppDestination.CreateChannel -> CreateChannelScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.UploadVideo -> UploadVideoScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.Downloads -> DownloadsScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.History -> HistoryScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.LikedVideos -> LikedVideosScreen(viewModel, onBack = { viewModel.navigateBack() })
                        is AppDestination.PlaylistDetail -> PlaylistDetailScreen(
                            viewModel = viewModel,
                            playlistId = dest.playlistId,
                            onBack = { viewModel.navigateBack() }
                        )
                        AppDestination.YourVideos -> YourVideosScreen(viewModel, onBack = { viewModel.navigateBack() })
                        AppDestination.CustomUrlPlayer -> CustomUrlPlayerScreen(viewModel, onBack = { viewModel.navigateBack() })
                    }
                }
            }
        }
    }

    // Create (+) Modal Bottom Sheet
    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.toggleCreateSheet(false) },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Create",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                HorizontalDivider()
                CreateSheetRow(Icons.Filled.Upload, "Upload a video", "Share videos to your channel") {
                    viewModel.toggleCreateSheet(false)
                    viewModel.navigateTo(AppDestination.UploadVideo)
                }
                CreateSheetRow(Icons.Filled.Whatshot, "Create a Short", "Upload a vertical Short") {
                    viewModel.toggleCreateSheet(false)
                    viewModel.navigateTo(AppDestination.UploadVideo)
                }
                CreateSheetRow(Icons.Filled.AccountCircle, "Create or Edit Channel", "Set up your creator profile") {
                    viewModel.toggleCreateSheet(false)
                    viewModel.navigateTo(AppDestination.CreateChannel)
                }
                CreateSheetRow(Icons.AutoMirrored.Filled.PlaylistAdd, "Create a new Playlist", "Organize your favorite videos") {
                    viewModel.toggleCreateSheet(false)
                    viewModel.createPlaylist("New Playlist #${playlists.size + 1}", "Custom playlist", "PRIVATE")
                }
                CreateSheetRow(Icons.Filled.Link, "Play direct stream URL", "Watch any MP4 link ad-free up to 8x") {
                    viewModel.toggleCreateSheet(false)
                    viewModel.navigateTo(AppDestination.CustomUrlPlayer)
                }
            }
        }
    }

    // 4K Download Quality Dialog
    downloadDialogVideo?.let { vid ->
        DownloadQualityDialog(
            video = vid,
            defaultQualityName = settings.defaultDownloadQuality,
            onDismiss = { viewModel.dismissDownloadDialog() },
            onConfirmDownload = { quality -> viewModel.startDownload(vid, quality) }
        )
    }

    // Save to Playlist Sheet
    playlistSheetVideo?.let { vid ->
        SaveToPlaylistSheet(
            video = vid,
            playlists = playlists,
            onDismiss = { viewModel.dismissPlaylistSheet() },
            onToggleVideoInPlaylist = { pl -> viewModel.toggleVideoInPlaylist(pl, vid) },
            onCreateNewPlaylist = { name, vis ->
                viewModel.createPlaylist(name = name, description = "", visibility = vis, initialVideo = vid)
            }
        )
    }
}

@Composable
private fun CreateSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlayTubeBottomBar(
    selectedTab: MainTab,
    userAvatarUrl: String,
    userInitial: String,
    onSelectTab: (MainTab) -> Unit,
    onCreateClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = if (selectedTab == MainTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                    label = stringResource(R.string.nav_home),
                    selected = selectedTab == MainTab.HOME,
                    testTag = "nav_home",
                    onClick = { onSelectTab(MainTab.HOME) }
                )
                BottomNavItem(
                    icon = if (selectedTab == MainTab.SHORTS) Icons.Filled.Whatshot else Icons.Outlined.Whatshot,
                    label = stringResource(R.string.nav_shorts),
                    selected = selectedTab == MainTab.SHORTS,
                    testTag = "nav_shorts",
                    onClick = { onSelectTab(MainTab.SHORTS) }
                )
                // Center Create (+) Circle Button matching screenshot
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCreateClick)
                        .testTag("nav_create"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = stringResource(R.string.nav_create),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    )
                }
                BottomNavItem(
                    icon = if (selectedTab == MainTab.SUBSCRIPTIONS) Icons.Filled.Subscriptions else Icons.Outlined.Subscriptions,
                    label = stringResource(R.string.nav_subscriptions),
                    selected = selectedTab == MainTab.SUBSCRIPTIONS,
                    testTag = "nav_subscriptions",
                    onClick = { onSelectTab(MainTab.SUBSCRIPTIONS) }
                )
                // You / Profile Avatar matching screenshot's circular avatar on bottom right
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectTab(MainTab.YOU) }
                        .padding(horizontal = 8.dp)
                        .testTag("nav_you")
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(BrandRed)
                            .border(
                                width = if (selectedTab == MainTab.YOU) 2.dp else 0.dp,
                                color = if (selectedTab == MainTab.YOU) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (userAvatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = userAvatarUrl,
                                contentDescription = stringResource(R.string.nav_you),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(userInitial, color = Color.White, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.nav_you),
                        fontSize = 10.sp,
                        color = if (selectedTab == MainTab.YOU) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(25.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
