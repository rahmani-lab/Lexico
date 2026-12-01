package com.rahmanilab.lingodo.ui.reading

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity
import com.rahmanilab.lingodo.data.local.projection.ReadingBookSummary
import com.rahmanilab.lingodo.data.repository.ReadingRepository
import com.rahmanilab.lingodo.ui.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Reading library: every saved book, newest activity first. */
class ReadingLibraryViewModel(private val repository: ReadingRepository) : ViewModel() {

    /** null while loading, so the screen doesn't flash its empty state. */
    val books: StateFlow<List<ReadingBookSummary>?> = repository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun createBook(title: String, description: String) {
        viewModelScope.launch { repository.createBook(title, description) }
    }

    fun updateBook(book: ReadingBookEntity, title: String, description: String) {
        viewModelScope.launch { repository.updateBook(book, title, description) }
    }

    fun deleteBook(book: ReadingBookEntity) {
        viewModelScope.launch { repository.deleteBook(book.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ReadingLibraryViewModel(appContainer.readingRepository) }
        }
    }
}
