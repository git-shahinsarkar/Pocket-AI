package com.pocketai.app.ai

import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * "Sign in with OpenRouter" (OAuth PKCE). The person signs in on openrouter.ai and approves
 * Pocket AI; we receive an API key tied to *their* account, so free-model usage counts against
 * their own free allowance and nothing is billed to us.
 */
class OpenRouterAuth(private val settings: AiSettings) {
    private val http = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    companion object { const val CALLBACK = "pocketai://oauth/openrouter" }

    /** Returns the URL to open in a Custom Tab. */
    fun beginSignIn(): Uri {
        val bytes = ByteArray(48).also { SecureRandom().nextBytes(it) }
        val verifier = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        settings.pendingVerifier = verifier
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return Uri.parse("https://openrouter.ai/auth").buildUpon()
            .appendQueryParameter("callback_url", CALLBACK)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()
    }

    /** Handles pocketai://oauth/openrouter?code=… and stores the resulting key. */
    suspend fun complete(callback: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val code = callback.getQueryParameter("code") ?: throw AiException("Sign-in was cancelled.")
            val verifier = settings.pendingVerifier ?: throw AiException("Sign-in expired. Please try again.")
            val body = buildJsonObject {
                put("code", code); put("code_verifier", verifier); put("code_challenge_method", "S256")
            }
            val req = Request.Builder().url("https://openrouter.ai/api/v1/auth/keys")
                .post(body.toString().toRequestBody("application/json".toMediaType())).build()
            val key = http.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) throw AiException("OpenRouter sign-in failed (${res.code}).")
                json.parseToJsonElement(raw).jsonObject["key"]?.jsonPrimitive?.contentOrNull
                    ?: throw AiException("OpenRouter did not return a key.")
            }
            settings.pendingVerifier = null
            connectWithKey(key)
        }
    }

    /** Also used when someone pastes an OpenRouter key by hand. */
    suspend fun connectWithKey(key: String) {
        settings.saveKey(ProviderId.OPENROUTER_FREE, key)
        val free = runCatching { listFreeModels() }.getOrDefault(emptyList())
        if (free.isNotEmpty()) settings.setFreeModels(pickDefaults(free))
    }

    /** Free models change often, so the list is read live from OpenRouter. */
    suspend fun listFreeModels(): List<String> = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("https://openrouter.ai/api/v1/models").build()
        http.newCall(req).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw AiException("Could not load the model list (${res.code}).")
            json.parseToJsonElement(raw).jsonObject["data"]?.jsonArray.orEmpty().mapNotNull { m ->
                val o = m.jsonObject
                val id = o["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val pricing = o["pricing"]?.jsonObject
                val prompt = pricing?.get("prompt")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                val completion = pricing?.get("completion")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                if (id.endsWith(":free") || (prompt == 0.0 && completion == 0.0)) id else null
            }.distinct()
        }
    }

    /** Prefer well-known strong families, keep three as automatic fallbacks. */
    private fun pickDefaults(free: List<String>): List<String> {
        val preferred = listOf("deepseek", "qwen", "llama", "gemma", "mistral", "gpt-oss")
        val ranked = free.sortedBy { id -> preferred.indexOfFirst { id.contains(it, ignoreCase = true) }.let { if (it < 0) 99 else it } }
        return ranked.take(3)
    }
}
