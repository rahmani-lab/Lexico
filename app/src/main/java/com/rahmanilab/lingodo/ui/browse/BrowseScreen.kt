package com.rahmanilab.lingodo.ui.browse

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.data.local.relation.CardWithDetails
import com.rahmanilab.lingodo.ui.components.EmptyState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.TextFieldValue
import com.rahmanilab.lingodo.ui.components.Pill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    onEditCard: (Long) -> Unit,
    onAddCard: () -> Unit,
    viewModel: BrowseViewModel = viewModel(factory = BrowseViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var searchText by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(viewModel.currentQuery))
    }
    // Index of the card being previewed, or null when the list is showing.
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    viewerIndex?.let { index ->
        CardViewerSheet(
            cards = state.cards,
            startIndex = index,
            onEditCard = { cardId ->
                viewerIndex = null
                onEditCard(cardId)
            },
            onClose = { lastPage ->
                viewerIndex = null
                // Keep the user's place: scroll the list to the card they finished on.
                scope.launch { listState.scrollToItem(lastPage.coerceIn(0, state.cards.lastIndex.coerceAtLeast(0))) }
            }
        )
        return
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_browse)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCard) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.card_add_title))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // The text (and its cursor) live in local, synchronously-updated state. Binding the field
            // straight to the ViewModel's async StateFlow made each keystroke round-trip through
            // the flow, which reset the cursor to index 0 ("cow" became "woc").
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    viewModel.setQuery(it.text)
                },
                placeholder = { Text(stringResource(R.string.browse_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.text.isNotEmpty()) {
                        IconButton(onClick = {
                            searchText = TextFieldValue("")
                            viewModel.setQuery("")
                        }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.browse_clear))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // State filters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeckFilterChip(
                    decks = state.decks,
                    selected = state.deckFilter,
                    onSelect = viewModel::setDeckFilter
                )
                BrowseFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.stateFilter == filter,
                        onClick = { viewModel.setStateFilter(filter) },
                        label = { Text(stringResource(filter.labelRes)) }
                    )
                }
            }

            // Tag filters
            if (state.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.tags.forEach { tag ->
                        FilterChip(
                            selected = state.tagFilter == tag,
                            onClick = {
                                viewModel.setTagFilter(if (state.tagFilter == tag) null else tag)
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }

            if (state.cards.isEmpty() && !state.loading) {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = stringResource(R.string.browse_empty_title),
                    message = stringResource(R.string.browse_empty_message),
                    actionLabel = stringResource(R.string.card_add_title),
                    onAction = onAddCard
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(state.cards, key = { _, it -> it.card.id }) { index, card ->
                        BrowseCardRow(
                            card = card,
                            deckName = state.decks.firstOrNull { it.id == card.card.deckId }?.name.orEmpty(),
                            // Tap previews; long-press (and the ⋮ menu) goes to the editor.
                            onClick = { viewerIndex = index },
                            onLongClick = { onEditCard(card.card.id) },
                            onEdit = { onEditCard(card.card.id) },
                            onDelete = { viewModel.deleteCard(card) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeckFilterChip(
    decks: List<com.rahmanilab.lingodo.data.local.entity.DeckEntity>,
    selected: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = decks.firstOrNull { it.id == selected }?.name ?: stringResource(R.string.browse_all_decks)
    Row {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.browse_all_decks)) },
                onClick = { onSelect(null); expanded = false }
            )
            decks.forEach { deck ->
                DropdownMenuItem(
                    text = { Text(deck.name) },
                    onClick = { onSelect(deck.id); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BrowseCardRow(
    card: CardWithDetails,
    deckName: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = card.card.word,
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Pill(
                        stringResource(
                            when (card.schedule?.state) {
                                "LEARNING" -> R.string.browse_state_learning
                                "RELEARNING" -> R.string.browse_state_relearning
                                "REVIEW" -> R.string.browse_state_review
                                else -> R.string.browse_state_new
                            }
                        )
                    )
                }
                val subtitle = listOf(card.card.partOfSpeech, card.card.phonetic)
                    .filter { it.isNotBlank() }
                    .joinToString("  ·  ")
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = card.card.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (deckName.isNotBlank()) {
                    Text(
                        text = deckName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            CardOverflowMenu(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun CardOverflowMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_open_editor)) },
            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            onClick = { expanded = false; onEdit() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_delete)) },
            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            onClick = { expanded = false; onDelete() }
        )
    }
}
