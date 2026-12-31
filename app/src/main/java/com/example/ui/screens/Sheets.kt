package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SonoraCatalog
import com.example.model.ArtistSpotlight
import com.example.model.PlaylistDocument
import com.example.model.SonoraTrack
import com.example.model.TrackOrigin
import com.example.model.UserProfile
import androidx.compose.foundation.layout.Box
import com.example.model.LyricCodec
import com.example.ui.components.ArtworkTile
import com.example.ui.components.accentForArtwork
import com.example.ui.components.secondaryAccentForArtwork
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SonoraCoral
import com.example.ui.theme.SonoraMint
import com.example.ui.theme.SonoraOutline
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraSurfaceHighlight
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import com.example.ui.theme.SonoraViolet
import com.example.ui.theme.SonoraVoid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: SonoraTrack,
    playlists: List<PlaylistDocument>,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onAddToPlaylist: (PlaylistDocument) -> Unit,
    onGenerateLyrics: () -> Unit,
    onPublish: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var showPlaylistPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SonoraSurfaceElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkTile(
                    artworkKey = track.artworkKey,
                    contentDescription = track.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleLarge, color = SonoraTextPrimary)
                    Text("${track.artistName} • ${track.genre}", style = MaterialTheme.typography.bodySmall, color = SonoraTextSecondary)
                }
            }
            HorizontalDivider(color = SonoraOutline, modifier = Modifier.padding(vertical = 6.dp))

            if (showPlaylistPicker) {
                Text("Add to Playlist", style = MaterialTheme.typography.titleMedium, color = SonoraMint)
                if (playlists.isEmpty()) {
                    Text(
                        "Create a playlist in Library first to save tracks there.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SonoraTextSecondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    playlists.forEach { pl ->
                        SheetActionRow(
                            icon = Icons.Rounded.PlaylistAdd,
                            label = pl.name,
                            subtitle = "${pl.trackIds.size} tracks",
                            tint = SonoraCoral,
                            onClick = {
                                onAddToPlaylist(pl)
                                onDismiss()
                            }
                        )
                    }
                }
            } else {
                SheetActionRow(Icons.Rounded.PlayArrow, "Play Now", tint = SonoraMint) {
                    onPlayNow()
                    onDismiss()
                }
                SheetActionRow(Icons.Rounded.PlaylistAdd, "Add to Playlist", tint = SonoraCoral) {
                    showPlaylistPicker = true
                }
                if (track.isUserOwned && track.origin != TrackOrigin.CATALOG) {
                    SheetActionRow(Icons.Rounded.AutoAwesome, "Generate Synced Lyrics with AI", tint = SonoraViolet) {
                        onGenerateLyrics()
                        onDismiss()
                    }
                    if (!track.published && track.origin != TrackOrigin.COMMUNITY) {
                        SheetActionRow(Icons.Rounded.Public, "Publish Free to Community Drops", tint = SonoraMint) {
                            onPublish()
                            onDismiss()
                        }
                    }
                }
                SheetActionRow(Icons.Rounded.Share, "Share Track", tint = SonoraTextPrimary) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Listen to \"${track.title}\" by ${track.artistName} on Sonora — free & zero ads.")
                    }
                    context.startActivity(Intent.createChooser(intent, "Share track"))
                    onDismiss()
                }
                if (track.isUserOwned && track.origin != TrackOrigin.CATALOG) {
                    SheetActionRow(Icons.Rounded.DeleteOutline, "Delete Track", tint = SonoraCoral) {
                        onDelete()
                        onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(label, style = MaterialTheme.typography.titleMedium, color = SonoraTextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SonoraTextSecondary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArtistSpotlightSheet(
    artist: ArtistSpotlight,
    artistTracks: List<SonoraTrack>,
    isFollowing: Boolean = false,
    onToggleFollow: () -> Unit = {},
    onDismiss: () -> Unit,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
) {
    val accent = accentForArtwork(artist.artworkKey)
    val second = secondaryAccentForArtwork(artist.artworkKey)
    val followerTotal = artist.followersCount + if (isFollowing) 1 else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SonoraSurfaceElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                ArtworkTile(
                    artworkKey = artist.bannerArtworkKey,
                    contentDescription = "${artist.name} banner",
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth().height(112.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x2208080D), Color(0xCC08080D))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accent, second)))
                            .padding(2.5.dp)
                    ) {
                        ArtworkTile(
                            artworkKey = artist.artworkKey,
                            contentDescription = artist.name,
                            cornerRadius = 50.dp,
                            modifier = Modifier.size(63.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                artist.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SonoraTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (artist.verified) {
                                Icon(Icons.Rounded.Verified, "Verified artist", tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "${artist.handle}  •  ${SonoraCatalog.formatFollowers(followerTotal)} followers",
                            style = MaterialTheme.typography.labelMedium,
                            color = SonoraMint
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.LocationOn, null, tint = SonoraTextSecondary, modifier = Modifier.size(15.dp))
                Text(
                    "${artist.location}  •  ${artist.monthlyListenersLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SonoraTextSecondary
                )
            }

            Text(artist.bio, style = MaterialTheme.typography.bodyMedium, color = SonoraTextSecondary)

            if (artist.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    artist.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = SonoraTextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleFollow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isFollowing) SonoraMint.copy(alpha = 0.7f) else SonoraOutline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isFollowing) SonoraMint.copy(alpha = 0.14f) else Color.Transparent,
                        contentColor = if (isFollowing) SonoraMint else SonoraTextPrimary
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sheet_follow_button")
                ) {
                    Icon(
                        if (isFollowing) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                        null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFollowing) "Following" else "Follow", fontWeight = FontWeight.Bold)
                }
                if (artistTracks.isNotEmpty()) {
                    Button(
                        onClick = {
                            onPlayTrack(artistTracks.first(), artistTracks)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SonoraVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All (${artistTracks.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }

            artistTracks.forEach { track ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SonoraSurfaceHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onPlayTrack(track, artistTracks)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ArtworkTile(
                            artworkKey = track.artworkKey,
                            contentDescription = track.title,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(46.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = SonoraTextPrimary)
                            Text(
                                "${track.albumTitle} • ${track.bpm} BPM • ${LyricCodec.formatDuration(track.durationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, "Play ${track.title}", tint = accent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(
    profile: UserProfile?,
    fallbackName: String,
    email: String?,
    providerLabel: String = "Google",
    isGuest: Boolean = false,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, handle: String, bio: String, genres: List<String>) -> Unit,
    onSignOut: () -> Unit,
    onSignInClick: () -> Unit = onSignOut,
) {
    var name by remember(profile) { mutableStateOf(profile?.displayName?.ifBlank { fallbackName } ?: fallbackName) }
    var handle by remember(profile) { mutableStateOf(profile?.artistHandle ?: "sonoralistener") }
    var bio by remember(profile) { mutableStateOf(profile?.bio ?: "Free music listener & creator on Sonora.") }
    var selectedGenres by remember(profile) {
        mutableStateOf(profile?.favoriteGenres?.toSet() ?: setOf("Synthwave", "Lo-Fi"))
    }
    val allGenres = remember { SonoraCatalog.genres.filterNot { it == "All" } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SonoraSurfaceElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isGuest) {
                Text("Guest Mode", style = MaterialTheme.typography.headlineMedium, color = SonoraTextPrimary)
                Text(
                    "Free listening active  •  Not synced to cloud",
                    style = MaterialTheme.typography.labelMedium,
                    color = SonoraMint
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SonoraSurfaceHighlight,
                    border = BorderStroke(1.dp, SonoraOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDone, null, tint = SonoraCoral, modifier = Modifier.size(20.dp))
                            Text(
                                "Unlock Cloud Sync (Free)",
                                style = MaterialTheme.typography.titleMedium,
                                color = SonoraTextPrimary
                            )
                        }
                        Text(
                            "Sign in with Google or a social account to keep your playlists, liked tracks, uploads, and AI compositions synced across devices — and publish free to Community Drops.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SonoraTextSecondary
                        )
                    }
                }
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SonoraCoral, contentColor = SonoraVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_prompt_sign_in_button")
                ) {
                    Icon(Icons.Rounded.Login, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign In or Create Account", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, SonoraOutline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Keep Listening as Guest", color = SonoraTextPrimary)
                }
                return@Column
            }
            Text("Creator Profile", style = MaterialTheme.typography.headlineMedium, color = SonoraTextPrimary)
            val accountLine = if (!email.isNullOrBlank()) "$providerLabel  •  $email" else "Connected via $providerLabel"
            Text(accountLine, style = MaterialTheme.typography.labelMedium, color = SonoraMint)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display name") },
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
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it },
                label = { Text("Artist handle") },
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
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SonoraCoral,
                    unfocusedBorderColor = SonoraOutline,
                    focusedTextColor = SonoraTextPrimary,
                    unfocusedTextColor = SonoraTextPrimary,
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Favorite Genres", style = MaterialTheme.typography.titleSmall, color = SonoraTextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                allGenres.forEach { g ->
                    val chosen = g in selectedGenres
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedGenres = if (chosen) selectedGenres - g else selectedGenres + g
                        },
                        label = { Text(g) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SonoraViolet,
                            selectedLabelColor = SonoraTextPrimary,
                            containerColor = SonoraSurfaceHighlight,
                            labelColor = SonoraTextSecondary
                        ),
                        border = null
                    )
                }
            }

            Button(
                onClick = { onSave(name, handle, bio, selectedGenres.toList()) },
                enabled = !isSaving && name.isNotBlank() && handle.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SonoraCoral, contentColor = SonoraVoid),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_button")
            ) {
                Text(if (isSaving) "Saving..." else "Save Profile", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, SonoraCoral.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = SonoraCoral, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = SonoraCoral)
            }
        }
    }
}
