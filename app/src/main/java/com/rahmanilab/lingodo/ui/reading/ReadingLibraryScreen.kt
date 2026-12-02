package com.rahmanilab.lingodo.ui.reading

import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.rahmanilab.lingodo.ui.backup.ExportOptionsDialog
import com.rahmanilab.lingodo.ui.backup.exportFileName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity
import com.rahmanilab.lingodo.data.local.projection.ReadingBookSummary
import com.rahmanilab.lingodo.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingLibraryScreen(
    onBack: () -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: ReadingLibraryViewModel = viewModel(factory = ReadingLibraryViewModel.Factory)
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReadingBookEntity?>(null) }
    var deleting by remember { mutableStateOf<ReadingBookSummary?>(null) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var exportOptionsFor by remember { mutableStateOf<ReadingBookEntity?>(null) }
    var pendingExport by remember { mutableStateOf<Triple<ReadingBookEntity, Boolean, Boolean>?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val request = pendingExport
        pendingExport = null
        if (uri != null && request != null) {
            viewModel.exportBook(
                context.contentResolver, uri, request.first.id,
                includeLinkedDeck = request.second, includeProgress = request.third
            )
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.resolve(context)) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reading_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.reading_new_book))
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val list = books
            when {
                list == null -> Unit
                list.isEmpty() -> EmptyState(
                    icon = Icons.Filled.Book,
                    title = stringResource(R.string.reading_empty_title),
                    message = stringResource(R.string.reading_empty_message),
                    actionLabel = stringResource(R.string.reading_new_book),
                    onAction = { creating = true }
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(list, key = { it.book.id }) { summary ->
                        BookRow(
                            summary = summary,
                            onClick = { onOpenBook(summary.book.id) },
                            onEdit = { editing = summary.book },
                            onExport = { exportOptionsFor = summary.book },
                            onDelete = { deleting = summary }
                        )
                    }
                }
            }
        }
    }

    exportOptionsFor?.let { book ->
        ExportOptionsDialog(
            name = book.title,
            offerLinkedDeck = true,
            onDismiss = { exportOptionsFor = null },
            onConfirm = { includeProgress, includeLinkedDeck ->
                exportOptionsFor = null
                pendingExport = Triple(book, includeLinkedDeck, includeProgress)
                exportLauncher.launch(exportFileName(book.title))
            }
        )
    }

    if (creating) {
        BookDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { title, notes ->
                viewModel.createBook(title, notes)
                creating = false
            }
        )
    }
    editing?.let { book ->
        BookDialog(
            initial = book,
            onDismiss = { editing = null },
            onSave = { title, notes ->
                viewModel.updateBook(book, title, notes)
                editing = null
            }
        )
    }
    deleting?.let { summary ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.reading_delete_book_title)) },
            text = {
                Text(stringResource(R.string.reading_delete_book_message, summary.book.title, summary.chapterCount))
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteBook(summary.book)
                    deleting = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun BookRow(
    summary: ReadingBookSummary,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    ElevatedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(summary.book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (summary.book.description.isNotBlank()) {
                    Text(
                        summary.book.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    stringResource(R.string.reading_chapters_count, summary.chapterCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_edit)) },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = { menu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_export)) },
                        leadingIcon = { Icon(Icons.Filled.IosShare, contentDescription = null) },
                        onClick = { menu = false; onExport() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = { menu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookDialog(
    initial: ReadingBookEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.description.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.reading_new_book else R.string.reading_edit_book)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.reading_book_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.reading_book_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, notes) }, enabled = title.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
