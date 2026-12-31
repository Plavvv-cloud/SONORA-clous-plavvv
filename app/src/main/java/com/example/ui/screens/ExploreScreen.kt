package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SonoraCatalog
import com.example.model.ArtistSpotlight
import com.example.model.SonoraTrack
import com.example.ui.components.ArtworkTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.SonoraAmber
import com.example.ui.theme.SonoraCoral
import com.example.ui.theme.SonoraMint
import com.example.ui.theme.SonoraOutline
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraTextMuted
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import com.example.ui.theme.SonoraViolet
import com.example.ui.theme.SonoraVoid

private data class MoodTile(
    val title: String,
    val genreFilter: String,
    val colorStart: Color,
    val colorEnd: Color,
    val icon: ImageVector,
)

private val moodTiles = listOf(
    MoodTile("K-Pop", "K-Pop", Color(0xFFFF4DA6), Color(0xFF22D3EE), Icons.Rounded.AutoAwesome),
    MoodTile("Hip-Hop", "Hip-Hop", Color(0xFFDC2626), Color(0xFFF59E0B), Icons.Rounded.Headphones),
    MoodTile("Latin", "Latin", Color(0xFF0D9488), Color(0xFFFF4D5A), Icons.Rounded.WbTwilight),
    MoodTile("Afrobeats", "Afrobeats", Color(0xFFD97706), Color(0xFF10B981), Icons.Rounded.AutoAwesome),
    MoodTile("Pop", "Pop", Color(0xFFEC4899), Color(0xFF6366F1), Icons.Rounded.WbTwilight),
    MoodTile("Rock", "Rock", Color(0xFF4F46E5), Color(0xFFF97316), Icons.Rounded.NightlightRound),
    MoodTile("Synthwave", "Synthwave", Color(0xFFFF4D5A), Color(0xFF8B5CF6), Icons.Rounded.NightlightRound),
    MoodTile("Velvet R&B", "R&B", Color(0xFFC026D3), Color(0xFFFF4D5A), Icons.Rounded.AutoAwesome),
    MoodTile("House Club", "House", Color(0xFF7C3AED), Color(0xFF06B6D4), Icons.Rounded.Headphones),
    MoodTile("Lo-Fi Focus", "Lo-Fi", Color(0xFFFF9A4D), Color(0xFF6B3FA0), Icons.Rounded.Headphones),
)

@Composable
fun ExploreScreen(
    allTracks: List<SonoraTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    bottomContentPadding: Dp,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
    onToggleLike: (String) -> Unit,
    onTrackMore: (SonoraTrack) -> Unit,
    onOpenArtist: (ArtistSpotlight) -> Unit,
) {
    var query by remember { mutableStateOf("") }

    val matchingTracks = remember(query, allTracks) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else allTracks.filter { track ->
            track.title.lowercase().contains(q) ||
                track.artistName.lowercase().contains(q) ||
                track.genre.lowercase().contains(q) ||
                track.mood.lowercase().contains(q) ||
                track.albumTitle.lowercase().contains(q) ||
                track.lyrics.any { it.text.lowercase().contains(q) }
        }
    }

    val matchingArtists = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) SonoraCatalog.artists
        else SonoraCatalog.artists.filter {
            it.name.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.bio.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
            .testTag("explore_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = "Explore",
                    subtitle = "Search tracks, artists, moods & lyrics"
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            "Search songs, artists, lyrics, genres...",
                            color = SonoraTextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = SonoraCoral)
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("clear_search_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = SonoraTextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SonoraSurfaceElevated,
                        unfocusedContainerColor = SonoraSurfaceElevated,
                        focusedBorderColor = SonoraCoral,
                        unfocusedBorderColor = SonoraOutline,
                        focusedTextColor = SonoraTextPrimary,
                        unfocusedTextColor = SonoraTextPrimary,
                        cursorColor = SonoraCoral,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }
        }

        if (query.isNotBlank()) {
            item {
                Text(
                    text = "${matchingTracks.size} track match${if (matchingTracks.size == 1) "" else "es"} for \"$query\"",
                    style = MaterialTheme.typography.titleSmall,
                    color = SonoraMint,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            if (matchingTracks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SonoraSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = SonoraTextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No matching tracks yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = SonoraTextPrimary
                            )
                            Text(
                                text = "Try another genre or compose it instantly in AI Studio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary
                            )
                        }
                    }
                }
            } else {
                items(matchingTracks, key = { "search_${it.id}" }) { track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying,
                        isLiked = track.id in likedIds,
                        onPlayClick = { onPlayTrack(track, matchingTracks) },
                        onLikeClick = { onToggleLike(track.id) },
                        onMoreClick = { onTrackMore(track) },
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        } else {
            // Mood & Genre Bento Grid
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Sound Worlds",
                        subtitle = "Tap any mood to dive straight into its frequency"
                    )
                    val rows = moodTiles.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { tile ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(98.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(tile.colorStart, tile.colorEnd)
                                            )
                                        )
                                        .clickable { query = tile.genreFilter }
                                        .padding(14.dp)
                                        .testTag("mood_tile_${tile.genreFilter}")
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .align(Alignment.BottomEnd)
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Tap to explore",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Artist Spotlights
        if (matchingArtists.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Featured Creators",
                    subtitle = "Tap an artist for bio & full catalog",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            items(matchingArtists, key = { "exp_artist_${it.handle}" }) { artist ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SonoraSurfaceElevated,
                    border = BorderStroke(1.dp, SonoraOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenArtist(artist) }
                        .testTag("explore_artist_${artist.handle}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkTile(
                            artworkKey = artist.artworkKey,
                            contentDescription = "${artist.name} artwork",
                            cornerRadius = 14.dp,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = SonoraTextPrimary
                            )
                            Text(
                                text = "${artist.genre}  •  ${artist.monthlyListenersLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SonoraAmber
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = artist.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}
