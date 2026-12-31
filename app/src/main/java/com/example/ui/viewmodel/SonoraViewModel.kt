package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackSnapshot
import com.example.audio.SonoraAudioEngine
import com.example.data.SonoraAiRepository
import com.example.data.SonoraCatalog
import com.example.data.SonoraRepository
import com.example.model.AiTaskState
import com.example.model.EqPreset
import com.example.model.GeneratedPlaylistDraft
import com.example.model.GeneratedSongDraft
import com.example.model.LyricLine
import com.example.model.PlaylistDocument
import com.example.model.RepeatMode
import com.example.model.SonoraTrack
import com.example.model.TrackOrigin
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.toSonoraTrack
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SonoraViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class PlayerUiState(
    val currentTrack: SonoraTrack? = null,
    val queue: List<SonoraTrack> = emptyList(),
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val sleepTimerMinutes: Int? = null,
    val playback: AudioPlaybackSnapshot = AudioPlaybackSnapshot(),
    val recentlyPlayedIds: List<String> = listOf("cat_kpop_01", "cat_kpop_02", "cat_hh_01", "cat_lat_01"),
)

class SonoraViewModel(
    private val repository: SonoraRepository?,
    private val aiRepository: SonoraAiRepository,
    appContext: Context,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    val isGuest: Boolean = false,
) : ViewModel() {

    private val audioEngine = SonoraAudioEngine(
        context = appContext.applicationContext,
        onTrackCompleted = { onTrackFinished() }
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val prefs = appContext.applicationContext.getSharedPreferences("sonora_social_prefs", Context.MODE_PRIVATE)
    private val _followedArtists = MutableStateFlow(
        prefs.getStringSet("followed_artists", setOf("@lunax_official", "@hanaseoulwave"))?.toSet()
            ?: setOf("@lunax_official", "@hanaseoulwave")
    )
    val followedArtistsState: StateFlow<Set<String>> = _followedArtists.asStateFlow()

    private val _queue = MutableStateFlow(SonoraCatalog.tracks)
    private val _currentTrack = MutableStateFlow<SonoraTrack?>(null)
    private val _shuffleEnabled = MutableStateFlow(false)
    private val _repeatMode = MutableStateFlow(RepeatMode.ALL)
    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    private val _recentlyPlayed = MutableStateFlow(listOf("cat_kpop_01", "cat_kpop_02", "cat_hh_01", "cat_lat_01"))
    private var sleepTimerJob: Job? = null

    val playerState: StateFlow<PlayerUiState> = combine(
        _currentTrack,
        _queue,
        _shuffleEnabled,
        _repeatMode,
        combine(_sleepTimerMinutes, audioEngine.state, _recentlyPlayed) { sleep, audio, recent ->
            Triple(sleep, audio, recent)
        }
    ) { track, queue, shuffle, repeat, extras ->
        PlayerUiState(
            currentTrack = track,
            queue = queue,
            shuffleEnabled = shuffle,
            repeatMode = repeat,
            sleepTimerMinutes = extras.first,
            playback = extras.second,
            recentlyPlayedIds = extras.third,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = PlayerUiState(queue = SonoraCatalog.tracks)
    )

    private fun Throwable.unwrapFirestoreOrRethrow(): Throwable {
        val firestoreError = generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && this is CancellationException) throw this
        return firestoreError ?: this
    }

    private val _guestUserTracks = MutableStateFlow<List<SonoraTrack>>(emptyList())
    private val _guestPlaylists = MutableStateFlow<List<PlaylistDocument>>(emptyList())
    private val _guestLikedIds = MutableStateFlow<Set<String>>(emptySet())

    private val guestProfile = UserProfile(
        userId = currentUserId,
        displayName = initialDisplayName,
        artistHandle = "guest",
        bio = "Listening free in Guest Mode. Sign in anytime to sync playlists and publish tracks.",
        favoriteGenres = listOf("Synthwave", "Lo-Fi", "Indie"),
    )

    val profileState: StateFlow<UiState<UserProfile?>> = if (isGuest || repository == null) {
        MutableStateFlow<UiState<UserProfile?>>(UiState.Success(guestProfile)).asStateFlow()
    } else {
        repository.observeProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val root = error.unwrapFirestoreOrRethrow()
                Log.w(TAG, "Profile observe failed", root)
                emit(UiState.Error(root.message ?: "Unable to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val userTracksState: StateFlow<UiState<List<SonoraTrack>>> = if (isGuest || repository == null) {
        _guestUserTracks
            .map<List<SonoraTrack>, UiState<List<SonoraTrack>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyList())
            )
    } else {
        repository.observeUserTracks(currentUserId)
            .map<List<com.example.model.TrackDocument>, UiState<List<SonoraTrack>>> { docs ->
                UiState.Success(docs.map { it.toSonoraTrack() })
            }
            .catch { error ->
                val root = error.unwrapFirestoreOrRethrow()
                Log.w(TAG, "User tracks observe failed", root)
                emit(UiState.Error(root.message ?: "Unable to load your uploads"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val communityTracksState: StateFlow<UiState<List<SonoraTrack>>> = if (isGuest || repository == null) {
        MutableStateFlow<UiState<List<SonoraTrack>>>(UiState.Success(emptyList())).asStateFlow()
    } else {
        repository.observePublicTracks(currentUserId)
            .map<List<com.example.model.PublicTrackDocument>, UiState<List<SonoraTrack>>> { docs ->
                UiState.Success(docs.map { it.toSonoraTrack(currentUserId) })
            }
            .catch { error ->
                val root = error.unwrapFirestoreOrRethrow()
                Log.w(TAG, "Community tracks observe failed", root)
                emit(UiState.Error(root.message ?: "Unable to load community feed"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val playlistsState: StateFlow<UiState<List<PlaylistDocument>>> = if (isGuest || repository == null) {
        _guestPlaylists
            .map<List<PlaylistDocument>, UiState<List<PlaylistDocument>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Success(emptyList())
            )
    } else {
        repository.observePlaylists(currentUserId)
            .map<List<PlaylistDocument>, UiState<List<PlaylistDocument>>> { UiState.Success(it) }
            .catch { error ->
                val root = error.unwrapFirestoreOrRethrow()
                Log.w(TAG, "Playlists observe failed", root)
                emit(UiState.Error(root.message ?: "Unable to load playlists"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val likedIdsState: StateFlow<Set<String>> = if (isGuest || repository == null) {
        _guestLikedIds.asStateFlow()
    } else {
        repository.observeLikedIds(currentUserId)
            .catch { error ->
                val root = error.unwrapFirestoreOrRethrow()
                Log.w(TAG, "Likes observe failed", root)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptySet()
            )
    }

    val allTracks: StateFlow<List<SonoraTrack>> = combine(
        userTracksState,
        communityTracksState
    ) { userState, communityState ->
        val own = (userState as? UiState.Success)?.data.orEmpty()
        val ownPublicIds = own.mapNotNull { it.publicTrackId }.toSet()
        val community = (communityState as? UiState.Success)?.data.orEmpty()
            .filterNot { it.publicTrackId in ownPublicIds }
        own + community + SonoraCatalog.tracks
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SonoraCatalog.tracks
    )

    // AI Studio states
    private val _songGenState = MutableStateFlow<AiTaskState<GeneratedSongDraft>>(AiTaskState.Idle)
    val songGenState: StateFlow<AiTaskState<GeneratedSongDraft>> = _songGenState.asStateFlow()

    private val _lyricsGenState = MutableStateFlow<AiTaskState<List<LyricLine>>>(AiTaskState.Idle)
    val lyricsGenState: StateFlow<AiTaskState<List<LyricLine>>> = _lyricsGenState.asStateFlow()

    private val _playlistGenState = MutableStateFlow<AiTaskState<GeneratedPlaylistDraft>>(AiTaskState.Idle)
    val playlistGenState: StateFlow<AiTaskState<GeneratedPlaylistDraft>> = _playlistGenState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        val repo = repository
        if (!isGuest && repo != null) {
            viewModelScope.launch {
                val result = repo.ensureProfile(currentUserId, initialDisplayName, initialEmail)
                if (result.isFailure) {
                    Log.w(TAG, "ensureProfile warning: ${result.exceptionOrNull()?.message}")
                }
            }
        }
    }

    // --- Playback Controls ---

    fun playTrack(track: SonoraTrack, newQueue: List<SonoraTrack>? = null) {
        if (!newQueue.isNullOrEmpty()) {
            _queue.value = newQueue
        } else if (_queue.value.none { it.id == track.id }) {
            _queue.value = listOf(track) + _queue.value
        }
        _currentTrack.value = track
        _recentlyPlayed.value = (listOf(track.id) + _recentlyPlayed.value.filterNot { it == track.id }).take(10)
        audioEngine.playTrack(track)
    }

    fun togglePlayPause() {
        val current = _currentTrack.value
        if (current == null) {
            val first = _queue.value.firstOrNull() ?: SonoraCatalog.tracks.first()
            playTrack(first, _queue.value.ifEmpty { SonoraCatalog.tracks })
        } else {
            audioEngine.togglePlayPause()
        }
    }

    fun seekTo(positionMs: Long) {
        audioEngine.seekTo(positionMs)
    }

    fun skipNext() {
        val queue = _queue.value.ifEmpty { SonoraCatalog.tracks }
        val current = _currentTrack.value
        if (queue.isEmpty()) return
        val next = if (_shuffleEnabled.value && queue.size > 1) {
            queue.filterNot { it.id == current?.id }.random()
        } else {
            val idx = queue.indexOfFirst { it.id == current?.id }
            if (idx == -1 || idx + 1 >= queue.size) queue.first() else queue[idx + 1]
        }
        playTrack(next, queue)
    }

    fun skipPrevious() {
        val playback = audioEngine.state.value
        if (playback.positionMs > 4000L) {
            audioEngine.seekTo(0L)
            return
        }
        val queue = _queue.value.ifEmpty { SonoraCatalog.tracks }
        val current = _currentTrack.value
        if (queue.isEmpty()) return
        val idx = queue.indexOfFirst { it.id == current?.id }
        val prev = if (idx <= 0) queue.last() else queue[idx - 1]
        playTrack(prev, queue)
    }

    fun toggleShuffle() {
        _shuffleEnabled.value = !_shuffleEnabled.value
        emitToast(if (_shuffleEnabled.value) "Shuffle enabled" else "Shuffle off")
    }

    fun cycleRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        audioEngine.setPlaybackSpeed(speed)
    }

    fun setEqPreset(preset: EqPreset) {
        audioEngine.setEqPreset(preset)
        emitToast("EQ: ${preset.label}")
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        _sleepTimerMinutes.value = minutes
        if (minutes != null) {
            emitToast("Sleep timer set for $minutes min")
            sleepTimerJob = viewModelScope.launch {
                delay(minutes * 60_000L)
                audioEngine.togglePlayPause()
                _sleepTimerMinutes.value = null
                emitToast("Sleep timer paused playback")
            }
        } else {
            emitToast("Sleep timer off")
        }
    }

    fun removeFromQueue(trackId: String) {
        val updated = _queue.value.filterNot { it.id == trackId }
        _queue.value = updated
    }

    private fun onTrackFinished() {
        when (_repeatMode.value) {
            RepeatMode.ONE -> _currentTrack.value?.let { audioEngine.playTrack(it, 0L) }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                val queue = _queue.value
                val idx = queue.indexOfFirst { it.id == _currentTrack.value?.id }
                if (idx != -1 && idx + 1 < queue.size) {
                    playTrack(queue[idx + 1], queue)
                }
            }
        }
    }

    fun stopPlaybackForSignOut() {
        sleepTimerJob?.cancel()
        audioEngine.stop()
    }

    fun toggleFollowArtist(handle: String, artistName: String) {
        val current = _followedArtists.value
        val updated = if (handle in current) {
            emitToast("Unfollowed $artistName")
            current - handle
        } else {
            emitToast("Following $artistName")
            current + handle
        }
        _followedArtists.value = updated
        prefs.edit().putStringSet("followed_artists", updated).apply()
    }

    // --- Likes & Playlists ---

    fun toggleLike(trackId: String) {
        val repo = repository
        if (isGuest || repo == null) {
            val current = _guestLikedIds.value
            _guestLikedIds.value = if (trackId in current) current - trackId else current + trackId
            return
        }
        val isLiked = trackId in likedIdsState.value
        viewModelScope.launch {
            val result = repo.setTrackLiked(trackId, !isLiked)
            if (result.isFailure) {
                emitToast(result.exceptionOrNull()?.message ?: "Could not update like")
            }
        }
    }

    fun createPlaylist(name: String, description: String, artworkKey: String, trackIds: List<String> = emptyList()) {
        if (name.isBlank()) {
            emitToast("Enter a playlist name")
            return
        }
        val repo = repository
        if (isGuest || repo == null) {
            val doc = PlaylistDocument(
                id = "guest_pl_${System.currentTimeMillis()}",
                userId = currentUserId,
                name = name.trim(),
                description = description.trim(),
                artworkKey = artworkKey,
                trackIds = trackIds,
            )
            _guestPlaylists.value = listOf(doc) + _guestPlaylists.value
            emitToast("Playlist \"$name\" created (guest session)")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.createPlaylist(name, description, artworkKey, trackIds)
            _isSaving.value = false
            if (result.isSuccess) {
                emitToast("Playlist \"$name\" created")
            } else {
                emitToast(result.exceptionOrNull()?.message ?: "Could not create playlist")
            }
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistDocument, trackId: String) {
        if (trackId in playlist.trackIds) {
            emitToast("Already in ${playlist.name}")
            return
        }
        val repo = repository
        if (isGuest || repo == null) {
            _guestPlaylists.value = _guestPlaylists.value.map {
                if (it.id == playlist.id) it.copy(trackIds = it.trackIds + trackId) else it
            }
            emitToast("Added to ${playlist.name}")
            return
        }
        viewModelScope.launch {
            val updated = playlist.trackIds + trackId
            val result = repo.updatePlaylistTracks(playlist.id, updated)
            if (result.isSuccess) {
                emitToast("Added to ${playlist.name}")
            } else {
                emitToast(result.exceptionOrNull()?.message ?: "Failed to update playlist")
            }
        }
    }

    fun removeTrackFromPlaylist(playlist: PlaylistDocument, trackId: String) {
        val repo = repository
        if (isGuest || repo == null) {
            _guestPlaylists.value = _guestPlaylists.value.map {
                if (it.id == playlist.id) it.copy(trackIds = it.trackIds.filterNot { id -> id == trackId }) else it
            }
            return
        }
        viewModelScope.launch {
            val updated = playlist.trackIds.filterNot { it == trackId }
            val result = repo.updatePlaylistTracks(playlist.id, updated)
            if (result.isFailure) {
                emitToast(result.exceptionOrNull()?.message ?: "Failed to remove track")
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        val repo = repository
        if (isGuest || repo == null) {
            _guestPlaylists.value = _guestPlaylists.value.filterNot { it.id == playlistId }
            emitToast("Playlist deleted")
            return
        }
        viewModelScope.launch {
            val result = repo.deletePlaylist(playlistId)
            if (result.isSuccess) {
                emitToast("Playlist deleted")
            } else {
                emitToast(result.exceptionOrNull()?.message ?: "Could not delete playlist")
            }
        }
    }

    // --- Uploads, Publishing & Profile ---

    fun saveUploadedTrack(
        title: String,
        artistName: String,
        albumTitle: String,
        genre: String,
        mood: String,
        durationSec: Int,
        bpm: Int,
        artworkKey: String,
        localUri: String?,
        lyrics: List<LyricLine>,
        publishToCommunity: Boolean,
        onSaved: (SonoraTrack) -> Unit = {},
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            emitToast("Please enter a track title")
            return
        }
        val track = SonoraTrack(
            id = "temp_${System.currentTimeMillis()}",
            ownerId = currentUserId,
            title = cleanTitle,
            artistName = artistName.trim().ifBlank { "Independent Artist" },
            albumTitle = albumTitle.trim().ifBlank { "Single" },
            genre = genre,
            mood = mood.ifBlank { "Original" },
            durationSec = durationSec.coerceIn(10, 900),
            bpm = bpm.coerceIn(50, 220),
            musicalKey = "Am",
            synthStyle = when (genre.lowercase()) {
                "lo-fi" -> "lofi"
                "ambient" -> "ambient"
                "r&b" -> "rnb"
                "house" -> "house"
                "indie" -> "indie"
                else -> "synthwave"
            },
            chords = listOf("Am", "F", "C", "G"),
            artworkKey = artworkKey,
            lyrics = lyrics,
            origin = TrackOrigin.UPLOAD,
            localUri = localUri,
            published = publishToCommunity,
            isUserOwned = true,
        )
        val repo = repository
        if (isGuest || repo == null) {
            val localTrack = track.copy(
                id = "guest_up_${System.currentTimeMillis()}",
                published = false,
            )
            _guestUserTracks.value = listOf(localTrack) + _guestUserTracks.value
            emitToast(
                if (publishToCommunity) "Saved for this session — sign in to publish free!"
                else "Added for this guest session!"
            )
            onSaved(localTrack)
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.saveUserTrack(track, publishToCommunity)
            _isSaving.value = false
            result.onSuccess { docId ->
                val savedTrack = track.copy(id = docId)
                emitToast(
                    if (publishToCommunity) "Uploaded & shared free with the world!"
                    else "Saved to your free library!"
                )
                onSaved(savedTrack)
            }.onFailure { err ->
                emitToast(err.message ?: "Upload failed")
            }
        }
    }

    fun saveAiDraftTrack(draft: GeneratedSongDraft, publishToCommunity: Boolean) {
        val track = SonoraTrack(
            id = "temp_ai_${System.currentTimeMillis()}",
            ownerId = currentUserId,
            title = draft.title,
            artistName = draft.artistName,
            albumTitle = draft.albumTitle,
            genre = draft.genre,
            mood = draft.mood,
            durationSec = draft.durationSec,
            bpm = draft.bpm,
            musicalKey = draft.musicalKey,
            synthStyle = draft.synthStyle,
            chords = draft.chords,
            artworkKey = draft.artworkKey,
            lyrics = draft.lyrics,
            origin = TrackOrigin.AI_STUDIO,
            published = publishToCommunity,
            isUserOwned = true,
        )
        val repo = repository
        if (isGuest || repo == null) {
            val localTrack = track.copy(
                id = "guest_ai_${System.currentTimeMillis()}",
                published = false,
            )
            _guestUserTracks.value = listOf(localTrack) + _guestUserTracks.value
            playTrack(localTrack)
            emitToast(
                if (publishToCommunity) "Saved for this session — sign in to publish!"
                else "Saved to your guest session!"
            )
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.saveUserTrack(track, publishToCommunity)
            _isSaving.value = false
            result.onSuccess { docId ->
                playTrack(track.copy(id = docId))
                emitToast(
                    if (publishToCommunity) "Published to Sonora Community!"
                    else "Saved to your AI Studio tracks!"
                )
            }.onFailure { err ->
                emitToast(err.message ?: "Could not save AI track")
            }
        }
    }

    fun previewAiDraft(draft: GeneratedSongDraft) {
        val preview = SonoraTrack(
            id = "preview_${draft.title.hashCode()}",
            ownerId = currentUserId,
            title = draft.title,
            artistName = draft.artistName,
            albumTitle = draft.albumTitle,
            genre = draft.genre,
            mood = draft.mood,
            durationSec = draft.durationSec,
            bpm = draft.bpm,
            musicalKey = draft.musicalKey,
            synthStyle = draft.synthStyle,
            chords = draft.chords,
            artworkKey = draft.artworkKey,
            lyrics = draft.lyrics,
            origin = TrackOrigin.AI_STUDIO,
            isUserOwned = true,
        )
        playTrack(preview)
    }

    fun publishTrack(track: SonoraTrack) {
        val repo = repository
        if (isGuest || repo == null) {
            emitToast("Sign in to publish tracks to Community Drops")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.publishExistingTrack(track)
            _isSaving.value = false
            if (result.isSuccess) {
                emitToast("Shared free in Community Drops!")
            } else {
                emitToast(result.exceptionOrNull()?.message ?: "Publish failed")
            }
        }
    }

    fun deleteTrack(track: SonoraTrack) {
        val repo = repository
        if (isGuest || repo == null) {
            _guestUserTracks.value = _guestUserTracks.value.filterNot { it.id == track.id }
            if (_currentTrack.value?.id == track.id) {
                audioEngine.stop()
                _currentTrack.value = null
            }
            emitToast("Removed \"${track.title}\"")
            return
        }
        viewModelScope.launch {
            val result = repo.deleteUserTrack(track)
            if (result.isSuccess) {
                if (_currentTrack.value?.id == track.id) {
                    audioEngine.stop()
                    _currentTrack.value = null
                }
                emitToast("Removed \"${track.title}\"")
            } else {
                emitToast(result.exceptionOrNull()?.message ?: "Could not delete track")
            }
        }
    }

    fun updateProfile(
        displayName: String,
        artistHandle: String,
        bio: String,
        favoriteGenres: List<String>,
        onSuccess: () -> Unit,
    ) {
        val repo = repository
        if (isGuest || repo == null) {
            emitToast("Sign in to save a creator profile")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repo.updateProfile(displayName, artistHandle, bio, favoriteGenres)
            _isSaving.value = false
            result.onSuccess {
                emitToast("Profile saved")
                onSuccess()
            }.onFailure { err ->
                emitToast(err.message ?: "Could not update profile")
            }
        }
    }

    // --- AI Studio Actions ---

    fun generateSong(prompt: String, genre: String, clipMode: Boolean, bpm: Int) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            _songGenState.value = AiTaskState.Error("Describe the vibe, story, or sound you want to compose.")
            return
        }
        val artistDefault = (profileState.value as? UiState.Success)?.data?.displayName ?: "Sonora Creator"
        viewModelScope.launch {
            _songGenState.value = AiTaskState.Loading(
                if (clipMode) "Composing 30s loop, chords & lyrics..." else "Composing full song, chords & synced lyrics..."
            )
            try {
                val draft = aiRepository.generateSong(clean, genre, clipMode, bpm, artistDefault)
                _songGenState.value = AiTaskState.Success(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Song generation failed", e)
                _songGenState.value = AiTaskState.Error(e.localizedMessage ?: "AI Studio could not compose right now.")
            }
        }
    }

    fun clearSongDraft() {
        _songGenState.value = AiTaskState.Idle
    }

    fun generateLyricsForUpload(
        title: String,
        artistName: String,
        genre: String,
        mood: String,
        durationSec: Int,
        onGenerated: (List<LyricLine>) -> Unit,
    ) {
        if (title.isBlank()) {
            emitToast("Add a track title first so AI can write lyrics")
            return
        }
        viewModelScope.launch {
            _lyricsGenState.value = AiTaskState.Loading("Writing synchronized lyrics...")
            try {
                val lines = aiRepository.generateSyncedLyrics(title, artistName, genre, mood, durationSec)
                _lyricsGenState.value = AiTaskState.Success(lines)
                onGenerated(lines)
                emitToast("Synced lyrics generated!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lyrics generation failed", e)
                _lyricsGenState.value = AiTaskState.Error(e.localizedMessage ?: "Lyrics generation failed.")
            }
        }
    }

    fun generateAndAttachLyrics(track: SonoraTrack) {
        if (!track.isUserOwned || track.origin == TrackOrigin.CATALOG) return
        viewModelScope.launch {
            emitToast("Generating synced lyrics for \"${track.title}\"...")
            try {
                val lines = aiRepository.generateSyncedLyrics(
                    track.title, track.artistName, track.genre, track.mood, track.durationSec
                )
                val repo = repository
                if (isGuest || repo == null) {
                    _guestUserTracks.value = _guestUserTracks.value.map {
                        if (it.id == track.id) it.copy(lyrics = lines) else it
                    }
                    if (_currentTrack.value?.id == track.id) {
                        _currentTrack.value = track.copy(lyrics = lines)
                    }
                    emitToast("Synced lyrics generated!")
                } else {
                    val res = repo.updateTrackLyrics(track, lines)
                    if (res.isSuccess) {
                        if (_currentTrack.value?.id == track.id) {
                            _currentTrack.value = track.copy(lyrics = lines)
                        }
                        emitToast("Synced lyrics saved!")
                    } else {
                        emitToast(res.exceptionOrNull()?.message ?: "Failed to save lyrics")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Track lyrics attach failed", e)
                emitToast(e.localizedMessage ?: "Could not generate lyrics")
            }
        }
    }

    fun curatePlaylistWithAi(moodPrompt: String) {
        val clean = moodPrompt.trim()
        if (clean.isBlank()) {
            _playlistGenState.value = AiTaskState.Error("Describe a mood, setting, or activity first.")
            return
        }
        viewModelScope.launch {
            _playlistGenState.value = AiTaskState.Loading("Curating your perfect mix...")
            try {
                val draft = aiRepository.curatePlaylist(clean, allTracks.value)
                _playlistGenState.value = AiTaskState.Success(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Playlist curation failed", e)
                _playlistGenState.value = AiTaskState.Error(e.localizedMessage ?: "Playlist curation failed.")
            }
        }
    }

    fun clearPlaylistDraft() {
        _playlistGenState.value = AiTaskState.Idle
    }

    private fun emitToast(message: String) {
        _events.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
        audioEngine.release()
    }
}
