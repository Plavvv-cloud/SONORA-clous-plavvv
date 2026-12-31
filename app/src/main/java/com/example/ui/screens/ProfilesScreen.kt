package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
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
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SonoraCatalog
import com.example.model.ArtistSpotlight
import com.example.model.SonoraTrack
import com.example.model.UserProfile
import com.example.ui.components.ArtworkTile
import com.example.ui.components.SectionHeader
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesScreen(
    displayName: String,
    profile: UserProfile?,
    providerLabel: String,
    isGuest: Boolean,
    likedCount: Int,
    playlistCount: Int,
    uploadCount: Int,
    followedArtists: Set<String>,
    allTracks: List<SonoraTrack>,
    bottomContentPadding: Dp,
    onOpenMyProfile: () -> Unit,
    onOpenArtist: (ArtistSpotlight) -> Unit,
    onToggleFollow: (ArtistSpotlight) -> Unit,
    onPlayTrack: (SonoraTrack, List<SonoraTrack>) -> Unit,
) {
    val filterOptions = remember {
        listOf("All", "Following", "K-Pop", "Pop", "Hip-Hop", "Latin", "Afrobeats", "Rock", "R&B", "House", "Synthwave", "Indie")
    }
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredArtists = remember(selectedFilter, followedArtists) {
        when (selectedFilter) {
            "All" -> SonoraCatalog.artists
            "Following" -> SonoraCatalog.artists.filter { it.handle in followedArtists }
            else -> SonoraCatalog.artists.filter {
                it.genre.equals(selectedFilter, ignoreCase = true) ||
                    it.tags.any { tag -> tag.equals(selectedFilter, ignoreCase = true) }
            }
        }
    }

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_album_kpop) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
            .testTag("profiles_screen"),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Profiles",
                subtitle = "Your creator hub & global artists to follow",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // My Profile Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SonoraSurfaceElevated,
                border = BorderStroke(1.dp, SonoraCoral.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("my_profile_hero_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_album_kpop,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .align(Alignment.TopCenter)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x3308080D), SonoraSurfaceElevated)
                                )
                            )
                            .align(Alignment.TopCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(SonoraCoral, SonoraViolet, SonoraMint)))
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(SonoraVoid),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayName.firstOrNull()?.uppercase() ?: "S",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = SonoraTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = SonoraTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!isGuest) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Verified member",
                                            tint = SonoraMint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "@${profile?.artistHandle?.ifBlank { "listener" } ?: "guest"}  •  $providerLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SonoraMint
                                )
                            }
                        }

                        Text(
                            text = profile?.bio?.ifBlank { "Listening free with zero ads on Sonora." }
                                ?: "Listening free with zero ads on Sonora.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SonoraTextSecondary
                        )

                        val genres = profile?.favoriteGenres.orEmpty()
                        if (genres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                genres.take(5).forEach { g ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = SonoraViolet.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, SonoraViolet.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = g,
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ProfileStatPill("Likes", likedCount.toString(), SonoraCoral)
                            ProfileStatPill("Playlists", playlistCount.toString(), SonoraViolet)
                            ProfileStatPill("Uploads", uploadCount.toString(), SonoraMint)
                            ProfileStatPill("Following", followedArtists.size.toString(), SonoraTextPrimary)
                        }

                        Button(
                            onClick = onOpenMyProfile,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isGuest) SonoraCoral else SonoraSurfaceHighlight,
                                contentColor = if (isGuest) SonoraVoid else SonoraTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("my_profile_action_button")
                        ) {
                            Icon(
                                imageVector = if (isGuest) Icons.Rounded.Login else Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isGuest) "Sign In to Customize & Sync Profile" else "Edit Creator Profile",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Artist Directory Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Artist Profiles",
                    subtitle = "${filteredArtists.size} global creators • Tap Follow or preview their top drop",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterOptions) { option ->
                        val selected = selectedFilter == option
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = option },
                            label = {
                                Text(
                                    text = if (option == "Following") "Following (${followedArtists.size})" else option,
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
                            modifier = Modifier.testTag("profile_filter_$option")
                        )
                    }
                }
            }
        }

        if (filteredArtists.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SonoraSurfaceElevated,
                    border = BorderStroke(1.dp, SonoraOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = "Follow your favorite K-Pop, Hip-Hop, Latin, or indie artists to see them here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonoraTextSecondary,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredArtists, key = { "dir_${it.handle}" }) { artist ->
                val isFollowing = artist.handle in followedArtists
                val artistTracks = remember(artist, allTracks) {
                    allTracks.filter { it.artistName.equals(artist.name, ignoreCase = true) }
                }
                val accent = accentForArtwork(artist.artworkKey)
                val second = secondaryAccentForArtwork(artist.artworkKey)
                val displayFollowers = artist.followersCount + if (isFollowing) 1 else 0

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SonoraSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isFollowing) accent.copy(alpha = 0.5f) else SonoraOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenArtist(artist) }
                        .testTag("profile_card_${artist.handle}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(accent, second)))
                                    .padding(2.5.dp)
                            ) {
                                ArtworkTile(
                                    artworkKey = artist.artworkKey,
                                    contentDescription = "${artist.name} profile picture",
                                    cornerRadius = 50.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SonoraTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (artist.verified) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Verified artist",
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${artist.handle}  •  ${SonoraCatalog.formatFollowers(displayFollowers)} followers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SonoraMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = SonoraTextMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${artist.location}  •  ${artist.genre}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SonoraTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Text(
                            text = artist.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = SonoraTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleFollow(artist) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isFollowing) SonoraMint.copy(alpha = 0.65f) else SonoraOutline
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isFollowing) SonoraMint.copy(alpha = 0.14f) else Color.Transparent,
                                    contentColor = if (isFollowing) SonoraMint else SonoraTextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("follow_btn_${artist.handle}")
                            ) {
                                Icon(
                                    imageVector = if (isFollowing) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (artistTracks.isNotEmpty()) {
                                Button(
                                    onClick = { onPlayTrack(artistTracks.first(), artistTracks) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = SonoraVoid
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("play_artist_${artist.handle}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Play Top Drop",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    accent: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SonoraVoid.copy(alpha = 0.55f))
            .border(1.dp, SonoraOutline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SonoraTextSecondary
        )
    }
}
