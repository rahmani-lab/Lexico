package com.rahmanilab.lingodo.ui.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rahmanilab.lingodo.R

/**
 * Options for a quick single-item export (a deck or a book): include review progress, and — for a
 * book — also its vocabulary deck and cards. Defaults suit sharing: no progress, with the deck.
 */
@Composable
fun ExportOptionsDialog(
    name: String,
    offerLinkedDeck: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (includeProgress: Boolean, includeLinkedDeck: Boolean) -> Unit
) {
    var progress by remember { mutableStateOf(false) }
    var deck by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_options_title, name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwitchLine(stringResource(R.string.selective_include_progress), stringResource(R.string.selective_include_progress_desc), progress) { progress = it }
                if (offerLinkedDeck) {
                    SwitchLine(stringResource(R.string.export_include_vocab_deck), null, deck) { deck = it }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(progress, deck) }) { Text(stringResource(R.string.action_export)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
fun SwitchLine(label: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** A safe default file name for an export, e.g. "TOEFL.lingodo.json". */
fun exportFileName(name: String): String =
    name.replace(Regex("[\\\\/:*?\"<>|\\n\\r]"), "_").trim().ifBlank { "lingodo" } + ".lingodo.json"
