package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.LyricCodec
import com.example.model.SonoraTrack
import com.example.model.TrackOrigin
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

fun accentForArtwork(artworkKey: String): Color = when (artworkKey.lowercase()) {
    "kpop" -> Color(0xFFFF4DA6)
    "kpop_night" -> Color(0xFFE879F9)
    "hiphop" -> Color(0xFFEF4444)
    "latin" -> Color(0xFF2DD4BF)
    "afro" -> Color(0xFFF59E0B)
    "pop" -> Color(0xFFF472B6)
    "rock" -> Color(0xFF818CF8)
    "neon" -> SonoraCoral
    "solstice" -> SonoraAmber
    "velvet" -> SonoraMint
    "pulse" -> SonoraViolet
    "ember" -> Color(0xFFFF7A59)
    "horizon" -> Color(0xFF60A5FA)
    else -> SonoraCoral
}

fun secondaryAccentForArtwork(artworkKey: String): Color = when (artworkKey.lowercase()) {
    "kpop" -> Color(0xFF22D3EE)
    "kpop_night" -> Color(0xFF818CF8)
    "hiphop" -> Color(0xFFF59E0B)
    "latin" -> SonoraCoral
    "afro" -> SonoraMint
    "pop" -> Color(0xFF60A5FA)
    "rock" -> Color(0xFFF97316)
    "neon" -> SonoraViolet
    "solstice" -> SonoraCoral
    "velvet" -> SonoraViolet
    "pulse" -> SonoraCoral
    "ember" -> SonoraViolet
    "horizon" -> SonoraMint
    else -> SonoraViolet
}

@Composable
fun ArtworkTile(
    artworkKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    isPlaying: Boolean = false,
) {
    val key = artworkKey.lowercase()
    val drawableRes = when (key) {
        "kpop" -> R.drawable.img_album_kpop
        "kpop_night" -> R.drawable.img_album_kpop_night
        "hiphop" -> R.drawable.img_album_hiphop
        "latin" -> R.drawable.img_album_latin
        "afro" -> R.drawable.img_album_afro
        "pop" -> R.drawable.img_album_pop
        "rock" -> R.drawable.img_album_rock
        "neon" -> R.drawable.img_album_neon
        "solstice" -> R.drawable.img_album_solstice
        "velvet" -> R.drawable.img_album_velvet
        "pulse" -> R.drawable.img_hero_pulse
        else -> null
    }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accentForArtwork(key).copy(alpha = 0.85f),
                        secondaryAccentForArtwork(key).copy(alpha = 0.85f),
                        SonoraVoid
                    )
                )
            )
    ) {
        if (drawableRes != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
            AsyncImage(
                model = drawableRes,
                contentDescription = contentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Procedural audiophile vinyl-prism artwork for ember / horizon themes
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val maxR = minOf(size.width, size.height) * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accentForArtwork(key), Color.Transparent),
                        center = Offset(size.width * 0.3f, size.height * 0.25f),
                        radius = size.width * 0.9f
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = maxR,
                    center = c,
                    style = Stroke(width = maxR * 0.08f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.25f),
                    radius = maxR * 0.65f,
                    center = c,
                    style = Stroke(width = maxR * 0.05f)
                )
                drawCircle(
                    color = SonoraVoid.copy(alpha = 0.72f),
                    radius = maxR * 0.28f,
                    center = c
                )
                drawCircle(
                    color = accentForArtwork(key),
                    radius = maxR * 0.11f,
                    center = c
                )
            }
        }

        if (isPlaying) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x5508080D)),
                contentAlignment = Alignment.Center
            ) {
                EqualizerMiniIcon(color = SonoraTextPrimary)
            }
        }
    }
}

@Composable
fun EqualizerMiniIcon(
    color: Color = SonoraCoral,
    modifier: Modifier = Modifier.size(20.dp),
) {
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val p1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val p2 by transition.animateFloat(
        initialValue = 0.92f, targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val p3 by transition.animateFloat(
        initialValue = 0.40f, targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq3"
    )
    val p4 by transition.animateFloat(
        initialValue = 0.80f, targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
        label = "eq4"
    )
    val heights = listOf(p1, p2, p3, p4)
    Canvas(modifier = modifier) {
        val barWidth = size.width / (heights.size * 1.8f)
        val gap = barWidth * 0.8f
        val startX = (size.width - (heights.size * barWidth + (heights.size - 1) * gap)) / 2f
        heights.forEachIndexed { i, h ->
            val bh = size.height * h
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + i * (barWidth + gap), size.height - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
        }
    }
}

@Composable
fun SpectrumVisualizer(
    levels: List<Float>,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (levels.isEmpty()) return@Canvas
        val barCount = levels.size
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.dp.toPx())
        val midY = size.height * 0.56f
        val brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor, SonoraMint))
        val glowBrush = Brush.horizontalGradient(
            listOf(primaryColor.copy(alpha = 0.26f), secondaryColor.copy(alpha = 0.26f), SonoraMint.copy(alpha = 0.26f))
        )
        levels.forEachIndexed { idx, raw ->
            val clamped = raw.coerceIn(0.08f, 1f)
            val upperHeight = midY * clamped
            val lowerHeight = (size.height - midY) * clamped * 0.72f
            val x = idx * (barWidth + gap)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, midY - upperHeight),
                size = Size(barWidth, upperHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
            drawRoundRect(
                brush = glowBrush,
                topLeft = Offset(x, midY + 1.dp.toPx()),
                size = Size(barWidth, lowerHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun TrackOriginBadge(origin: TrackOrigin, modifier: Modifier = Modifier) {
    val (label, color, icon) = when (origin) {
        TrackOrigin.AI_STUDIO -> Triple("AI", SonoraViolet, Icons.Rounded.AutoAwesome)
        TrackOrigin.UPLOAD -> Triple("UPLOAD", SonoraMint, Icons.Rounded.UploadFile)
        TrackOrigin.COMMUNITY -> Triple("DROP", SonoraCoral, Icons.Rounded.Public)
        TrackOrigin.CATALOG -> return
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun TrackRowCard(
    track: SonoraTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) SonoraSurfaceElevated else Color.Transparent,
        border = if (isCurrent) BorderStroke(1.dp, SonoraCoral.copy(alpha = 0.35f)) else null,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlayClick)
            .testTag("track_row_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkTile(
                artworkKey = track.artworkKey,
                contentDescription = "${track.title} cover art",
                cornerRadius = 12.dp,
                isPlaying = isCurrent && isPlaying,
                modifier = Modifier.size(54.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrent) SonoraCoral else SonoraTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TrackOriginBadge(track.origin)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${track.artistName}  •  ${track.genre}  •  ${LyricCodec.formatDuration(track.durationSec)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SonoraTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onLikeClick,
                modifier = Modifier.testTag("like_btn_${track.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Remove from liked songs" else "Like song",
                    tint = if (isLiked) SonoraCoral else SonoraTextMuted,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("more_btn_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = SonoraTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: SonoraTrack,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    isLiked: Boolean,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressTarget = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 120),
        label = "mini_progress"
    )
    val accent = accentForArtwork(track.artworkKey)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF0171724),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkTile(
                    artworkKey = track.artworkKey,
                    contentDescription = "${track.title} artwork",
                    cornerRadius = 11.dp,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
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
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("mini_like_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike current song" else "Like current song",
                        tint = if (isLiked) SonoraCoral else SonoraTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_play_pause_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accent, secondaryAccentForArtwork(track.artworkKey)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = SonoraVoid,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            // Ultra-thin glowing playback progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(SonoraOutline.copy(alpha = 0.5f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(listOf(accent, secondaryAccentForArtwork(track.artworkKey)))
                        )
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = SonoraTextPrimary,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SonoraTextSecondary
            )
        }
    }
}
