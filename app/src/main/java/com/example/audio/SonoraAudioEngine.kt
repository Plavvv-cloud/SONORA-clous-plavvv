package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.model.EqPreset
import com.example.model.SonoraTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private const val TAG = "SonoraAudioEngine"
private const val SAMPLE_RATE = 22050

data class AudioPlaybackSnapshot(
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val spectrum: List<Float> = List(24) { 0.08f },
    val isLocalFile: Boolean = false,
    val isPreRecorded: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val eqPreset: EqPreset = EqPreset.FLAT,
)

/**
 * Triple-mode audio engine:
 * - Plays real pre-recorded stereo master tracks bundled in res/raw/ via MediaPlayer.
 * - Plays user-uploaded local audio files via MediaPlayer (zero-permission SAF URIs).
 * - Synthesizes rich polyphonic music in real time via AudioTrack for AI Studio & community tracks.
 */
class SonoraAudioEngine(
    private val context: Context,
    private val onTrackCompleted: () -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(AudioPlaybackSnapshot())
    val state: StateFlow<AudioPlaybackSnapshot> = _state.asStateFlow()

    private var activeTrack: SonoraTrack? = null
    private var playbackJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var synthPaused = false
    @Volatile
    private var synthPositionSamples: Long = 0L
    @Volatile
    private var speedMultiplier: Float = 1.0f
    @Volatile
    private var eqPreset: EqPreset = EqPreset.FLAT

    fun playTrack(track: SonoraTrack, startPositionMs: Long = 0L) {
        stopInternal(resetPosition = false)
        activeTrack = track
        synthPaused = false
        val localUriStr = track.localUri
        val rawResName = track.rawResName
        when {
            !localUriStr.isNullOrBlank() ->
                startLocalMediaPlayer(localUriStr, track.durationSec * 1000L, startPositionMs)
            !rawResName.isNullOrBlank() ->
                startRawMediaPlayer(rawResName, track, startPositionMs)
            else ->
                startSynthPlayback(track, startPositionMs)
        }
    }

    fun togglePlayPause() {
        val track = activeTrack ?: return
        val mp = mediaPlayer
        if (mp != null) {
            try {
                if (mp.isPlaying) {
                    mp.pause()
                    _state.value = _state.value.copy(isPlaying = false, spectrum = idleSpectrum())
                } else {
                    mp.start()
                    _state.value = _state.value.copy(isPlaying = true)
                    startLocalPositionPoll(mp)
                }
            } catch (e: Exception) {
                Log.w(TAG, "MediaPlayer toggle failed", e)
            }
            return
        }

        if (_state.value.isPlaying) {
            synthPaused = true
            _state.value = _state.value.copy(isPlaying = false, spectrum = idleSpectrum())
            playbackJob?.cancel()
            playbackJob = null
            releaseAudioTrack()
        } else {
            synthPaused = false
            startSynthPlayback(track, _state.value.positionMs)
        }
    }

    fun seekTo(positionMs: Long) {
        val track = activeTrack ?: return
        val durationMs = _state.value.durationMs.coerceAtLeast(track.durationSec * 1000L)
        val clamped = positionMs.coerceIn(0L, durationMs)
        val mp = mediaPlayer
        if (mp != null) {
            try {
                mp.seekTo(clamped.toInt())
                _state.value = _state.value.copy(positionMs = clamped)
            } catch (e: Exception) {
                Log.w(TAG, "Seek failed on MediaPlayer", e)
            }
            return
        }

        synthPositionSamples = (clamped * SAMPLE_RATE) / 1000L
        _state.value = _state.value.copy(positionMs = clamped)
        if (_state.value.isPlaying) {
            startSynthPlayback(track, clamped)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        speedMultiplier = clamped
        _state.value = _state.value.copy(playbackSpeed = clamped)
        mediaPlayer?.let { mp ->
            try {
                mp.playbackParams = mp.playbackParams.setSpeed(clamped)
            } catch (e: Exception) {
                Log.w(TAG, "Speed adjustment unsupported for stream", e)
            }
        }
    }

    fun setEqPreset(preset: EqPreset) {
        eqPreset = preset
        _state.value = _state.value.copy(eqPreset = preset)
    }

    fun stop() {
        stopInternal(resetPosition = true)
        activeTrack = null
    }

    fun release() {
        stopInternal(resetPosition = true)
        activeTrack = null
    }

    private fun stopInternal(resetPosition: Boolean) {
        playbackJob?.cancel()
        playbackJob = null
        releaseMediaPlayer()
        releaseAudioTrack()
        if (resetPosition) {
            synthPositionSamples = 0L
            _state.value = AudioPlaybackSnapshot(
                playbackSpeed = speedMultiplier,
                eqPreset = eqPreset
            )
        } else {
            _state.value = _state.value.copy(isPlaying = false, spectrum = idleSpectrum())
        }
    }

    private fun startLocalMediaPlayer(uriString: String, fallbackDurationMs: Long, startPositionMs: Long) {
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context.applicationContext, Uri.parse(uriString))
                prepare()
                if (startPositionMs > 0L) seekTo(startPositionMs.toInt())
                setOnCompletionListener {
                    scope.launch(Dispatchers.Main) {
                        _state.value = _state.value.copy(isPlaying = false, spectrum = idleSpectrum())
                        onTrackCompleted()
                    }
                }
                start()
            }
            mediaPlayer = mp
            val realDur = mp.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs
            _state.value = _state.value.copy(
                isPlaying = true,
                positionMs = startPositionMs,
                durationMs = realDur,
                isLocalFile = true,
                isPreRecorded = false,
                playbackSpeed = speedMultiplier,
                eqPreset = eqPreset,
            )
            startLocalPositionPoll(mp)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to play local URI; falling back to synth engine", e)
            activeTrack?.let { startSynthPlayback(it, startPositionMs) }
        }
    }

    private fun startRawMediaPlayer(rawResName: String, track: SonoraTrack, startPositionMs: Long) {
        try {
            val resId = context.resources.getIdentifier(rawResName, "raw", context.packageName)
            if (resId == 0) {
                Log.w(TAG, "Raw audio resource not found: $rawResName; falling back to synth")
                startSynthPlayback(track, startPositionMs)
                return
            }
            val afd = context.resources.openRawResourceFd(resId)
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                prepare()
                if (speedMultiplier != 1.0f) {
                    try {
                        playbackParams = playbackParams.setSpeed(speedMultiplier)
                    } catch (_: Exception) {
                    }
                }
                if (startPositionMs > 0L) seekTo(startPositionMs.toInt())
                setOnCompletionListener {
                    scope.launch(Dispatchers.Main) {
                        _state.value = _state.value.copy(isPlaying = false, spectrum = idleSpectrum())
                        onTrackCompleted()
                    }
                }
                start()
            }
            mediaPlayer = mp
            val realDur = mp.duration.toLong().takeIf { it > 0L } ?: (track.durationSec * 1000L)
            _state.value = _state.value.copy(
                isPlaying = true,
                positionMs = startPositionMs,
                durationMs = realDur,
                isLocalFile = false,
                isPreRecorded = true,
                playbackSpeed = speedMultiplier,
                eqPreset = eqPreset,
            )
            startLocalPositionPoll(mp, bpm = track.bpm.toDouble())
        } catch (e: Exception) {
            Log.e(TAG, "Unable to play bundled raw track $rawResName; falling back to synth", e)
            startSynthPlayback(track, startPositionMs)
        }
    }

    private fun startLocalPositionPoll(mp: MediaPlayer, bpm: Double = 116.0) {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            while (isActive) {
                try {
                    if (!mp.isPlaying) break
                    val pos = mp.currentPosition.toLong()
                    val dur = mp.duration.toLong().coerceAtLeast(_state.value.durationMs)
                    val beatPhase = (pos / 1000.0) * (bpm / 60.0) * speedMultiplier
                    val kickPulse = exp(-((beatPhase % 1.0) * 4.5)).toFloat()
                    val eq = eqPreset
                    val bars = List(24) { i ->
                        val ratio = i / 23f
                        val gain = when {
                            ratio < 0.35f -> eq.bassGain
                            ratio < 0.7f -> eq.midGain
                            else -> eq.airGain
                        }
                        val wave = sin(beatPhase * PI * 1.5 + i * 0.62) * 0.24 +
                            sin(beatPhase * PI * 0.5 - i * 0.31) * 0.16 +
                            0.28 + kickPulse * (if (ratio < 0.4f) 0.42f else 0.22f)
                        (wave.toFloat() * gain).coerceIn(0.10f, 0.98f)
                    }
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        positionMs = pos,
                        durationMs = dur,
                        spectrum = bars,
                    )
                } catch (_: Exception) {
                    break
                }
                delay(65L)
            }
        }
    }

    private fun startSynthPlayback(track: SonoraTrack, startPositionMs: Long) {
        playbackJob?.cancel()
        releaseAudioTrack()
        val durationMs = track.durationSec.coerceAtLeast(10) * 1000L
        synthPositionSamples = (startPositionMs.coerceIn(0L, durationMs) * SAMPLE_RATE) / 1000L
        val totalSamples = (durationMs * SAMPLE_RATE) / 1000L

        _state.value = _state.value.copy(
            isPlaying = true,
            positionMs = startPositionMs,
            durationMs = durationMs,
            isLocalFile = false,
            playbackSpeed = speedMultiplier,
            eqPreset = eqPreset,
        )

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val chordFreqsList = track.chords.ifEmpty { listOf("Am", "F", "C", "G") }.map { chordToFrequencies(it) }
        val bpm = track.bpm.coerceIn(55, 190).toDouble()
        val style = track.synthStyle.lowercase()
        val seed = track.title.hashCode()

        playbackJob = scope.launch(Dispatchers.Default) {
            var localTrack: AudioTrack? = null
            try {
                localTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                audioTrack = localTrack
                localTrack.play()
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack unavailable (running silent visual progression)", e)
                localTrack = null
            }

            val chunkSize = 1024
            val pcmBuffer = ShortArray(chunkSize)
            val noiseRng = Random(seed)
            var currentSample = synthPositionSamples
            var lastUiUpdateMs = 0L

            while (isActive && !synthPaused && currentSample < totalSamples) {
                val speed = speedMultiplier.toDouble()
                val eq = eqPreset
                val beatDurationSec = 60.0 / (bpm * speed)
                val barDurationSec = beatDurationSec * 4.0

                var lowAcc = 0.0
                var midAcc = 0.0
                var highAcc = 0.0

                for (i in 0 until chunkSize) {
                    val sampleIdx = currentSample + i
                    val tSec = sampleIdx.toDouble() / SAMPLE_RATE.toDouble()
                    val barIndex = (tSec / barDurationSec).toInt()
                    val chord = chordFreqsList[barIndex % chordFreqsList.size]
                    val beatPhase = (tSec % beatDurationSec) / beatDurationSec
                    val barPhase = (tSec % barDurationSec) / barDurationSec
                    val eighthIndex = ((tSec / (beatDurationSec * 0.5)).toInt()) % 8
                    val sixteenthPhase = (tSec % (beatDurationSec * 0.25)) / (beatDurationSec * 0.25)

                    // Warm analog pad chord (slow breathing envelope)
                    val padEnv = 0.65 + 0.35 * sin(2.0 * PI * 0.12 * tSec)
                    var pad = 0.0
                    for (freq in chord) {
                        pad += sin(2.0 * PI * freq * tSec) * 0.55
                        pad += sin(2.0 * PI * (freq * 1.004) * tSec) * 0.25 // gentle chorus detune
                    }
                    pad = (pad / chord.size) * 0.22 * padEnv

                    // Sub-bassline anchored to chord root
                    val bassFreq = chord[0] * 0.5
                    val bassEnv = when (style) {
                        "house", "cyberpunk", "synthwave" -> exp(-beatPhase * 4.2) * 0.8 + 0.2
                        else -> 0.72 + 0.28 * sin(2.0 * PI * 0.5 * tSec)
                    }
                    val bass = (sin(2.0 * PI * bassFreq * tSec) + 0.25 * sin(4.0 * PI * bassFreq * tSec)) *
                        0.32 * bassEnv * eq.bassGain

                    // Arpeggiated melodic sparkle
                    val arpNoteIdx = when (style) {
                        "ambient" -> (barIndex + eighthIndex / 2) % chord.size
                        "lofi" -> (eighthIndex * 2) % chord.size
                        else -> intArrayOf(0, 1, 2, 1, 2, 0, 2, 1)[eighthIndex] % chord.size
                    }
                    val arpOctave = if (style == "ambient") 2.0 else if (eighthIndex % 4 == 3) 4.0 else 2.0
                    val arpFreq = chord[arpNoteIdx] * arpOctave
                    val arpDecay = when (style) {
                        "ambient" -> 2.1
                        "lofi" -> 6.5
                        "rnb" -> 5.2
                        else -> 8.2
                    }
                    val eighthPhase = (tSec % (beatDurationSec * 0.5)) / (beatDurationSec * 0.5)
                    val arpEnv = exp(-eighthPhase * arpDecay)
                    val arpGain = if (style == "ambient") 0.14 else 0.18
                    val arp = (sin(2.0 * PI * arpFreq * tSec) + 0.18 * sin(6.0 * PI * arpFreq * tSec)) *
                        arpEnv * arpGain * eq.airGain

                    // Drum groove per style
                    var kick = 0.0
                    var hat = 0.0
                    val beatInBar = (barPhase * 4.0).toInt()
                    if (style != "ambient") {
                        val isKickHit = when (style) {
                            "house", "cyberpunk" -> true
                            "lofi", "rnb" -> beatInBar == 0 || beatInBar == 2
                            else -> beatInBar == 0 || beatInBar == 2
                        }
                        if (isKickHit) {
                            val kEnv = exp(-beatPhase * 18.0)
                            val kFreq = 46.0 + 115.0 * exp(-beatPhase * 28.0)
                            kick = sin(2.0 * PI * kFreq * beatPhase * beatDurationSec) * kEnv * 0.42 * eq.bassGain
                        }
                        val hatTrigger = when (style) {
                            "house", "synthwave", "cyberpunk" -> true
                            else -> (eighthIndex % 2 == 1)
                        }
                        if (hatTrigger) {
                            val hEnv = exp(-sixteenthPhase * 32.0)
                            hat = (noiseRng.nextDouble() * 2.0 - 1.0) * hEnv * 0.075 * eq.airGain
                        }
                    }

                    // Gentle fade in / fade out at song boundaries
                    val fadeIn = (tSec / 1.4).coerceIn(0.0, 1.0)
                    val remainingSec = (totalSamples - sampleIdx).toDouble() / SAMPLE_RATE.toDouble()
                    val fadeOut = (remainingSec / 2.2).coerceIn(0.0, 1.0)

                    val midComponent = pad * eq.midGain
                    val mix = (bass + kick + midComponent + arp + hat) * fadeIn * fadeOut
                    val saturated = tanh(mix * 1.15) * 0.85

                    lowAcc += abs(bass + kick)
                    midAcc += abs(midComponent)
                    highAcc += abs(arp + hat)

                    pcmBuffer[i] = (saturated * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                }

                if (localTrack != null) {
                    val written = localTrack.write(pcmBuffer, 0, chunkSize)
                    if (written < 0) break
                } else {
                    delay((chunkSize * 1000L) / SAMPLE_RATE)
                }

                currentSample += chunkSize
                synthPositionSamples = currentSample
                val posMs = (currentSample * 1000L) / SAMPLE_RATE

                if (posMs - lastUiUpdateMs >= 75L) {
                    lastUiUpdateMs = posMs
                    val lowEnergy = (lowAcc / chunkSize * 2.6).toFloat().coerceIn(0.08f, 1f)
                    val midEnergy = (midAcc / chunkSize * 4.2).toFloat().coerceIn(0.08f, 1f)
                    val highEnergy = (highAcc / chunkSize * 6.5).toFloat().coerceIn(0.08f, 1f)
                    val spectrum = List(24) { idx ->
                        val ratio = idx / 23f
                        val base = when {
                            ratio < 0.33f -> lowEnergy
                            ratio < 0.68f -> midEnergy
                            else -> highEnergy
                        }
                        val flutter = (0.72f + 0.28f * sin(posMs * 0.011 + idx * 0.72).toFloat())
                        (base * flutter).coerceIn(0.08f, 0.98f)
                    }
                    _state.value = _state.value.copy(
                        isPlaying = true,
                        positionMs = posMs.coerceAtMost(durationMs),
                        durationMs = durationMs,
                        spectrum = spectrum,
                    )
                }
            }

            if (isActive && !synthPaused && currentSample >= totalSamples) {
                synthPositionSamples = 0L
                launch(Dispatchers.Main) {
                    _state.value = _state.value.copy(isPlaying = false, positionMs = durationMs, spectrum = idleSpectrum())
                    onTrackCompleted()
                }
            }
        }
    }

    private fun idleSpectrum(): List<Float> = List(24) { idx ->
        0.08f + (sin(idx * 0.5).toFloat() * 0.03f)
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun releaseAudioTrack() {
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun chordToFrequencies(rawChord: String): DoubleArray {
        val chord = rawChord.trim()
        val rootMidi = when {
            chord.startsWith("C#") || chord.startsWith("Db") -> 49
            chord.startsWith("D#") || chord.startsWith("Eb") -> 51
            chord.startsWith("F#") || chord.startsWith("Gb") -> 54
            chord.startsWith("G#") || chord.startsWith("Ab") -> 56
            chord.startsWith("A#") || chord.startsWith("Bb") -> 58
            chord.startsWith("C") -> 48
            chord.startsWith("D") -> 50
            chord.startsWith("E") -> 52
            chord.startsWith("F") -> 53
            chord.startsWith("G") -> 55
            chord.startsWith("A") -> 57
            chord.startsWith("B") -> 59
            else -> 57
        }
        val isMinor = chord.contains("m") && !chord.contains("maj")
        val intervals = if (isMinor) intArrayOf(0, 3, 7, 10) else intArrayOf(0, 4, 7, 11)
        return DoubleArray(intervals.size) { i ->
            440.0 * 2.0.pow((rootMidi + intervals[i] - 69) / 12.0)
        }
    }
}
