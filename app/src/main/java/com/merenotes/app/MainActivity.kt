package com.merenotes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.merenotes.app.ui.NotesViewModel
import com.merenotes.app.ui.screens.HomeScreen
import com.merenotes.app.ui.screens.NoteEditorScreen
import com.merenotes.app.ui.theme.MereNotesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NotesViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MereNotesTheme(
                themeMode = uiState.preferences.themeMode,
                useDynamicColor = uiState.preferences.useDynamicColor
            ) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable(
                        route = "home",
                        enterTransition = { fadeIn(tween(200)) },
                        exitTransition = { fadeOut(tween(200)) }
                    ) {
                        HomeScreen(
                            uiState = uiState,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onFilterChange = viewModel::onFilterChange,
                            onToggleViewMode = viewModel::toggleViewMode,
                            onThemeModeChange = viewModel::setThemeMode,
                            onDynamicColorChange = viewModel::setDynamicColor,
                            onCreateNote = { startWithChecklist ->
                                navController.navigate("editor/0?checklist=$startWithChecklist")
                            },
                            onOpenNote = { noteId ->
                                navController.navigate("editor/$noteId?checklist=false")
                            },
                            onTogglePin = viewModel::togglePinned,
                            onChangeColor = viewModel::updateNoteColor,
                            onDuplicate = viewModel::duplicateNote,
                            onToggleArchive = viewModel::toggleArchived,
                            onDeleteNote = viewModel::deleteNote
                        )
                    }

                    composable(
                        route = "editor/{noteId}?checklist={checklist}",
                        arguments = listOf(
                            navArgument("noteId") { type = NavType.LongType },
                            navArgument("checklist") {
                                type = NavType.BoolType
                                defaultValue = false
                            }
                        ),
                        enterTransition = {
                            slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220))
                        },
                        exitTransition = {
                            slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180))
                        }
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                        val startWithChecklist = backStackEntry.arguments?.getBoolean("checklist") ?: false

                        NoteEditorScreen(
                            noteId = noteId,
                            startWithChecklist = startWithChecklist,
                            onLoadNote = viewModel::loadNote,
                            onSaveNote = { id, title, content, checklist, tags, category, color, isPinned, isArchived, createdAt ->
                                viewModel.saveNote(
                                    id = id,
                                    title = title,
                                    content = content,
                                    checklist = checklist,
                                    tags = tags,
                                    category = category,
                                    color = color,
                                    isPinned = isPinned,
                                    isArchived = isArchived,
                                    createdAt = createdAt
                                )
                            },
                            onDeleteNote = viewModel::deleteNote,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
