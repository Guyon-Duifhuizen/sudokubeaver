package com.sudokubeaver.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderInner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokubeaver.app.ui.theme.TabularNumStyle
import com.sudokubeaver.app.viewmodel.InputMode
import com.sudokubeaver.app.viewmodel.SudokuViewModel

@Composable
fun SudokuControlsAndKeypad(
    inputMode: InputMode,
    values: List<Int>,
    highlightedDigit: Int?,
    canUndo: Boolean,
    canRedo: Boolean,
    hasSelection: Boolean,
    onModeChange: (InputMode) -> Unit,
    onDigitTap: (Int) -> Unit,
    onErase: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHintClick: () -> Unit,
    onFastFill: (SudokuViewModel.FastFillScope) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showFillMenu by remember { mutableStateOf(false) }

    val remainingCounts = remember(values) {
        IntArray(10) { d ->
            if (d == 0) 0 else (9 - values.count { it == d }).coerceAtLeast(0)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Mode switcher & action row (48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModePillButton(
                label = "Digit",
                icon = Icons.Rounded.Edit,
                selected = inputMode == InputMode.DIGIT,
                onClick = { onModeChange(InputMode.DIGIT) },
                modifier = Modifier.weight(1f)
            )
            ModePillButton(
                label = "Snyder",
                icon = Icons.Rounded.GridOn,
                selected = inputMode == InputMode.CORNER,
                onClick = { onModeChange(InputMode.CORNER) },
                modifier = Modifier.weight(1f)
            )
            ModePillButton(
                label = "All Notes",
                icon = Icons.Rounded.BorderInner,
                selected = inputMode == InputMode.CENTER,
                onClick = { onModeChange(InputMode.CENTER) },
                modifier = Modifier.weight(1f)
            )
        }

        // Secondary action row: Undo | Redo | Erase | Fill | Hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactActionButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = "Undo",
                enabled = canUndo,
                onClick = onUndo,
                modifier = Modifier.weight(1f)
            )
            CompactActionButton(
                icon = Icons.AutoMirrored.Rounded.Redo,
                label = "Redo",
                enabled = canRedo,
                onClick = onRedo,
                modifier = Modifier.weight(1f)
            )
            CompactActionButton(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                label = "Erase",
                enabled = hasSelection,
                onClick = onErase,
                modifier = Modifier.weight(1f)
            )
            Box(modifier = Modifier.weight(1f)) {
                CompactActionButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Marks",
                    enabled = true,
                    onClick = { showFillMenu = true },
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(
                    expanded = showFillMenu,
                    onDismissRequest = { showFillMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Fill Snyder (Selected Box)") },
                        enabled = hasSelection,
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.SNYDER_BOX)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Fill Snyder (Whole Board)") },
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.SNYDER_ALL)
                        }
                    )
                    androidx.compose.material3.HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Fill All Notes (Box)") },
                        enabled = hasSelection,
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.BOX)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Fill All Notes (Row)") },
                        enabled = hasSelection,
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.ROW)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Fill All Notes (Column)") },
                        enabled = hasSelection,
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.COL)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Fill All Notes (Board)") },
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.ALL)
                        }
                    )
                    androidx.compose.material3.HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Clear All Notes") },
                        onClick = {
                            showFillMenu = false
                            onFastFill(SudokuViewModel.FastFillScope.CLEAR_ALL)
                        }
                    )
                }
            }
            FilledTonalButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onHintClick()
                },
                modifier = Modifier.weight(1.3f).height(48.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hint", style = MaterialTheme.typography.labelLarge)
            }
        }

        // 1-9 Digit keypad with subtle remaining count badges
        DigitKeypadRow(
            remainingCounts = remainingCounts,
            highlightedDigit = highlightedDigit,
            showRemaining = true,
            onDigitTap = { d ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDigitTap(d)
            }
        )
    }
}

@Composable
fun DigitKeypadRow(
    remainingCounts: IntArray?,
    highlightedDigit: Int?,
    showRemaining: Boolean,
    onDigitTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (d in 1..9) {
            val remaining = remainingCounts?.get(d) ?: 9
            val isCompleted = showRemaining && remaining == 0
            val isHighlighted = highlightedDigit == d
            Surface(
                onClick = { onDigitTap(d) },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .alpha(if (isCompleted) 0.38f else 1f),
                shape = RoundedCornerShape(12.dp),
                color = if (isHighlighted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = if (isHighlighted) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else null
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = d.toString(),
                        style = TabularNumStyle.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isHighlighted) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    )
                    if (showRemaining) {
                        Text(
                            text = remaining.toString(),
                            style = TabularNumStyle.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun CompactActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.42f),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
