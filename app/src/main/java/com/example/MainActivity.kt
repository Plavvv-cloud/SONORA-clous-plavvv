package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.SonoraAiRepository
import com.example.data.SonoraRepository
import com.example.firebase.configureAppCheck
import com.example.model.ArtistSpotlight
import com.example.model.SonoraTrack
import com.example.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromSonora
import com.example.ui.components.MiniPlayerBar
import com.example.data.SonoraCatalog
import com.example.ui.screens.ArtistSpotlightSheet
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.ProfileSheet
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TrackOptionsSheet
import com.example.ui.theme.SonoraCoral
import com.example.ui.theme.SonoraSurface
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraSurfaceHighlight
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraVoid
import com.example.ui.theme.SonoraTheme
import com.example.ui.viewmodel.SonoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class SonoraTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("Pulse", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE("Explore", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    PROFILES("Profiles", Icons.Rounded.People, Icons.Outlined.People, "nav_profiles"),
    STUDIO("Studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_studio"),
    LIBRARY("Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            SonoraTheme {
                SonoraAppRoot()
            }
        }
    }
}

@Composable
private fun SonoraAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {
                isGuestMode = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueAsGuest = {
                isGuestMode = true
            }
        )
    } else {
        val isGuest = user == null
        val sessionKey = user?.uid ?: "guest_session"
        key(sessionKey) {
            val viewModel: SonoraViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val repo = if (user != null) {
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            SonoraRepository(db)
                        } else {
                            null
                        }
                        SonoraViewModel(
                            repository = repo,
                            aiRepository = SonoraAiRepository(),
                            appContext = app,
                            currentUserId = user?.uid ?: "guest",
                            initialDisplayName = user?.displayName ?: if (isGuest) "Guest Listener" else "Sonora Listener",
                            initialEmail = user?.email,
                            isGuest = isGuest,
                        )
                    }
                }
            )
            val providerLabel = remember(sessionKey) {
                if (user == null) {
                    "Guest"
                } else {
                    when (user.providerData.firstOrNull { it.providerId != "firebase" }?.providerId) {
                        "twitter.com" -> "X"
                        "github.com" -> "GitHub"
                        "apple.com" -> "Apple"
                        "microsoft.com" -> "Microsoft"
                        else -> "Google"
                    }
                }
            }
            SonoraMainShell(
                viewModel = viewModel,
                fallbackDisplayName = user?.displayName ?: if (isGuest) "Guest Listener" else "Sonora Listener",
                userEmail = user?.email,
                providerLabel = providerLabel,
                isGuest = isGuest,
                onExitGuestToSignIn = { isGuestMode = false },
            )
        }
    }
}

@Composable
private fun SonoraMainShell(
    viewModel: SonoraViewModel,
    fallbackDisplayName: String,
    userEmail: String?,
    providerLabel: String = "Google",
    isGuest: Boolean = false,
    onExitGuestToSignIn: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val userTracksState by viewModel.userTracksState.collectAsStateWithLifecycle()
    val communityTracksState by viewModel.communityTracksState.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIdsState.collectAsStateWithLifecycle()
    val followedArtists by viewModel.followedArtistsState.collectAsStateWithLifecycle()
    val songGenState by viewModel.songGenState.collectAsStateWithLifecycle()
    val lyricsGenState by viewModel.lyricsGenState.collectAsStateWithLifecycle()
    val playlistGenState by viewModel.playlistGenState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
    val userTracks = (userTracksState as? UiState.Success)?.data.orEmpty()
    val communityTracks = (communityTracksState as? UiState.Success)?.data.orEmpty()
    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(SonoraTab.HOME) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var selectedTrackForOptions by remember { mutableStateOf<SonoraTrack?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistSpotlight?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != SonoraTab.HOME && !showNowPlaying) {
        BackHandler { currentTab = SonoraTab.HOME }
    }

    val currentTrack = playerState.currentTrack
    val bottomPadding = if (currentTrack != null) 156.dp else 96.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = SonoraVoid,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SonoraSurfaceHighlight,
                        contentColor = SonoraTextPrimary,
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        if (currentTrack != null) {
                            MiniPlayerBar(
                                track = currentTrack,
                                isPlaying = playerState.playback.isPlaying,
                                positionMs = playerState.playback.positionMs,
                                durationMs = playerState.playback.durationMs,
                                isLiked = currentTrack.id in likedIds,
                                onExpand = { showNowPlaying = true },
                                onTogglePlay = { viewModel.togglePlayPause() },
                                onToggleLike = { viewModel.toggleLike(currentTrack.id) },
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        NavigationBar(
                            containerColor = SonoraSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            SonoraTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(tab.label, style = MaterialTheme.typography.labelSmall)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SonoraCoral,
                                        selectedTextColor = SonoraCoral,
                                        indicatorColor = SonoraCoral.copy(alpha = 0.16f),
                                        unselectedIconColor = SonoraTextMuted,
                                        unselectedTextColor = SonoraTextMuted,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .statusBarsPadding()
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = SonoraSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SonoraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SonoraCoral,
                                    selectedTextColor = SonoraCoral,
                                    indicatorColor = SonoraCoral.copy(alpha = 0.16f),
                                    unselectedIconColor = SonoraTextMuted,
                                    unselectedTextColor = SonoraTextMuted,
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        SonoraTab.HOME -> HomeScreen(
                            displayName = displayName,
                            allTracks = allTracks,
                            communityTracks = communityTracks,
                            recentlyPlayedIds = playerState.recentlyPlayedIds,
                            currentTrackId = currentTrack?.id,
                            isPlaying = playerState.playback.isPlaying,
                            likedIds = likedIds,
                            bottomContentPadding = if (isExpanded) 104.dp else bottomPadding,
                            onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onTrackMore = { selectedTrackForOptions = it },
                            onOpenStudio = { currentTab = SonoraTab.STUDIO },
                            onOpenArtist = { selectedArtist = it },
                            onOpenProfile = { showProfileSheet = true },
                        )

                        SonoraTab.EXPLORE -> ExploreScreen(
                            allTracks = allTracks,
                            currentTrackId = currentTrack?.id,
                            isPlaying = playerState.playback.isPlaying,
                            likedIds = likedIds,
                            bottomContentPadding = if (isExpanded) 104.dp else bottomPadding,
                            onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onTrackMore = { selectedTrackForOptions = it },
                            onOpenArtist = { selectedArtist = it },
                        )

                        SonoraTab.PROFILES -> ProfilesScreen(
                            displayName = displayName,
                            profile = profile,
                            providerLabel = providerLabel,
                            isGuest = isGuest,
                            likedCount = likedIds.size,
                            playlistCount = playlists.size,
                            uploadCount = userTracks.size,
                            followedArtists = followedArtists,
                            allTracks = allTracks,
                            bottomContentPadding = if (isExpanded) 104.dp else bottomPadding,
                            onOpenMyProfile = { showProfileSheet = true },
                            onOpenArtist = { selectedArtist = it },
                            onToggleFollow = { artist -> viewModel.toggleFollowArtist(artist.handle, artist.name) },
                            onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                        )

                        SonoraTab.STUDIO -> StudioScreen(
                            defaultArtistName = displayName,
                            allTracks = allTracks,
                            songGenState = songGenState,
                            lyricsGenState = lyricsGenState,
                            playlistGenState = playlistGenState,
                            isSaving = isSaving,
                            bottomContentPadding = if (isExpanded) 104.dp else bottomPadding,
                            onGenerateSong = { prompt, genre, clip, bpm ->
                                viewModel.generateSong(prompt, genre, clip, bpm)
                            },
                            onPreviewDraft = { viewModel.previewAiDraft(it) },
                            onSaveDraft = { draft, publish -> viewModel.saveAiDraftTrack(draft, publish) },
                            onGenerateLyricsForUpload = { title, artist, genre, mood, dur, cb ->
                                viewModel.generateLyricsForUpload(title, artist, genre, mood, dur, cb)
                            },
                            onSaveUpload = { title, artist, album, genre, mood, dur, bpm, artKey, uri, lyrics, pub ->
                                viewModel.saveUploadedTrack(
                                    title, artist, album, genre, mood, dur, bpm, artKey, uri, lyrics, pub
                                ) { saved -> viewModel.playTrack(saved) }
                            },
                            onCuratePlaylist = { viewModel.curatePlaylistWithAi(it) },
                            onSaveCuratedPlaylist = { draft ->
                                viewModel.createPlaylist(
                                    draft.name, draft.description, draft.artworkKey, draft.recommendedTrackIds
                                )
                                viewModel.clearPlaylistDraft()
                                currentTab = SonoraTab.LIBRARY
                            },
                        )

                        SonoraTab.LIBRARY -> LibraryScreen(
                            allTracks = allTracks,
                            userTracks = userTracks,
                            playlists = playlists,
                            likedIds = likedIds,
                            currentTrackId = currentTrack?.id,
                            isPlaying = playerState.playback.isPlaying,
                            bottomContentPadding = if (isExpanded) 104.dp else bottomPadding,
                            onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onTrackMore = { selectedTrackForOptions = it },
                            onCreatePlaylist = { n, d, a -> viewModel.createPlaylist(n, d, a) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            onRemoveTrackFromPlaylist = { pl, tid -> viewModel.removeTrackFromPlaylist(pl, tid) },
                            onOpenStudio = { currentTab = SonoraTab.STUDIO },
                        )
                    }

                    // Mini-player overlay on wide tablet/foldable screens
                    if (isExpanded && currentTrack != null) {
                        MiniPlayerBar(
                            track = currentTrack,
                            isPlaying = playerState.playback.isPlaying,
                            positionMs = playerState.playback.positionMs,
                            durationMs = playerState.playback.durationMs,
                            isLiked = currentTrack.id in likedIds,
                            onExpand = { showNowPlaying = true },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onToggleLike = { viewModel.toggleLike(currentTrack.id) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }
                }
            }
        }

        // Full-Screen Now Playing Sheet
        AnimatedVisibility(
            visible = showNowPlaying && currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            NowPlayingScreen(
                playerState = playerState,
                isLiked = currentTrack?.id in likedIds,
                onDismiss = { showNowPlaying = false },
                onTogglePlay = { viewModel.togglePlayPause() },
                onNext = { viewModel.skipNext() },
                onPrevious = { viewModel.skipPrevious() },
                onSeek = { viewModel.seekTo(it) },
                onToggleLike = { currentTrack?.let { viewModel.toggleLike(it.id) } },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onSelectEq = { viewModel.setEqPreset(it) },
                onSelectSpeed = { viewModel.setPlaybackSpeed(it) },
                onSetSleepTimer = { viewModel.setSleepTimer(it) },
                onAddToPlaylist = { selectedTrackForOptions = currentTrack },
                onPlayFromQueue = { viewModel.playTrack(it, playerState.queue) },
                onRemoveFromQueue = { viewModel.removeFromQueue(it) },
                onGenerateLyrics = { viewModel.generateAndAttachLyrics(it) },
                onArtistClick = { artistName ->
                    val found = SonoraCatalog.artists.firstOrNull { it.name.equals(artistName, ignoreCase = true) }
                    if (found != null) {
                        selectedArtist = found
                    }
                },
            )
        }
    }

    // Modal Sheets
    selectedTrackForOptions?.let { track ->
        TrackOptionsSheet(
            track = track,
            playlists = playlists,
            onDismiss = { selectedTrackForOptions = null },
            onPlayNow = { viewModel.playTrack(track) },
            onAddToPlaylist = { pl -> viewModel.addTrackToPlaylist(pl, track.id) },
            onGenerateLyrics = { viewModel.generateAndAttachLyrics(track) },
            onPublish = { viewModel.publishTrack(track) },
            onDelete = { viewModel.deleteTrack(track) },
        )
    }

    selectedArtist?.let { artist ->
        val artistTracks = remember(artist, allTracks) {
            allTracks.filter { it.artistName.equals(artist.name, ignoreCase = true) }
        }
        ArtistSpotlightSheet(
            artist = artist,
            artistTracks = artistTracks,
            isFollowing = artist.handle in followedArtists,
            onToggleFollow = { viewModel.toggleFollowArtist(artist.handle, artist.name) },
            onDismiss = { selectedArtist = null },
            onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
        )
    }

    if (showProfileSheet) {
        ProfileSheet(
            profile = profile,
            fallbackName = fallbackDisplayName,
            email = userEmail,
            providerLabel = providerLabel,
            isGuest = isGuest,
            isSaving = isSaving,
            onDismiss = { showProfileSheet = false },
            onSave = { name, handle, bio, genres ->
                viewModel.updateProfile(name, handle, bio, genres) {
                    showProfileSheet = false
                }
            },
            onSignOut = {
                showProfileSheet = false
                if (isGuest) {
                    viewModel.stopPlaybackForSignOut()
                    onExitGuestToSignIn()
                } else {
                    signOutFromSonora(
                        credentialManager = credentialManager,
                        scope = scope,
                        onBeforeSignOut = { viewModel.stopPlaybackForSignOut() }
                    )
                }
            },
            onSignInClick = {
                showProfileSheet = false
                viewModel.stopPlaybackForSignOut()
                onExitGuestToSignIn()
            }
        )
    }
}
