package com.pocketai.app.ai

import android.content.Context
import com.pocketai.app.data.secure.SecretStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Non-secret AI configuration plus access to the encrypted key store. */
class AiSettings(context: Context, private val secrets: SecretStore) {
    private val prefs = context.getSharedPreferences("ai_settings", Context.MODE_PRIVATE)

    /** Bumped on every change so screens can refresh. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    private fun changed() { _version.value = _version.value + 1 }

    fun isConnected(p: ProviderId): Boolean = p.available && secrets.has(p.secretName) &&
        (p != ProviderId.CUSTOM || customBaseUrl().isNotBlank())

    fun connected(): List<ProviderId> = ProviderId.entries.filter { isConnected(it) }

    fun key(p: ProviderId): String? = secrets.get(p.secretName)

    fun saveKey(p: ProviderId, key: String?) { secrets.put(p.secretName, key); changed() }

    fun disconnect(p: ProviderId) { secrets.put(p.secretName, null); changed() }

    fun model(p: ProviderId): String =
        prefs.getString("model_${p.name}", null)?.takeIf { it.isNotBlank() } ?: p.defaultModel

    fun setModel(p: ProviderId, model: String) { prefs.edit().putString("model_${p.name}", model.trim()).apply(); changed() }

    /** Free OpenRouter models picked at sign-in (tried in order). */
    fun freeModels(): List<String> =
        prefs.getString("free_models", "")!!.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    fun setFreeModels(models: List<String>) { prefs.edit().putString("free_models", models.joinToString(",")).apply(); changed() }

    fun customBaseUrl(): String = prefs.getString("custom_base", "") ?: ""
    fun setCustomBaseUrl(url: String) { prefs.edit().putString("custom_base", url.trim().trimEnd('/')).apply(); changed() }

    /** Null = automatic choice. */
    fun roleProvider(role: AiRole): ProviderId? =
        prefs.getString("role_${role.name}", null)?.let { runCatching { ProviderId.valueOf(it) }.getOrNull() }

    fun setRoleProvider(role: AiRole, p: ProviderId?) {
        prefs.edit().apply { if (p == null) remove("role_${role.name}") else putString("role_${role.name}", p.name) }.apply()
        changed()
    }

    /** Pending PKCE verifier for an in-progress OpenRouter sign-in. */
    var pendingVerifier: String?
        get() = prefs.getString("pkce_verifier", null)
        set(v) { prefs.edit().putString("pkce_verifier", v).apply() }

    /**
     * Automatic routing. Chat and research prefer the person's best paid model; organizing
     * saves prefers free models first so background work never costs money by surprise.
     */
    fun resolve(role: AiRole): ProviderId? {
        roleProvider(role)?.let { if (isConnected(it)) return it }
        val paidFirst = listOf(
            ProviderId.ANTHROPIC, ProviderId.OPENAI, ProviderId.XAI, ProviderId.OPENROUTER_PAID, ProviderId.CUSTOM,
            ProviderId.CHATGPT_PLAN, ProviderId.SUPERGROK_PLAN, ProviderId.GEMINI_FREE, ProviderId.OPENROUTER_FREE,
        )
        val freeFirst = listOf(
            ProviderId.GEMINI_FREE, ProviderId.OPENROUTER_FREE, ProviderId.CHATGPT_PLAN, ProviderId.SUPERGROK_PLAN,
            ProviderId.OPENAI, ProviderId.XAI, ProviderId.ANTHROPIC, ProviderId.OPENROUTER_PAID, ProviderId.CUSTOM,
        )
        val order = if (role == AiRole.ORGANIZE) freeFirst else paidFirst
        if (role == AiRole.RESEARCH) {
            order.firstOrNull { isConnected(it) && it.webSearch }?.let { return it }
        }
        return order.firstOrNull { isConnected(it) }
    }
}
