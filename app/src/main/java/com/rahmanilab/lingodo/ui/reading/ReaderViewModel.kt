package com.rahmanilab.lingodo.ui.reading

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rahmanilab.lingodo.data.local.entity.CardEntity
import com.rahmanilab.lingodo.data.local.entity.DeckEntity
import com.rahmanilab.lingodo.data.local.entity.ReadingChapterEntity
import com.rahmanilab.lingodo.data.preferences.SettingsRepository
import com.rahmanilab.lingodo.data.repository.CardRepository
import com.rahmanilab.lingodo.data.repository.DeckRepository
import com.rahmanilab.lingodo.data.repository.LanguagePairRepository
import com.rahmanilab.lingodo.data.repository.ReadingRepository
import com.rahmanilab.lingodo.domain.autofill.AutoFillEngine
import com.rahmanilab.lingodo.domain.autofill.AutoFillOutcome
import com.rahmanilab.lingodo.domain.model.Example
import com.rahmanilab.lingodo.tts.PronunciationManager
import com.rahmanilab.lingodo.ui.appContainer
import com.rahmanilab.lingodo.ui.navigation.Routes
import com.rahmanilab.lingodo.util.WordHit
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The word popup: what the user tapped and what the lookup found. */
data class WordLookup(
    val word: String,
    val sentence: String,
    val start: Int,
    val endExclusive: Int,
    val loading: Boolean = true,
    val error: String? = null,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val meaning: String = "",
    val definition: String = "",
    val extraExamples: List<Example> = emptyList(),
    val tags: List<String> = emptyList(),
    /** The deck already holds this word with this part of speech. */
    val duplicate: Boolean = false,
    val saving: Boolean = false
) {
    /** Native-language meaning if the lookup produced one, otherwise the English definition. */
    val backText: String get() = meaning.ifBlank { definition }
    val canSave: Boolean get() = !loading && !saving && !duplicate && backText.isNotBlank()
}

data class ReaderUiState(
    val chapter: ReadingChapterEntity? = null,
    val bookTitle: String = "",
    val loading: Boolean = true,
    val lookup: WordLookup? = null,
    val decks: List<DeckEntity> = emptyList(),
    val selectedDeckId: Long = Routes.NO_ID
)

/** Interactive reader for one chapter: tap a word → lookup popup → save it to a deck. */
class ReaderViewModel(
    private val readingRepository: ReadingRepository,
    private val cardRepository: CardRepository,
    private val deckRepository: DeckRepository,
    private val languagePairRepository: LanguagePairRepository,
    private val autoFillEngine: AutoFillEngine,
    private val settingsRepository: SettingsRepository,
    private val pronunciationManager: PronunciationManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chapterId: Long = savedStateHandle[Routes.ARG_CHAPTER_ID] ?: Routes.NO_ID

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var sourceCode = "fa"
    private var targetCode = "en"
    private var lookupJob: Job? = null

    init {
        viewModelScope.launch {
            val chapter = readingRepository.getChapter(chapterId)
            val book = chapter?.let { readingRepository.getBook(it.bookId) }
            val pair = languagePairRepository.activePair()
            sourceCode = pair.source.code
            targetCode = pair.target.code
            val decks = deckRepository.observeDecksForPair(pair.id).first()
            // Default to the deck the user saved to last, when it still exists in this workspace.
            val last = settingsRepository.currentLastDeckId()
            val selected = decks.firstOrNull { it.id == last }?.id ?: decks.firstOrNull()?.id ?: Routes.NO_ID
            _uiState.update {
                it.copy(
                    chapter = chapter,
                    bookTitle = book?.title.orEmpty(),
                    decks = decks,
                    selectedDeckId = selected,
                    loading = false
                )
            }
        }
    }

    /** A word was tapped: open the popup and look it up (in the background). */
    fun onWordTapped(hit: WordHit) {
        // Capitalised only because it opens a sentence → look up / save the lower-case word.
        val word = if (hit.atSentenceStart && hit.word.drop(1).all { !it.isUpperCase() }) {
            hit.word.lowercase()
        } else {
            hit.word
        }
        _uiState.update {
            it.copy(lookup = WordLookup(word, hit.sentence, hit.start, hit.endExclusive))
        }
        runLookup(pinnedPos = "")
    }

    /** Re-run the lookup for the sense the user picked in the part-of-speech field. */
    fun lookUpAgain() {
        val lookup = _uiState.value.lookup ?: return
        runLookup(pinnedPos = lookup.partOfSpeech.trim())
    }

    private fun runLookup(pinnedPos: String) {
        val current = _uiState.value.lookup ?: return
        lookupJob?.cancel()
        lookupJob = viewModelScope.launch {
            setLookup { it.copy(loading = true, error = null) }
            // The sentence is passed along so the AI tier can pick the sense that fits.
            when (val outcome = autoFillEngine.enrich(current.word, sourceCode, targetCode, pinnedPos, current.sentence)) {
                is AutoFillOutcome.Success -> {
                    val d = outcome.data
                    setLookup {
                        it.copy(
                            loading = false,
                            phonetic = d.phonetic,
                            partOfSpeech = d.partOfSpeech.ifBlank { pinnedPos },
                            meaning = d.meaning,
                            definition = d.definition,
                            extraExamples = d.examples,
                            tags = d.tags
                        )
                    }
                }
                is AutoFillOutcome.Unavailable -> setLookup { it.copy(loading = false, error = outcome.reason) }
                is AutoFillOutcome.Error -> setLookup { it.copy(loading = false, error = outcome.message) }
            }
            refreshDuplicate()
        }
    }

    fun setPartOfSpeech(value: String) {
        setLookup { it.copy(partOfSpeech = value) }
        viewModelScope.launch { refreshDuplicate() }
    }

    fun selectDeck(id: Long) {
        _uiState.update { it.copy(selectedDeckId = id) }
        viewModelScope.launch { refreshDuplicate() }
    }

    fun dismissLookup() {
        lookupJob?.cancel()
        _uiState.update { it.copy(lookup = null) }
    }

    fun speak(word: String) {
        viewModelScope.launch {
            val accent = settingsRepository.current().ttsAccent
            pronunciationManager.speak(word, PronunciationManager.resolveTtsLocale(targetCode, accent))
        }
    }

    /** Same deck + word + part of speech is a duplicate; another part of speech is a new card. */
    private suspend fun refreshDuplicate() {
        val state = _uiState.value
        val lookup = state.lookup ?: return
        val duplicate = state.selectedDeckId > 0 &&
            cardRepository.isDuplicate(state.selectedDeckId, lookup.word, lookup.partOfSpeech)
        setLookup { it.copy(duplicate = duplicate) }
    }

    fun saveToDeck() {
        val state = _uiState.value
        val lookup = state.lookup ?: return
        if (state.selectedDeckId <= 0) {
            _messages.tryEmit("Create a deck first, then save words to it.")
            return
        }
        if (lookup.backText.isBlank()) {
            _messages.tryEmit("No definition yet — look it up again before saving.")
            return
        }
        viewModelScope.launch {
            setLookup { it.copy(saving = true) }
            val book = state.bookTitle
            val chapterTitle = state.chapter?.title.orEmpty()
            val examples = (listOf(Example(lookup.sentence)) + lookup.extraExamples)
                .filter { it.text.isNotBlank() }
                .distinctBy { it.text.trim().lowercase() }
                .take(3)
            val card = CardEntity(
                deckId = state.selectedDeckId,
                word = lookup.word,
                partOfSpeech = lookup.partOfSpeech.trim(),
                phonetic = lookup.phonetic,
                meaning = lookup.backText,
                englishDefinition = lookup.definition,
                examples = examples,
                source = listOf(book, chapterTitle).filter { it.isNotBlank() }.joinToString(" — "),
                languageCode = if (targetCode == "en") "en-US" else targetCode,
                createdAt = 0L,
                updatedAt = 0L
            )
            val id = cardRepository.addCardIfNew(card, lookup.tags)
            if (id == null) {
                setLookup { it.copy(saving = false, duplicate = true) }
                _messages.tryEmit(CardRepository.duplicateMessage(lookup.word, lookup.partOfSpeech))
            } else {
                settingsRepository.setLastDeckId(state.selectedDeckId)
                val deckName = state.decks.firstOrNull { it.id == state.selectedDeckId }?.name.orEmpty()
                _messages.tryEmit("Saved “${lookup.word}” to $deckName.")
                _uiState.update { it.copy(lookup = null) }
            }
        }
    }

    private fun setLookup(block: (WordLookup) -> WordLookup) {
        _uiState.update { s -> s.lookup?.let { s.copy(lookup = block(it)) } ?: s }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ReaderViewModel(
                    appContainer.readingRepository,
                    appContainer.cardRepository,
                    appContainer.deckRepository,
                    appContainer.languagePairRepository,
                    appContainer.autoFillEngine,
                    appContainer.settingsRepository,
                    appContainer.pronunciationManager,
                    createSavedStateHandle()
                )
            }
        }
    }
}
