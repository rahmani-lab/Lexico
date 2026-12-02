package com.rahmanilab.lingodo.ui.workspace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.lingodo.domain.model.Language
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.res.stringResource
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.data.local.entity.LanguagePairEntity
import com.rahmanilab.lingodo.data.repository.displayTitle
import com.rahmanilab.lingodo.data.repository.workspaceMode
import com.rahmanilab.lingodo.domain.model.WorkspaceMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    onBack: () -> Unit,
    viewModel: WorkspaceViewModel = viewModel(factory = WorkspaceViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LanguagePairEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.workspace_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.workspace_new))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Pick the language you are learning (target) and the language you explain it in " +
                        "(source). Switching the active pair filters your decks and cards and adapts " +
                        "pronunciation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(state.pairs, key = { it.id }) { pair ->
                val mode = pair.workspaceMode
                val source = Language.fromCode(pair.sourceCode)
                val target = Language.fromCode(pair.targetCode)
                Card(modifier = Modifier.fillMaxWidth().clickable { viewModel.setActive(pair.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = pair.id == state.activePairId,
                            onClick = { viewModel.setActive(pair.id) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (mode == WorkspaceMode.GENERAL) {
                                Text(
                                    pair.displayTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(source.displayName, style = MaterialTheme.typography.bodyMedium)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "to", modifier = Modifier.padding(horizontal = 2.dp))
                                    Text(
                                        target.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (pair.name.isNotBlank()) {
                                    Text(pair.name, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                stringResource(
                                    if (mode == WorkspaceMode.GENERAL) R.string.workspace_mode_general
                                    else R.string.workspace_mode_language
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { editing = pair }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.workspace_edit))
                        }
                        IconButton(onClick = { viewModel.deletePair(pair) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete pair")
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        WorkspaceDialog(
            initial = null,
            onConfirm = { name, mode, source, target ->
                viewModel.createWorkspace(mode, source, target, name)
                showAdd = false
            },
            onDismiss = { showAdd = false }
        )
    }
    editing?.let { pair ->
        WorkspaceDialog(
            initial = pair,
            onConfirm = { name, mode, source, target ->
                // Languages are only editable when a General workspace becomes a language one.
                val needsLanguages = pair.workspaceMode == WorkspaceMode.GENERAL && mode == WorkspaceMode.LANGUAGE
                viewModel.updateWorkspace(pair, name, mode, source.takeIf { needsLanguages }, target.takeIf { needsLanguages })
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
}

/** Create a workspace (initial == null) or edit one: pick Language / General mode, name, languages. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceDialog(
    initial: LanguagePairEntity?,
    onConfirm: (name: String, mode: WorkspaceMode, source: Language, target: Language) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(initial?.workspaceMode ?: WorkspaceMode.LANGUAGE) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var source by remember { mutableStateOf(initial?.let { Language.fromCode(it.sourceCode) } ?: Language.PERSIAN) }
    var target by remember { mutableStateOf(initial?.let { Language.fromCode(it.targetCode) } ?: Language.ENGLISH) }
    // An existing language pair keeps its languages; they are chosen at creation or when a
    // General workspace is turned into a language one.
    val languagesEditable = initial == null || initial.workspaceMode == WorkspaceMode.GENERAL

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.workspace_new else R.string.workspace_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.workspace_mode_label), style = MaterialTheme.typography.labelLarge)
                // One full-width row per mode (a cramped segmented control clipped the labels).
                WorkspaceMode.entries.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { mode = option },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == option, onClick = { mode = option })
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(
                                    if (option == WorkspaceMode.GENERAL) R.string.workspace_mode_general
                                    else R.string.workspace_mode_language
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                stringResource(
                                    if (option == WorkspaceMode.GENERAL) R.string.workspace_mode_general_desc
                                    else R.string.workspace_mode_language_desc
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.workspace_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode == WorkspaceMode.LANGUAGE) {
                    if (languagesEditable) {
                        LanguageDropdown("I speak (source)", source) { source = it }
                        LanguageDropdown("I'm learning (target)", target) { target = it }
                    } else {
                        Text(
                            "${source.displayName} → ${target.displayName}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, mode, source, target) },
                enabled = mode == WorkspaceMode.LANGUAGE || name.isNotBlank()
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    selected: Language,
    onSelect: (Language) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Language.entries.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.displayName) },
                    onClick = {
                        onSelect(language)
                        expanded = false
                    }
                )
            }
        }
    }
}
