package com.sudokubeaver.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Refresh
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
import com.sudokubeaver.app.ui.components.SudokuBoardView
import com.sudokubeaver.app.viewmodel.ExampleUiState
import com.sudokubeaver.domain.model.NotationMode
import com.sudokubeaver.domain.model.SudokuUnits
import com.sudokubeaver.domain.model.Technique

/**
 * Full 9x9 interactive Technique Example walkthrough:
 * - Always starts on the deterministic Standard Example (#1) for the technique.
 * - "Different" generates a fresh, different real 9x9 example on demand.
 * - Supports going Back both step-by-step (3 -> 2 -> 1) and across previous examples back to Standard (#1).
 */
@Composable
fun ExampleScreen(
    uiState: ExampleUiState,
    isGenerating: Boolean,
    onBack: () -> Unit,
    onCellClick: (Int) -> Unit,
    onCycleNotation: () -> Unit,
    onPrevStage: () -> Unit,
    onNextStage: () -> Unit,
    onPrevExample: () -> Unit,
    onJumpStandard: () -> Unit,
    onDifferentExample: () -> Unit,
    onPracticeTechnique: (Technique) -> Unit,
    modifier: Modifier = Modifier
) {
    val example = uiState.currentExample
    val step = uiState.activeStep
    val stage = uiState.stepStage // 0 = Look Here, 1 = See Why, 2 = The Move

    val values = remember(example) { example.initialValues.toList() }
    val candidates = remember(example) { example.initialCandidates.toList() }

    val displayedCornerMarks = remember(uiState.notationMode, example) {
        if (uiState.notationMode == NotationMode.SNYDER) {
            SudokuUnits.computeSnyderMarks(example.initialValues, example.initialCandidates).toList()
        } else {
            List(81) { 0 }
        }
    }

    val displayedCenterMarks = remember(uiState.notationMode, example) {
        if (uiState.notationMode == NotationMode.FULL) {
            candidates
        } else {
            List(81) { 0 }
        }
    }

    val hintOverlayMarks = remember(stage, example) {
        if (stage >= 1) {
            SudokuUnits.computeFocusedStepMarks(example.initialCandidates, step).toList()
        } else {
            emptyList()
        }
    }

    val nudgeCells = if (stage == 0) step.nudgeRegionCells else emptySet()
    val patternCells = if (stage >= 1) step.patternCells else emptySet()
    val secondaryCells = if (stage >= 1) step.secondaryCells else emptySet()
    val eliminations = if (stage >= 2) step.eliminations else emptyMap()
    val forcedPlacement = if (stage >= 2) step.placement else null

    val stageTitle = when (stage) {
        0 -> "1/3 • Look Here"
        1 -> "2/3 • See the Pattern"
        else -> "3/3 • The Move"
    }

    val stageBody = when (stage) {
        0 -> step.nudgeText
        else -> step.explanation
    }

    val resultSummary = remember(step) {
        if (step.placement != null) {
            val (cell, digit) = step.placement!!
            "Place $digit in ${SudokuUnits.cellName(cell)}"
        } else {
            step.eliminations.entries.joinToString(" • ") { (c, ds) ->
                "Remove ${SudokuUnits.digitsLabel(ds)} from ${SudokuUnits.cellName(c)}"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: Back + Technique title + Example badge + Notation chip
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
                        text = uiState.technique.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (uiState.isStandardExample) {
                            "Standard Example (#1)"
                        } else {
                            "Example #${uiState.currentIndex + 1} of ${uiState.examples.size}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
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
        }

        // Full 9x9 real Sudoku board
        SudokuBoardView(
            givens = values,
            values = values,
            cornerMarks = displayedCornerMarks,
            centerMarks = displayedCenterMarks,
            selectedCell = uiState.selectedCell,
            highlightedDigit = step.focusDigits.firstOrNull(),
            nudgeCells = nudgeCells,
            patternCells = patternCells,
            secondaryCells = secondaryCells,
            eliminations = eliminations,
            forcedPlacement = forcedPlacement,
            hintOverlayMarks = hintOverlayMarks,
            onCellClick = onCellClick,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        // Walkthrough Card + Step Back/Next + Example Prev/Standard/Different
        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stageTitle,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (!uiState.isStandardExample) {
                        Surface(
                            onClick = onJumpStandard,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Standard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stageBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (stage == 2) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = resultSummary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // Step-by-step Back / Next (or Practice on final step)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrevStage,
                        enabled = stage > 0,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Step Back", style = MaterialTheme.typography.labelLarge)
                    }

                    if (stage < 2) {
                        Button(
                            onClick = onNextStage,
                            modifier = Modifier.weight(1.25f).height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(if (stage == 0) "See Why" else "Show Move", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Button(
                            onClick = { onPracticeTechnique(uiState.technique) },
                            enabled = !isGenerating,
                            modifier = Modifier.weight(1.25f).height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Practice Now", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Example switcher: Previous Example (back to #1 Standard) & Different Example
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrevExample,
                        enabled = uiState.canGoPreviousExample && !isGenerating,
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prev Example", style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalButton(
                        onClick = onDifferentExample,
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1.25f).height(38.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (uiState.hasNextCachedExample) "Next Example" else "Different Example",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
