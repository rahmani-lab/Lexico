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
import com.rahmanilab.lingodo.ui.components.OffsetTapText
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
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
    viewModel: ReaderViewModel = viewModel(factory = ReaderViewModel.Factory),
    lookupViewModel: WordLookupViewModel = viewModel(factory = WordLookupViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lookupState by lookupViewModel.uiState.collectAsStateWithLifecycle()
    val textScale by viewModel.textScale.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(Unit) { lookupViewModel.messages.collect { snackbar.showSnackbar(it.resolve(context)) } }
    // Default the destination to this chapter's own sub-deck (still changeable in the picker).
    LaunchedEffect(state.chapter?.deckId) { lookupViewModel.setPreferredDeck(state.chapter?.deckId) }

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
                },
                actions = {
                    IconButton(onClick = { viewModel.adjustTextScale(-0.1f) }, enabled = textScale > 0.8f) {
                        Icon(Icons.Filled.TextDecrease, contentDescription = stringResource(R.string.reader_text_smaller))
                    }
                    IconButton(onClick = { viewModel.adjustTextScale(0.1f) }, enabled = textScale < 1.8f) {
                        Icon(Icons.Filled.TextIncrease, contentDescription = stringResource(R.string.reader_text_larger))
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
                // Book-reader layout: generous side margins, a comfortable measure on wide screens.
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 24.dp, vertical = 16.dp)) {
                        Text(
                            stringResource(R.string.reading_tap_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TappableText(
                            text = chapter.content,
                            selectedRange = lookupState.lookup?.takeIf { it.start >= 0 }?.let { it.start until it.endExclusive },
                            textScale = textScale,
                            onWordTap = { hit -> lookupViewModel.onWordTapped(hit, state.sourceLabel) },
                            modifier = Modifier.padding(top = 12.dp, bottom = 40.dp)
                        )
                    }
                }
            }
        }
    }

    // The same popup the system-wide "LingoDo" text-selection action uses.
    WordLookupSheet(state = lookupState, viewModel = lookupViewModel)
}

/** Body text where a tap resolves to the word under the finger (punctuation stripped). */
@Composable
private fun TappableText(
    text: String,
    selectedRange: IntRange?,
    textScale: Float,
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
    val size = 19.sp * textScale
    OffsetTapText(
        text = annotated,
        // Direction follows the chapter's own script (Persian/Arabic right-to-left, others left-to-right).
        style = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = size,
            lineHeight = size * 1.75f,
            textDirection = TextDirection.Content
        ),
        modifier = modifier.fillMaxWidth(),
        onOffsetTap = { offset -> ReaderText.wordAt(text, offset)?.let(onWordTap) }
    )
}
