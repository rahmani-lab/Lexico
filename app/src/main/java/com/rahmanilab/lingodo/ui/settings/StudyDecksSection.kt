package com.rahmanilab.lingodo.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rahmanilab.lingodo.R

private val IndentStep = 20.dp

/**
 * The body of Settings → Study decks: two collapsible roots — Reading (books & chapters) and regular
 * decks — each with an "n / m active" badge. Inside, parent decks expand to their sub-decks; a parent's
 * switch turns its whole subtree on/off and a partly-on parent shows an "n/m" count. Collapsed by
 * default so Settings stays compact. All paddings are start/end, so it mirrors correctly in RTL.
 */
@Composable
fun StudyDecksContent(
    tree: StudyDecksTree,
    onToggle: (ids: Collection<Long>, included: Boolean) -> Unit
) {
    Text(
        stringResource(R.string.settings_study_decks_desc),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (tree.reading.isEmpty() && tree.regular.isEmpty()) {
        Text(
            stringResource(R.string.settings_study_decks_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    StudyRoot(
        title = stringResource(R.string.settings_study_reading),
        key = "reading",
        active = tree.readingActive,
        total = tree.readingTotal,
        nodes = tree.reading,
        onToggle = onToggle
    )
    StudyRoot(
        title = stringResource(R.string.settings_study_regular),
        key = "regular",
        active = tree.regularActive,
        total = tree.regularTotal,
        nodes = tree.regular,
        onToggle = onToggle
    )
}

@Composable
private fun StudyRoot(
    title: String,
    key: String,
    active: Int,
    total: Int,
    nodes: List<DeckNode>,
    onToggle: (Collection<Long>, Boolean) -> Unit
) {
    var expanded by rememberSaveable(key) { mutableStateOf(false) }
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
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                CountBadge(stringResource(R.string.settings_study_active_count, active, total), active > 0)
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
                    modifier = Modifier.rotate(if (expanded) 180f else 0f)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                    if (nodes.isEmpty()) {
                        Text(
                            stringResource(R.string.settings_study_section_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }
                    nodes.forEach { DeckNodeRow(it, depth = 0, onToggle = onToggle) }
                }
            }
        }
    }
}

@Composable
private fun DeckNodeRow(
    node: DeckNode,
    depth: Int,
    onToggle: (Collection<Long>, Boolean) -> Unit
) {
    var expanded by rememberSaveable("deck-${node.id}") { mutableStateOf(false) }
    val hasChildren = node.children.isNotEmpty()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val connector = MaterialTheme.colorScheme.outlineVariant

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = IndentStep * depth)
                .drawBehind {
                    // A subtle vertical connector under the parent, drawn on the start side.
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
                        // Pointing along the reading direction when collapsed, down when open.
                        modifier = Modifier.rotate(if (expanded) 90f else 0f)
                    )
                }
            } else {
                Spacer(Modifier.width(40.dp))
            }
            Text(
                node.name,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                fontWeight = if (hasChildren) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp)
            )
            if (hasChildren && node.partial) {
                CountBadge("${node.active}/${node.total}", true)
                Spacer(Modifier.width(8.dp))
            }
            // A parent's switch controls its whole subtree: tapping when not all are on turns all on.
            Switch(
                checked = node.allOn,
                onCheckedChange = { onToggle(node.subtreeIds, !node.allOn) },
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        if (hasChildren) {
            AnimatedVisibility(visible = expanded) {
                Column {
                    node.children.forEach { DeckNodeRow(it, depth = depth + 1, onToggle = onToggle) }
                }
            }
        }
    }
}

@Composable
private fun CountBadge(text: String, highlighted: Boolean) {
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
