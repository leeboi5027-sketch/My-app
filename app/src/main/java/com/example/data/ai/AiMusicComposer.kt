package com.example.data.ai

import android.util.Log
import com.example.data.local.AiTrackEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiMusicComposer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class MusicPreset(
    val label: String,
    val genre: String,
    val bpm: Int,
    val promptHint: String
)

class AiMusicComposer {

    private val musicSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Epic Solo Leveling style workout track title, 2-4 words"),
            "subtitle" to Schema.string(description = "Short 1-sentence description of the beat vibe and synth texture"),
            "genre" to Schema.string(description = "Musical genre such as Phonk, Synthwave, Dark Trap, Cyber HIIT, or Ambient"),
            "bpm" to Schema.integer(description = "Tempo in beats per minute between 80 and 170"),
            "musicalKey" to Schema.string(description = "Key signature such as D Minor, F# Minor, C Minor"),
            "energyLevel" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH", "BOSS"),
                description = "Workout intensity tier"
            ),
            "kickSteps" to Schema.array(
                items = Schema.integer(),
                description = "Exactly 16 integers (0 or 1) representing a 16-step kick drum pattern"
            ),
            "snareSteps" to Schema.array(
                items = Schema.integer(),
                description = "Exactly 16 integers (0 or 1) representing a 16-step snare/clap pattern"
            ),
            "hihatSteps" to Schema.array(
                items = Schema.integer(),
                description = "Exactly 16 integers (0 or 1) representing a 16-step hi-hat pattern"
            ),
            "bassMidiNotes" to Schema.array(
                items = Schema.integer(),
                description = "Exactly 16 integers: MIDI note numbers 33..55 for bassline, or 0 for rest"
            ),
            "leadMidiNotes" to Schema.array(
                items = Schema.integer(),
                description = "Exactly 16 integers: MIDI note numbers 57..84 for lead melody/arp, or 0 for rest"
            ),
            "chordRoots" to Schema.array(
                items = Schema.integer(),
                description = "Exactly 4 integers: MIDI note numbers 45..64 for 4-bar harmonic chord progression"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are an elite electronic workout music producer composing punchy, motivating 16-step loopable gym tracks. " +
                "Always produce exactly 16 elements for kickSteps, snareSteps, hihatSteps, bassMidiNotes, and leadMidiNotes, " +
                "and exactly 4 elements for chordRoots. Make kick/snare/hihat rhythms energetic and danceable, " +
                "and ensure bassMidiNotes and leadMidiNotes stay strictly in tune with musicalKey."
        )
    }

    private fun musicConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = musicSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = musicConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = musicConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun composeTrack(moodPrompt: String, targetBpm: Int): AiTrackEntity {
        val safeBpm = targetBpm.coerceIn(80, 170)
        val prompt = """
            Compose a high-energy workout music loop inspired by: "$moodPrompt".
            Target tempo: $safeBpm BPM.
            Make sure the drum groove (kickSteps, snareSteps, hihatSteps), bassMidiNotes, leadMidiNotes, and chordRoots sound cohesive, rhythmic, and hype for lifting or cardio.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI composer returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("title", "Shadow Awakening").ifBlank { "Shadow Awakening" }
        val subtitle = json.optString("subtitle", "AI-composed high-energy workout loop")
        val genre = json.optString("genre", "Synth Phonk")
        val bpm = json.optInt("bpm", safeBpm).coerceIn(80, 170)
        val musicalKey = json.optString("musicalKey", "D Minor")
        val energyLevel = json.optString("energyLevel", "HIGH")

        val kick = parseStepList(json.optJSONArray("kickSteps"), 16, 0, 1, listOf(1,0,0,0, 1,0,0,0, 1,0,0,0, 1,0,1,0))
        val snare = parseStepList(json.optJSONArray("snareSteps"), 16, 0, 1, listOf(0,0,0,0, 1,0,0,0, 0,0,0,0, 1,0,0,1))
        val hihat = parseStepList(json.optJSONArray("hihatSteps"), 16, 0, 1, listOf(1,1,1,1, 1,1,1,1, 1,1,1,1, 1,1,1,1))
        val bass = parseMidiList(json.optJSONArray("bassMidiNotes"), 16, 33, 55, listOf(38,0,38,0, 38,0,41,0, 43,0,43,0, 45,0,41,0))
        val lead = parseMidiList(json.optJSONArray("leadMidiNotes"), 16, 57, 84, listOf(62,0,65,69, 0,72,69,0, 62,65,69,0, 74,72,69,65))
        val chords = parseMidiList(json.optJSONArray("chordRoots"), 4, 45, 64, listOf(50, 53, 48, 55))

        return AiTrackEntity(
            title = title,
            subtitle = subtitle,
            genre = genre,
            bpm = bpm,
            musicalKey = musicalKey,
            energyLevel = energyLevel,
            kickStepsCsv = kick.joinToString(","),
            snareStepsCsv = snare.joinToString(","),
            hihatStepsCsv = hihat.joinToString(","),
            bassMidiCsv = bass.joinToString(","),
            leadMidiCsv = lead.joinToString(","),
            chordRootsCsv = chords.joinToString(",")
        )
    }

    private fun parseStepList(
        array: JSONArray?,
        expectedSize: Int,
        minVal: Int,
        maxVal: Int,
        fallback: List<Int>
    ): List<Int> {
        if (array == null || array.length() == 0) return fallback
        return List(expectedSize) { idx ->
            val v = array.optInt(idx % array.length(), fallback[idx])
            if (v > 0) maxVal else minVal
        }
    }

    private fun parseMidiList(
        array: JSONArray?,
        expectedSize: Int,
        minMidi: Int,
        maxMidi: Int,
        fallback: List<Int>
    ): List<Int> {
        if (array == null || array.length() == 0) return fallback
        return List(expectedSize) { idx ->
            val v = array.optInt(idx % array.length(), fallback[idx])
            if (v <= 0) 0 else v.coerceIn(minMidi, maxMidi)
        }
    }

    companion object {
        val presets = listOf(
            MusicPreset("Boss Raid HIIT", "Cyber HIIT", 150, "Aggressive high-tempo dark electronic boss battle workout beat for sprints and HIIT"),
            MusicPreset("Shadow Phonk", "Dark Phonk", 136, "Heavy 808 bassline cowbell-inspired dark phonk anthem for heavy PR deadlifts and squats"),
            MusicPreset("Dungeon Synth", "Synthwave", 124, "Driving neon synthwave arpeggio with punchy drums for steady strength training"),
            MusicPreset("Crimson Trap", "Workout Trap", 142, "Hard-hitting trap beat with rolling hi-hats and ominous minor melody for upper body day"),
            MusicPreset("Recovery Aura", "Ambient", 92, "Calm futuristic atmospheric synth loop for cooldown stretching and mobility")
        )
    }
}
