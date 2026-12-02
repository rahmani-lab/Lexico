package com.rahmanilab.lingodo.data.translate

import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * On-device translation with Google ML Kit: no API key, no HTTP, no rate limits. Each language
 * needs a one-time model download (~30 MB); after that translating works fully offline.
 *
 * ML Kit translates between non-English languages by pivoting through English, so the English
 * model is always required in addition to the two languages involved.
 */
class OfflineTranslator {

    sealed interface Availability {
        /** Every needed model is on the device. */
        data object Ready : Availability

        /** These language codes still have to be downloaded. */
        data class NeedsDownload(val missing: List<String>) : Availability

        /** ML Kit can't translate between these languages (or they are the same). */
        data object Unsupported : Availability
    }

    private val modelManager get() = RemoteModelManager.getInstance()

    /** Whether ML Kit has a translation model for [code] (an ISO 639-1 code such as "fa"). */
    fun isSupported(code: String): Boolean = TranslateLanguage.fromLanguageTag(code) != null

    /** Codes of all models currently downloaded to the device. */
    suspend fun downloadedCodes(): Set<String> =
        modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
            .map { it.language }.toSet()

    suspend fun availability(from: String, to: String): Availability {
        if (from == to || !isSupported(from) || !isSupported(to)) return Availability.Unsupported
        val downloaded = downloadedCodes()
        val missing = requiredModels(from, to).filter { it !in downloaded }
        return if (missing.isEmpty()) Availability.Ready else Availability.NeedsDownload(missing)
    }

    /** Translate [text] from [from] to [to]; the models must already be downloaded. */
    suspend fun translate(text: String, from: String, to: String): String {
        val source = TranslateLanguage.fromLanguageTag(from) ?: error("Unsupported language: $from")
        val target = TranslateLanguage.fromLanguageTag(to) ?: error("Unsupported language: $to")
        val translator = Translation.getClient(
            TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
        )
        return try {
            translator.translate(text).await().trim()
        } finally {
            translator.close()
        }
    }

    /** The translation, or null when the models aren't downloaded / the pair is unsupported / it fails. */
    suspend fun translateIfReady(text: String, from: String, to: String): String? {
        if (text.isBlank()) return null
        return runCatching {
            if (availability(from, to) != Availability.Ready) null
            else translate(text, from, to).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /** Download the model for one language (no-op if present). Suspends until it finishes. */
    suspend fun download(code: String) {
        val tag = TranslateLanguage.fromLanguageTag(code) ?: error("Unsupported language: $code")
        modelManager.download(TranslateRemoteModel.Builder(tag).build(), DownloadConditions.Builder().build()).await()
    }

    /** Download every model needed for [from] → [to]. */
    suspend fun downloadFor(from: String, to: String) {
        val downloaded = downloadedCodes()
        requiredModels(from, to).filter { it !in downloaded }.forEach { download(it) }
    }

    suspend fun delete(code: String) {
        val tag = TranslateLanguage.fromLanguageTag(code) ?: return
        modelManager.deleteDownloadedModel(TranslateRemoteModel.Builder(tag).build()).await()
    }

    private fun requiredModels(from: String, to: String): List<String> =
        listOf(from, to, ENGLISH).distinct()

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }

    private companion object {
        const val ENGLISH = "en"
    }
}
