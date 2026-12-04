package com.pocketai.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * One client for every provider. Two wire formats cover them all:
 * the OpenAI-compatible chat API (OpenAI, xAI, Gemini, OpenRouter, custom) and Anthropic Messages.
 */
class AiClient(private val settings: AiSettings) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val mediaJson = "application/json".toMediaType()

    /** Runs a role through whichever provider the router picks. */
    suspend fun run(role: AiRole, system: String, turns: List<ChatTurn>, maxTokens: Int = 1500, web: Boolean = false): AiResult {
        val provider = settings.resolve(role)
            ?: throw AiException("No AI connected yet. Open Connections and add a free option.")
        return complete(provider, system, turns, maxTokens, web && provider.webSearch)
    }

    suspend fun complete(
        provider: ProviderId,
        system: String,
        turns: List<ChatTurn>,
        maxTokens: Int = 1500,
        web: Boolean = false,
    ): AiResult = withContext(Dispatchers.IO) {
        val key = settings.key(provider) ?: throw AiException("${provider.title} is not connected.")
        when (provider.wire) {
            Wire.ANTHROPIC -> anthropic(provider, key, system, turns, maxTokens, web)
            Wire.OPENAI_COMPATIBLE -> openAi(provider, key, system, turns, maxTokens, web)
        }
    }

    private fun openAi(p: ProviderId, key: String, system: String, turns: List<ChatTurn>, maxTokens: Int, web: Boolean): AiResult {
        val base = if (p == ProviderId.CUSTOM) settings.customBaseUrl() else p.baseUrl
        val freeModels = if (p == ProviderId.OPENROUTER_FREE) settings.freeModels() else emptyList()
        val model = if (p == ProviderId.OPENROUTER_FREE) freeModels.firstOrNull()
            ?: throw AiException("No free model selected. Reconnect OpenRouter in Connections.")
        else settings.model(p).ifBlank { throw AiException("Set a model name for ${p.title}.") }

        val body = buildJsonObject {
            put("model", model)
            if (freeModels.size > 1) putJsonArray("models") { freeModels.take(3).forEach { add(it) } }
            put("max_tokens", maxTokens)
            putJsonArray("messages") {
                if (system.isNotBlank()) addJsonObject { put("role", "system"); put("content", system) }
                turns.forEach { t -> addJsonObject { put("role", t.role); put("content", t.content) } }
            }
            if (web && p == ProviderId.OPENROUTER_PAID) {
                putJsonArray("plugins") { addJsonObject { put("id", "web") } }
            }
        }
        val req = Request.Builder()
            .url("$base/chat/completions")
            .header("Authorization", "Bearer $key")
            .apply {
                if (p == ProviderId.OPENROUTER_FREE || p == ProviderId.OPENROUTER_PAID) {
                    header("HTTP-Referer", "https://pocketai.app")
                    header("X-Title", "Pocket AI")
                }
            }
            .post(body.toString().toRequestBody(mediaJson))
            .build()

        http.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw AiException(friendlyError(p, res.code, raw))
            val root = json.parseToJsonElement(raw).jsonObject
            val msg = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
            val text = msg?.get("content")?.jsonPrimitive?.contentOrNull.orEmpty()
            val usedModel = root["model"]?.jsonPrimitive?.contentOrNull ?: model
            val sources = msg?.get("annotations")?.let { ann ->
                (ann as? JsonArray)?.mapNotNull { a ->
                    val c = a.jsonObject["url_citation"]?.jsonObject ?: return@mapNotNull null
                    val url = c["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    WebSource(c["title"]?.jsonPrimitive?.contentOrNull ?: url, url)
                }
            }.orEmpty()
            if (text.isBlank()) throw AiException("${p.title} returned an empty answer. Try again.")
            return AiResult(text.trim(), p, usedModel, sources.distinctBy { it.url })
        }
    }

    private fun anthropic(p: ProviderId, key: String, system: String, turns: List<ChatTurn>, maxTokens: Int, web: Boolean): AiResult {
        val model = settings.model(p)
        val body = buildJsonObject {
            put("model", model)
            put("max_tokens", maxTokens)
            if (system.isNotBlank()) put("system", system)
            putJsonArray("messages") {
                // Anthropic requires alternating roles starting with user.
                mergeTurns(turns).forEach { t -> addJsonObject { put("role", t.role); put("content", t.content) } }
            }
            if (web) putJsonArray("tools") {
                addJsonObject { put("type", "web_search_20250305"); put("name", "web_search"); put("max_uses", 6) }
            }
        }
        val req = Request.Builder()
            .url("${p.baseUrl}/messages")
            .header("x-api-key", key)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody(mediaJson))
            .build()
        http.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw AiException(friendlyError(p, res.code, raw))
            val root = json.parseToJsonElement(raw).jsonObject
            val blocks = root["content"]?.jsonArray.orEmpty()
            val text = StringBuilder()
            val sources = mutableListOf<WebSource>()
            blocks.forEach { b ->
                val o = b.jsonObject
                if (o["type"]?.jsonPrimitive?.contentOrNull == "text") {
                    text.append(o["text"]?.jsonPrimitive?.contentOrNull.orEmpty())
                    (o["citations"] as? JsonArray)?.forEach { c ->
                        val co = c.jsonObject
                        val url = co["url"]?.jsonPrimitive?.contentOrNull
                        if (url != null) sources += WebSource(co["title"]?.jsonPrimitive?.contentOrNull ?: url, url)
                    }
                }
            }
            if (text.isBlank()) throw AiException("Claude returned an empty answer. Try again.")
            return AiResult(text.toString().trim(), p, model, sources.distinctBy { it.url })
        }
    }

    private fun mergeTurns(turns: List<ChatTurn>): List<ChatTurn> {
        val out = mutableListOf<ChatTurn>()
        turns.filter { it.role == "user" || it.role == "assistant" }.forEach { t ->
            if (out.isNotEmpty() && out.last().role == t.role) {
                out[out.lastIndex] = ChatTurn(t.role, out.last().content + "\n\n" + t.content)
            } else out += t
        }
        while (out.isNotEmpty() && out.first().role != "user") out.removeAt(0)
        return out
    }

    private fun friendlyError(p: ProviderId, code: Int, raw: String): String {
        val detail = runCatching {
            val o = json.parseToJsonElement(raw).jsonObject
            (o["error"] as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                ?: o["error"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
        val base = when (code) {
            401, 403 -> "${p.title}: the key or sign-in was rejected. Reconnect it in Connections."
            402 -> "${p.title}: no credit left on this account."
            429 -> if (p.tier == Tier.FREE) "${p.title}: today's free limit is used up. Try again later or add another option."
                   else "${p.title}: rate limit reached. Wait a moment and try again."
            in 500..599 -> "${p.title} is having trouble right now ($code)."
            else -> "${p.title} error $code."
        }
        return if (detail.isNullOrBlank()) base else "$base\n$detail"
    }

    /** Sends a tiny request to confirm a key works. */
    suspend fun test(p: ProviderId): Result<String> = runCatching {
        complete(p, "", listOf(ChatTurn("user", "Reply with the single word: ok")), maxTokens = 16).model
    }
}
