package com.example.data

import android.util.Log
import com.example.model.GeneratedPlaylistDraft
import com.example.model.GeneratedSongDraft
import com.example.model.LyricLine
import com.example.model.SonoraTrack
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "SonoraAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class SonoraAiRepository {

    private val songSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Original song title, evocative and concise"),
            "artistName" to Schema.string(description = "Creative artist or project name"),
            "albumTitle" to Schema.string(description = "Single or album title"),
            "genre" to Schema.enumeration(
                values = listOf("Synthwave", "Lo-Fi", "Ambient", "R&B", "House", "Indie"),
                description = "Primary musical genre"
            ),
            "mood" to Schema.string(description = "One or two word emotional mood"),
            "bpm" to Schema.integer(description = "Tempo in BPM between 68 and 155"),
            "musicalKey" to Schema.string(description = "Musical key such as Am, F, C, Dm, Em, Fm, G"),
            "synthStyle" to Schema.enumeration(
                values = listOf("synthwave", "lofi", "ambient", "rnb", "house", "indie", "cyberpunk"),
                description = "Synthesizer arrangement style"
            ),
            "chords" to Schema.array(
                items = Schema.string(description = "Chord symbol like Am, F, C, G, Dm, Bb, Em, D, Ab, Eb, Db, Bm, A"),
                description = "4 to 8 chord symbols forming a lush progression"
            ),
            "artworkKey" to Schema.enumeration(
                values = listOf("neon", "solstice", "velvet", "pulse", "ember", "horizon"),
                description = "Matching cover art theme key"
            ),
            "productionNote" to Schema.string(description = "Short studio production description for the listener"),
            "lyrics" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeSec" to Schema.integer(description = "Timestamp in seconds when this line starts"),
                        "text" to Schema.string(description = "Original poetic lyric line"),
                    )
                ),
                description = "8 to 14 synchronized timestamped lyric lines"
            )
        )
    )

    private val lyricsSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeSec" to Schema.integer(description = "Timestamp in seconds"),
                        "text" to Schema.string(description = "Lyric line"),
                    )
                ),
                description = "8 to 14 synchronized lyric lines paced across the track duration"
            )
        )
    )

    private val playlistSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Memorable playlist title"),
            "description" to Schema.string(description = "Poetic 1-sentence playlist description"),
            "artworkKey" to Schema.enumeration(
                values = listOf("neon", "solstice", "velvet", "pulse", "ember", "horizon"),
                description = "Best matching artwork theme"
            ),
            "trackIds" to Schema.array(
                items = Schema.string(description = "Exact track ID chosen from the provided catalog list"),
                description = "3 to 6 track IDs from the provided list"
            )
        )
    )

    private fun songConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = songSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun lyricsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = lyricsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun playlistConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = playlistSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySongModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = songConfig(ThinkingLevel.LOW))
    }
    private val fallbackSongModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = songConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryLyricsModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = lyricsConfig(ThinkingLevel.LOW))
    }
    private val fallbackLyricsModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = lyricsConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryPlaylistModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = playlistConfig(ThinkingLevel.LOW))
    }
    private val fallbackPlaylistModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = playlistConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateSong(
        userPrompt: String,
        preferredGenre: String,
        clipMode: Boolean,
        targetBpm: Int,
        defaultArtistName: String,
    ): GeneratedSongDraft {
        val durationSec = if (clipMode) 30 else 128
        val lyricCount = if (clipMode) "4 to 6" else "9 to 13"
        val prompt = """
            You are Sonora AI Music Studio, an extraordinary music composer and lyricist.
            Compose an original, memorable track inspired by this listener prompt:
            "$userPrompt"

            Constraints:
            - Preferred genre: $preferredGenre (match closely unless prompt clearly asks for another)
            - Target duration: $durationSec seconds (${if (clipMode) "30-second loop" else "full-length track"})
            - Target tempo around: $targetBpm BPM
            - Default artist persona suggestion (you may adapt creatively): $defaultArtistName
            - Provide 4 to 8 lush chords using standard symbols (e.g., Am, F, C, G, Dm, Em, Bb, D, A, Bm, Fm, Db, Ab, Eb)
            - Provide $lyricCount poetic, vivid, original synchronized lyric lines with evenly paced timeSec values from 0 up to ${durationSec - 6}.
            - No copyright infringement, no real celebrity artist names.
        """.trimIndent()

        val rawJson = runWithFallback(primarySongModel, fallbackSongModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI Studio returned an empty song response.")

        val obj = JSONObject(rawJson)
        val chordsArray = obj.optJSONArray("chords")
        val chords = buildList {
            if (chordsArray != null) {
                for (i in 0 until chordsArray.length()) {
                    val c = chordsArray.optString(i).trim()
                    if (c.isNotEmpty()) add(c.take(16))
                }
            }
        }.ifEmpty { listOf("Am", "F", "C", "G") }.take(8)

        val lyricsArray = obj.optJSONArray("lyrics")
        val lyrics = buildList {
            if (lyricsArray != null) {
                for (i in 0 until lyricsArray.length()) {
                    val lineObj = lyricsArray.optJSONObject(i) ?: continue
                    val text = lineObj.optString("text").trim()
                    val t = lineObj.optInt("timeSec", i * (durationSec / 10)).coerceIn(0, durationSec - 2)
                    if (text.isNotEmpty()) add(LyricLine(t, text.take(200)))
                }
            }
        }.sortedBy { it.timeSec }

        return GeneratedSongDraft(
            title = obj.optString("title", "Neon Horizon").trim().ifBlank { "Neon Horizon" }.take(120),
            artistName = obj.optString("artistName", defaultArtistName).trim().ifBlank { defaultArtistName }.take(80),
            albumTitle = obj.optString("albumTitle", "AI Studio Session").trim().ifBlank { "AI Studio Session" }.take(100),
            genre = obj.optString("genre", preferredGenre).trim().ifBlank { preferredGenre },
            mood = obj.optString("mood", "Atmospheric").trim().ifBlank { "Atmospheric" }.take(60),
            durationSec = durationSec,
            bpm = obj.optInt("bpm", targetBpm).coerceIn(60, 180),
            musicalKey = obj.optString("musicalKey", "Am").trim().ifBlank { "Am" }.take(16),
            synthStyle = obj.optString("synthStyle", "synthwave").trim().lowercase(),
            chords = chords,
            artworkKey = obj.optString("artworkKey", "neon").trim().lowercase(),
            productionNote = obj.optString("productionNote", "Crafted in Sonora AI Studio with spatial synth layers.").trim(),
            lyrics = lyrics,
        )
    }

    suspend fun generateSyncedLyrics(
        title: String,
        artistName: String,
        genre: String,
        mood: String,
        durationSec: Int,
    ): List<LyricLine> {
        val safeDuration = durationSec.coerceIn(20, 600)
        val prompt = """
            Write 10 original, evocative synchronized lyric lines for this song:
            Title: "$title"
            Artist: "$artistName"
            Genre: $genre
            Mood: $mood
            Duration: $safeDuration seconds

            Distribute timeSec evenly from 0 to ${safeDuration - 8}. Make every line singable, modern, and vivid.
        """.trimIndent()

        val rawJson = runWithFallback(primaryLyricsModel, fallbackLyricsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned empty lyrics.")

        val obj = JSONObject(rawJson)
        val linesArray = obj.optJSONArray("lines") ?: throw IllegalStateException("Missing lyrics lines.")
        return buildList {
            for (i in 0 until linesArray.length()) {
                val item = linesArray.optJSONObject(i) ?: continue
                val text = item.optString("text").trim()
                val t = item.optInt("timeSec", i * (safeDuration / 10)).coerceIn(0, safeDuration - 2)
                if (text.isNotEmpty()) add(LyricLine(t, text.take(200)))
            }
        }.sortedBy { it.timeSec }
    }

    suspend fun curatePlaylist(
        moodPrompt: String,
        availableTracks: List<SonoraTrack>,
    ): GeneratedPlaylistDraft {
        val catalogSummary = availableTracks.take(40).joinToString("\n") {
            "- id=${it.id} | \"${it.title}\" by ${it.artistName} | genre=${it.genre} | mood=${it.mood} | ${it.bpm} BPM"
        }
        val prompt = """
            You are Sonora's taste curator. Build an unforgettable playlist for this vibe:
            "$moodPrompt"

            Available tracks:
            $catalogSummary

            Choose 3 to 6 EXACT track IDs from the list above that best fit the requested vibe and flow well together.
        """.trimIndent()

        val rawJson = runWithFallback(primaryPlaylistModel, fallbackPlaylistModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty playlist.")

        val obj = JSONObject(rawJson)
        val validIds = availableTracks.map { it.id }.toSet()
        val idsArray = obj.optJSONArray("trackIds")
        val picked = buildList {
            if (idsArray != null) {
                for (i in 0 until idsArray.length()) {
                    val id = idsArray.optString(i).trim()
                    if (id in validIds) add(id)
                }
            }
        }.distinct().ifEmpty { availableTracks.take(4).map { it.id } }

        return GeneratedPlaylistDraft(
            name = obj.optString("name", "Sonora Mix").trim().ifBlank { "Sonora Mix" }.take(80),
            description = obj.optString("description", "Curated seamlessly for your mood.").trim().take(240),
            artworkKey = obj.optString("artworkKey", "velvet").trim().lowercase(),
            recommendedTrackIds = picked,
        )
    }
}
