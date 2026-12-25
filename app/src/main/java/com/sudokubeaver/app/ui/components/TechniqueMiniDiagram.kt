package com.sudokubeaver.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokubeaver.app.ui.theme.LocalSudokuBoardColors
import com.sudokubeaver.app.ui.theme.TabularNumStyle
import com.sudokubeaver.domain.model.Technique

private enum class MiniCellRole { EMPTY, GIVEN, PATTERN, SECONDARY, ELIMINATION }

/**
 * Either a placed single digit (`placed != null`) OR small fixed-position candidate annotations
 * using the exact same 3x3 slot layout as the main game board (TL=1, T=2, TR=3, ML=4, M=5, MR=6, BL=7, B=8, BR=9).
 */
private data class MiniCell(
    val placed: String? = null,
    val candidates: Set<Int> = emptySet(),
    val eliminated: Set<Int> = emptySet(),
    val role: MiniCellRole = MiniCellRole.EMPTY
)

/**
 * Compact 4x4 visual schematic diagram for every technique in the Technique Library,
 * with crisp 2x2 box dividers and consistent fixed 3x3 micro-slot notation (TL=1 .. BR=9).
 */
@Composable
fun TechniqueMiniDiagram(
    technique: Technique,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp
) {
    val colors = LocalSudokuBoardColors.current
    val cells = diagramFor(technique)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.boardSurface)
            .border(1.5.dp, colors.boxBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0..3) {
                Row(modifier = Modifier.weight(1f)) {
                    for (c in 0..3) {
                        val item = cells[r * 4 + c]
                        val bg = when (item.role) {
                            MiniCellRole.EMPTY -> colors.peerCell.copy(alpha = 0.25f)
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
                            when {
                                item.placed != null -> {
                                    Text(
                                        text = item.placed,
                                        style = TabularNumStyle.copy(
                                            fontSize = 11.sp,
                                            lineHeight = 11.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            fontWeight = FontWeight.Bold,
                                            color = ink
                                        )
                                    )
                                }
                                item.candidates.isNotEmpty() || item.eliminated.isNotEmpty() -> {
                                    val all = item.candidates union item.eliminated
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(0.8.dp)
                                    ) {
                                        for (mr in 0..2) {
                                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                for (mc in 0..2) {
                                                    val d = mr * 3 + mc + 1
                                                    Box(
                                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (d in all) {
                                                            val isElim = d in item.eliminated
                                                            Text(
                                                                text = d.toString(),
                                                                style = TabularNumStyle.copy(
                                                                    fontSize = 6.5.sp,
                                                                    lineHeight = 6.5.sp,
                                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = if (isElim) colors.coralElimination else ink,
                                                                    textDecoration = if (isElim) TextDecoration.LineThrough else TextDecoration.None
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
                        }
                    }
                }
            }
        }

        // Crisp 2x2 box divider cross so the mini diagram clearly shows box boundaries
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midX = this.size.width / 2f
            val midY = this.size.height / 2f
            val stroke = 1.4.dp.toPx()
            val color = colors.boxBorder.copy(alpha = 0.7f)
            drawLine(color = color, start = Offset(midX, 0f), end = Offset(midX, this.size.height), strokeWidth = stroke)
            drawLine(color = color, start = Offset(0f, midY), end = Offset(this.size.width, midY), strokeWidth = stroke)
        }
    }
}

private fun diagramFor(t: Technique): List<MiniCell> {
    val grid = MutableList(16) { MiniCell() }
    fun placed(r: Int, c: Int, text: String, role: MiniCellRole) {
        grid[r * 4 + c] = MiniCell(placed = text, role = role)
    }
    fun marks(r: Int, c: Int, keep: Set<Int> = emptySet(), elim: Set<Int> = emptySet(), role: MiniCellRole) {
        grid[r * 4 + c] = MiniCell(candidates = keep, eliminated = elim, role = role)
    }

    when (t) {
        Technique.FULL_HOUSE -> {
            placed(1, 0, "3", MiniCellRole.GIVEN); placed(1, 1, "8", MiniCellRole.GIVEN)
            placed(1, 2, "5", MiniCellRole.GIVEN); placed(1, 3, "7", MiniCellRole.PATTERN)
        }
        Technique.HIDDEN_SINGLE_BOX -> {
            placed(0, 0, "4", MiniCellRole.GIVEN); placed(0, 1, "·", MiniCellRole.GIVEN)
            placed(1, 0, "·", MiniCellRole.GIVEN); placed(1, 1, "9", MiniCellRole.PATTERN)
            placed(0, 3, "9", MiniCellRole.SECONDARY); placed(2, 0, "9", MiniCellRole.SECONDARY)
        }
        Technique.HIDDEN_SINGLE_LINE -> {
            placed(2, 0, "×", MiniCellRole.GIVEN); placed(2, 1, "6", MiniCellRole.PATTERN)
            placed(2, 2, "×", MiniCellRole.GIVEN); placed(2, 3, "×", MiniCellRole.GIVEN)
        }
        Technique.NAKED_SINGLE -> {
            marks(1, 1, keep = setOf(5), role = MiniCellRole.PATTERN)
            placed(1, 0, "1", MiniCellRole.GIVEN); placed(1, 2, "8", MiniCellRole.GIVEN)
            placed(0, 1, "4", MiniCellRole.GIVEN); placed(2, 1, "9", MiniCellRole.GIVEN)
        }
        Technique.POINTING_PAIR_TRIPLE -> {
            marks(1, 0, keep = setOf(5), role = MiniCellRole.PATTERN)
            marks(1, 1, keep = setOf(5), role = MiniCellRole.PATTERN)
            marks(1, 2, elim = setOf(5), role = MiniCellRole.ELIMINATION)
            marks(1, 3, elim = setOf(5), role = MiniCellRole.ELIMINATION)
        }
        Technique.CLAIMING_BOX_LINE -> {
            marks(0, 0, keep = setOf(4), role = MiniCellRole.PATTERN)
            marks(0, 1, keep = setOf(4), role = MiniCellRole.PATTERN)
            marks(1, 0, elim = setOf(4), role = MiniCellRole.ELIMINATION)
            marks(1, 1, elim = setOf(4), role = MiniCellRole.ELIMINATION)
        }
        Technique.LOCKED_PAIR_TRIPLE -> {
            marks(0, 0, keep = setOf(2, 8), role = MiniCellRole.PATTERN)
            marks(0, 1, keep = setOf(2, 8), role = MiniCellRole.PATTERN)
            marks(1, 1, elim = setOf(2), role = MiniCellRole.ELIMINATION)
            marks(0, 3, elim = setOf(8), role = MiniCellRole.ELIMINATION)
        }
        Technique.NAKED_PAIR -> {
            marks(1, 0, keep = setOf(3, 7), role = MiniCellRole.PATTERN)
            marks(1, 2, keep = setOf(3, 7), role = MiniCellRole.PATTERN)
            marks(1, 3, keep = setOf(1), elim = setOf(3, 7), role = MiniCellRole.ELIMINATION)
        }
        Technique.HIDDEN_PAIR -> {
            marks(2, 0, keep = setOf(6, 9), elim = setOf(1), role = MiniCellRole.ELIMINATION)
            marks(2, 1, keep = setOf(6, 9), role = MiniCellRole.PATTERN)
            placed(2, 3, "2", MiniCellRole.GIVEN)
        }
        Technique.NAKED_TRIPLE -> {
            marks(1, 0, keep = setOf(1, 4), role = MiniCellRole.PATTERN)
            marks(1, 1, keep = setOf(4, 8), role = MiniCellRole.PATTERN)
            marks(1, 2, keep = setOf(1, 8), role = MiniCellRole.PATTERN)
            marks(1, 3, keep = setOf(9), elim = setOf(1, 4), role = MiniCellRole.ELIMINATION)
        }
        Technique.HIDDEN_TRIPLE -> {
            marks(0, 1, keep = setOf(2, 5), elim = setOf(9), role = MiniCellRole.ELIMINATION)
            marks(1, 1, keep = setOf(5, 8), role = MiniCellRole.PATTERN)
            marks(2, 1, keep = setOf(2, 8), role = MiniCellRole.PATTERN)
        }
        Technique.X_WING -> {
            marks(0, 0, keep = setOf(7), role = MiniCellRole.PATTERN)
            marks(0, 3, keep = setOf(7), role = MiniCellRole.PATTERN)
            marks(2, 0, keep = setOf(7), role = MiniCellRole.PATTERN)
            marks(2, 3, keep = setOf(7), role = MiniCellRole.PATTERN)
            marks(1, 0, elim = setOf(7), role = MiniCellRole.ELIMINATION)
            marks(3, 3, elim = setOf(7), role = MiniCellRole.ELIMINATION)
        }
        Technique.SKYSCRAPER -> {
            marks(0, 0, keep = setOf(9), role = MiniCellRole.SECONDARY)
            marks(0, 2, keep = setOf(9), role = MiniCellRole.PATTERN)
            marks(3, 0, keep = setOf(9), role = MiniCellRole.SECONDARY)
            marks(3, 3, keep = setOf(9), role = MiniCellRole.PATTERN)
            marks(1, 3, elim = setOf(9), role = MiniCellRole.ELIMINATION)
        }
        Technique.TWO_STRING_KITE -> {
            marks(0, 0, keep = setOf(4), role = MiniCellRole.SECONDARY)
            marks(0, 3, keep = setOf(4), role = MiniCellRole.PATTERN)
            marks(1, 1, keep = setOf(4), role = MiniCellRole.SECONDARY)
            marks(3, 1, keep = setOf(4), role = MiniCellRole.PATTERN)
            marks(3, 3, elim = setOf(4), role = MiniCellRole.ELIMINATION)
        }
        Technique.Y_WING -> {
            marks(0, 0, keep = setOf(1, 2), role = MiniCellRole.SECONDARY)
            marks(0, 3, keep = setOf(1, 9), role = MiniCellRole.PATTERN)
            marks(3, 0, keep = setOf(2, 9), role = MiniCellRole.PATTERN)
            marks(3, 3, elim = setOf(9), role = MiniCellRole.ELIMINATION)
        }
        Technique.SWORDFISH -> {
            marks(0, 0, keep = setOf(3), role = MiniCellRole.PATTERN)
            marks(0, 2, keep = setOf(3), role = MiniCellRole.PATTERN)
            marks(1, 2, keep = setOf(3), role = MiniCellRole.PATTERN)
            marks(1, 3, keep = setOf(3), role = MiniCellRole.PATTERN)
            marks(3, 0, keep = setOf(3), role = MiniCellRole.PATTERN)
            marks(3, 3, keep = setOf(3), role = MiniCellRole.PATTERN)
            marks(2, 0, elim = setOf(3), role = MiniCellRole.ELIMINATION)
        }
        Technique.XYZ_WING -> {
            marks(0, 0, keep = setOf(1, 2, 8), role = MiniCellRole.SECONDARY)
            marks(1, 1, keep = setOf(1, 8), role = MiniCellRole.PATTERN)
            marks(0, 3, keep = setOf(2, 8), role = MiniCellRole.PATTERN)
            marks(0, 1, elim = setOf(8), role = MiniCellRole.ELIMINATION)
        }
        Technique.W_WING -> {
            marks(0, 0, keep = setOf(4, 7), role = MiniCellRole.PATTERN)
            marks(2, 3, keep = setOf(4, 7), role = MiniCellRole.PATTERN)
            marks(3, 0, keep = setOf(4), role = MiniCellRole.SECONDARY)
            marks(3, 3, keep = setOf(4), role = MiniCellRole.SECONDARY)
            marks(0, 3, elim = setOf(7), role = MiniCellRole.ELIMINATION)
        }
        Technique.SIMPLE_COLORING -> {
            marks(0, 0, keep = setOf(6), role = MiniCellRole.PATTERN)
            marks(0, 2, keep = setOf(6), role = MiniCellRole.SECONDARY)
            marks(3, 2, keep = setOf(6), role = MiniCellRole.PATTERN)
            marks(3, 1, keep = setOf(6), role = MiniCellRole.SECONDARY)
            marks(1, 1, elim = setOf(6), role = MiniCellRole.ELIMINATION)
        }
        Technique.UNIQUE_RECTANGLE_TYPE_1 -> {
            marks(0, 0, keep = setOf(3, 8), role = MiniCellRole.PATTERN)
            marks(0, 3, keep = setOf(3, 8), role = MiniCellRole.PATTERN)
            marks(1, 0, keep = setOf(3, 8), role = MiniCellRole.PATTERN)
            marks(1, 3, keep = setOf(5), elim = setOf(3, 8), role = MiniCellRole.ELIMINATION)
        }
    }
    return grid
}
