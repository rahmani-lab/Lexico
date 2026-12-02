package com.rahmanilab.lingodo.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rahmanilab.lingodo.domain.model.WorkspaceMode
import com.rahmanilab.lingodo.ui.browse.BrowseScreen
import com.rahmanilab.lingodo.ui.decks.DecksScreen
import com.rahmanilab.lingodo.ui.editcard.EditCardScreen
import com.rahmanilab.lingodo.ui.help.HelpScreen
import com.rahmanilab.lingodo.ui.home.HomeScreen
import com.rahmanilab.lingodo.ui.navigation.Routes
import com.rahmanilab.lingodo.ui.navigation.topLevelDestinations
import com.rahmanilab.lingodo.ui.navigation.topLevelFor
import com.rahmanilab.lingodo.ui.practice.SmartPracticeScreen
import com.rahmanilab.lingodo.ui.practice.WritingPracticeScreen
import com.rahmanilab.lingodo.ui.reading.ChapterEditorScreen
import com.rahmanilab.lingodo.ui.reading.ReaderScreen
import com.rahmanilab.lingodo.ui.reading.ReadingBookScreen
import com.rahmanilab.lingodo.ui.reading.ReadingLibraryScreen
import com.rahmanilab.lingodo.ui.review.ReviewScreen
import com.rahmanilab.lingodo.ui.backup.SelectiveExportScreen
import com.rahmanilab.lingodo.ui.settings.SettingsScreen
import com.rahmanilab.lingodo.ui.statistics.StatisticsScreen
import com.rahmanilab.lingodo.ui.workspace.WorkspaceScreen

@Composable
fun LingoDoApp() {
    val container = rememberAppContainer()
    val workspaceMode by container.languagePairRepository.activeMode
        .collectAsStateWithLifecycle(initialValue = WorkspaceMode.LANGUAGE)
    CompositionLocalProvider(LocalWorkspaceMode provides workspaceMode) {
        LingoDoAppContent()
    }
}

@Composable
private fun LingoDoAppContent() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTopLevel = topLevelFor(currentRoute)

    Scaffold(
        bottomBar = {
            if (currentTopLevel != null) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentTopLevel.routePrefix == destination.routePrefix,
                            onClick = {
                                navController.navigate(destination.navRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(destination.icon, contentDescription = stringResource(destination.labelRes))
                            },
                            // One line, never broken mid-word: compact label, ellipsis as a last resort.
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onStartReview = { navController.navigate(Routes.review()) },
                    onAddCard = { navController.navigate(Routes.editCard()) },
                    onOpenWorkspace = { navController.navigate(Routes.WORKSPACE) },
                    onOpenPractice = { navController.navigate(Routes.SMART_PRACTICE) },
                    onOpenReading = { navController.navigate(Routes.READING) }
                )
            }

            composable(Routes.DECKS) {
                DecksScreen(
                    onStudyDeck = { deckId -> navController.navigate(Routes.review(deckId)) },
                    onOpenDeck = { deckId -> navController.navigate(Routes.browse(deckId)) }
                )
            }

            composable(
                route = Routes.BROWSE,
                arguments = listOf(
                    navArgument(Routes.ARG_DECK_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_ID
                    }
                )
            ) {
                BrowseScreen(
                    onEditCard = { cardId -> navController.navigate(Routes.editCard(cardId = cardId)) },
                    onAddCard = { navController.navigate(Routes.editCard()) }
                )
            }

            composable(Routes.STATS) { StatisticsScreen() }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onOpenWorkspace = { navController.navigate(Routes.WORKSPACE) },
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenSelectiveExport = { navController.navigate(Routes.SELECTIVE_EXPORT) }
                )
            }

            composable(Routes.SELECTIVE_EXPORT) {
                SelectiveExportScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.WORKSPACE) {
                WorkspaceScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.HELP) {
                HelpScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.SMART_PRACTICE) {
                SmartPracticeScreen(
                    onBack = { navController.popBackStack() },
                    onOpenWriting = { navController.navigate(Routes.WRITING_PRACTICE) }
                )
            }

            composable(Routes.READING) {
                ReadingLibraryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBook = { navController.navigate(Routes.readingBook(it)) }
                )
            }

            composable(
                route = Routes.READING_BOOK,
                arguments = listOf(navArgument(Routes.ARG_BOOK_ID) { type = NavType.LongType })
            ) {
                ReadingBookScreen(
                    onBack = { navController.popBackStack() },
                    onAddChapter = { navController.navigate(Routes.readingEdit(it)) },
                    onEditChapter = { bookId, chapterId -> navController.navigate(Routes.readingEdit(bookId, chapterId)) },
                    onReadChapter = { navController.navigate(Routes.reader(it)) }
                )
            }

            composable(
                route = Routes.READING_EDIT,
                arguments = listOf(
                    navArgument(Routes.ARG_BOOK_ID) { type = NavType.LongType },
                    navArgument(Routes.ARG_CHAPTER_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_ID
                    }
                )
            ) {
                ChapterEditorScreen(onDone = { navController.popBackStack() })
            }

            composable(
                route = Routes.READER,
                arguments = listOf(navArgument(Routes.ARG_CHAPTER_ID) { type = NavType.LongType })
            ) {
                ReaderScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.WRITING_PRACTICE) {
                WritingPracticeScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = Routes.REVIEW,
                arguments = listOf(
                    navArgument(Routes.ARG_DECK_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_ID
                    }
                )
            ) {
                ReviewScreen(onExit = { navController.popBackStack() })
            }

            composable(
                route = Routes.EDIT_CARD,
                arguments = listOf(
                    navArgument(Routes.ARG_CARD_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_ID
                    },
                    navArgument(Routes.ARG_DECK_ID) {
                        type = NavType.LongType
                        defaultValue = Routes.NO_ID
                    }
                )
            ) {
                EditCardScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
