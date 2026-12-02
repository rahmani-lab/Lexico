package com.rahmanilab.lingodo.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.lingodo.R
import com.rahmanilab.lingodo.domain.model.WorkspaceMode
import com.rahmanilab.lingodo.ui.LocalWorkspaceMode
import com.rahmanilab.lingodo.ui.components.EmptyState
import com.rahmanilab.lingodo.ui.components.StatTile
import com.rahmanilab.lingodo.ui.theme.BrandGradientEnd
import com.rahmanilab.lingodo.ui.theme.BrandGradientMid
import com.rahmanilab.lingodo.ui.theme.BrandGradientStart

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onStartReview: () -> Unit,
    onAddCard: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenReading: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LingoDo") },
                actions = {
                    IconButton(onClick = onOpenWorkspace) {
                        Icon(Icons.Filled.Language, contentDescription = stringResource(R.string.home_language_pairs))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Which workspace (and kind) the dashboard belongs to.
            if (state.workspaceTitle.isNotBlank()) {
                Text(
                    state.workspaceTitle + " · " + stringResource(
                        if (LocalWorkspaceMode.current == WorkspaceMode.GENERAL) R.string.workspace_mode_general
                        else R.string.workspace_mode_language
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!state.loading && !state.hasCards) {
                // A brand-new (empty) workspace still gets the full dashboard below; this is just
                // a welcome note on top instead of replacing the whole screen.
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.home_welcome_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            stringResource(R.string.home_welcome_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                ReviewHero(
                    dueCount = state.dueCount,
                    newCount = state.newCount,
                    onStartReview = onStartReview
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    value = state.reviewsToday.toString(),
                    label = stringResource(R.string.home_reviews_today),
                    icon = Icons.Filled.Task,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    value = state.streak.toString(),
                    label = stringResource(R.string.home_day_streak),
                    icon = Icons.Filled.LocalFireDepartment,
                    modifier = Modifier.weight(1f)
                )
            }

            // Vocabulary Smart Practice (and the Writing coach behind it) is language-learning only.
            if (LocalWorkspaceMode.current == WorkspaceMode.LANGUAGE) {
                OutlinedButton(
                    onClick = onOpenPractice,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  " + stringResource(R.string.home_smart_practice))
                }
            }

            OutlinedButton(
                onClick = onOpenReading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Book, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  " + stringResource(R.string.home_reading))
            }

            OutlinedButton(
                onClick = onAddCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  " + stringResource(R.string.home_add_card))
            }
        }
    }
}

/** The headline hero card — a soft violet gradient with the day's workload and the primary CTA. */
@Composable
private fun ReviewHero(
    dueCount: Int,
    newCount: Int,
    onStartReview: () -> Unit
) {
    val total = dueCount + newCount
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 12.dp, shape = shape, spotColor = BrandGradientMid)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(BrandGradientStart, BrandGradientMid, BrandGradientEnd)
                )
            )
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(
                if (total > 0) R.string.home_review_ready else R.string.home_caught_up
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CountBadge(count = dueCount, label = stringResource(R.string.home_due))
            CountBadge(count = newCount, label = stringResource(R.string.home_new))
        }
        Button(
            onClick = onStartReview,
            enabled = total > 0,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = BrandGradientStart,
                disabledContainerColor = Color.White.copy(alpha = 0.45f),
                disabledContentColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text("  " + stringResource(R.string.home_start_review))
        }
    }
}

@Composable
private fun CountBadge(count: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}
