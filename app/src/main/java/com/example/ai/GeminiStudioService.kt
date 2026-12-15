package com.example.ai

import android.content.Context
import android.util.Log
import com.example.domain.DirectorScene
import com.example.domain.MusicStyle
import com.example.domain.StorySceneSplitter
import com.example.domain.VoiceGender
import com.example.domain.VoiceMood
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.SpeechMetadata
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

private const val TAG = "GeminiStudioService"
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
    "deadline exceeded"
)

class GeminiStudioService(private val context: Context) {

    private val storySystemInstruction = content {
        text(
            """
            You are an expert Pakistani Roman Urdu scriptwriter and video director for Waleed AI Video Maker.
            CRITICAL LANGUAGE RULES:
            1. Write 100% in ROMAN URDU using English/Latin letters ONLY (e.g., "Assalam o Alaikum dosto! Aaj hum aik bohat hi mazedar kahani dekhnay ja rahay hain.").
            2. NEVER use Hindi words, Devanagari script, or Urdu/Arabic Perso-Arabic script.
            3. NEVER write English narration or English dialogue. Only use everyday natural Pakistani Roman Urdu words.
            4. Keep pronunciation natural for Pakistani Urdu speakers.
            5. Maintain strict character names, outfits, and story continuity across every sentence.
            """.trimIndent()
        )
    }

    private fun createStoryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = storySystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStoryModel by lazy {
        createStoryModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackStoryModel by lazy {
        createStoryModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val scenePlanSchema = Schema.obj(
        properties = mapOf(
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based sequential scene number"),
                        "narrationRomanUrdu" to Schema.string(description = "Voiceover narration in pure Roman Urdu using English letters only"),
                        "dialogueRomanUrdu" to Schema.string(description = "Character spoken dialogue in Roman Urdu for this scene"),
                        "subtitleRomanUrdu" to Schema.string(description = "Concise 1-2 line Roman Urdu subtitle text for the scene"),
                        "visualDirection" to Schema.string(description = "Cinematic Veo visual prompt preserving character consistency"),
                        "sfxCue" to Schema.string(description = "Sound effect and background music cue matching scene mood")
                    )
                ),
                description = "Ordered list of scenes covering the story"
            )
        )
    )

    private fun sceneDirectorConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scenePlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySceneModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = storySystemInstruction,
            generationConfig = sceneDirectorConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSceneModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = storySystemInstruction,
            generationConfig = sceneDirectorConfig(ThinkingLevel.MINIMAL)
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createTtsModel(modelName: String, voiceActorId: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice(voiceActorId)
                )
            }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamRomanUrduStory(
        topic: String,
        category: String,
        minutes: Int,
        mood: VoiceMood,
        gender: VoiceGender
    ): Flow<String> = flow {
        val targetWords = when {
            minutes <= 1 -> 140
            minutes <= 5 -> 350
            minutes <= 15 -> 600
            else -> 950
        }
        val prompt = """
            Topic / Idea: "$topic"
            Category: $category
            Target Video Duration: $minutes minutes
            Narrator Gender: ${gender.label}
            Voice Tone / Mood: ${mood.label} (${mood.ttsDirection})

            Write a complete, gripping story script strictly in ROMAN URDU (using English letters only, zero Hindi, zero English sentences).
            Start with a welcoming Pakistani intro line like:
            "Assalam o Alaikum dosto! Aaj hum aik bohat hi mazedar kahani dekhnay ja rahay hain."
            Include character dialogues inside single quotes, vivid visual actions for Google Veo scenes, and end with an engaging closing line like "Video ko end tak zaroor dekhna aur apni raye zaroor batana!"
            Target around $targetWords words of well-paced sentences separated cleanly by periods so each scene has rich action and dialogue.
        """.trimIndent()

        val generated = runWithFallback(primaryStoryModel, fallbackStoryModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (generated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty Roman Urdu story.")
        }
    }

    suspend fun generateDirectorScenes(
        story: String,
        minutes: Int,
        category: String,
        mood: VoiceMood,
        musicStyle: MusicStyle,
        enableMusicAndSfx: Boolean,
        characterConsistency: Boolean
    ): List<DirectorScene> {
        val totalClips = StorySceneSplitter.clipCountForMinutes(minutes)
        // Generate up to 12 key storyboard chapters for preview/voiceover synthesis while keeping full clip mapping
        val plannedCount = totalClips.coerceAtMost(12)
        val secondsPerChapter = (minutes * 60) / plannedCount

        val prompt = """
            Convert this story into exactly $plannedCount structured video scenes for Waleed AI Video Maker.
            Category: $category
            Mood: ${mood.label}
            Music & SFX enabled: $enableMusicAndSfx (${musicStyle.label} - ${musicStyle.sfxTag})
            Character consistency locked: $characterConsistency

            RULES:
            - narrationRomanUrdu, dialogueRomanUrdu, and subtitleRomanUrdu MUST be 100% pure Pakistani ROMAN URDU in English letters ONLY. No Hindi, no Urdu script, no English narration.
            - Every single scene MUST have both narrationRomanUrdu and dialogueRomanUrdu so separate voiceover audio can be generated for each scene.
            - visualDirection must describe consistent character faces, outfits, and lighting for Google Veo.

            STORY:
            $story
        """.trimIndent()

        val jsonString = runWithFallback(primarySceneModel, fallbackSceneModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Scene director returned empty JSON.")
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("scenes")
        val result = mutableListOf<DirectorScene>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val startSec = i * secondsPerChapter
            val endSec = ((i + 1) * secondsPerChapter).coerceAtMost(minutes * 60)
            result.add(
                DirectorScene(
                    sceneNumber = item.optInt("sceneNumber", i + 1),
                    startSecond = startSec,
                    endSecond = endSec,
                    narrationRomanUrdu = item.optString("narrationRomanUrdu").trim(),
                    dialogueRomanUrdu = item.optString("dialogueRomanUrdu").trim(),
                    subtitleRomanUrdu = item.optString("subtitleRomanUrdu").trim(),
                    visualDirection = item.optString("visualDirection").trim(),
                    sfxCue = item.optString("sfxCue").trim()
                )
            )
        }
        return result
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeSceneVoiceover(
        cacheKey: String,
        spokenRomanUrduText: String,
        voiceActorId: String,
        mood: VoiceMood
    ): File = withContext(Dispatchers.IO) {
        val cleanText = spokenRomanUrduText.trim()
        require(cleanText.isNotEmpty()) { "Voiceover text cannot be empty." }

        val primaryTts = createTtsModel("gemini-3.8-flash-tts", voiceActorId)
        val fallbackTts = createTtsModel("gemini-3.8-flash-lite-tts", voiceActorId)

        val styleDirection =
            "Speak in natural Pakistani Urdu pronunciation with a consistent narrator voice. Mood: ${mood.ttsDirection}."

        val prompt = content {
            text(
                text = cleanText,
                speechMetadata = SpeechMetadata(style = styleDirection)
            )
        }

        val response = runWithFallback(primaryTts, fallbackTts) { model ->
            model.generateContent(prompt)
        }

        val audioBytes = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/") }
            ?.inlineData
            ?: throw IllegalStateException("TTS model did not return audio data.")

        val dir = File(context.cacheDir, "voiceovers").apply { mkdirs() }
        val safeName = cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(dir, "${safeName}_${voiceActorId}.wav")
        outFile.writeBytes(audioBytes)
        outFile
    }
}
