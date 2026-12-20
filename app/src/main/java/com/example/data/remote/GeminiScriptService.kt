package com.example.data.remote

import com.example.data.SceneJsonCodec
import com.example.data.importdoc.TextChunker
import com.example.model.AnimeScene
import com.example.model.BackgroundDefinition
import com.example.model.CharacterDefinition
import com.example.model.GeminiModelOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface GeminiGenerationResult {
    data class Success(
        val episodeTitle: String?,
        val scenes: List<AnimeScene>,
        val wasTruncated: Boolean,
        val processedChunks: Int,
        val totalChunks: Int
    ) : GeminiGenerationResult

    data class Failure(
        val title: String,
        val message: String,
        val isKeyError: Boolean = false,
        val isRateLimit: Boolean = false
    ) : GeminiGenerationResult
}

class GeminiScriptService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Lists models that the API currently reports as supporting generateContent for this key.
     * Availability is not a promise of quota, pricing, or regional access.
     */
    suspend fun listAvailableModels(apiKey: String): Result<List<GeminiModelOption>> = withContext(Dispatchers.IO) {
        val result = runCatching {
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotEmpty()) { "Save an API key before checking available models." }
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
                .header("x-goog-api-key", cleanKey)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMessage = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                    }.getOrDefault("")
                    throw IOException("Model discovery failed (HTTP ${response.code})${apiMessage.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}")
                }
                val models = JSONObject(body).optJSONArray("models") ?: JSONArray()
                buildList {
                    for (index in 0 until models.length()) {
                        val item = models.optJSONObject(index) ?: continue
                        val methods = item.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                        val supportsGenerate = (0 until methods.length()).any { methods.optString(it) == "generateContent" }
                        val id = item.optString("name").removePrefix("models/").trim()
                        if (supportsGenerate && id.matches(Regex("[a-zA-Z0-9._-]+"))) {
                            add(
                                GeminiModelOption(
                                    id = id,
                                    displayName = item.optString("displayName").ifBlank { id },
                                    badge = "Listed",
                                    description = "The API lists generateContent support. Quotas, pricing, and regional access can still vary."
                                )
                            )
                        }
                    }
                }.distinctBy { it.id }.sortedBy { it.displayName.lowercase() }
            }
        }
        result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
        result
    }

    suspend fun generateScript(
        apiKey: String,
        modelId: String,
        sourceText: String,
        characters: List<CharacterDefinition>,
        backgrounds: List<BackgroundDefinition>,
        maxChunks: Int,
        onProgress: (chunkIndex: Int, totalChunks: Int, message: String) -> Unit
    ): GeminiGenerationResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiGenerationResult.Failure(
                title = "Gemini API Key Needed",
                message = "Add your Gemini API key in Settings to generate scripts from text or documents, or tap \"Sample Anime Script\" to test offline right away.",
                isKeyError = true
            )
        }

        val chunkResult = TextChunker.chunk(sourceText, maxChunks = maxChunks)
        if (chunkResult.chunks.isEmpty()) {
            return@withContext GeminiGenerationResult.Failure(
                title = "Empty Input",
                message = "Paste text or import a .txt, .pdf, or .docx document before generating scenes."
            )
        }

        val safeModel = modelId.trim().removePrefix("models/")
        if (!safeModel.matches(Regex("[a-zA-Z0-9._-]+"))) {
            return@withContext GeminiGenerationResult.Failure(
                title = "Invalid Model ID",
                message = "Model \"$modelId\" contains invalid characters. Choose a model reported by your API key in Settings, or enter a model ID supported by your account.",
                isKeyError = true
            )
        }

        val charIds = characters.map { it.id }.toSet()
        val bgIds = backgrounds.map { it.id }.toSet()
        val allScenes = mutableListOf<AnimeScene>()
        var episodeTitle: String? = null
        var useSchema = true

        for ((idx, chunkText) in chunkResult.chunks.withIndex()) {
            val chunkNum = idx + 1
            val total = chunkResult.chunks.size
            onProgress(
                chunkNum,
                total,
                if (total == 1) "Directing shonen scenes with $safeModel…"
                else "Chunk $chunkNum of $total — Generating scenes with $safeModel…"
            )

            val prompt = buildPrompt(
                chunkText = chunkText,
                chunkNum = chunkNum,
                totalChunks = total,
                startingSceneNumber = allScenes.size + 1,
                previousSceneSummary = allScenes.lastOrNull()?.let { last ->
                    val lastLine = last.characters.firstOrNull { it.dialogueLine.isNotBlank() }?.dialogueLine.orEmpty()
                    val usedCast = allScenes.flatMap { s -> s.characters.map { it.characterId } }.distinct().take(8).joinToString(", ")
                    "Previous scene #${last.sceneNumber} (${last.title}, bg=${last.backgroundId}): \"$lastLine\". Cast IDs already assigned: $usedCast."
                },
                characters = characters,
                backgrounds = backgrounds
            )

            var responseResult = callWithRetry(
                apiKey = cleanKey,
                modelId = safeModel,
                prompt = prompt,
                includeSchema = useSchema,
                onRetryWait = { attempt, waitSec ->
                    onProgress(
                        chunkNum,
                        total,
                        "Rate limit hit on chunk $chunkNum/$total — retrying in ${waitSec}s (attempt $attempt)…"
                    )
                }
            )

            // Some preview models reject responseSchema with HTTP 400; retry cleanly without schema once.
            if (responseResult is HttpResult.Error && responseResult.code == 400 && useSchema &&
                responseResult.detail.contains("schema", ignoreCase = true)
            ) {
                useSchema = false
                responseResult = callWithRetry(
                    apiKey = cleanKey,
                    modelId = safeModel,
                    prompt = prompt,
                    includeSchema = false,
                    onRetryWait = { attempt, waitSec ->
                        onProgress(chunkNum, total, "Retrying chunk $chunkNum/$total in ${waitSec}s (attempt $attempt)…")
                    }
                )
            }

            when (responseResult) {
                is HttpResult.Error -> {
                    val partialNote = if (allScenes.isNotEmpty()) {
                        " (${allScenes.size} scenes were already parsed before stopping.)"
                    } else ""
                    return@withContext mapHttpError(responseResult, safeModel, partialNote)
                }
                is HttpResult.Ok -> {
                    val parsed = runCatching {
                        SceneJsonCodec.parseGeminiResponse(
                            rawText = responseResult.text,
                            startingSceneNumber = allScenes.size + 1,
                            availableCharacterIds = charIds,
                            availableBackgroundIds = bgIds,
                            characterCatalog = characters,
                            backgroundCatalog = backgrounds
                        )
                    }.getOrElse { parseErr ->
                        return@withContext GeminiGenerationResult.Failure(
                            title = "Could Not Parse Script JSON",
                            message = "Gemini returned an unexpected format on chunk $chunkNum/$total (${parseErr.localizedMessage ?: "invalid JSON"}). Retry or choose another model listed for your API key in Settings."
                        )
                    }
                    if (episodeTitle == null && !parsed.episodeTitle.isNullOrBlank()) {
                        episodeTitle = parsed.episodeTitle
                    }
                    allScenes.addAll(parsed.scenes)
                }
            }

            // Small pacing pause between chunks; actual quotas are controlled by the Gemini project.
            if (chunkNum < total) {
                onProgress(chunkNum, total, "Pacing request before chunk ${chunkNum + 1} of $total…")
                delay(1_200L)
            }
        }

        if (allScenes.isEmpty()) {
            return@withContext GeminiGenerationResult.Failure(
                title = "No Scenes Generated",
                message = "Gemini returned an empty scene list. Try adding more story detail or switching models in Settings."
            )
        }

        val renumbered = allScenes.mapIndexed { index, scene -> scene.copy(sceneNumber = index + 1) }
        GeminiGenerationResult.Success(
            episodeTitle = episodeTitle,
            scenes = renumbered,
            wasTruncated = chunkResult.wasTruncated,
            processedChunks = chunkResult.chunks.size,
            totalChunks = chunkResult.totalEstimatedChunks
        )
    }

    private sealed interface HttpResult {
        data class Ok(val text: String) : HttpResult
        data class Error(
            val code: Int,
            val detail: String,
            val isNetwork: Boolean = false,
            val isTimeout: Boolean = false,
            val retryAfterSec: Int? = null
        ) : HttpResult
    }

    private suspend fun callWithRetry(
        apiKey: String,
        modelId: String,
        prompt: String,
        includeSchema: Boolean,
        onRetryWait: (attempt: Int, waitSec: Int) -> Unit
    ): HttpResult {
        val maxRetries = 2
        var lastError: HttpResult.Error? = null
        for (attempt in 0..maxRetries) {
            when (val res = executeRequest(apiKey, modelId, prompt, includeSchema)) {
                is HttpResult.Ok -> return res
                is HttpResult.Error -> {
                    lastError = res
                    val retryable = res.code == 429 || res.code == 503 || res.code == 500
                    if (retryable && attempt < maxRetries) {
                        val waitSec = (res.retryAfterSec ?: if (attempt == 0) 3 else 7).coerceIn(2, 12)
                        onRetryWait(attempt + 1, waitSec)
                        delay(waitSec * 1000L)
                    } else {
                        return res
                    }
                }
            }
        }
        return lastError ?: HttpResult.Error(-1, "Unknown network error", isNetwork = true)
    }

    private suspend fun executeRequest(
        apiKey: String,
        modelId: String,
        prompt: String,
        includeSchema: Boolean
    ): HttpResult {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
        val bodyJson = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(
                        JSONObject().put(
                            "text",
                            "You are an expert Japanese shonen anime episode director and storyboard writer. Convert input text into dramatic, crisp, strictly structured 2D anime scene scripts as valid JSON only. Never wrap JSON in markdown fences."
                        )
                    )
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("responseMimeType", "application/json")
                    if (includeSchema) {
                        put("responseSchema", buildResponseSchema())
                    }
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return try {
            client.newCall(request).await().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message", "").orEmpty()
                    }.getOrDefault("")
                    val retryAfter = response.header("Retry-After")?.toIntOrNull()
                    HttpResult.Error(
                        code = response.code,
                        detail = apiMsg.ifBlank { rawBody.take(260) },
                        retryAfterSec = retryAfter
                    )
                } else {
                    val extracted = extractCandidateText(rawBody)
                    if (extracted.isBlank()) {
                        HttpResult.Error(
                            code = 200,
                            detail = "Model returned an empty response or blocked the output due to safety filters."
                        )
                    } else {
                        HttpResult.Ok(extracted)
                    }
                }
            }
        } catch (e: SocketTimeoutException) {
            HttpResult.Error(-1, e.localizedMessage ?: "Timed out", isNetwork = true, isTimeout = true)
        } catch (e: UnknownHostException) {
            HttpResult.Error(-1, "No internet connection", isNetwork = true)
        } catch (e: IOException) {
            HttpResult.Error(-1, e.localizedMessage ?: "Network I/O error", isNetwork = true)
        }
    }

    private fun extractCandidateText(rawBody: String): String = runCatching {
        val root = JSONObject(rawBody)
        val candidates = root.optJSONArray("candidates") ?: return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            sb.append(parts.optJSONObject(i)?.optString("text", "").orEmpty())
        }
        sb.toString()
    }.getOrDefault("")

    private fun mapHttpError(
        err: HttpResult.Error,
        modelId: String,
        partialNote: String
    ): GeminiGenerationResult.Failure {
        if (err.isTimeout) {
            return GeminiGenerationResult.Failure(
                title = "Request Timed Out",
                message = "Gemini took too long to respond. Try a shorter excerpt or a different model available to your API key.$partialNote"
            )
        }
        if (err.isNetwork) {
            return GeminiGenerationResult.Failure(
                title = "Network Error",
                message = "Could not reach the Gemini API. Check your internet connection and tap Retry.$partialNote"
            )
        }
        return when (err.code) {
            401, 403 -> GeminiGenerationResult.Failure(
                title = "Invalid or Unauthorized API Key",
                message = "Your Gemini API key was rejected (HTTP ${err.code}). Verify the key in Settings and ensure Gemini API access is enabled.",
                isKeyError = true
            )
            404 -> GeminiGenerationResult.Failure(
                title = "Model Not Available",
                message = "Model \"$modelId\" was not found (HTTP 404). Refresh the available-model list in Settings or enter a model supported by your account.",
                isKeyError = true
            )
            429 -> GeminiGenerationResult.Failure(
                title = "Gemini Quota or Rate Limit Reached",
                message = "Gemini returned HTTP 429. The project quota or requests-per-minute limit may have been reached; check the API project's current limits and retry later.$partialNote",
                isRateLimit = true
            )
            in 500..599 -> GeminiGenerationResult.Failure(
                title = "Gemini Service Busy",
                message = "Gemini servers returned HTTP ${err.code}. Wait a moment and retry.$partialNote"
            )
            else -> GeminiGenerationResult.Failure(
                title = "Generation Failed (HTTP ${err.code})",
                message = "${err.detail.ifBlank { "Unexpected error from Gemini API." }}$partialNote"
            )
        }
    }

    private fun buildPrompt(
        chunkText: String,
        chunkNum: Int,
        totalChunks: Int,
        startingSceneNumber: Int,
        previousSceneSummary: String?,
        characters: List<CharacterDefinition>,
        backgrounds: List<BackgroundDefinition>
    ): String {
        val castList = characters.take(64).joinToString("\n") { ch ->
            val tags = ch.tags.take(4).joinToString(",")
            "${ch.id}|${ch.displayName}|${ch.archetype}|$tags"
        }
        val bgList = backgrounds.take(64).joinToString("\n") { bg ->
            val tags = bg.tags.take(4).joinToString(",")
            "${bg.id}|${bg.displayName}|${bg.category}|${bg.mood}|$tags"
        }
        val targetScenes = if (chunkText.length < 700) "3 to 5" else "4 to 7"
        val continuity = previousSceneSummary?.let { "\nContinuity from earlier chunk: $it\n" } ?: ""

        return """
            Adapt part $chunkNum of $totalChunks of the source text into $targetScenes dramatic 2D shonen anime scenes starting at sceneNumber $startingSceneNumber.
            $continuity
            AVAILABLE CHARACTERS (id|Name|Archetype|tags — use ONLY exact id values):
            $castList

            AVAILABLE BACKGROUNDS (id|Name|Category|mood|tags — use ONLY exact id values):
            $bgList

            RULES:
            - Choose fitting characterId and backgroundId values naturally from the expanded catalogs based on story roles and locations. Keep each story character consistently mapped to the same characterId across all scenes and chunks.
            - cameraMotion MUST be one of: static, zoomIn, zoomOut, panLeft, panRight, shake
            - position MUST be one of: left, center, right (unique positions per scene, 1 to 2 characters preferred, max 3)
            - expression MUST be one of: neutral, determined, shocked, happy, angry, smug, exhausted, sad, fearful, confused, embarrassed, worried, bored, sleepy, proud, curious, disgusted, teary, evilGrin, loveStruck, pained, relieved, laughing
            - action MUST be one of: idle, talk, point, dash, clash, powerUp, dodge, wave, cheer, think, crossArms, laugh, cry, facepalm, salute, kneel, swordDraw, spin, jump, land, block, castSpell, heal, throw, fly, sneak, pose, shrug
            - Choose expressive gestures that fit the moment: wave or cheer for greetings/victories, think or shrug for uncertainty, crossArms/pose for attitude, jump/fly for movement, block/dodge for defense, castSpell/heal for supernatural moments, and land/clash/powerUp for fights.
            - Vary expressions and actions across the episode; keep speaking characters' expression/action compatible with their dialogue and the scene's emotional beat.
            - Keep each dialogueLine punchy and expressive for anime subtitles (max 140 characters). Put dialogueLine on the main speaking character (usually 1 speaker per scene; set dialogueLine to "" for listening characters).
            - Set speedLines=true on dramatic reveals, shocks, shouts, dashes, clashes, or power-ups.
            - Set durationSec between 3.0 and 8.0 seconds depending on dialogue length.
            - Return a JSON object with "episodeTitle" (string) and "scenes" (array of scene objects).

            SOURCE TEXT:
            $chunkText
        """.trimIndent()
    }

    private fun buildResponseSchema(): JSONObject {
        val characterSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("characterId", JSONObject().put("type", "STRING"))
                    put(
                        "position",
                        JSONObject().put("type", "STRING")
                            .put("enum", JSONArray(listOf("left", "center", "right")))
                    )
                    put(
                        "expression",
                        JSONObject().put("type", "STRING")
                            .put("enum", JSONArray(listOf("neutral", "determined", "shocked", "happy", "angry", "smug", "exhausted")))
                    )
                    put(
                        "action",
                        JSONObject().put("type", "STRING")
                            .put("enum", JSONArray(listOf("idle", "talk", "point", "dash", "clash", "powerUp", "dodge")))
                    )
                    put("dialogueLine", JSONObject().put("type", "STRING"))
                }
            )
            put("required", JSONArray(listOf("characterId", "position", "expression", "action", "dialogueLine")))
        }

        val sceneSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("sceneNumber", JSONObject().put("type", "INTEGER"))
                    put("title", JSONObject().put("type", "STRING"))
                    put("durationSec", JSONObject().put("type", "NUMBER"))
                    put("backgroundId", JSONObject().put("type", "STRING"))
                    put(
                        "cameraMotion",
                        JSONObject().put("type", "STRING")
                            .put("enum", JSONArray(listOf("static", "zoomIn", "zoomOut", "panLeft", "panRight", "shake")))
                    )
                    put("speedLines", JSONObject().put("type", "BOOLEAN"))
                    put("characters", JSONObject().put("type", "ARRAY").put("items", characterSchema))
                }
            )
            put(
                "required",
                JSONArray(listOf("sceneNumber", "title", "durationSec", "backgroundId", "cameraMotion", "speedLines", "characters"))
            )
        }

        return JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("episodeTitle", JSONObject().put("type", "STRING"))
                    put("scenes", JSONObject().put("type", "ARRAY").put("items", sceneSchema))
                }
            )
            put("required", JSONArray(listOf("episodeTitle", "scenes")))
        }
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { runCatching { cancel() } }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isCancelled) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        })
    }
}
