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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SonoraCatalog
import com.example.model.ArtistSpotlight
import com.example.model.SonoraTrack
import com.example.ui.components.ArtworkTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackOriginBadge
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.SonoraCoral
import com.example.ui.theme.SonoraMint
import com.example.ui.theme.SonoraOutline
import com.example.ui.theme.SonoraSurfaceElevated
import com.example.ui.theme.SonoraSurfaceHighlight
import com.example.ui.theme.SonoraTextPrimary
import com.example.ui.theme.SonoraTextSecondary
import com.example.ui.theme.SonoraViolet
import com.example.ui.theme.SonoraVoid

@Composable
fun HomeScreen(
    displayName: String,
    allTracks: List<SonoraTrack>,
    communityTracks: List<SonoraTrack>,
    recentlyPlayedIds: List<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIds: Set<String>,
    bottomContentPadding: Dp,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
    onToggleLike: (String) -> Unit,
    onTrackMore: (SonoraTrack) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenArtist: (ArtistSpotlight) -> Unit,
    onOpenProfile: () -> Unit,
) {
    var selectedGenre by remember { mutableStateOf("All") }
    val filteredTracks = remember(selectedGenre, allTracks) {
        SonoraCatalog.tracksForGenre(selectedGenre, allTracks)
    }
    val recentTracks = remember(recentlyPlayedIds, allTracks) {
        recentlyPlayedIds.mapNotNull { id -> allTracks.find { it.id == id } }.ifEmpty { allTracks.take(4) }
    }
    val featuredTrack = allTracks.firstOrNull() ?: SonoraCatalog.tracks.first()
    val kpopTracks = remember(allTracks) {
        allTracks.filter { it.genre.equals("K-Pop", ignoreCase = true) }
    }
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_album_kpop) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
            .testTag("home_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Brand & User Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SONORA",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                letterSpacing = 3.sp,
                                brush = Brush.horizontalGradient(listOf(SonoraCoral, SonoraViolet))
                            )
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SonoraMint.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SonoraMint.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "AD-FREE",
                                style = MaterialTheme.typography.labelSmall,
                                color = SonoraMint,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Welcome back, ${displayName.substringBefore(" ").ifBlank { "Listener" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraTextSecondary
                    )
                }

                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("profile_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SonoraCoral, SonoraViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.titleMedium,
                            color = SonoraVoid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Full-bleed Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SonoraSurfaceElevated,
                border = BorderStroke(1.dp, SonoraOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(216.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_album_kpop,
                        contentDescription = "Featured hero banner",
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xEE08080D),
                                        Color(0xBB08080D),
                                        Color(0x3308080D),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = SonoraMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PRE-RECORDED  •  K-POP & MORE  •  FREE",
                                style = MaterialTheme.typography.labelSmall,
                                color = SonoraMint
                            )
                        }

                        Column {
                            Text(
                                text = "No limits.\nJust music.",
                                style = MaterialTheme.typography.displayMedium,
                                color = SonoraTextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Real stereo hits, K-Pop, Hip-Hop, Latin, Afrobeats, Profiles & AI Studio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlayTrack(featuredTrack, allTracks) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SonoraCoral,
                                    contentColor = SonoraVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hero_play_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play Now", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onOpenStudio,
                                border = BorderStroke(1.dp, SonoraViolet.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x8811111A),
                                    contentColor = SonoraTextPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hero_studio_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    null,
                                    tint = SonoraViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Studio", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // K-Pop Spotlight Carousel
        if (kpopTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionHeader(
                            title = "K-Pop Spotlight",
                            subtitle = "Pre-recorded Seoul-inspired electropop & velvet R&B",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x33FF4DA6),
                            border = BorderStroke(1.dp, Color(0x88FF4DA6))
                        ) {
                            Text(
                                text = "HOT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF85C2),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(kpopTracks, key = { "kpop_${it.id}" }) { track ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SonoraSurfaceElevated,
                                border = BorderStroke(1.dp, Color(0x55FF4DA6)),
                                modifier = Modifier
                                    .width(248.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onPlayTrack(track, kpopTracks) }
                                    .testTag("kpop_card_${track.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkTile(
                                        artworkKey = track.artworkKey,
                                        contentDescription = "${track.title} artwork",
                                        cornerRadius = 14.dp,
                                        isPlaying = currentTrackId == track.id && isPlaying,
                                        modifier = Modifier.size(68.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SonoraTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artistName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SonoraTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${track.albumTitle} • ${track.bpm} BPM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF22D3EE)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Jump Back In Horizontal Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Jump Back In",
                    subtitle = "Instant zero-ad playback with synchronized lyrics",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentTracks, key = { "rec_${it.id}" }) { track ->
                        Column(
                            modifier = Modifier
                                .width(150.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onPlayTrack(track, recentTracks) }
                                .testTag("recent_card_${track.id}")
                        ) {
                            Box {
                                ArtworkTile(
                                    artworkKey = track.artworkKey,
                                    contentDescription = "${track.title} album art",
                                    cornerRadius = 18.dp,
                                    isPlaying = currentTrackId == track.id && isPlaying,
                                    modifier = Modifier.size(150.dp)
                                )
                                TrackOriginBadge(
                                    origin = track.origin,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (currentTrackId == track.id) SonoraCoral else SonoraTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artistName,
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Community Drops (live Firestore public tracks!)
        if (communityTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionHeader(
                            title = "Community Drops",
                            subtitle = "Free uploads & AI tracks shared by listeners",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = SonoraCoral,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(communityTracks.take(12), key = { "comm_${it.id}" }) { track ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SonoraSurfaceElevated,
                                border = BorderStroke(1.dp, SonoraOutline),
                                modifier = Modifier
                                    .width(220.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onPlayTrack(track, communityTracks) }
                                    .testTag("community_card_${track.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkTile(
                                        artworkKey = track.artworkKey,
                                        contentDescription = "${track.title} artwork",
                                        cornerRadius = 12.dp,
                                        isPlaying = currentTrackId == track.id && isPlaying,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SonoraTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artistName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SonoraTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.genre} • ${track.bpm} BPM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SonoraMint
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Discover Artists
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Discover Artists",
                    subtitle = "Independent creators streaming free on Sonora",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(SonoraCatalog.artists, key = { it.handle }) { artist ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(108.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenArtist(artist) }
                                .padding(vertical = 4.dp)
                                .testTag("artist_card_${artist.handle}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(SonoraCoral, SonoraViolet)))
                                    .padding(2.dp)
                            ) {
                                ArtworkTile(
                                    artworkKey = artist.artworkKey,
                                    contentDescription = "${artist.name} portrait",
                                    cornerRadius = 50.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = SonoraTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = artist.genre,
                                style = MaterialTheme.typography.labelSmall,
                                color = SonoraTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Genre Filter Chips + Free Stream Feed
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "All Free Tracks",
                        subtitle = "${filteredTracks.size} songs ready to play",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (filteredTracks.isNotEmpty()) {
                                val shuffled = filteredTracks.shuffled()
                                onPlayTrack(shuffled.first(), shuffled)
                            }
                        },
                        modifier = Modifier.testTag("shuffle_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle all tracks",
                            tint = SonoraCoral
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SonoraCatalog.genres) { genre ->
                        val selected = selectedGenre == genre
                        FilterChip(
                            selected = selected,
                            onClick = { selectedGenre = genre },
                            label = {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonoraCoral,
                                selectedLabelColor = SonoraVoid,
                                containerColor = SonoraSurfaceHighlight,
                                labelColor = SonoraTextPrimary
                            ),
                            border = null,
                            modifier = Modifier.testTag("genre_chip_$genre")
                        )
                    }
                }
            }
        }

        items(filteredTracks, key = { "feed_${it.id}" }) { track ->
            TrackRowCard(
                track = track,
                isCurrent = currentTrackId == track.id,
                isPlaying = isPlaying,
                isLiked = track.id in likedIds,
                onPlayClick = { onPlayTrack(track, filteredTracks) },
                onLikeClick = { onToggleLike(track.id) },
                onMoreClick = { onTrackMore(track) },
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
    }
}
