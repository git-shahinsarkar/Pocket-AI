package com.pocketai.app.ai

/**
 * The three ways a person can bring AI into Pocket AI.
 *  FREE         – costs nothing: OpenRouter's free models (one-tap sign-in) or a free Gemini key.
 *  SUBSCRIPTION – sign in with a plan the person already pays for (ChatGPT Plus/Pro, SuperGrok).
 *  API_KEY      – the person's own pay-as-you-go key (required for Claude).
 */
enum class Tier(val title: String, val blurb: String) {
    FREE("Free", "No cost. Daily limits apply."),
    SUBSCRIPTION("Your subscription", "Use a plan you already pay for."),
    API_KEY("Your API key", "Pay-as-you-go. Best quality, needed for Claude."),
}

enum class Wire { OPENAI_COMPATIBLE, ANTHROPIC }

enum class ProviderId(
    val title: String,
    val mono: String,
    val tier: Tier,
    val wire: Wire,
    val baseUrl: String,
    val defaultModel: String,
    /** Can this provider search the live web for research? */
    val webSearch: Boolean,
    /** Sign-in flow available (no key pasting). */
    val signIn: Boolean,
    /** False when the integration needs approval from the AI company first. */
    val available: Boolean = true,
    val keyHelpUrl: String? = null,
) {
    OPENROUTER_FREE(
        "OpenRouter · free models", "OR", Tier.FREE, Wire.OPENAI_COMPATIBLE,
        "https://openrouter.ai/api/v1", "", webSearch = false, signIn = true,
        keyHelpUrl = "https://openrouter.ai/keys",
    ),
    GEMINI_FREE(
        "Google Gemini · free key", "G", Tier.FREE, Wire.OPENAI_COMPATIBLE,
        "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-flash-latest", webSearch = false, signIn = false,
        keyHelpUrl = "https://aistudio.google.com/apikey",
    ),
    CHATGPT_PLAN(
        "ChatGPT Plus / Pro", "C", Tier.SUBSCRIPTION, Wire.OPENAI_COMPATIBLE,
        "https://api.openai.com/v1", "", webSearch = false, signIn = true, available = false,
    ),
    SUPERGROK_PLAN(
        "SuperGrok / X Premium", "X", Tier.SUBSCRIPTION, Wire.OPENAI_COMPATIBLE,
        "https://api.x.ai/v1", "", webSearch = false, signIn = true, available = false,
    ),
    ANTHROPIC(
        "Anthropic · Claude", "A", Tier.API_KEY, Wire.ANTHROPIC,
        "https://api.anthropic.com/v1", "claude-sonnet-5-5", webSearch = true, signIn = false,
        keyHelpUrl = "https://console.anthropic.com/settings/keys",
    ),
    OPENAI(
        "OpenAI · GPT", "O", Tier.API_KEY, Wire.OPENAI_COMPATIBLE,
        "https://api.openai.com/v1", "gpt-5-mini", webSearch = false, signIn = false,
        keyHelpUrl = "https://platform.openai.com/api-keys",
    ),
    XAI(
        "xAI · Grok", "X", Tier.API_KEY, Wire.OPENAI_COMPATIBLE,
        "https://api.x.ai/v1", "grok-4", webSearch = false, signIn = false,
        keyHelpUrl = "https://console.x.ai",
    ),
    OPENROUTER_PAID(
        "OpenRouter · all models", "OR", Tier.API_KEY, Wire.OPENAI_COMPATIBLE,
        "https://openrouter.ai/api/v1", "openrouter/auto", webSearch = true, signIn = false,
        keyHelpUrl = "https://openrouter.ai/keys",
    ),
    CUSTOM(
        "Custom (OpenAI-compatible)", "+", Tier.API_KEY, Wire.OPENAI_COMPATIBLE,
        "", "", webSearch = false, signIn = false,
    );

    val secretName: String get() = "key_$name"
}

/** What the AI is being used for; each role can be routed to a different provider. */
enum class AiRole(val title: String) { CHAT("Chat"), ORGANIZE("Organize saves"), RESEARCH("Research") }

data class ChatTurn(val role: String, val content: String)

data class AiResult(
    val text: String,
    val provider: ProviderId,
    val model: String,
    /** Web sources the model cited (only when it actually searched the web). */
    val webSources: List<WebSource> = emptyList(),
)

data class WebSource(val title: String, val url: String)

class AiException(message: String) : Exception(message)
