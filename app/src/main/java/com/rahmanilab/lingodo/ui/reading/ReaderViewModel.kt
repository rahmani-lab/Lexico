package com.rahmanilab.lingodo.ui.reading

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rahmanilab.lingodo.data.local.entity.ReadingChapterEntity
import com.rahmanilab.lingodo.data.repository.ReadingRepository
import com.rahmanilab.lingodo.ui.appContainer
import com.rahmanilab.lingodo.ui.navigation.Routes
import com.rahmanilab.lingodo.data.preferences.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val chapter: ReadingChapterEntity? = null,
    val bookTitle: String = "",
    val loading: Boolean = true
) {
    /** What a saved card records as its source, e.g. "Anatomy Notes — Chapter 3". */
    val sourceLabel: String
        get() = listOf(bookTitle, chapter?.title.orEmpty()).filter { it.isNotBlank() }.joinToString(" — ")
}

/** Loads one chapter for the reader. Word lookup/saving lives in [WordLookupViewModel]. */
class ReaderViewModel(
    private val readingRepository: ReadingRepository,
    private val settingsRepository: SettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chapterId: Long = savedStateHandle[Routes.ARG_CHAPTER_ID] ?: Routes.NO_ID

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    /** Reader text scale (0.8–1.8), remembered across chapters. */
    val textScale: StateFlow<Float> = settingsRepository.settings
        .map { it.readerTextScale }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1.0f)

    fun adjustTextScale(delta: Float) {
        viewModelScope.launch {
            settingsRepository.setReaderTextScale((textScale.value + delta).coerceIn(0.8f, 1.8f))
        }
    }

    init {
        viewModelScope.launch {
            val chapter = readingRepository.getChapter(chapterId)
            val book = chapter?.let { readingRepository.getBook(it.bookId) }
            _uiState.update { it.copy(chapter = chapter, bookTitle = book?.title.orEmpty(), loading = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ReaderViewModel(appContainer.readingRepository, appContainer.settingsRepository, createSavedStateHandle())
            }
        }
    }
}
