package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EqPreset
import com.example.model.LyricCodec
import com.example.model.RepeatMode as TrackRepeatMode
import com.example.model.SonoraTrack
import com.example.model.TrackOrigin
import com.example.ui.components.ArtworkTile
import com.example.ui.components.SpectrumVisualizer
import com.example.ui.components.accentForArtwork
import com.example.ui.components.secondaryAccentForArtwork
import com.example.ui.theme.SonoraCoral
import com.example.ui.theme.SonoraMint
import com.example.ui.theme.SonoraOutline
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraSurfaceHighlight
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import com.example.ui.theme.SonoraViolet
import com.example.ui.theme.SonoraVoid
import com.example.ui.viewmodel.PlayerUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    isLiked: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectEq: (EqPreset) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayFromQueue: (SonoraTrack) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
    onGenerateLyrics: (SonoraTrack) -> Unit,
    onArtistClick: (String) -> Unit = {},
) {
    BackHandler(onBack = onDismiss)

    val track = playerState.currentTrack ?: return
    val playback = playerState.playback
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Artwork, 1 = Lyrics, 2 = Queue
    var showAudioSheet by remember { mutableStateOf(false) }

    val primaryAccent by animateColorAsState(accentForArtwork(track.artworkKey), label = "np_primary")
    val secondaryAccent by animateColorAsState(secondaryAccentForArtwork(track.artworkKey), label = "np_secondary")

    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragMs by remember { mutableFloatStateOf(0f) }

    val totalDurationMs = playback.durationMs.coerceAtLeast(track.durationSec * 1000L)
    val currentPosMs = if (isDraggingSlider) sliderDragMs.toLong() else playback.positionMs.coerceIn(0L, totalDurationMs)
    val currentSec = (currentPosMs / 1000L).toInt()

    val pulseTransition = rememberInfiniteTransition(label = "np_pulse")
    val artScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.038f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "art_pulse"
    )
    val haloRotation by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_rot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        primaryAccent.copy(alpha = 0.42f),
                        secondaryAccent.copy(alpha = 0.22f),
                        SonoraVoid,
                        SonoraVoid
                    )
                )
            )
            .testTag("now_playing_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("np_collapse_button")) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = SonoraTextPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            playback.isLocalFile -> "LOCAL AUDIO • LOSSLESS"
                            playback.isPreRecorded -> "PRE-RECORDED MASTER • STEREO"
                            else -> "LIVE SYNTH ENGINE • AD-FREE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SonoraMint,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = track.albumTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SonoraTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showAudioSheet = true },
                    modifier = Modifier.testTag("np_audio_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Equalizer, speed, and sleep timer",
                        tint = SonoraTextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Switcher: Artwork / Lyrics / Queue
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("Player", "Lyrics", "Queue")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Color(0x44FFFFFF),
                            activeContentColor = SonoraTextPrimary,
                            inactiveContainerColor = Color(0x22000000),
                            inactiveContentColor = SonoraTextSecondary,
                            activeBorderColor = Color.White.copy(alpha = 0.25f),
                            inactiveBorderColor = Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.testTag("np_tab_$idx")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Stage Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (activeTab) {
                    0 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .aspectRatio(1f)
                            ) {
                                // Rotating holographic neon halo behind cover art
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            rotationZ = if (playback.isPlaying) haloRotation else 0f
                                            val glowScale = if (playback.isPlaying) artScale * 1.02f else 0.96f
                                            scaleX = glowScale
                                            scaleY = glowScale
                                        }
                                        .clip(RoundedCornerShape(32.dp))
                                        .background(
                                            Brush.sweepGradient(
                                                listOf(
                                                    primaryAccent.copy(alpha = 0.72f),
                                                    secondaryAccent.copy(alpha = 0.72f),
                                                    SonoraMint.copy(alpha = 0.55f),
                                                    primaryAccent.copy(alpha = 0.72f),
                                                )
                                            )
                                        )
                                )
                                ArtworkTile(
                                    artworkKey = track.artworkKey,
                                    contentDescription = "${track.title} album art",
                                    cornerRadius = 26.dp,
                                    modifier = Modifier
                                        .fillMaxSize(0.95f)
                                        .graphicsLayer {
                                            val s = if (playback.isPlaying) artScale else 0.96f
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .shadow(22.dp, RoundedCornerShape(26.dp), spotColor = primaryAccent)
                                )
                            }

                            SpectrumVisualizer(
                                levels = playback.spectrum,
                                primaryColor = primaryAccent,
                                secondaryColor = secondaryAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .padding(horizontal = 8.dp)
                            )

                            // Live single-line synced lyric peek
                            val activeLyric = track.lyrics.lastOrNull { it.timeSec <= currentSec }
                            if (activeLyric != null) {
                                Text(
                                    text = activeLyric.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SonoraTextPrimary.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeTab = 1 }
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    1 -> {
                        SyncedLyricsPane(
                            track = track,
                            currentSec = currentSec,
                            accent = primaryAccent,
                            onSeekSec = { onSeek(it * 1000L) },
                            onGenerateLyrics = { onGenerateLyrics(track) }
                        )
                    }

                    else -> {
                        QueueAndSpecsPane(
                            track = track,
                            queue = playerState.queue,
                            onPlayTrack = onPlayFromQueue,
                            onRemoveFromQueue = onRemoveFromQueue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Track Info & Like Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SonoraTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artistName}  •  ${track.genre}  •  ${track.bpm} BPM",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraMint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onArtistClick(track.artistName) }
                            .padding(vertical = 2.dp)
                    )
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.testTag("np_like_button")) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Remove like" else "Like song",
                        tint = if (isLiked) SonoraCoral else SonoraTextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Seek Slider & Mono Timestamps
            Slider(
                value = currentPosMs.toFloat(),
                onValueChange = {
                    isDraggingSlider = true
                    sliderDragMs = it
                },
                onValueChangeFinished = {
                    onSeek(sliderDragMs.toLong())
                    isDraggingSlider = false
                },
                valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = SonoraTextPrimary,
                    activeTrackColor = primaryAccent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("np_seek_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = LyricCodec.formatDuration((currentPosMs / 1000L).toInt()),
                    style = MaterialTheme.typography.labelMedium,
                    color = SonoraTextSecondary
                )
                Text(
                    text = LyricCodec.formatDuration((totalDurationMs / 1000L).toInt()),
                    style = MaterialTheme.typography.labelMedium,
                    color = SonoraTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("np_shuffle_button")) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Toggle shuffle",
                        tint = if (playerState.shuffleEnabled) SonoraMint else SonoraTextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.testTag("np_prev_button")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = SonoraTextPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("np_play_pause_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(primaryAccent, secondaryAccent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = SonoraVoid,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("np_next_button")) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = SonoraTextPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("np_repeat_button")) {
                    val icon = if (playerState.repeatMode == TrackRepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else Icons.Rounded.Repeat
                    Icon(
                        imageVector = icon,
                        contentDescription = "Cycle repeat mode",
                        tint = if (playerState.repeatMode != TrackRepeatMode.OFF) SonoraMint else SonoraTextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Bottom Utility Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = { activeTab = if (activeTab == 1) 0 else 1 },
                    modifier = Modifier.testTag("np_lyrics_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Synchronized lyrics",
                        tint = if (activeTab == 1) primaryAccent else SonoraTextSecondary
                    )
                }
                IconButton(
                    onClick = onAddToPlaylist,
                    modifier = Modifier.testTag("np_add_playlist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = SonoraTextSecondary
                    )
                }
                IconButton(
                    onClick = { activeTab = if (activeTab == 2) 0 else 2 },
                    modifier = Modifier.testTag("np_queue_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "Upcoming queue",
                        tint = if (activeTab == 2) primaryAccent else SonoraTextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Listening to \"${track.title}\" by ${track.artistName} on Sonora — free, zero-ad music."
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share track"))
                    },
                    modifier = Modifier.testTag("np_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share song",
                        tint = SonoraTextSecondary
                    )
                }
            }
        }
    }

    if (showAudioSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            containerColor = SonoraSurfaceElevated,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Sound Engine & Sleep Timer", style = MaterialTheme.typography.headlineMedium, color = SonoraTextPrimary)

                Text("Equalizer Preset", style = MaterialTheme.typography.titleSmall, color = SonoraTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EqPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = playback.eqPreset == preset,
                            onClick = { onSelectEq(preset) },
                            label = { Text(preset.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonoraCoral,
                                selectedLabelColor = SonoraVoid,
                                containerColor = SonoraSurfaceHighlight,
                                labelColor = SonoraTextPrimary
                            ),
                            border = null
                        )
                    }
                }

                Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = SonoraTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                        FilterChip(
                            selected = playback.playbackSpeed == spd,
                            onClick = { onSelectSpeed(spd) },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonoraMint,
                                selectedLabelColor = SonoraVoid,
                                containerColor = SonoraSurfaceHighlight,
                                labelColor = SonoraTextPrimary
                            ),
                            border = null
                        )
                    }
                }

                Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, color = SonoraTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                        FilterChip(
                            selected = playerState.sleepTimerMinutes == mins,
                            onClick = { onSetSleepTimer(mins) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonoraViolet,
                                selectedLabelColor = SonoraTextPrimary,
                                containerColor = SonoraSurfaceHighlight,
                                labelColor = SonoraTextPrimary
                            ),
                            border = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsPane(
    track: SonoraTrack,
    currentSec: Int,
    accent: Color,
    onSeekSec: (Int) -> Unit,
    onGenerateLyrics: () -> Unit,
) {
    if (track.lyrics.isEmpty()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(Icons.Rounded.Lyrics, null, tint = SonoraViolet, modifier = Modifier.size(48.dp))
            Text("No synced lyrics yet", style = MaterialTheme.typography.titleLarge, color = SonoraTextPrimary)
            Text(
                "Tap below to generate synchronized lyrics for this track with Sonora AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = SonoraTextSecondary,
                textAlign = TextAlign.Center
            )
            if (track.isUserOwned && track.origin != TrackOrigin.CATALOG) {
                Button(
                    onClick = onGenerateLyrics,
                    colors = ButtonDefaults.buttonColors(containerColor = SonoraViolet, contentColor = SonoraTextPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate Synced Lyrics")
                }
            }
        }
        return
    }

    val activeIndex = track.lyrics.indexOfLast { it.timeSec <= currentSec }.coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex in track.lyrics.indices) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        itemsIndexed(track.lyrics) { index, line ->
            val isCurrent = index == activeIndex
            val isPast = index < activeIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCurrent) accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSeekSec(line.timeSec) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LyricCodec.formatDuration(line.timeSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrent) accent else SonoraTextMuted,
                    modifier = Modifier.width(42.dp)
                )
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (isCurrent) 22.sp else 18.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        isCurrent -> SonoraTextPrimary
                        isPast -> SonoraTextSecondary.copy(alpha = 0.65f)
                        else -> SonoraTextMuted
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueueAndSpecsPane(
    track: SonoraTrack,
    queue: List<SonoraTrack>,
    onPlayTrack: (SonoraTrack) -> Unit,
    onRemoveFromQueue: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0x4411111A),
                border = BorderStroke(1.dp, SonoraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AUDIO CONSOLE SPECS", style = MaterialTheme.typography.labelSmall, color = SonoraMint)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpecBadge("KEY ${track.musicalKey}")
                        SpecBadge("${track.bpm} BPM")
                        SpecBadge(track.mood.uppercase())
                        SpecBadge(track.synthStyle.uppercase())
                    }
                    if (track.chords.isNotEmpty()) {
                        Text(
                            text = "Progression: ${track.chords.joinToString("  →  ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SonoraTextSecondary
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Up Next (${queue.size})",
                style = MaterialTheme.typography.titleMedium,
                color = SonoraTextPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(queue, key = { "q_${it.id}" }) { item ->
            val current = item.id == track.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (current) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { onPlayTrack(item) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkTile(
                    artworkKey = item.artworkKey,
                    contentDescription = item.title,
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (current) SonoraCoral else SonoraTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = SonoraTextSecondary,
                        maxLines = 1
                    )
                }
                if (!current) {
                    IconButton(onClick = { onRemoveFromQueue(item.id) }) {
                        Icon(Icons.Rounded.Close, "Remove from queue", tint = SonoraTextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SonoraSurfaceHighlight
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = SonoraTextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
