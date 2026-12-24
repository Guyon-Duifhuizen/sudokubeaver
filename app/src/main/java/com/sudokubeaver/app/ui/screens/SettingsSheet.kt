package com.sudokubeaver.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sudokubeaver.domain.model.AppSettings
import com.sudokubeaver.domain.model.NotationMode
import com.sudokubeaver.domain.model.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onDrillNotationModeChange: (NotationMode) -> Unit,
    onAutoRemoveMarksChange: (Boolean) -> Unit,
    onHighlightConflictsChange: (Boolean) -> Unit,
    onAllowUniqueRectangleChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Dark"
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsToggleRow(
                    title = "Material You Dynamic Color",
                    subtitle = "Use wallpaper-derived colors instead of the curated editorial palette.",
                    checked = settings.useDynamicColor,
                    onCheckedChange = onDynamicColorChange
                )
            }

            HorizontalDivider()

            // Default Drill Notation Style
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Default Drill Notation", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        NotationMode.OFF,
                        NotationMode.SNYDER,
                        NotationMode.FULL
                    )
                    modes.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = settings.drillNotationMode == mode,
                            onClick = { onDrillNotationModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size)
                        ) {
                            Text(mode.shortLabel)
                        }
                    }
                }
                Text(
                    text = settings.drillNotationMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Text("Board & Solver Preferences", style = MaterialTheme.typography.titleSmall)

            SettingsToggleRow(
                title = "Auto-remove conflicting marks",
                subtitle = "Clear matching Snyder and note marks from peers when placing a digit.",
                checked = settings.autoRemoveMarks,
                onCheckedChange = onAutoRemoveMarksChange
            )

            SettingsToggleRow(
                title = "Highlight rule conflicts",
                subtitle = "Subtly tint duplicate digits in a row, column, or box (off by default for pure-logic play).",
                checked = settings.highlightConflicts,
                onCheckedChange = onHighlightConflictsChange
            )

            SettingsToggleRow(
                title = "Unique Rectangle (Type 1)",
                subtitle = "Allow uniqueness-based Type 1 deductions in the Smart Logic Coach.",
                checked = settings.allowUniqueRectangle,
                onCheckedChange = onAllowUniqueRectangleChange
            )

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
