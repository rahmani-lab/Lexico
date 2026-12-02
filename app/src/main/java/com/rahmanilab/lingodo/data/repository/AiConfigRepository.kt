package com.rahmanilab.lingodo.data.repository

import com.rahmanilab.lingodo.data.preferences.SettingsRepository
import com.rahmanilab.lingodo.data.security.SecureKeyStore
import com.rahmanilab.lingodo.domain.model.AiProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ties the chosen [AiProvider] (a preference) to its encrypted API key (in [SecureKeyStore]). */
class AiConfigRepository(
    private val settings: SettingsRepository,
    private val secureKeyStore: SecureKeyStore
) {

    /** Master switch: when off, no cloud AI request is ever made. */
    val enabled: Flow<Boolean> = settings.aiEnabled

    suspend fun isEnabled(): Boolean = settings.currentAiEnabled()

    suspend fun setEnabled(value: Boolean) = settings.setAiEnabled(value)

    val provider: Flow<AiProvider> = settings.aiProviderName.map { AiProvider.fromName(it) }

    suspend fun currentProvider(): AiProvider = AiProvider.fromName(settings.currentAiProviderName())

    suspend fun setProvider(provider: AiProvider) = settings.setAiProviderName(provider.name)

    // --- model ids (editable, so a deprecated/rate-limited model can be swapped without an update) ---

    /** The model used for [provider]: the user's own id when set, otherwise the provider default. */
    fun modelFor(provider: AiProvider): Flow<String> =
        settings.aiModel(provider.name).map { it.ifBlank { provider.defaultModel } }

    suspend fun currentModel(provider: AiProvider): String =
        settings.currentAiModel(provider.name).ifBlank { provider.defaultModel }

    /** Blank resets to the provider's default. */
    suspend fun setModel(provider: AiProvider, model: String) = settings.setAiModel(provider.name, model)

    // --- optional fallback provider, tried when the main one is rate-limited or fails ---

    val fallbackProvider: Flow<AiProvider?> =
        settings.aiFallbackProviderName.map { AiProvider.fromNameOrNull(it) }

    suspend fun currentFallback(): AiProvider? =
        AiProvider.fromNameOrNull(settings.currentAiFallbackProviderName())

    suspend fun setFallback(provider: AiProvider?) =
        settings.setAiFallbackProviderName(provider?.name.orEmpty())

    suspend fun setKey(provider: AiProvider, key: String) =
        secureKeyStore.putSecret(keyName(provider), key.trim())

    suspend fun clearKey(provider: AiProvider) = secureKeyStore.clearSecret(keyName(provider))

    suspend fun getKey(provider: AiProvider): String? = secureKeyStore.getSecret(keyName(provider))

    suspend fun hasKey(provider: AiProvider): Boolean = secureKeyStore.hasSecret(keyName(provider))

    suspend fun hasKeyForCurrent(): Boolean = hasKey(currentProvider())

    private fun keyName(provider: AiProvider) = "apikey_${provider.name}"
}
