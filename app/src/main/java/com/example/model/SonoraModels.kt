package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val artistHandle: String = "",
    val bio: String = "",
    val favoriteGenres: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TrackDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val artistName: String = "",
    val albumTitle: String = "",
    val genre: String = "",
    val mood: String = "",
    val durationSec: Long = 120L,
    val bpm: Long = 112L,
    val musicalKey: String = "Am",
    val synthStyle: String = "synthwave",
    val chords: List<String> = emptyList(),
    val sourceType: String = "ai_studio",
    val localUri: String = "",
    val artworkKey: String = "neon",
    val lyrics: List<String> = emptyList(),
    val favorite: Boolean = false,
    val published: Boolean = false,
    val publicTrackId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicTrackDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "public",
    val title: String = "",
    val artistName: String = "",
    val albumTitle: String = "",
    val genre: String = "",
    val mood: String = "",
    val durationSec: Long = 120L,
    val bpm: Long = 112L,
    val musicalKey: String = "Am",
    val synthStyle: String = "synthwave",
    val chords: List<String> = emptyList(),
    val sourceType: String = "ai_studio",
    val artworkKey: String = "neon",
    val lyrics: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlaylistDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val artworkKey: String = "solstice",
    val trackIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LikedTrackDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class TrackOrigin {
    CATALOG,
    UPLOAD,
    AI_STUDIO,
    COMMUNITY,
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class EqPreset(val label: String, val bassGain: Float, val midGain: Float, val airGain: Float) {
    FLAT("Studio Flat", 1.0f, 1.0f, 1.0f),
    BASS_BOOST("Deep Bass", 1.45f, 0.92f, 1.05f),
    VOCAL("Vocal Air", 0.92f, 1.28f, 1.25f),
    LATE_NIGHT("Late Night", 1.15f, 0.85f, 0.78f),
}

data class LyricLine(
    val timeSec: Int,
    val text: String,
)

data class SonoraTrack(
    val id: String,
    val ownerId: String,
    val title: String,
    val artistName: String,
    val albumTitle: String,
    val genre: String,
    val mood: String,
    val durationSec: Int,
    val bpm: Int,
    val musicalKey: String,
    val synthStyle: String,
    val chords: List<String>,
    val artworkKey: String,
    val lyrics: List<LyricLine>,
    val origin: TrackOrigin,
    val localUri: String? = null,
    val rawResName: String? = null,
    val published: Boolean = false,
    val publicTrackId: String? = null,
    val isUserOwned: Boolean = false,
)

data class ArtistSpotlight(
    val name: String,
    val handle: String,
    val bio: String,
    val genre: String,
    val artworkKey: String,
    val monthlyListenersLabel: String,
    val bannerArtworkKey: String = artworkKey,
    val location: String = "Global",
    val followersCount: Int = 128_000,
    val verified: Boolean = true,
    val tags: List<String> = emptyList(),
)

data class GeneratedSongDraft(
    val title: String,
    val artistName: String,
    val albumTitle: String,
    val genre: String,
    val mood: String,
    val durationSec: Int,
    val bpm: Int,
    val musicalKey: String,
    val synthStyle: String,
    val chords: List<String>,
    val artworkKey: String,
    val productionNote: String,
    val lyrics: List<LyricLine>,
)

data class GeneratedPlaylistDraft(
    val name: String,
    val description: String,
    val artworkKey: String,
    val recommendedTrackIds: List<String>,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data class Loading(val statusLabel: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

object LyricCodec {
    fun encode(lines: List<LyricLine>): List<String> =
        lines.take(80).map { line ->
            val sec = line.timeSec.coerceAtLeast(0)
            val mm = (sec / 60).toString().padStart(2, '0')
            val ss = (sec % 60).toString().padStart(2, '0')
            "$mm:$ss|${line.text.trim().take(200)}"
        }

    fun decode(rawLines: List<String>): List<LyricLine> =
        rawLines.mapNotNull { raw ->
            val parts = raw.split("|", limit = 2)
            if (parts.size == 2) {
                val timeParts = parts[0].trim().split(":")
                val seconds = if (timeParts.size == 2) {
                    (timeParts[0].toIntOrNull() ?: 0) * 60 + (timeParts[1].toIntOrNull() ?: 0)
                } else {
                    0
                }
                val text = parts[1].trim()
                if (text.isNotEmpty()) LyricLine(seconds, text) else null
            } else {
                val clean = raw.trim()
                if (clean.isNotEmpty()) LyricLine(0, clean) else null
            }
        }.sortedBy { it.timeSec }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return "$m:${s.toString().padStart(2, '0')}"
    }
}

fun TrackDocument.toSonoraTrack(): SonoraTrack = SonoraTrack(
    id = id,
    ownerId = userId,
    title = title,
    artistName = artistName,
    albumTitle = albumTitle,
    genre = genre,
    mood = mood.ifBlank { "Atmospheric" },
    durationSec = durationSec.toInt().coerceIn(10, 900),
    bpm = bpm.toInt().coerceIn(50, 220),
    musicalKey = musicalKey.ifBlank { "Am" },
    synthStyle = synthStyle.ifBlank { "synthwave" },
    chords = chords.ifEmpty { listOf("Am", "F", "C", "G") },
    artworkKey = artworkKey.ifBlank { "neon" },
    lyrics = LyricCodec.decode(lyrics),
    origin = if (sourceType == "upload") TrackOrigin.UPLOAD else TrackOrigin.AI_STUDIO,
    localUri = localUri.takeIf { it.isNotBlank() },
    published = published,
    publicTrackId = publicTrackId.takeIf { it.isNotBlank() },
    isUserOwned = true,
)

fun PublicTrackDocument.toSonoraTrack(currentUserId: String): SonoraTrack = SonoraTrack(
    id = "pub_$id",
    ownerId = userId,
    title = title,
    artistName = artistName,
    albumTitle = albumTitle,
    genre = genre,
    mood = mood.ifBlank { "Community" },
    durationSec = durationSec.toInt().coerceIn(10, 900),
    bpm = bpm.toInt().coerceIn(50, 220),
    musicalKey = musicalKey.ifBlank { "Am" },
    synthStyle = synthStyle.ifBlank { "synthwave" },
    chords = chords.ifEmpty { listOf("Am", "F", "C", "G") },
    artworkKey = artworkKey.ifBlank { "velvet" },
    lyrics = LyricCodec.decode(lyrics),
    origin = TrackOrigin.COMMUNITY,
    published = true,
    publicTrackId = id,
    isUserOwned = userId == currentUserId,
)
