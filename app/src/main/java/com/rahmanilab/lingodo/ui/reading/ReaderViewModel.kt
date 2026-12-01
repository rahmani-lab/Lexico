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
import kotlinx.coroutines.flow.MutableStateFlow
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
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val chapterId: Long = savedStateHandle[Routes.ARG_CHAPTER_ID] ?: Routes.NO_ID

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val chapter = readingRepository.getChapter(chapterId)
            val book = chapter?.let { readingRepository.getBook(it.bookId) }
            _uiState.update { it.copy(chapter = chapter, bookTitle = book?.title.orEmpty(), loading = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ReaderViewModel(appContainer.readingRepository, createSavedStateHandle()) }
        }
    }
}
