package com.rahmanilab.lingodo.ui.backup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.ui.settings.DeckNode

private val IndentStep = 20.dp

/**
 * A collapsible root section ("Reading", "Regular decks") of a selection list: title, "n selected"
 * badge and a chevron. Used by both the selective-export screen and the import preview.
 */
@Composable
fun SelectionRoot(
    title: String,
    key: String,
    selected: Int,
    startExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(key) { mutableStateOf(startExpanded) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Badge(stringResource(R.string.selective_selected_count, selected), selected > 0)
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                    modifier = Modifier.rotate(if (expanded) 180f else 0f)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), content = content)
            }
        }
    }
}

/** One row per top-level deck, recursively nested, with a tri-state checkbox that toggles the subtree. */
@Composable
fun DeckSelectionRows(
    nodes: List<DeckNode>,
    onToggle: (ids: Collection<Long>, selected: Boolean) -> Unit,
    depth: Int = 0
) {
    nodes.forEach { DeckSelectionRow(it, depth, onToggle) }
}

@Composable
private fun DeckSelectionRow(node: DeckNode, depth: Int, onToggle: (Collection<Long>, Boolean) -> Unit) {
    var expanded by rememberSaveable("sel-deck-${node.id}") { mutableStateOf(depth == 0) }
    val hasChildren = node.children.isNotEmpty()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val connector = MaterialTheme.colorScheme.outlineVariant

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = IndentStep * depth)
                .drawBehind {
                    if (depth > 0) {
                        val x = if (rtl) size.width - 6.dp.toPx() else 6.dp.toPx()
                        drawLine(connector, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
                    }
                }
                .padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasChildren) {
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                        modifier = Modifier.rotate(if (expanded) 90f else 0f)
                    )
                }
            } else {
                Spacer(Modifier.width(40.dp))
            }
            TriStateCheckbox(
                state = when {
                    node.allOn -> ToggleableState.On
                    node.partial -> ToggleableState.Indeterminate
                    else -> ToggleableState.Off
                },
                onClick = { onToggle(node.subtreeIds, !node.allOn) }
            )
            Text(
                node.name,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (hasChildren) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp, horizontal = 4.dp)
            )
            Text(
                stringResource(R.string.deck_count_total, node.cardCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
        if (hasChildren) {
            AnimatedVisibility(visible = expanded) {
                DeckSelectionRows(node.children, onToggle, depth + 1)
            }
        }
    }
}

/** A plain checkbox row (a Reading book): title, chapter count, optional trailing detail. */
@Composable
fun BookSelectionRow(
    title: String,
    meta: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.width(40.dp))
        androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Column(Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Badge(text: String, highlighted: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
