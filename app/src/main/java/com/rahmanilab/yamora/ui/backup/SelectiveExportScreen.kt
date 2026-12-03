package com.rahmanilab.yamora.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.yamora.R
import com.rahmanilab.yamora.data.backup.BackupFileNames

/** Settings → Selective export: tick books and decks (with sub-decks) and save them as one JSON file. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectiveExportScreen(
    onBack: () -> Unit,
    viewModel: SelectiveExportViewModel = viewModel(factory = SelectiveExportViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it.resolve(context)) } }

    val saveFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.export(context.contentResolver, uri) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.selective_export_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.selective_export_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SelectionRoot(
                title = stringResource(R.string.selective_reading_books),
                key = "export-books",
                selected = state.selectedBooks
            ) {
                if (state.books.isEmpty()) EmptyHint()
                state.books.forEach { book ->
                    BookSelectionRow(
                        title = book.title,
                        meta = stringResource(R.string.reading_chapters_count, book.chapterCount),
                        checked = book.selected,
                        onCheckedChange = { viewModel.toggleBook(book.id, it) }
                    )
                    // The vocabulary deck(s) of this book are separate, optional ticks.
                    DeckSelectionRows(book.deckTree, viewModel::toggleDecks, depth = 1)
                }
            }

            SelectionRoot(
                title = stringResource(R.string.selective_regular_decks),
                key = "export-decks",
                selected = state.selectedDecks
            ) {
                if (state.regularDecks.isEmpty()) EmptyHint()
                DeckSelectionRows(state.regularDecks, viewModel::toggleDecks)
            }

            SwitchLine(
                label = stringResource(R.string.selective_include_progress),
                description = stringResource(R.string.selective_include_progress_desc),
                checked = state.includeProgress,
                onChange = viewModel::setIncludeProgress
            )

            Button(
                onClick = { saveFile.launch(BackupFileNames.SELECTION) },
                enabled = state.canExport,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.action_export)) }
            if (state.selectedBooks + state.selectedDecks == 0) {
                Text(
                    stringResource(R.string.selective_nothing_selected),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyHint() {
    Text(
        stringResource(R.string.settings_study_section_empty),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
    )
}
