package com.rahmanilab.lingodo.ui.reading

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity
import com.rahmanilab.lingodo.data.local.entity.ReadingChapterEntity
import com.rahmanilab.lingodo.data.repository.ReadingRepository
import com.rahmanilab.lingodo.ui.appContainer
import com.rahmanilab.lingodo.ui.navigation.Routes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One book and its chapters. */
class ReadingBookViewModel(
    private val repository: ReadingRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val bookId: Long = savedStateHandle[Routes.ARG_BOOK_ID] ?: Routes.NO_ID

    val book: StateFlow<ReadingBookEntity?> = repository.observeBook(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** null while loading. */
    val chapters: StateFlow<List<ReadingChapterEntity>?> = repository.observeChapters(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun deleteChapter(chapter: ReadingChapterEntity) {
        viewModelScope.launch { repository.deleteChapter(chapter) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ReadingBookViewModel(appContainer.readingRepository, createSavedStateHandle()) }
        }
    }
}
