package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.local.AiTrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class SynthPlaybackState(
    val isPlaying: Boolean = false,
    val activeTrackId: Long? = null,
    val activeTrackTitle: String = "",
    val currentStep: Int = 0,
    val visualizerBars: List<Float> = List(8) { 0.15f }
)

class SynthAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    private val _playbackState = MutableStateFlow(SynthPlaybackState())
    val playbackState: StateFlow<SynthPlaybackState> = _playbackState.asStateFlow()

    fun toggleTrack(track: AiTrackEntity) {
        val current = _playbackState.value
        if (current.isPlaying && current.activeTrackId == track.id) {
            stop()
        } else {
            play(track)
        }
    }

    fun play(track: AiTrackEntity) {
        stop()
        val kicks = parseCsv(track.kickStepsCsv, 16)
        val snares = parseCsv(track.snareStepsCsv, 16)
        val hihats = parseCsv(track.hihatStepsCsv, 16)
        val bass = parseCsv(track.bassMidiCsv, 16)
        val lead = parseCsv(track.leadMidiCsv, 16)
        val chords = parseCsv(track.chordRootsCsv, 4)
        val bpm = track.bpm.coerceIn(80, 170)

        _playbackState.value = SynthPlaybackState(
            isPlaying = true,
            activeTrackId = track.id,
            activeTrackTitle = track.title,
            currentStep = 0,
            visualizerBars = List(8) { 0.3f }
        )

        playJob = scope.launch {
            val sampleRate = 44100
            val stepSamples = ((60.0 / bpm / 4.0) * sampleRate).toInt().coerceAtLeast(1024)
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(stepSamples * 2)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBufBytes * 2)
                .build()

            try {
                audioTrack.play()
                val stepBuffer = ShortArray(stepSamples)
                var stepIndex = 0
                var barIndex = 0
                val rng = Random(42)
                var padPhase1 = 0.0
                var padPhase2 = 0.0
                var padPhase3 = 0.0

                while (isActive) {
                    val step = stepIndex % 16
                    if (step == 0 && stepIndex > 0) {
                        barIndex = (barIndex + 1) % chords.size.coerceAtLeast(1)
                    }

                    val hasKick = kicks[step] > 0
                    val hasSnare = snares[step] > 0
                    val hasHat = hihats[step] > 0
                    val bassMidi = bass[step]
                    val leadMidi = lead[step]
                    val chordRoot = chords[barIndex % chords.size.coerceAtLeast(1)]

                    val bassFreq = if (bassMidi > 0) midiToHz(bassMidi) else 0.0
                    val leadFreq = if (leadMidi > 0) midiToHz(leadMidi) else 0.0
                    val chordFreq1 = midiToHz(chordRoot)
                    val chordFreq2 = midiToHz(chordRoot + 3)
                    val chordFreq3 = midiToHz(chordRoot + 7)

                    val visLevels = MutableList(8) { 0.1f }
                    var peakEnergy = 0.0

                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / sampleRate
                        var mix = 0.0

                        // 1. Punchy 808 Kick with exponential pitch sweep
                        if (hasKick) {
                            val kickFreq = 45.0 + 125.0 * exp(-t * 36.0)
                            val kickEnv = exp(-t * 14.0)
                            mix += sin(2.0 * PI * kickFreq * t) * kickEnv * 0.65
                        }

                        // 2. Snare (filtered noise + body tone)
                        if (hasSnare) {
                            val snareNoiseEnv = exp(-t * 24.0)
                            val snareBody = sin(2.0 * PI * 190.0 * t) * exp(-t * 30.0)
                            val noise = (rng.nextDouble() * 2.0 - 1.0) * snareNoiseEnv
                            mix += (noise * 0.35 + snareBody * 0.35)
                        }

                        // 3. Crisp Hi-hat
                        if (hasHat) {
                            val hatEnv = exp(-t * 58.0)
                            val metallic = sin(2.0 * PI * 6400.0 * t) * 0.4 +
                                (rng.nextDouble() * 2.0 - 1.0) * 0.6
                            mix += metallic * hatEnv * 0.18
                        }

                        // 4. Bass (sub sine + warm harmonic)
                        if (bassFreq > 0.0) {
                            val bassEnv = exp(-t * 4.5) * (1.0 - exp(-t * 120.0))
                            val sub = sin(2.0 * PI * bassFreq * t)
                            val harm = sin(2.0 * PI * bassFreq * 2.0 * t) * 0.35
                            mix += (sub + harm) * bassEnv * 0.36
                        }

                        // 5. Synth Lead (saw-like harmonic blend with pluck envelope)
                        if (leadFreq > 0.0) {
                            val leadEnv = exp(-t * 7.5) * (1.0 - exp(-t * 180.0))
                            val leadWave = sin(2.0 * PI * leadFreq * t) * 0.6 +
                                sin(2.0 * PI * leadFreq * 2.0 * t) * 0.25 +
                                sin(2.0 * PI * leadFreq * 3.0 * t) * 0.15
                            mix += leadWave * leadEnv * 0.28
                        }

                        // 6. Dark Ambient Pad Chord (continuous phase across steps)
                        padPhase1 += 2.0 * PI * chordFreq1 / sampleRate
                        padPhase2 += 2.0 * PI * chordFreq2 / sampleRate
                        padPhase3 += 2.0 * PI * chordFreq3 / sampleRate
                        if (padPhase1 > 2.0 * PI) padPhase1 -= 2.0 * PI
                        if (padPhase2 > 2.0 * PI) padPhase2 -= 2.0 * PI
                        if (padPhase3 > 2.0 * PI) padPhase3 -= 2.0 * PI
                        val pad = (sin(padPhase1) + sin(padPhase2) * 0.7 + sin(padPhase3) * 0.6) * 0.07
                        mix += pad

                        val clipped = mix.coerceIn(-0.95, 0.95)
                        if (kotlin.math.abs(clipped) > peakEnergy) peakEnergy = kotlin.math.abs(clipped)
                        stepBuffer[i] = (clipped * Short.MAX_VALUE).toInt().toShort()
                    }

                    // Update visualizer bars per step
                    visLevels[0] = if (hasKick) 0.95f else 0.22f
                    visLevels[1] = if (bassFreq > 0) 0.82f else 0.25f
                    visLevels[2] = (peakEnergy.toFloat() * 0.9f).coerceIn(0.2f, 0.95f)
                    visLevels[3] = if (hasSnare) 0.92f else 0.3f
                    visLevels[4] = if (leadFreq > 0) 0.88f else 0.28f
                    visLevels[5] = if (leadFreq > 0) (0.5f + (leadMidi % 7) * 0.07f).coerceAtMost(0.95f) else 0.2f
                    visLevels[6] = if (hasHat) 0.78f else 0.18f
                    visLevels[7] = (0.35f + (barIndex % 4) * 0.15f).coerceAtMost(0.9f)

                    _playbackState.value = _playbackState.value.copy(
                        currentStep = step,
                        visualizerBars = visLevels
                    )

                    audioTrack.write(stepBuffer, 0, stepSamples)
                    stepIndex++
                }
            } catch (_: Exception) {
                // Clean exit on cancellation or audio teardown
            } finally {
                try {
                    audioTrack.stop()
                } catch (_: Exception) {
                }
                audioTrack.release()
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        _playbackState.value = SynthPlaybackState()
    }

    private fun midiToHz(midi: Int): Double {
        return 440.0 * 2.0.pow((midi - 69.0) / 12.0)
    }

    private fun parseCsv(csv: String, size: Int): List<Int> {
        val parts = csv.split(",").mapNotNull { it.trim().toIntOrNull() }
        if (parts.isEmpty()) return List(size) { 0 }
        return List(size) { idx -> parts[idx % parts.size] }
    }
}
