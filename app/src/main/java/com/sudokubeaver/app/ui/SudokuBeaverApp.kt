package com.sudokubeaver.app.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sudokubeaver.app.ui.screens.DrillScreen
import com.sudokubeaver.app.ui.screens.ExampleScreen
import com.sudokubeaver.app.ui.screens.GameScreen
import com.sudokubeaver.app.ui.screens.ImportScreen
import com.sudokubeaver.app.ui.screens.LearnScreen
import com.sudokubeaver.app.ui.screens.PlayScreen
import com.sudokubeaver.app.ui.screens.PracticeScreen
import com.sudokubeaver.app.ui.screens.SettingsSheet
import com.sudokubeaver.app.viewmodel.SudokuViewModel

private enum class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    PLAY("play", "Play", Icons.Rounded.GridOn),
    PRACTICE("practice", "Practice", Icons.Rounded.FitnessCenter),
    IMPORT("import", "Import", Icons.Rounded.UploadFile),
    LEARN("learn", "Learn", Icons.AutoMirrored.Rounded.MenuBook)
}

private const val ROUTE_GAME = "game"
private const val ROUTE_DRILL = "drill"
private const val ROUTE_EXAMPLE = "example"

@Composable
fun SudokuBeaverApp(viewModel: SudokuViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val savedGames by viewModel.savedGames.collectAsStateWithLifecycle()
    val practiceStats by viewModel.practiceStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeGame by viewModel.activeGame.collectAsStateWithLifecycle()
    val activeDrill by viewModel.activeDrill.collectAsStateWithLifecycle()
    val activeExample by viewModel.activeExample.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }

    val showBottomBar = currentRoute in BottomDestination.entries.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomDestination.PLAY.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable(BottomDestination.PLAY.route) {
                PlayScreen(
                    savedGames = savedGames,
                    isGenerating = isGenerating,
                    onResumeGame = { game ->
                        viewModel.resumeGame(game) {
                            navController.navigate(ROUTE_GAME)
                        }
                    },
                    onDeleteGame = viewModel::deleteSavedGame,
                    onStartNewGame = { tier ->
                        viewModel.startNewGame(tier) {
                            navController.navigate(ROUTE_GAME)
                        }
                    },
                    onOpenSettings = { showSettings = true }
                )
            }

            composable(BottomDestination.PRACTICE.route) {
                PracticeScreen(
                    statsMap = practiceStats,
                    isGenerating = isGenerating,
                    onStartTechniqueDrill = { tech ->
                        viewModel.startTechniqueDrill(tech) {
                            navController.navigate(ROUTE_DRILL)
                        }
                    },
                    onStartMixedDrill = { pool ->
                        viewModel.startMixedDrill(pool) {
                            navController.navigate(ROUTE_DRILL)
                        }
                    }
                )
            }

            composable(BottomDestination.IMPORT.route) {
                ImportScreen(
                    uiState = importState,
                    onSelectCell = viewModel::selectImportCell,
                    onSetEntryRole = viewModel::setImportEntryRole,
                    onDigitTap = viewModel::onImportDigitTap,
                    onEraseCell = viewModel::eraseImportCell,
                    onClearGrid = viewModel::clearImportGrid,
                    onPasteChange = viewModel::onImportPasteChange,
                    onLaunchGame = { openHint ->
                        viewModel.launchImportedGame(openHint) {
                            navController.navigate(ROUTE_GAME)
                        }
                    }
                )
            }

            composable(BottomDestination.LEARN.route) {
                LearnScreen(
                    statsMap = practiceStats,
                    isGenerating = isGenerating,
                    onViewExample = { tech ->
                        viewModel.openTechniqueExample(tech) {
                            navController.navigate(ROUTE_EXAMPLE)
                        }
                    },
                    onPracticeTechnique = { tech ->
                        viewModel.startTechniqueDrill(tech) {
                            navController.navigate(ROUTE_DRILL)
                        }
                    }
                )
            }

            composable(
                route = ROUTE_GAME,
                enterTransition = { fadeIn(animationSpec = tween(120)) },
                exitTransition = { fadeOut(animationSpec = tween(90)) },
                popEnterTransition = { fadeIn(animationSpec = tween(120)) },
                popExitTransition = { fadeOut(animationSpec = tween(90)) }
            ) {
                val state = activeGame
                if (state != null) {
                    GameScreen(
                        uiState = state,
                        settings = settings,
                        onTickTimer = viewModel::tickGameTimer,
                        onPersistNow = viewModel::persistActiveGameNow,
                        onBack = { navController.popBackStack() },
                        onOpenSettings = { showSettings = true },
                        onCellClick = viewModel::selectCell,
                        onModeChange = viewModel::setInputMode,
                        onDigitTap = viewModel::onDigitTap,
                        onErase = viewModel::eraseSelectedCell,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onHintClick = viewModel::requestSmartHint,
                        onShowProof = viewModel::advanceHintToProof,
                        onApplyHint = viewModel::applyHintStep,
                        onDismissHint = viewModel::dismissHint,
                        onDrillTechnique = { tech ->
                            viewModel.dismissHint()
                            viewModel.startTechniqueDrill(tech) {
                                navController.navigate(ROUTE_DRILL)
                            }
                        },
                        onFastFill = viewModel::fastFillCandidates,
                        onDismissSolved = viewModel::dismissSolvedDialog
                    )
                }
            }

            composable(
                route = ROUTE_DRILL,
                enterTransition = { fadeIn(animationSpec = tween(120)) },
                exitTransition = { fadeOut(animationSpec = tween(90)) },
                popEnterTransition = { fadeIn(animationSpec = tween(120)) },
                popExitTransition = { fadeOut(animationSpec = tween(90)) }
            ) {
                val state = activeDrill
                if (state != null) {
                    DrillScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onCellClick = viewModel::selectDrillCell,
                        onDigitAction = viewModel::onDrillDigitAction,
                        onCycleNotation = viewModel::cycleDrillNotationMode,
                        onHintClick = viewModel::advanceDrillHint,
                        onRevealClick = viewModel::revealDrillSolution,
                        onNextDrill = viewModel::nextDrill
                    )
                }
            }

            composable(
                route = ROUTE_EXAMPLE,
                enterTransition = { fadeIn(animationSpec = tween(120)) },
                exitTransition = { fadeOut(animationSpec = tween(90)) },
                popEnterTransition = { fadeIn(animationSpec = tween(120)) },
                popExitTransition = { fadeOut(animationSpec = tween(90)) }
            ) {
                val state = activeExample
                if (state != null) {
                    ExampleScreen(
                        uiState = state,
                        isGenerating = isGenerating,
                        onBack = { navController.popBackStack() },
                        onCellClick = viewModel::selectExampleCell,
                        onCycleNotation = viewModel::cycleExampleNotationMode,
                        onPrevStage = viewModel::previousExampleStage,
                        onNextStage = viewModel::nextExampleStage,
                        onPrevExample = viewModel::previousExample,
                        onJumpStandard = viewModel::jumpToStandardExample,
                        onDifferentExample = viewModel::nextOrDifferentExample,
                        onPracticeTechnique = { tech ->
                            viewModel.startTechniqueDrill(tech) {
                                navController.navigate(ROUTE_DRILL)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onThemeModeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColor,
            onDrillNotationModeChange = viewModel::setDrillNotationMode,
            onAutoRemoveMarksChange = viewModel::setAutoRemoveMarks,
            onHighlightConflictsChange = viewModel::setHighlightConflicts,
            onAllowUniqueRectangleChange = viewModel::setAllowUniqueRectangle,
            onDismiss = { showSettings = false }
        )
    }
}
