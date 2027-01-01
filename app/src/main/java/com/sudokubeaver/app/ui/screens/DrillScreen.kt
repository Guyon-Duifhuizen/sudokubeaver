package com.sudokubeaver.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sudokubeaver.app.ui.components.DigitKeypadRow
import com.sudokubeaver.app.ui.components.SudokuBoardView
import com.sudokubeaver.app.viewmodel.DrillFeedback
import com.sudokubeaver.app.viewmodel.DrillUiState
import com.sudokubeaver.domain.model.NotationMode
import com.sudokubeaver.domain.model.SudokuUnits

@Composable
fun DrillScreen(
    uiState: DrillUiState,
    onBack: () -> Unit,
    onCellClick: (Int) -> Unit,
    onDigitAction: (Int) -> Unit,
    onCycleNotation: () -> Unit,
    onHintClick: () -> Unit,
    onRevealClick: () -> Unit,
    onNextDrill: () -> Unit,
    modifier: Modifier = Modifier
) {
    val step = uiState.activeStep
    val isPlacement = step.isPlacement

    val nudgeCells = if (uiState.hintLevel == 1 && !uiState.completed) step.nudgeRegionCells else emptySet()
    val patternCells = if (uiState.hintLevel >= 2 || uiState.completed) step.patternCells else emptySet()
    val secondaryCells = if (uiState.hintLevel >= 2 || uiState.completed) step.secondaryCells else emptySet()
    val shownElims = if (uiState.hintLevel >= 2 || uiState.completed) step.eliminations else emptyMap()
    val shownPlacement = if (uiState.hintLevel >= 2 && !uiState.completed) step.placement else null

    val displayedCornerMarks = remember(uiState.notationMode, uiState.currentValues, uiState.currentCandidates) {
        if (uiState.notationMode == NotationMode.SNYDER) {
            SudokuUnits.computeSnyderMarks(
                uiState.currentValues.toIntArray(),
                uiState.currentCandidates.toIntArray()
            ).toList()
        } else {
            List(81) { 0 }
        }
    }

    val displayedCenterMarks = remember(uiState.notationMode, uiState.currentCandidates) {
        if (uiState.notationMode == NotationMode.FULL) {
            uiState.currentCandidates
        } else {
            List(81) { 0 }
        }
    }

    val hintOverlayMarks = remember(uiState.hintLevel, uiState.completed, step, uiState.currentCandidates) {
        if (uiState.hintLevel >= 2 || uiState.completed) {
            SudokuUnits.computeFocusedStepMarks(uiState.currentCandidates.toIntArray(), step).toList()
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
        // Compact Top Bar with Notation mode chip (Clean / Snyder / All Notes) & Streak badge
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
                        text = if (uiState.isMixedMode && !uiState.completed) "Mixed Pattern Drill" else step.technique.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isPlacement) {
                            "Tap the forced cell & its digit"
                        } else {
                            "Tap a target cell & the digit to remove"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.notationMode != NotationMode.OFF,
                    onClick = onCycleNotation,
                    label = { Text(uiState.notationMode.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.GridOn,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = uiState.sessionStreak.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Hint or feedback banner
        val feedback = uiState.feedback
        val bannerText: String? = when {
            feedback != null -> when (feedback) {
                is DrillFeedback.Correct -> feedback.message
                is DrillFeedback.Partial -> feedback.message
                is DrillFeedback.TrueButDifferentTechnique -> feedback.message
                is DrillFeedback.Incorrect -> feedback.message
            }
            uiState.hintLevel == 1 -> "Hint: ${step.nudgeText}"
            uiState.hintLevel >= 2 -> "Why: ${step.explanation}"
            else -> null
        }

        if (bannerText != null) {
            val (bg, fg) = when (feedback) {
                is DrillFeedback.Correct, is DrillFeedback.Partial ->
                    MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                is DrillFeedback.TrueButDifferentTechnique ->
                    MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                is DrillFeedback.Incorrect ->
                    MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                null ->
                    MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            }
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                shape = RoundedCornerShape(12.dp),
                color = bg
            ) {
                Text(
                    text = bannerText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = fg
                )
            }
        }

        // Pre-advanced 9x9 board
        SudokuBoardView(
            givens = uiState.drill.initialValues.toList(),
            values = uiState.currentValues,
            cornerMarks = displayedCornerMarks,
            centerMarks = displayedCenterMarks,
            selectedCell = uiState.selectedCell,
            highlightedDigit = uiState.highlightedDigit,
            highlightDigitHouses = uiState.highlightDigitHouses,
            nudgeCells = nudgeCells,
            patternCells = patternCells,
            secondaryCells = secondaryCells,
            eliminations = shownElims,
            forcedPlacement = shownPlacement,
            hintOverlayMarks = hintOverlayMarks,
            onCellClick = onCellClick,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        // Bottom Drill Controls
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.completed) {
                Button(
                    onClick = onNextDrill,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Next Drill")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onHintClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (uiState.hintLevel == 0) "Nudge" else "Show Pattern")
                    }
                    OutlinedButton(
                        onClick = onRevealClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Reveal Step")
                    }
                }
                DigitKeypadRow(
                    remainingCounts = null,
                    highlightedDigit = uiState.highlightedDigit,
                    showRemaining = false,
                    onDigitTap = onDigitAction
                )
            }
        }
    }
}
