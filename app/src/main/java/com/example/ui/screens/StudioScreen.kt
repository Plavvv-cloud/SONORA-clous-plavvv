package com.example.ui.screens

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SonoraCatalog
import com.example.model.AiTaskState
import com.example.model.GeneratedPlaylistDraft
import com.example.model.GeneratedSongDraft
import com.example.model.LyricCodec
import com.example.model.LyricLine
import com.example.model.SonoraTrack
import com.example.ui.components.ArtworkTile
import com.example.ui.components.SectionHeader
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
fun StudioScreen(
    defaultArtistName: String,
    allTracks: List<SonoraTrack>,
    songGenState: AiTaskState<GeneratedSongDraft>,
    lyricsGenState: AiTaskState<List<LyricLine>>,
    playlistGenState: AiTaskState<GeneratedPlaylistDraft>,
    isSaving: Boolean,
    bottomContentPadding: Dp,
    onGenerateSong: (prompt: String, genre: String, clipMode: Boolean, bpm: Int) -> Unit,
    onPreviewDraft: (GeneratedSongDraft) -> Unit,
    onSaveDraft: (GeneratedSongDraft, publish: Boolean) -> Unit,
    onGenerateLyricsForUpload: (
        title: String,
        artist: String,
        genre: String,
        mood: String,
        durationSec: Int,
        onResult: (List<LyricLine>) -> Unit,
    ) -> Unit,
    onSaveUpload: (
        title: String,
        artist: String,
        album: String,
        genre: String,
        mood: String,
        durationSec: Int,
        bpm: Int,
        artworkKey: String,
        localUri: String?,
        lyrics: List<LyricLine>,
        publish: Boolean,
    ) -> Unit,
    onCuratePlaylist: (String) -> Unit,
    onSaveCuratedPlaylist: (GeneratedPlaylistDraft) -> Unit,
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = AI Song, 1 = Upload Audio, 2 = AI Playlist
    val studioGenres = remember { SonoraCatalog.genres.filterNot { it == "All" } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SonoraVoid)
            .testTag("studio_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp).let {
            PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomContentPadding)
        },
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Sonora Studio",
                subtitle = "Compose AI songs, upload your audio free, or curate mood playlists"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("AI Song", "Upload", "AI Mix")
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = modeIndex == index,
                        onClick = { modeIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = SonoraCoral,
                            activeContentColor = SonoraVoid,
                            inactiveContainerColor = SonoraSurfaceElevated,
                            inactiveContentColor = SonoraTextSecondary,
                            activeBorderColor = SonoraCoral,
                            inactiveBorderColor = SonoraOutline,
                        ),
                        modifier = Modifier.testTag("studio_tab_$index")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (modeIndex) {
            0 -> item {
                AiSongStudioSection(
                    genres = studioGenres,
                    songGenState = songGenState,
                    isSaving = isSaving,
                    onGenerate = onGenerateSong,
                    onPreview = onPreviewDraft,
                    onSave = onSaveDraft,
                )
            }
            1 -> item {
                UploadAudioSection(
                    defaultArtistName = defaultArtistName,
                    genres = studioGenres,
                    lyricsGenState = lyricsGenState,
                    isSaving = isSaving,
                    onGenerateLyrics = onGenerateLyricsForUpload,
                    onSaveUpload = onSaveUpload,
                )
            }
            else -> item {
                AiPlaylistSection(
                    allTracks = allTracks,
                    playlistGenState = playlistGenState,
                    isSaving = isSaving,
                    onCurate = onCuratePlaylist,
                    onSavePlaylist = onSaveCuratedPlaylist,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiSongStudioSection(
    genres: List<String>,
    songGenState: AiTaskState<GeneratedSongDraft>,
    isSaving: Boolean,
    onGenerate: (String, String, Boolean, Int) -> Unit,
    onPreview: (GeneratedSongDraft) -> Unit,
    onSave: (GeneratedSongDraft, Boolean) -> Unit,
) {
    var prompt by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("Synthwave") }
    var clipMode by remember { mutableStateOf(false) }
    var bpm by remember { mutableFloatStateOf(116f) }
    val inspirationPrompts = listOf(
        "Neon midnight highway drive in the rain",
        "Dreamy coastal sunrise with warm synth pads",
        "Late-night coffee shop lo-fi study beat",
        "Euphoric rooftop house anthem at golden hour",
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SonoraSurfaceElevated,
            border = BorderStroke(1.dp, SonoraOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = SonoraViolet, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Compose a playable track",
                        style = MaterialTheme.typography.titleLarge,
                        color = SonoraTextPrimary
                    )
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = {
                        Text(
                            "Describe mood, instruments, story, or scene...",
                            color = SonoraTextMuted
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SonoraVoid,
                        unfocusedContainerColor = SonoraVoid,
                        focusedBorderColor = SonoraViolet,
                        unfocusedBorderColor = SonoraOutline,
                        focusedTextColor = SonoraTextPrimary,
                        unfocusedTextColor = SonoraTextPrimary,
                        cursorColor = SonoraViolet,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_song_prompt_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    inspirationPrompts.forEach { suggestion ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SonoraSurfaceHighlight,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { prompt = suggestion }
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodySmall,
                                color = SonoraTextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text("Genre", style = MaterialTheme.typography.titleSmall, color = SonoraTextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(genres) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { selectedGenre = genre },
                            label = { Text(genre) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SonoraViolet,
                                selectedLabelColor = SonoraTextPrimary,
                                containerColor = SonoraSurfaceHighlight,
                                labelColor = SonoraTextSecondary,
                            ),
                            border = null
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (clipMode) "30-Second Loop" else "Full-Length Track",
                            style = MaterialTheme.typography.titleSmall,
                            color = SonoraTextPrimary
                        )
                        Text(
                            text = if (clipMode) "Quick rhythmic hook & short verse" else "Extended arrangement with synced lyrics",
                            style = MaterialTheme.typography.bodySmall,
                            color = SonoraTextSecondary
                        )
                    }
                    Switch(
                        checked = clipMode,
                        onCheckedChange = { clipMode = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SonoraVoid,
                            checkedTrackColor = SonoraMint,
                        ),
                        modifier = Modifier.testTag("clip_mode_switch")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tempo", style = MaterialTheme.typography.titleSmall, color = SonoraTextPrimary)
                        Text(
                            "${bpm.toInt()} BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = SonoraMint
                        )
                    }
                    Slider(
                        value = bpm,
                        onValueChange = { bpm = it },
                        valueRange = 68f..156f,
                        colors = SliderDefaults.colors(
                            thumbColor = SonoraCoral,
                            activeTrackColor = SonoraCoral,
                            inactiveTrackColor = SonoraOutline
                        )
                    )
                }

                Button(
                    onClick = { onGenerate(prompt, selectedGenre, clipMode, bpm.toInt()) },
                    enabled = songGenState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonoraCoral,
                        contentColor = SonoraVoid,
                        disabledContainerColor = SonoraSurfaceHighlight,
                        disabledContentColor = SonoraTextSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("generate_song_button")
                ) {
                    if (songGenState is AiTaskState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = SonoraTextPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(songGenState.statusLabel, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compose with AI Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Result / Error Rendering
        when (songGenState) {
            is AiTaskState.Error -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SonoraCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SonoraCoral.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = songGenState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = SonoraTextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is AiTaskState.Success -> {
                val draft = songGenState.data
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SonoraSurfaceElevated,
                    border = BorderStroke(1.dp, SonoraViolet.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generated_song_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtworkTile(
                                artworkKey = draft.artworkKey,
                                contentDescription = "${draft.title} cover art",
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI STUDIO ORIGINAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SonoraMint
                                )
                                Text(
                                    text = draft.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SonoraTextPrimary
                                )
                                Text(
                                    text = "${draft.artistName} • ${draft.genre} • ${draft.bpm} BPM • Key ${draft.musicalKey}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SonoraTextSecondary
                                )
                            }
                        }

                        Text(
                            text = draft.productionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = SonoraTextSecondary
                        )

                        // Chord Pills
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            draft.chords.forEach { chord ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SonoraViolet.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = chord,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SonoraTextPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (draft.lyrics.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SonoraVoid,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "SYNCED LYRICS PREVIEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SonoraCoral
                                    )
                                    draft.lyrics.take(5).forEach { line ->
                                        Text(
                                            text = "${LyricCodec.formatDuration(line.timeSec)}  ${line.text}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SonoraTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPreview(draft) },
                                colors = ButtonDefaults.buttonColors(containerColor = SonoraMint, contentColor = SonoraVoid),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("preview_ai_song_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { onSave(draft, false) },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SonoraOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_ai_song_button")
                            ) {
                                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Button(
                            onClick = { onSave(draft, true) },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = SonoraViolet, contentColor = SonoraTextPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("publish_ai_song_button")
                        ) {
                            Icon(Icons.Rounded.Public, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save & Publish Free to Community", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UploadAudioSection(
    defaultArtistName: String,
    genres: List<String>,
    lyricsGenState: AiTaskState<List<LyricLine>>,
    isSaving: Boolean,
    onGenerateLyrics: (String, String, String, String, Int, (List<LyricLine>) -> Unit) -> Unit,
    onSaveUpload: (String, String, String, String, String, Int, Int, String, String?, List<LyricLine>, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf(defaultArtistName) }
    var album by remember { mutableStateOf("Free Release") }
    var selectedGenre by remember { mutableStateOf("Indie") }
    var mood by remember { mutableStateOf("Atmospheric") }
    var durationSec by remember { mutableIntStateOf(165) }
    var bpm by remember { mutableFloatStateOf(110f) }
    var artworkKey by remember { mutableStateOf("solstice") }
    var publishPublic by remember { mutableStateOf(true) }
    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            pickedUri = uri
            // Extract filename
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val rawName = cursor.getString(idx)
                        pickedFileName = rawName
                        if (title.isBlank()) {
                            title = rawName.substringBeforeLast(".").replace("_", " ").replace("-", " ")
                        }
                    }
                }
            }
            // Extract duration & metadata
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { ms ->
                        durationSec = (ms / 1000L).toInt().coerceIn(10, 900)
                    }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SonoraSurfaceElevated,
        border = BorderStroke(1.dp, SonoraOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CloudUpload, null, tint = SonoraMint, modifier = Modifier.size(22.dp))
                Text("Upload Music for Free", style = MaterialTheme.typography.titleLarge, color = SonoraTextPrimary)
            }
            Text(
                text = "Import any MP3, WAV, M4A, or OGG directly from your device using Android's zero-permission picker. Zero upload fees.",
                style = MaterialTheme.typography.bodySmall,
                color = SonoraTextSecondary
            )

            // File Picker Zone
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SonoraVoid,
                border = BorderStroke(1.dp, if (pickedUri != null) SonoraMint else SonoraOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { audioPicker.launch(arrayOf("audio/*")) }
                    .testTag("pick_audio_file_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = if (pickedUri != null) SonoraMint else SonoraCoral,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pickedFileName ?: "Tap to choose an audio file",
                            style = MaterialTheme.typography.titleSmall,
                            color = SonoraTextPrimary
                        )
                        Text(
                            text = if (pickedUri != null) "Ready • ${LyricCodec.formatDuration(durationSec)}" else "MP3, WAV, FLAC, M4A, OGG",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pickedUri != null) SonoraMint else SonoraTextMuted
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Track title") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("upload_title_input")
            )
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artist name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = studioTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("upload_artist_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album / Single") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = studioTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it },
                    label = { Text("Mood") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = studioTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Genre", style = MaterialTheme.typography.titleSmall, color = SonoraTextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(genres) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { selectedGenre = genre },
                        label = { Text(genre) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SonoraMint,
                            selectedLabelColor = SonoraVoid,
                            containerColor = SonoraSurfaceHighlight,
                            labelColor = SonoraTextSecondary
                        ),
                        border = null
                    )
                }
            }

            Text("Cover Art Theme", style = MaterialTheme.typography.titleSmall, color = SonoraTextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SonoraCatalog.artworkKeys) { key ->
                    val selected = artworkKey == key
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) SonoraCoral else SonoraOutline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { artworkKey = key }
                    ) {
                        ArtworkTile(
                            artworkKey = key,
                            contentDescription = "Theme $key",
                            cornerRadius = 11.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Optional AI Synced Lyrics Generator for the Upload
            OutlinedButton(
                onClick = {
                    onGenerateLyrics(title, artist, selectedGenre, mood, durationSec) { generated ->
                        lyrics = generated
                    }
                },
                enabled = lyricsGenState !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SonoraViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("generate_upload_lyrics_button")
            ) {
                if (lyricsGenState is AiTaskState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SonoraViolet, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Writing synced lyrics...")
                } else {
                    Icon(Icons.Rounded.Lyrics, null, tint = SonoraViolet, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (lyrics.isEmpty()) "Generate Synced Lyrics with AI" else "${lyrics.size} Synced Lyrics Ready (Regenerate)",
                        color = SonoraTextPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Share to Community Drops", style = MaterialTheme.typography.titleSmall, color = SonoraTextPrimary)
                    Text("Let everyone on Sonora stream your track metadata & lyrics free", style = MaterialTheme.typography.bodySmall, color = SonoraTextSecondary)
                }
                Switch(
                    checked = publishPublic,
                    onCheckedChange = { publishPublic = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = SonoraVoid, checkedTrackColor = SonoraCoral)
                )
            }

            Button(
                onClick = {
                    onSaveUpload(
                        title, artist, album, selectedGenre, mood,
                        durationSec, bpm.toInt(), artworkKey, pickedUri?.toString(), lyrics, publishPublic
                    )
                    title = ""
                    pickedUri = null
                    pickedFileName = null
                    lyrics = emptyList()
                },
                enabled = !isSaving && title.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SonoraMint, contentColor = SonoraVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_upload_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isSaving) "Saving..." else "Publish to Sonora",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AiPlaylistSection(
    allTracks: List<SonoraTrack>,
    playlistGenState: AiTaskState<GeneratedPlaylistDraft>,
    isSaving: Boolean,
    onCurate: (String) -> Unit,
    onSavePlaylist: (GeneratedPlaylistDraft) -> Unit,
) {
    var vibePrompt by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SonoraSurfaceElevated,
            border = BorderStroke(1.dp, SonoraOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.QueueMusic, null, tint = SonoraCoral, modifier = Modifier.size(22.dp))
                    Text("AI Mood Playlist Curator", style = MaterialTheme.typography.titleLarge, color = SonoraTextPrimary)
                }
                OutlinedTextField(
                    value = vibePrompt,
                    onValueChange = { vibePrompt = it },
                    placeholder = { Text("e.g., Rainy night drive, deep focus coding, rooftop sunset...", color = SonoraTextMuted) },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = studioTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("ai_playlist_prompt_input")
                )
                Button(
                    onClick = { onCurate(vibePrompt) },
                    enabled = playlistGenState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SonoraViolet, contentColor = SonoraTextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("curate_playlist_button")
                ) {
                    if (playlistGenState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SonoraTextPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(playlistGenState.statusLabel)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Curate Playlist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (playlistGenState) {
            is AiTaskState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SonoraCoral.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(playlistGenState.message, color = SonoraTextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                }
            }
            is AiTaskState.Success -> {
                val draft = playlistGenState.data
                val matched = draft.recommendedTrackIds.mapNotNull { id -> allTracks.find { it.id == id } }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SonoraSurfaceElevated,
                    border = BorderStroke(1.dp, SonoraMint.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtworkTile(
                                artworkKey = draft.artworkKey,
                                contentDescription = draft.name,
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AI CURATED MIX", style = MaterialTheme.typography.labelSmall, color = SonoraMint)
                                Text(draft.name, style = MaterialTheme.typography.titleLarge, color = SonoraTextPrimary)
                                Text(draft.description, style = MaterialTheme.typography.bodySmall, color = SonoraTextSecondary)
                            }
                        }
                        matched.forEach { tr ->
                            Text(
                                text = "•  ${tr.title} — ${tr.artistName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonoraTextPrimary
                            )
                        }
                        Button(
                            onClick = { onSavePlaylist(draft) },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SonoraCoral, contentColor = SonoraVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_ai_playlist_button")
                        ) {
                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Playlist to Library")
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SonoraVoid,
    unfocusedContainerColor = SonoraVoid,
    focusedBorderColor = SonoraCoral,
    unfocusedBorderColor = SonoraOutline,
    focusedTextColor = SonoraTextPrimary,
    unfocusedTextColor = SonoraTextPrimary,
    focusedLabelColor = SonoraCoral,
    unfocusedLabelColor = SonoraTextSecondary,
    cursorColor = SonoraCoral,
)
