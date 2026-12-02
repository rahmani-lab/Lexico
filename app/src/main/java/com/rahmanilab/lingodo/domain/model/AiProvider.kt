package com.rahmanilab.lingodo.domain.model

/**
 * A Bring-Your-Own-Key AI provider for the auto-fill engine. Requests go directly from the device
 * to the provider using the user's own key; LingoDo never proxies them through a server.
 *
 * Model ids go stale quickly (providers retire models and free tiers rotate), so [presetModels] is
 * only a convenience list: Settings always lets the user type any model id for the provider.
 */
enum class AiProvider(
    val displayName: String,
    val defaultModel: String,
    val defaultBaseUrl: String,
    val keyPortalUrl: String,
    val presetModels: List<String> = listOf(defaultModel)
) {
    GEMINI(
        "Google Gemini (free tier)", "gemini-2.5-flash",
        "https://generativelanguage.googleapis.com/v1beta", "https://aistudio.google.com/app/apikey",
        listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
    ),
    GROQ(
        "Groq (free tier)", "llama-3.3-70b-versatile",
        "https://api.groq.com/openai/v1", "https://console.groq.com/keys",
        listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "openai/gpt-oss-120b", "openai/gpt-oss-20b")
    ),
    OPENROUTER(
        // "openrouter/free" is OpenRouter's own router: it picks a currently available free model, so
        // it keeps working when an individual ":free" model is rate-limited or removed.
        "OpenRouter (free models)", "openrouter/free",
        "https://openrouter.ai/api/v1", "https://openrouter.ai/keys",
        listOf(
            "openrouter/free",
            "meta-llama/llama-3.3-70b-instruct:free",
            "google/gemma-3-27b-it:free",
            "deepseek/deepseek-chat-v3-0324:free",
            "openai/gpt-oss-20b:free"
        )
    ),
    DEEPSEEK(
        "DeepSeek", "deepseek-chat",
        "https://api.deepseek.com/v1", "https://platform.deepseek.com/api_keys"
    ),
    OPENAI(
        "OpenAI", "gpt-4o-mini",
        "https://api.openai.com/v1", "https://platform.openai.com/api-keys",
        listOf("gpt-4o-mini", "gpt-4.1-mini")
    ),
    CLAUDE(
        "Anthropic Claude", "claude-3-5-haiku-latest",
        "https://api.anthropic.com", "https://console.anthropic.com/settings/keys"
    );

    companion object {
        fun fromName(name: String?): AiProvider = entries.firstOrNull { it.name == name } ?: GEMINI

        /** Like [fromName] but null for blank/unknown (used for the optional fallback provider). */
        fun fromNameOrNull(name: String?): AiProvider? = entries.firstOrNull { it.name == name }
    }
}
