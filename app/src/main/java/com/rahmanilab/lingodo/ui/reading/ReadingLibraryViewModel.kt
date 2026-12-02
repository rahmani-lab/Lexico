package com.rahmanilab.lingodo.ui.reading

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.data.backup.BundleRepository
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity
import com.rahmanilab.lingodo.data.local.projection.ReadingBookSummary
import com.rahmanilab.lingodo.data.repository.ReadingRepository
import com.rahmanilab.lingodo.ui.UiText
import com.rahmanilab.lingodo.ui.appContainer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Reading library: every saved book, newest activity first. */
class ReadingLibraryViewModel(
    private val repository: ReadingRepository,
    private val bundleRepository: BundleRepository
) : ViewModel() {

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    /** Export one book + its chapters, optionally with its linked vocabulary deck and cards. */
    fun exportBook(
        resolver: ContentResolver,
        uri: Uri,
        bookId: Long,
        includeLinkedDeck: Boolean,
        includeProgress: Boolean
    ) {
        viewModelScope.launch {
            bundleRepository.exportToUri(
                resolver, uri,
                deckIds = emptySet(), bookIds = setOf(bookId),
                includeLinkedDecks = includeLinkedDeck, includeProgress = includeProgress
            ).onSuccess {
                _messages.tryEmit(UiText.of(R.string.bundle_exported, it.decks, it.books))
            }.onFailure {
                _messages.tryEmit(UiText.of(R.string.bundle_export_failed))
            }
        }
    }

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
            initializer { ReadingLibraryViewModel(appContainer.readingRepository, appContainer.bundleRepository) }
        }
    }
}
