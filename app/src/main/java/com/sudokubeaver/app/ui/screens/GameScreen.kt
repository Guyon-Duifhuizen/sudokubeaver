package com.sudokubeaver.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sudokubeaver.app.ui.components.SmartCoachPanel
import com.sudokubeaver.app.ui.components.SudokuBoardView
import com.sudokubeaver.app.ui.components.SudokuControlsAndKeypad
import com.sudokubeaver.app.ui.theme.TabularNumStyle
import com.sudokubeaver.app.viewmodel.ActiveGameUiState
import com.sudokubeaver.app.viewmodel.InputMode
import com.sudokubeaver.app.viewmodel.SudokuViewModel
import com.sudokubeaver.domain.model.AppSettings
import com.sudokubeaver.domain.model.SudokuUnits
import com.sudokubeaver.domain.model.Technique
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    uiState: ActiveGameUiState,
    settings: AppSettings,
    onTickTimer: () -> Unit,
    onPersistNow: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onCellClick: (Int) -> Unit,
    onModeChange: (InputMode) -> Unit,
    onDigitTap: (Int) -> Unit,
    onErase: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHintClick: () -> Unit,
    onShowProof: () -> Unit,
    onApplyHint: () -> Unit,
    onDismissHint: () -> Unit,
    onDrillTechnique: (Technique) -> Unit,
    onFastFill: (SudokuViewModel.FastFillScope) -> Unit,
    onDismissSolved: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.game.id, uiState.game.isCompleted) {
        while (!uiState.game.isCompleted) {
            delay(1_000L)
            onTickTimer()
        }
    }

    DisposableEffect(uiState.game.id) {
        onDispose { onPersistNow() }
    }

    val game = uiState.game
    val hint = uiState.activeHint

    // Compute board overlays for Hint Level 1 (Nudge region only) vs Level 2 (Pattern + Eliminations)
    val nudgeCells = if (hint != null && hint.level == 1) hint.step.nudgeRegionCells else emptySet()
    val patternCells = if (hint != null && hint.level >= 2) hint.step.patternCells else emptySet()
    val secondaryCells = if (hint != null && hint.level >= 2) hint.step.secondaryCells else emptySet()
    val eliminations = if (hint != null && hint.level >= 2) hint.step.eliminations else emptyMap()
    val forcedPlacement = if (hint != null && hint.level >= 2) hint.step.placement else null
    val hintOverlayMarks = remember(hint, game.current.values, game.current.suppressedCandidates) {
        if (hint != null && hint.level >= 2) {
            SudokuUnits.computeFocusedStepMarks(game.toSolverGrid().candidates, hint.step).toList()
        } else {
            emptyList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Compact top bar (keeps entire 9x9 board + keypad fitting cleanly without scrolling!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDuration(game.elapsedSeconds),
                            style = TabularNumStyle.copy(
                                fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Text(
                            text = "• Hints: ${game.hintsUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
        }

        // Optional status banner (e.g., contradiction warning before hint)
        uiState.statusBanner?.let { msg ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = msg,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        // Full-width square 9x9 Sudoku board
        SudokuBoardView(
            givens = game.givens,
            values = game.current.values,
            cornerMarks = game.current.cornerMarks,
            centerMarks = game.current.centerMarks,
            selectedCell = uiState.selectedCell,
            highlightedDigit = uiState.highlightedDigit,
            highlightConflicts = settings.highlightConflicts,
            highlightDigitHouses = hint == null ||
                (uiState.selectedCell != null && game.current.values[uiState.selectedCell] == uiState.highlightedDigit),
            nudgeCells = nudgeCells,
            patternCells = patternCells,
            secondaryCells = secondaryCells,
            eliminations = eliminations,
            forcedPlacement = forcedPlacement,
            hintOverlayMarks = hintOverlayMarks,
            onCellClick = onCellClick,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        // Inline Smart Coach Panel (when hint is open) OR Controls & Keypad
        if (hint != null) {
            SmartCoachPanel(
                hintState = hint,
                onShowProof = onShowProof,
                onApplyStep = onApplyHint,
                onDrillTechnique = onDrillTechnique,
                onDismiss = onDismissHint,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        } else {
            SudokuControlsAndKeypad(
                inputMode = uiState.inputMode,
                values = game.current.values,
                highlightedDigit = uiState.highlightedDigit,
                canUndo = game.undoStack.isNotEmpty(),
                canRedo = game.redoStack.isNotEmpty(),
                hasSelection = uiState.selectedCell != null,
                onModeChange = onModeChange,
                onDigitTap = onDigitTap,
                onErase = onErase,
                onUndo = onUndo,
                onRedo = onRedo,
                onHintClick = onHintClick,
                onFastFill = onFastFill,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }

    // Solved celebration dialog
    if (uiState.showSolvedDialog) {
        AlertDialog(
            onDismissRequest = onDismissSolved,
            title = { Text("Puzzle Solved!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("You finished ${game.title} with pure logic.")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Time: ${formatDuration(game.elapsedSeconds)}  •  Hints applied: ${game.hintsUsed}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onDismissSolved()
                    onBack()
                }) {
                    Text("Back to Play")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSolved) {
                    Text("Admire Board")
                }
            }
        )
    }
}
