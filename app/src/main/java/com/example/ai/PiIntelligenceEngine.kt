package com.example.ai

import android.content.Context
import android.util.Log
import com.example.core.configureAppCheck
import com.example.data.KeyboardPrefs
import com.example.data.KeyboardSettings
import com.example.data.PiProviderMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "PiIntelligenceEngine"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

private const val PI_SYSTEM_INSTRUCTION =
    "You are PI (Petediano Intelligence), a fast writing assistant built directly into the ptsiboard Android keyboard. " +
        "Return ONLY the final ready-to-insert text. Do not include quotes, markdown code fences, explanations, or preamble."

class PiIntelligenceEngine(private val context: Context) {
    private val prefs = KeyboardPrefs.get(context)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (modelName.contains("flash-lite", ignoreCase = true)) {
            ThinkingLevel.MINIMAL
        } else {
            // gemini-4-hydrogen and gemini-3.8-flash reject MINIMAL with HTTP 400.
            ThinkingLevel.LOW
        }

    private fun createFirebaseModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                temperature = 0.4f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelFor(modelName)
                }
            },
            systemInstruction = content { text(PI_SYSTEM_INSTRUCTION) }
        )

    private val fallbackFirebaseModel: GenerativeModel by lazy {
        createFirebaseModel(KeyboardSettings.DEFAULT_PI_MODEL)
    }

    private fun buildPrompt(
        action: PiAction,
        inputText: String,
        tone: String,
        targetLanguage: String
    ): String {
        val cleanInput = inputText.trim()
        return when (action) {
            PiAction.FIX_GRAMMAR ->
                "Fix grammar, spelling, and punctuation while keeping the writer's exact meaning and natural tone:\n\n$cleanInput"
            PiAction.CHOOSE_TONE ->
                "Rewrite the following message in a clear $tone tone:\n\n$cleanInput"
            PiAction.SOCIAL_POST ->
                "Rewrite the following into an engaging social media post with a strong opening hook, clean spacing, and 2-4 relevant hashtags at the end:\n\n$cleanInput"
            PiAction.MAKE_SHORTER ->
                "Shorten the following text so it is crisp, direct, and keeps every important detail:\n\n$cleanInput"
            PiAction.EXPAND_IDEAS ->
                "Expand the following short note into a clear, well-written, natural message:\n\n$cleanInput"
            PiAction.SMART_REPLY ->
                "Write a single short, natural, polite reply to this incoming message:\n\n$cleanInput"
            PiAction.TRANSLATE ->
                "Translate the following text accurately and naturally into $targetLanguage:\n\n$cleanInput"
            PiAction.DEV_POLISH ->
                "Rewrite the following as a clean, concise software developer note (conventional commit message or clear PR comment):\n\n$cleanInput"
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    fun runAction(
        action: PiAction,
        inputText: String,
        tone: String = prefs.settings.value.piDefaultTone,
        targetLanguage: String = "Spanish"
    ): Flow<PiUiState> = flow {
        val trimmed = inputText.trim()
        if (trimmed.isEmpty()) {
            emit(PiUiState.Error(action, "Type or select some text first so PI can help."))
            return@flow
        }

        val currentSettings = prefs.settings.value
        val prompt = buildPrompt(action, trimmed, tone, targetLanguage)
        emit(
            PiUiState.Loading(
                action = action,
                detail = when (action) {
                    PiAction.CHOOSE_TONE -> "$tone tone"
                    PiAction.TRANSLATE -> targetLanguage
                    else -> currentSettings.piModelId
                }
            )
        )

        try {
            when (currentSettings.piProviderMode) {
                PiProviderMode.FIREBASE_AI_LOGIC -> {
                    configureAppCheck(context)
                    val primary = createFirebaseModel(currentSettings.piModelId)
                    val resultText = try {
                        streamWithFirebase(primary, action, trimmed, prompt, PRIMARY_TIMEOUT_MS) { partial ->
                            emit(partial)
                        }
                    } catch (e: TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        if (currentSettings.piModelId == KeyboardSettings.DEFAULT_PI_MODEL) throw e
                        Log.w(TAG, "Primary model timed out; retrying with gemini-3.5-flash-lite", e)
                        streamWithFirebase(fallbackFirebaseModel, action, trimmed, prompt, FALLBACK_TIMEOUT_MS) { partial ->
                            emit(partial)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (!isTransientFailure(e) || currentSettings.piModelId == KeyboardSettings.DEFAULT_PI_MODEL) {
                            throw e
                        }
                        Log.w(TAG, "Transient failure on primary model; falling back to gemini-3.5-flash-lite", e)
                        streamWithFirebase(fallbackFirebaseModel, action, trimmed, prompt, FALLBACK_TIMEOUT_MS) { partial ->
                            emit(partial)
                        }
                    }

                    if (resultText.isNotBlank()) {
                        emit(PiUiState.Success(action, resultText.trim(), trimmed))
                    } else {
                        emit(PiUiState.Error(action, "PI returned an empty reply. Please try again."))
                    }
                }

                PiProviderMode.CUSTOM_API_KEY -> {
                    val apiKey = prefs.getDecryptedCustomApiKey()
                    if (apiKey.isBlank()) {
                        emit(
                            PiUiState.Error(
                                action,
                                "No custom API key saved yet. Add one in Settings or switch to Built-in Gemini."
                            )
                        )
                        return@flow
                    }
                    val resultText = callCustomGeminiRest(
                        baseUrl = currentSettings.piCustomBaseUrl,
                        modelId = currentSettings.piModelId,
                        apiKey = apiKey,
                        prompt = prompt
                    )
                    if (resultText.isNotBlank()) {
                        emit(PiUiState.Success(action, resultText.trim(), trimmed))
                    } else {
                        emit(PiUiState.Error(action, "Gemini returned an empty reply."))
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "PI request timed out", e)
            emit(PiUiState.Error(action, "Request timed out. Check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "PI request failed", e)
            emit(PiUiState.Error(action, e.localizedMessage ?: "PI could not reach Gemini right now."))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun streamWithFirebase(
        model: GenerativeModel,
        action: PiAction,
        originalText: String,
        prompt: String,
        timeoutMs: Long,
        onPartial: suspend (PiUiState.Streaming) -> Unit
    ): String {
        return withTimeout(timeoutMs) {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(PiUiState.Streaming(action, buffer.toString(), originalText))
                }
            }
            buffer.toString()
        }
    }

    private suspend fun callCustomGeminiRest(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val safeBase = baseUrl.trim().trimEnd('/').let {
            if (it.startsWith("https://")) it else KeyboardSettings.DEFAULT_GEMINI_BASE_URL
        }
        val cleanModel = modelId.trim().removePrefix("models/")
            .ifBlank { KeyboardSettings.DEFAULT_PI_MODEL }
        val url = "$safeBase/v1beta/models/$cleanModel:generateContent"

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", PI_SYSTEM_INSTRUCTION))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.4)
                    .put("maxOutputTokens", 1024)
            )
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMessage = try {
                    JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
                } catch (_: Exception) {
                    ""
                }
                throw IllegalStateException(
                    if (apiMessage.isNotBlank()) "HTTP ${response.code}: $apiMessage"
                    else "HTTP ${response.code}: Gemini request failed"
                )
            }
            val root = JSONObject(bodyStr)
            val candidates = root.optJSONArray("candidates") ?: return@use ""
            if (candidates.length() == 0) return@use ""
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts") ?: return@use ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                sb.append(parts.getJSONObject(i).optString("text"))
            }
            sb.toString()
        }
    }

    suspend fun testConnection(): Result<String> {
        val sample = "hello ptsiboard is runing great today"
        var finalState: PiUiState = PiUiState.Idle
        runAction(PiAction.FIX_GRAMMAR, sample).collect { state ->
            finalState = state
        }
        return when (val s = finalState) {
            is PiUiState.Success -> Result.success(s.result)
            is PiUiState.Error -> Result.failure(IllegalStateException(s.message))
            else -> Result.failure(IllegalStateException("Connection check did not complete."))
        }
    }
}
