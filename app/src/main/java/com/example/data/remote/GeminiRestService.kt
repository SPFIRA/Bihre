package com.example.data.remote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.StudyNoteEntity
import com.example.data.model.AiTutorMode
import com.example.data.model.AppLanguage
import com.example.data.model.ChatTurn
import com.example.data.model.ConceptLink
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageResolutionOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiRestService"

data class TutorReply(
    val text: String,
    val groundingSources: List<String> = emptyList()
)

/**
 * Direct Gemini Developer REST API integration using BuildConfig.GEMINI_API_KEY
 * (chosen because the user opted out of Firebase in favor of Supabase + Postgres).
 */
class GeminiRestService {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val apiKey: String
        get() = BuildConfig.GEMINI_API_KEY.trim()

    fun isConfigured(): Boolean = apiKey.isNotBlank() && !apiKey.startsWith("YOUR_")

    /**
     * Multi-turn AI Study Tutor supporting Fast (gemini-3.1-flash-lite), Balanced (gemini-4-hydrogen),
     * Deep Thinking (gemini-4-carbon with thinkingLevel HIGH), Search Grounding, and Maps Grounding.
     */
    suspend fun sendTutorMessage(
        history: List<ChatTurn>,
        userPrompt: String,
        mode: AiTutorMode,
        language: AppLanguage,
        notesContext: String
    ): Result<TutorReply> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Add GEMINI_API_KEY in the AI Studio Secrets panel to enable Gemini AI Tutor.")
            )
        }
        try {
            withTimeout(60_000L) {
                val langDirective = if (language == AppLanguage.AM) {
                    "Respond clearly in Amharic (አማርኛ) with key technical terms shown in English where helpful."
                } else {
                    "Respond clearly and concisely in English, tailored for Ethiopian university students."
                }
                val systemPrompt = buildString {
                    append("You are Bihre AI, a calm, authoritative university study tutor. ")
                    append(langDirective)
                    if (notesContext.isNotBlank()) {
                        append("\nStudent's current highlighted notes for context:\n")
                        append(notesContext.take(1800))
                    }
                }

                val contents = JSONArray()
                history.takeLast(8).forEach { turn ->
                    contents.put(JSONObject().apply {
                        put("role", if (turn.role == "user") "user" else "model")
                        put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                    })
                }
                contents.put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                })

                val root = JSONObject().apply {
                    put("systemInstruction", JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                    })
                    put("contents", contents)

                    if (mode == AiTutorMode.DEEP_THINKING) {
                        put("generationConfig", JSONObject().apply {
                            put("thinkingConfig", JSONObject().put("thinkingLevel", "HIGH"))
                        })
                    }
                    if (mode == AiTutorMode.SEARCH) {
                        put("tools", JSONArray().put(JSONObject().put("googleSearch", JSONObject())))
                    } else if (mode == AiTutorMode.MAPS) {
                        put("tools", JSONArray().put(JSONObject().put("googleMaps", JSONObject())))
                    }
                }

                val responseJson = executeGenerateContent(mode.modelId, root)
                val replyText = extractText(responseJson)
                val sources = extractGroundingSources(responseJson)
                if (replyText.isBlank()) {
                    Result.failure(IllegalStateException("Gemini returned an empty response."))
                } else {
                    Result.success(TutorReply(replyText, sources))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Tutor generation failed", e)
            Result.failure(e)
        }
    }

    /**
     * Automatically finds and explains conceptual links between a newly added topic/highlight
     * and the student's existing notes across courses.
     */
    suspend fun discoverRelatedConcepts(
        newTopic: String,
        newMarkedText: String,
        existingNotes: List<StudyNoteEntity>,
        language: AppLanguage
    ): Result<List<ConceptLink>> = withContext(Dispatchers.IO) {
        if (existingNotes.isEmpty()) return@withContext Result.success(emptyList())
        if (!isConfigured()) {
            return@withContext Result.success(localKeywordConceptFallback(newTopic, newMarkedText, existingNotes))
        }
        try {
            withTimeout(45_000L) {
                val catalog = existingNotes.take(15).joinToString("\n") { note ->
                    "- id=${note.id} | course=${note.courseCode} | topic=${note.topicTitle} | text=${note.markedText.take(180)}"
                }
                val langHint = if (language == AppLanguage.AM) "Write relationship explanations in Amharic." else "Write relationship explanations in concise English."
                val prompt = """
                    A student added a new study topic/highlight:
                    Topic: $newTopic
                    Passage: $newMarkedText

                    Existing student notes across courses:
                    $catalog

                    Identify up to 3 genuinely related concepts from the existing notes above.
                    Return JSON: {"links": [{"targetNoteId": "...", "targetTopic": "...", "relationship": "1 concise sentence explaining the conceptual link"}]}
                    $langHint
                """.trimIndent()

                val root = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }))
                    put("generationConfig", JSONObject().apply {
                        put("responseMimeType", "application/json")
                    })
                }

                val responseJson = executeGenerateContent("gemini-3.1-flash-lite", root)
                val rawJson = extractText(responseJson).trim()
                val parsed = JSONObject(rawJson)
                val arr = parsed.optJSONArray("links") ?: JSONArray()
                val validIds = existingNotes.map { it.id }.toSet()
                val links = (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val targetId = item.optString("targetNoteId")
                    if (targetId !in validIds) return@mapNotNull null
                    ConceptLink(
                        targetNoteId = targetId,
                        targetTopic = item.optString("targetTopic").ifBlank {
                            existingNotes.first { it.id == targetId }.topicTitle
                        },
                        relationship = item.optString("relationship")
                    )
                }
                Result.success(links)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Concept linking failed", e)
            Result.success(localKeywordConceptFallback(newTopic, newMarkedText, existingNotes))
        }
    }

    /**
     * Multimodal Textbook / Whiteboard Photo Understanding using gemini-4-neon.
     */
    suspend fun analyzeTextbookImage(
        bitmap: Bitmap,
        prompt: String,
        language: AppLanguage
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Add GEMINI_API_KEY in AI Studio Secrets to analyze textbook photos with Gemini.")
            )
        }
        try {
            withTimeout(60_000L) {
                val base64 = bitmapToBase64Jpeg(bitmap)
                val langNote = if (language == AppLanguage.AM) "Provide structured study notes in Amharic (አማርኛ) with English formulas." else "Provide clean structured study notes, key definitions, and formula explanations in English."
                val root = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", "${prompt.ifBlank { "Extract key study notes, formulas, and concepts from this textbook or whiteboard image." }} $langNote"))
                            put(JSONObject().put("inlineData", JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", base64)
                            }))
                        })
                    }))
                }
                val responseJson = executeGenerateContent("gemini-4-neon", root)
                val text = extractText(responseJson)
                if (text.isBlank()) Result.failure(IllegalStateException("No analysis text returned."))
                else Result.success(text)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Image analysis failed", e)
            Result.failure(e)
        }
    }

    /**
     * Visual Study Diagram Generation & Editing using gemini-nano-banana-2.1 (1K) or
     * gemini-3-pro-image-preview (2K / 4K) with explicit aspect ratio & image size controls.
     */
    suspend fun generateOrEditStudyDiagram(
        prompt: String,
        aspectRatio: ImageAspectOption,
        resolution: ImageResolutionOption,
        referenceBitmap: Bitmap? = null
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Add GEMINI_API_KEY in AI Studio Secrets to generate visual study diagrams.")
            )
        }
        try {
            withTimeout(60_000L) {
                val parts = JSONArray().apply {
                    put(JSONObject().put("text", "Create a clean, minimalist academic study diagram on a soft warm stone background with warm terracotta and deep teal accents: $prompt"))
                    if (referenceBitmap != null) {
                        put(JSONObject().put("inlineData", JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", bitmapToBase64Jpeg(referenceBitmap))
                        }))
                    }
                }
                val root = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", parts)
                    }))
                    put("generationConfig", JSONObject().apply {
                        put("responseModalities", JSONArray().put("IMAGE"))
                        put("imageConfig", JSONObject().apply {
                            put("aspectRatio", aspectRatio.ratio)
                            put("imageSize", resolution.label)
                        })
                    })
                }
                val responseJson = executeGenerateContent(resolution.modelId, root)
                val bitmap = extractBitmap(responseJson)
                if (bitmap != null) Result.success(bitmap)
                else Result.failure(IllegalStateException("No image data returned by ${resolution.modelId}."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Diagram generation failed", e)
            Result.failure(e)
        }
    }

    /**
     * Gemini Text-to-Speech via gemini-3.8-flash-tts returning raw PCM audio bytes.
     */
    suspend fun synthesizeSpeechPcm(text: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("GEMINI_API_KEY not configured"))
        }
        try {
            withTimeout(45_000L) {
                val root = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", "Read this study note clearly at a calm academic pace:\n${text.take(900)}")))
                    }))
                    put("generationConfig", JSONObject().apply {
                        put("responseModalities", JSONArray().put("AUDIO"))
                        put("speechConfig", JSONObject().apply {
                            put("voiceConfig", JSONObject().apply {
                                put("prebuiltVoiceConfig", JSONObject().put("voiceName", "Kore"))
                            })
                        })
                    })
                }
                val responseJson = executeGenerateContent("gemini-3.8-flash-tts", root)
                val audioBytes = extractInlineAudio(responseJson)
                if (audioBytes != null && audioBytes.isNotEmpty()) Result.success(audioBytes)
                else Result.failure(IllegalStateException("No audio returned from gemini-3.8-flash-tts"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS failed", e)
            Result.failure(e)
        }
    }

    private fun executeGenerateContent(modelId: String, payload: JSONObject): JSONObject {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message") ?: raw
                }.getOrDefault(raw)
                throw IllegalStateException("Gemini API (${response.code}): ${msg.take(180)}")
            }
            return JSONObject(raw)
        }
    }

    private fun extractText(root: JSONObject): String {
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            val txt = part.optString("text")
            if (txt.isNotBlank() && !part.optBoolean("thought", false)) {
                if (sb.isNotEmpty()) sb.append("\n")
                sb.append(txt)
            }
        }
        return sb.toString().trim()
    }

    private fun extractGroundingSources(root: JSONObject): List<String> {
        val out = mutableListOf<String>()
        val candidates = root.optJSONArray("candidates") ?: return out
        if (candidates.length() == 0) return out
        val meta = candidates.getJSONObject(0).optJSONObject("groundingMetadata") ?: return out
        val chunks = meta.optJSONArray("groundingChunks") ?: return out
        for (i in 0 until chunks.length()) {
            val chunk = chunks.getJSONObject(i)
            val web = chunk.optJSONObject("web")
            val maps = chunk.optJSONObject("maps")
            val title = web?.optString("title")?.ifBlank { web.optString("uri") }
                ?: maps?.optString("title")?.ifBlank { maps.optString("uri") }
            if (!title.isNullOrBlank()) out.add(title)
        }
        return out.distinct().take(4)
    }

    private fun extractBitmap(root: JSONObject): Bitmap? {
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val inline = parts.getJSONObject(i).optJSONObject("inlineData") ?: continue
            val mime = inline.optString("mimeType")
            if (mime.startsWith("image/")) {
                val data = inline.optString("data")
                val bytes = Base64.decode(data, Base64.DEFAULT)
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
        return null
    }

    private fun extractInlineAudio(root: JSONObject): ByteArray? {
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val inline = parts.getJSONObject(i).optJSONObject("inlineData") ?: continue
            val mime = inline.optString("mimeType")
            if (mime.startsWith("audio/")) {
                return Base64.decode(inline.optString("data"), Base64.DEFAULT)
            }
        }
        return null
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val maxDim = 1024
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun localKeywordConceptFallback(
        newTopic: String,
        newMarkedText: String,
        existingNotes: List<StudyNoteEntity>
    ): List<ConceptLink> {
        val stopWords = setOf("the", "and", "for", "that", "with", "this", "from", "into", "when", "their", "have", "about", "which")
        val tokens = "$newTopic $newMarkedText".lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 4 && it !in stopWords }
            .toSet()

        return existingNotes.mapNotNull { note ->
            val noteTokens = "${note.topicTitle} ${note.markedText} ${note.courseCode}".lowercase()
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length >= 4 && it !in stopWords }
                .toSet()
            val shared = tokens.intersect(noteTokens)
            val sameCourse = note.courseCode.isNotBlank() && newTopic.contains(note.courseCode, ignoreCase = true)
            if (shared.isNotEmpty() || sameCourse) {
                val hint = if (shared.isNotEmpty()) shared.take(3).joinToString(", ") else note.courseCode
                ConceptLink(
                    targetNoteId = note.id,
                    targetTopic = note.topicTitle.ifBlank { note.sectionTitle },
                    relationship = "Related concepts detected via shared terms ($hint) in ${note.courseCode}."
                )
            } else null
        }.take(3)
    }
}
