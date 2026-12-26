package com.sudokubeaver.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sudokubeaver.app.ui.components.DigitKeypadRow
import com.sudokubeaver.app.ui.components.SudokuBoardView
import com.sudokubeaver.app.viewmodel.ImportEntryRole
import com.sudokubeaver.app.viewmodel.ImportUiState
import com.sudokubeaver.domain.model.GridValidationResult

@Composable
fun ImportScreen(
    uiState: ImportUiState,
    onSelectCell: (Int) -> Unit,
    onSetEntryRole: (ImportEntryRole) -> Unit,
    onDigitTap: (Int) -> Unit,
    onEraseCell: () -> Unit,
    onClearGrid: () -> Unit,
    onPasteChange: (String) -> Unit,
    onLaunchGame: (openHintImmediately: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pasteMode by remember { mutableStateOf(false) }

    val combinedValues = remember(uiState.givens, uiState.userDigits) {
        List(81) { i -> if (uiState.givens[i] != 0) uiState.givens[i] else uiState.userDigits[i] }
    }
    val isValidUnique = uiState.validation is GridValidationResult.UniqueSolution
    val canLaunch = isValidUnique && !uiState.isValidating && !uiState.isLaunching

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Paper Rescue & Import", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Enter a puzzle from a booklet or paste an 81-character string to validate uniqueness and get an instant logical hint.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Input Mode Switch: Tap Grid vs Paste 81-Char String
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !pasteMode,
                onClick = { pasteMode = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("9×9 Grid Entry")
            }
            SegmentedButton(
                selected = pasteMode,
                onClick = { pasteMode = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Paste 81-Char String")
            }
        }

        // Instant Validation Banner
        ValidationStatusBanner(
            validation = uiState.validation,
            isValidating = uiState.isValidating,
            clueCount = combinedValues.count { it != 0 },
            progressConflictCount = uiState.progressConflictCells.size
        )

        if (pasteMode) {
            OutlinedTextField(
                value = uiState.pasteText,
                onValueChange = onPasteChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 4,
                label = { Text("81-char puzzle (0, ., -, or _ for blanks)") },
                placeholder = { Text("004300209005009001070060043...") },
                supportingText = {
                    Text(uiState.pasteError ?: "Spaces and line breaks are ignored. Tap any cell below to fix a typo.")
                },
                shape = RoundedCornerShape(14.dp)
            )
        } else {
            // Distinguish printed givens vs user progress + compact Erase / Clear icon buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = uiState.entryRole == ImportEntryRole.GIVEN,
                        onClick = { onSetEntryRole(ImportEntryRole.GIVEN) },
                        label = { Text("Given") }
                    )
                    FilterChip(
                        selected = uiState.entryRole == ImportEntryRole.USER_PROGRESS,
                        onClick = { onSetEntryRole(ImportEntryRole.USER_PROGRESS) },
                        label = { Text("Your Progress") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalIconButton(
                        onClick = onEraseCell,
                        enabled = uiState.selectedCell != null,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Erase cell", modifier = Modifier.size(18.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onClearGrid,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear grid", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Live 9x9 Preview / Interactive Board (tapping a cell in Paste mode switches to Grid Entry to fix typos!)
        SudokuBoardView(
            givens = uiState.givens,
            values = combinedValues,
            cornerMarks = List(81) { 0 },
            centerMarks = List(81) { 0 },
            selectedCell = if (pasteMode) null else uiState.selectedCell,
            highlightedDigit = null,
            highlightConflicts = true,
            nudgeCells = uiState.progressConflictCells,
            onCellClick = { cell ->
                if (pasteMode) pasteMode = false
                onSelectCell(cell)
            }
        )

        if (!pasteMode) {
            DigitKeypadRow(
                remainingCounts = null,
                highlightedDigit = null,
                showRemaining = false,
                onDigitTap = onDigitTap
            )
        }

        // Action CTAs: Play in App or Rescue with Smart Hint Now
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = { onLaunchGame(false) },
                enabled = canLaunch,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play in App")
            }
            Button(
                onClick = { onLaunchGame(true) },
                enabled = canLaunch,
                modifier = Modifier.weight(1.2f).height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rescue Hint")
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ValidationStatusBanner(
    validation: GridValidationResult?,
    isValidating: Boolean,
    clueCount: Int,
    progressConflictCount: Int
) {
    val (bg, fg, icon, text) = when {
        isValidating -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            null,
            "Checking uniqueness…"
        )
        validation is GridValidationResult.UniqueSolution && progressConflictCount > 0 -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Rounded.Warning,
            "Valid puzzle — $progressConflictCount progress digit(s) conflict. Fix highlighted cells or tap Rescue Hint."
        )
        validation is GridValidationResult.UniqueSolution -> Quad(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.CheckCircle,
            "Valid puzzle — 1 unique solution ($clueCount clues)"
        )
        validation is GridValidationResult.NoSolution -> Quad(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Rounded.Error,
            "0 solutions (conflict) — check highlighted duplicate or misplaced digits"
        )
        validation is GridValidationResult.MultipleSolutions -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Rounded.Warning,
            "Multiple solutions ($clueCount clues) — enter remaining givens"
        )
        else -> Quad(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            null,
            "Tap cells to enter clues ($clueCount/17+ needed)"
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        contentColor = fg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isValidating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
