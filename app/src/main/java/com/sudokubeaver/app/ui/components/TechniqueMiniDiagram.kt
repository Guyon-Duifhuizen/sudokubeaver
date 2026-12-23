package com.sudokubeaver.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokubeaver.app.ui.theme.LocalSudokuBoardColors
import com.sudokubeaver.app.ui.theme.TabularNumStyle
import com.sudokubeaver.domain.model.Technique

private enum class MiniCellRole { EMPTY, GIVEN, PATTERN, SECONDARY, ELIMINATION }

private data class MiniCell(
    val text: String = "",
    val role: MiniCellRole = MiniCellRole.EMPTY,
    val strikeThrough: Boolean = false
)

/**
 * Compact 4x4 visual schematic diagram for every technique in the Technique Library,
 * illustrating pattern cells (emerald), link/pivot cells (indigo), and struck-through eliminations (coral).
 */
@Composable
fun TechniqueMiniDiagram(
    technique: Technique,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp
) {
    val colors = LocalSudokuBoardColors.current
    val cells = diagramFor(technique)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.boardSurface)
            .border(1.5.dp, colors.boxBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0..3) {
                Row(modifier = Modifier.weight(1f)) {
                    for (c in 0..3) {
                        val item = cells[r * 4 + c]
                        val bg = when (item.role) {
                            MiniCellRole.EMPTY -> Color.Transparent
                            MiniCellRole.GIVEN -> colors.peerCell
                            MiniCellRole.PATTERN -> colors.patternCell
                            MiniCellRole.SECONDARY -> colors.secondaryPatternCell
                            MiniCellRole.ELIMINATION -> colors.eliminationCell
                        }
                        val ink = when (item.role) {
                            MiniCellRole.ELIMINATION -> colors.coralElimination
                            MiniCellRole.PATTERN -> colors.emeraldAccent
                            MiniCellRole.SECONDARY -> colors.userInk
                            else -> colors.givenInk
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(bg)
                                .border(0.4.dp, colors.gridHairline),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.text.isNotEmpty()) {
                                Text(
                                    text = item.text,
                                    style = TabularNumStyle.copy(
                                        fontSize = if (item.text.length > 2) 7.5.sp else 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ink,
                                        textDecoration = if (item.strikeThrough) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun diagramFor(t: Technique): List<MiniCell> {
    val grid = MutableList(16) { MiniCell() }
    fun set(r: Int, c: Int, text: String, role: MiniCellRole, strike: Boolean = false) {
        grid[r * 4 + c] = MiniCell(text, role, strike)
    }

    when (t) {
        Technique.FULL_HOUSE -> {
            set(1, 0, "3", MiniCellRole.GIVEN); set(1, 1, "8", MiniCellRole.GIVEN)
            set(1, 2, "5", MiniCellRole.GIVEN); set(1, 3, "7", MiniCellRole.PATTERN)
        }
        Technique.HIDDEN_SINGLE_BOX -> {
            set(0, 0, "4", MiniCellRole.GIVEN); set(0, 1, "·", MiniCellRole.GIVEN)
            set(1, 0, "·", MiniCellRole.GIVEN); set(1, 1, "9", MiniCellRole.PATTERN)
            set(0, 3, "9", MiniCellRole.SECONDARY); set(2, 0, "9", MiniCellRole.SECONDARY)
        }
        Technique.HIDDEN_SINGLE_LINE -> {
            set(2, 0, "×", MiniCellRole.GIVEN); set(2, 1, "6", MiniCellRole.PATTERN)
            set(2, 2, "×", MiniCellRole.GIVEN); set(2, 3, "×", MiniCellRole.GIVEN)
        }
        Technique.NAKED_SINGLE -> {
            set(1, 1, "5", MiniCellRole.PATTERN)
            set(1, 0, "1", MiniCellRole.GIVEN); set(1, 2, "8", MiniCellRole.GIVEN)
            set(0, 1, "4", MiniCellRole.GIVEN); set(2, 1, "9", MiniCellRole.GIVEN)
        }
        Technique.POINTING_PAIR_TRIPLE -> {
            set(1, 0, "5", MiniCellRole.PATTERN); set(1, 1, "5", MiniCellRole.PATTERN)
            set(1, 2, "5", MiniCellRole.ELIMINATION, true); set(1, 3, "5", MiniCellRole.ELIMINATION, true)
        }
        Technique.CLAIMING_BOX_LINE -> {
            set(0, 0, "4", MiniCellRole.PATTERN); set(0, 1, "4", MiniCellRole.PATTERN)
            set(1, 0, "4", MiniCellRole.ELIMINATION, true); set(1, 1, "4", MiniCellRole.ELIMINATION, true)
        }
        Technique.LOCKED_PAIR_TRIPLE -> {
            set(0, 0, "28", MiniCellRole.PATTERN); set(0, 1, "28", MiniCellRole.PATTERN)
            set(1, 1, "2", MiniCellRole.ELIMINATION, true); set(0, 3, "8", MiniCellRole.ELIMINATION, true)
        }
        Technique.NAKED_PAIR -> {
            set(1, 0, "37", MiniCellRole.PATTERN); set(1, 2, "37", MiniCellRole.PATTERN)
            set(1, 3, "37", MiniCellRole.ELIMINATION, true)
        }
        Technique.HIDDEN_PAIR -> {
            set(2, 0, "69", MiniCellRole.PATTERN); set(2, 2, "69", MiniCellRole.PATTERN)
            set(2, 0, "169", MiniCellRole.ELIMINATION, true)
            set(2, 1, "69", MiniCellRole.PATTERN)
            set(2, 3, "2", MiniCellRole.GIVEN)
        }
        Technique.NAKED_TRIPLE -> {
            set(1, 0, "14", MiniCellRole.PATTERN); set(1, 1, "48", MiniCellRole.PATTERN)
            set(1, 2, "18", MiniCellRole.PATTERN); set(1, 3, "14", MiniCellRole.ELIMINATION, true)
        }
        Technique.HIDDEN_TRIPLE -> {
            set(0, 1, "25", MiniCellRole.PATTERN); set(1, 1, "58", MiniCellRole.PATTERN)
            set(2, 1, "28", MiniCellRole.PATTERN); set(3, 1, "9", MiniCellRole.ELIMINATION, true)
        }
        Technique.X_WING -> {
            set(0, 0, "7", MiniCellRole.PATTERN); set(0, 3, "7", MiniCellRole.PATTERN)
            set(2, 0, "7", MiniCellRole.PATTERN); set(2, 3, "7", MiniCellRole.PATTERN)
            set(1, 0, "7", MiniCellRole.ELIMINATION, true); set(3, 3, "7", MiniCellRole.ELIMINATION, true)
        }
        Technique.SKYSCRAPER -> {
            set(0, 0, "9", MiniCellRole.SECONDARY); set(0, 2, "9", MiniCellRole.PATTERN)
            set(3, 0, "9", MiniCellRole.SECONDARY); set(3, 3, "9", MiniCellRole.PATTERN)
            set(1, 3, "9", MiniCellRole.ELIMINATION, true)
        }
        Technique.TWO_STRING_KITE -> {
            set(0, 0, "4", MiniCellRole.SECONDARY); set(0, 3, "4", MiniCellRole.PATTERN)
            set(1, 1, "4", MiniCellRole.SECONDARY); set(3, 1, "4", MiniCellRole.PATTERN)
            set(3, 3, "4", MiniCellRole.ELIMINATION, true)
        }
        Technique.Y_WING -> {
            set(0, 0, "12", MiniCellRole.SECONDARY)
            set(0, 3, "19", MiniCellRole.PATTERN); set(3, 0, "29", MiniCellRole.PATTERN)
            set(3, 3, "9", MiniCellRole.ELIMINATION, true)
        }
        Technique.SWORDFISH -> {
            set(0, 0, "3", MiniCellRole.PATTERN); set(0, 2, "3", MiniCellRole.PATTERN)
            set(1, 2, "3", MiniCellRole.PATTERN); set(1, 3, "3", MiniCellRole.PATTERN)
            set(3, 0, "3", MiniCellRole.PATTERN); set(3, 3, "3", MiniCellRole.PATTERN)
            set(2, 0, "3", MiniCellRole.ELIMINATION, true)
        }
        Technique.XYZ_WING -> {
            set(0, 0, "128", MiniCellRole.SECONDARY)
            set(1, 1, "18", MiniCellRole.PATTERN); set(0, 3, "28", MiniCellRole.PATTERN)
            set(0, 1, "8", MiniCellRole.ELIMINATION, true)
        }
        Technique.W_WING -> {
            set(0, 0, "47", MiniCellRole.PATTERN); set(2, 3, "47", MiniCellRole.PATTERN)
            set(3, 0, "4", MiniCellRole.SECONDARY); set(3, 3, "4", MiniCellRole.SECONDARY)
            set(0, 3, "7", MiniCellRole.ELIMINATION, true)
        }
        Technique.SIMPLE_COLORING -> {
            set(0, 0, "A", MiniCellRole.PATTERN); set(0, 2, "B", MiniCellRole.SECONDARY)
            set(3, 2, "A", MiniCellRole.PATTERN); set(3, 1, "B", MiniCellRole.SECONDARY)
            set(1, 1, "6", MiniCellRole.ELIMINATION, true)
        }
        Technique.UNIQUE_RECTANGLE_TYPE_1 -> {
            set(0, 0, "38", MiniCellRole.PATTERN); set(0, 3, "38", MiniCellRole.PATTERN)
            set(1, 0, "38", MiniCellRole.PATTERN); set(1, 3, "38", MiniCellRole.ELIMINATION, true)
        }
    }
    return grid
}
