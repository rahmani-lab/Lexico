package com.rahmanilab.lingodo.data.repository

import com.rahmanilab.lingodo.data.local.LingoDoDatabase
import com.rahmanilab.lingodo.data.local.entity.DictionaryCacheEntity
import com.rahmanilab.lingodo.domain.autofill.AutoFillData
import com.rahmanilab.lingodo.util.TextUtils
import kotlinx.coroutines.flow.Flow

/** The local dictionary/lookup cache (see [DictionaryCacheEntity]). */
class DictionaryCacheRepository(private val db: LingoDoDatabase) {

    private val dao get() = db.dictionaryCacheDao()

    val count: Flow<Int> get() = dao.observeCount()

    /** The cached lookup for this key, or null. [partOfSpeech] is the *requested* POS ("" = any). */
    suspend fun get(word: String, partOfSpeech: String, source: String, target: String): AutoFillData? =
        dao.find(key(word), key(partOfSpeech), source, target)?.let {
            AutoFillData(
                phonetic = it.phonetic,
                partOfSpeech = it.partOfSpeech,
                meaning = it.meaning,
                definition = it.definition,
                examples = it.examples,
                synonyms = it.synonyms,
                fromCache = true
            )
        }

    /**
     * Store a successful lookup. When the request did not pin a part of speech, the result is also
     * stored under the part of speech it resolved to, so a later "firm → noun" lookup hits it too.
     */
    suspend fun put(word: String, requestedPos: String, source: String, target: String, data: AutoFillData) {
        if (data.meaning.isBlank() && data.definition.isBlank()) return
        val now = System.currentTimeMillis()
        fun entry(posKey: String) = DictionaryCacheEntity(
            normalizedWord = key(word),
            normalizedPos = posKey,
            sourceLanguage = source,
            targetLanguage = target,
            word = word.trim(),
            partOfSpeech = data.partOfSpeech,
            phonetic = data.phonetic,
            meaning = data.meaning,
            definition = data.definition,
            examples = data.examples,
            synonyms = data.synonyms,
            cachedAt = now
        )
        dao.upsert(entry(key(requestedPos)))
        val resolved = key(data.partOfSpeech)
        if (key(requestedPos).isEmpty() && resolved.isNotEmpty()) dao.upsert(entry(resolved))
    }

    suspend fun clear() = dao.clear()

    private fun key(value: String) = TextUtils.normalizeKey(value)
}
