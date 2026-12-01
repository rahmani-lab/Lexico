package com.rahmanilab.lingodo.ui.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.data.local.entity.DeckEntity
import com.rahmanilab.lingodo.util.ReaderText

/** The interactive reader: every word is tappable and opens a lookup / save-to-deck popup. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    onBack: () -> Unit,
    viewModel: ReaderViewModel = viewModel(factory = ReaderViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.chapter?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (state.bookTitle.isNotBlank()) {
                            Text(
                                state.bookTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val chapter = state.chapter
            if (state.loading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else if (chapter != null) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text(
                        stringResource(R.string.reading_tap_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TappableText(
                        text = chapter.content,
                        selectedRange = state.lookup?.let { it.start until it.endExclusive },
                        onWordTap = viewModel::onWordTapped,
                        modifier = Modifier.padding(top = 12.dp, bottom = 32.dp)
                    )
                }
            }
        }
    }

    state.lookup?.let { lookup ->
        WordSheet(
            lookup = lookup,
            decks = state.decks,
            selectedDeckId = state.selectedDeckId,
            onSelectDeck = viewModel::selectDeck,
            onPartOfSpeech = viewModel::setPartOfSpeech,
            onLookUpAgain = viewModel::lookUpAgain,
            onSpeak = { viewModel.speak(lookup.word) },
            onSave = viewModel::saveToDeck,
            onDismiss = viewModel::dismissLookup
        )
    }
}

/** Body text where a tap resolves to the word under the finger (punctuation stripped). */
@Composable
private fun TappableText(
    text: String,
    selectedRange: IntRange?,
    onWordTap: (com.rahmanilab.lingodo.util.WordHit) -> Unit,
    modifier: Modifier = Modifier
) {
    val highlight = MaterialTheme.colorScheme.primaryContainer
    val annotated = remember(text, selectedRange) {
        buildAnnotatedString {
            val r = selectedRange?.takeIf { it.first >= 0 && it.last < text.length }
            if (r == null) {
                append(text)
            } else {
                append(text.substring(0, r.first))
                withStyle(SpanStyle(background = highlight, fontWeight = FontWeight.SemiBold)) {
                    append(text.substring(r.first, r.last + 1))
                }
                append(text.substring(r.last + 1))
            }
        }
    }
    ClickableText(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 19.sp,
            lineHeight = 31.sp
        ),
        modifier = modifier.fillMaxWidth(),
        onClick = { offset -> ReaderText.wordAt(text, offset)?.let(onWordTap) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordSheet(
    lookup: WordLookup,
    decks: List<DeckEntity>,
    selectedDeckId: Long,
    onSelectDeck: (Long) -> Unit,
    onPartOfSpeech: (String) -> Unit,
    onLookUpAgain: () -> Unit,
    onSpeak: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(lookup.word, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (lookup.phonetic.isNotBlank()) {
                        Text(
                            lookup.phonetic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onSpeak) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = stringResource(R.string.reading_pronounce))
                }
            }

            if (lookup.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(R.string.reading_looking_up), style = MaterialTheme.typography.bodySmall)
            }
            lookup.error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            // Editable so the learner can pick another sense ("firm" noun vs adjective) and re-look-up.
            OutlinedTextField(
                value = lookup.partOfSpeech,
                onValueChange = onPartOfSpeech,
                label = { Text(stringResource(R.string.reading_part_of_speech)) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = onLookUpAgain, enabled = !lookup.loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.reading_lookup_again))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (lookup.meaning.isNotBlank()) {
                Text(lookup.meaning, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            if (lookup.definition.isNotBlank()) {
                Text(lookup.definition, style = MaterialTheme.typography.bodyMedium)
            }
            if (lookup.sentence.isNotBlank()) {
                Text(
                    "“${lookup.sentence}”",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (decks.isEmpty()) {
                Text(
                    stringResource(R.string.reading_no_decks),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                DeckSelector(decks, selectedDeckId, onSelectDeck)
            }
            if (lookup.duplicate) {
                Text(
                    stringResource(R.string.reading_duplicate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = onSave,
                enabled = lookup.canSave && decks.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.reading_save_to_deck)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeckSelector(decks: List<DeckEntity>, selectedId: Long, onSelect: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = decks.firstOrNull { it.id == selectedId }?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.reading_deck)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            decks.forEach { deck ->
                DropdownMenuItem(
                    text = { Text(deck.name) },
                    onClick = {
                        onSelect(deck.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
