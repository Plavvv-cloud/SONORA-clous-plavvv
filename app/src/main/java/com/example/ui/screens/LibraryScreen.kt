package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SonoraCatalog
import com.example.model.PlaylistDocument
import com.example.model.SonoraTrack
import com.example.model.TrackOrigin
import com.example.ui.components.ArtworkTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowCard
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

private val libraryFilters = listOf("All", "Playlists", "Liked", "Uploads", "AI Studio")

@Composable
fun LibraryScreen(
    allTracks: List<SonoraTrack>,
    userTracks: List<SonoraTrack>,
    playlists: List<PlaylistDocument>,
    likedIds: Set<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
    onToggleLike: (String) -> Unit,
    onTrackMore: (SonoraTrack) -> Unit,
    onCreatePlaylist: (name: String, desc: String, artworkKey: String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrackFromPlaylist: (PlaylistDocument, String) -> Unit,
    onOpenStudio: () -> Unit,
) {
    var activeFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }

    val selectedPlaylist = playlists.find { it.id == selectedPlaylistId }
    if (selectedPlaylist != null) {
        BackHandler { selectedPlaylistId = null }
        val playlistTracks = selectedPlaylist.trackIds.mapNotNull { id -> allTracks.find { it.id == id } }
        PlaylistDetailView(
            playlist = selectedPlaylist,
            tracks = playlistTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            likedIds = likedIds,
            bottomContentPadding = bottomContentPadding,
            onBack = { selectedPlaylistId = null },
            onPlayAll = {
                if (playlistTracks.isNotEmpty()) onPlayTrack(playlistTracks.first(), playlistTracks)
            },
            onPlayTrack = { onPlayTrack(it, playlistTracks) },
            onToggleLike = onToggleLike,
            onRemoveTrack = { onRemoveTrackFromPlaylist(selectedPlaylist, it.id) },
            onDeletePlaylist = {
                onDeletePlaylist(selectedPlaylist.id)
                selectedPlaylistId = null
            }
        )
        return
    }

    val likedTracks = remember(allTracks, likedIds) { allTracks.filter { it.id in likedIds } }
    val uploadedTracks = remember(userTracks) { userTracks.filter { it.origin == TrackOrigin.UPLOAD } }
    val aiTracks = remember(userTracks) { userTracks.filter { it.origin == TrackOrigin.AI_STUDIO } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
            .testTag("library_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionHeader(
                    title = "Your Library",
                    subtitle = "${playlists.size} playlists  •  ${likedTracks.size} liked  •  ${userTracks.size} created",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SonoraCoral, contentColor = SonoraVoid),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("new_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Playlist", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(libraryFilters) { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SonoraCoral,
                            selectedLabelColor = SonoraVoid,
                            containerColor = SonoraSurfaceHighlight,
                            labelColor = SonoraTextSecondary
                        ),
                        border = null,
                        modifier = Modifier.testTag("library_filter_$filter")
                    )
                }
            }
        }

        // Liked Songs Hero Tile
        if (activeFilter == "All" || activeFilter == "Liked") {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SonoraSurfaceElevated,
                    border = BorderStroke(1.dp, SonoraCoral.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (likedTracks.isNotEmpty()) onPlayTrack(likedTracks.first(), likedTracks)
                        }
                        .testTag("liked_songs_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(SonoraCoral.copy(alpha = 0.25f), SonoraViolet.copy(alpha = 0.2f))
                                )
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(SonoraCoral, SonoraViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, null, tint = SonoraTextPrimary, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Liked Songs", style = MaterialTheme.typography.titleLarge, color = SonoraTextPrimary)
                            Text(
                                text = if (likedTracks.isEmpty()) "Tap ♥ on any track to save it here"
                                else "${likedTracks.size} ad-free favorites ready to play",
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary
                            )
                        }
                        if (likedTracks.isNotEmpty()) {
                            Icon(Icons.Rounded.PlayArrow, "Play liked songs", tint = SonoraCoral, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }

        // Playlists Section
        if (activeFilter == "All" || activeFilter == "Playlists") {
            item {
                Text(
                    text = "Playlists",
                    style = MaterialTheme.typography.titleLarge,
                    color = SonoraTextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            if (playlists.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        icon = Icons.Rounded.QueueMusic,
                        title = "No playlists yet",
                        message = "Create your own ad-free mix or ask AI Studio to curate one.",
                        actionLabel = "Create Playlist",
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(playlists, key = { "pl_${it.id}" }) { playlist ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SonoraSurfaceElevated,
                        border = BorderStroke(1.dp, SonoraOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedPlaylistId = playlist.id }
                            .testTag("playlist_card_${playlist.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkTile(
                                artworkKey = playlist.artworkKey,
                                contentDescription = playlist.name,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = SonoraTextPrimary)
                                Text(
                                    text = "${playlist.trackIds.size} tracks" +
                                        if (playlist.description.isNotBlank()) "  •  ${playlist.description}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SonoraTextSecondary,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(playlist.id) },
                                modifier = Modifier.testTag("delete_playlist_${playlist.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = SonoraTextMuted)
                            }
                        }
                    }
                }
            }
        }

        // Filtered Track Lists
        val tracksToShow = when (activeFilter) {
            "Liked" -> likedTracks
            "Uploads" -> uploadedTracks
            "AI Studio" -> aiTracks
            "All" -> userTracks
            else -> emptyList()
        }

        if (activeFilter != "Playlists") {
            val sectionTitle = when (activeFilter) {
                "Liked" -> "Liked Tracks"
                "Uploads" -> "Your Uploads"
                "AI Studio" -> "Your AI Studio Songs"
                else -> "Your Uploads & AI Creations"
            }
            item {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = SonoraTextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            if (tracksToShow.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "Nothing here yet",
                        message = if (activeFilter == "Liked") "Like any song across Sonora to build your collection."
                        else "Upload your own audio files for free or compose original music with AI.",
                        actionLabel = "Open Studio",
                        onAction = onOpenStudio
                    )
                }
            } else {
                items(tracksToShow, key = { "lib_${activeFilter}_${it.id}" }) { track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying,
                        isLiked = track.id in likedIds,
                        onPlayClick = { onPlayTrack(track, tracksToShow) },
                        onLikeClick = { onToggleLike(track.id) },
                        onMoreClick = { onTrackMore(track) },
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, artKey ->
                onCreatePlaylist(name, desc, artKey)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistDocument,
    tracks: List<SonoraTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (SonoraTrack) -> Unit,
    onToggleLike: (String) -> Unit,
    onRemoveTrack: (SonoraTrack) -> Unit,
    onDeletePlaylist: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
            .testTag("playlist_detail_view"),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to Library", tint = SonoraTextPrimary)
                }
                IconButton(onClick = onDeletePlaylist, modifier = Modifier.testTag("playlist_detail_delete_button")) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = SonoraCoral)
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ArtworkTile(
                    artworkKey = playlist.artworkKey,
                    contentDescription = playlist.name,
                    cornerRadius = 22.dp,
                    modifier = Modifier.size(164.dp)
                )
                Text(playlist.name, style = MaterialTheme.typography.headlineLarge, color = SonoraTextPrimary)
                if (playlist.description.isNotBlank()) {
                    Text(playlist.description, style = MaterialTheme.typography.bodyMedium, color = SonoraTextSecondary)
                }
                Text(
                    "${tracks.size} track${if (tracks.size == 1) "" else "s"} • Free Ad-Free Mix",
                    style = MaterialTheme.typography.labelSmall,
                    color = SonoraMint
                )
                Button(
                    onClick = onPlayAll,
                    enabled = tracks.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = SonoraCoral, contentColor = SonoraVoid),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play Playlist", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Text(
                    text = "Tap the ⋮ button on any track to add it to this playlist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SonoraTextSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                )
            }
        } else {
            items(tracks, key = { "pd_${it.id}" }) { track ->
                TrackRowCard(
                    track = track,
                    isCurrent = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isLiked = track.id in likedIds,
                    onPlayClick = { onPlayTrack(track) },
                    onLikeClick = { onToggleLike(track.id) },
                    onMoreClick = { onRemoveTrack(track) },
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SonoraSurfaceElevated,
        border = BorderStroke(1.dp, SonoraOutline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = SonoraViolet, modifier = Modifier.size(34.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = SonoraTextPrimary)
            Text(message, style = MaterialTheme.typography.bodySmall, color = SonoraTextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = SonoraSurfaceHighlight, contentColor = SonoraTextPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var artworkKey by remember { mutableStateOf(SonoraCatalog.artworkKeys.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SonoraSurfaceElevated,
        titleContentColor = SonoraTextPrimary,
        textContentColor = SonoraTextSecondary,
        title = { Text("New Playlist", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SonoraCoral,
                        unfocusedBorderColor = SonoraOutline,
                        focusedTextColor = SonoraTextPrimary,
                        unfocusedTextColor = SonoraTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SonoraCoral,
                        unfocusedBorderColor = SonoraOutline,
                        focusedTextColor = SonoraTextPrimary,
                        unfocusedTextColor = SonoraTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SonoraCatalog.artworkKeys) { key ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { artworkKey = key }
                                .padding(if (artworkKey == key) 2.dp else 0.dp)
                        ) {
                            ArtworkTile(artworkKey = key, contentDescription = key, cornerRadius = 9.dp, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, description, artworkKey) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SonoraCoral, contentColor = SonoraVoid),
                modifier = Modifier.testTag("confirm_create_playlist_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SonoraTextSecondary) }
        }
    )
}
