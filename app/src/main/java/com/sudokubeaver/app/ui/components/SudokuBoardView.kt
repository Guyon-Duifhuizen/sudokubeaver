package com.sudokubeaver.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokubeaver.app.ui.theme.LocalSudokuBoardColors
import com.sudokubeaver.app.ui.theme.TabularNumStyle
import com.sudokubeaver.domain.model.SudokuUnits

/**
 * High-contrast, paper-friendly 9x9 Sudoku grid supporting:
 * - Distinct printed givens vs user placements (tabular-nums)
 * - Consistent fixed 3x3 micro-slot annotations inside every empty cell:
 *     1=TL, 2=T, 3=TR, 4=ML, 5=M, 6=MR, 7=BL, 8=B, 9=BR
 *   so every candidate always lives in the exact same spatial position across Play, Drills, and Hints.
 * - Distinct visual weight for Snyder Corner marks vs Center marks without ever colliding
 * - Soft matching-digit & matching-pencil-mark highlights
 * - Progressive Hint visual overlays (Nudge region, Pattern cells, Secondary bridge cells,
 *   and struck-through coral candidate eliminations)
 */
@Composable
fun SudokuBoardView(
    givens: List<Int>,
    values: List<Int>,
    cornerMarks: List<Int>,
    centerMarks: List<Int>,
    selectedCell: Int?,
    highlightedDigit: Int?,
    modifier: Modifier = Modifier,
    highlightConflicts: Boolean = false,
    highlightDigitHouses: Boolean = true,
    nudgeCells: Set<Int> = emptySet(),
    patternCells: Set<Int> = emptySet(),
    secondaryCells: Set<Int> = emptySet(),
    eliminations: Map<Int, Set<Int>> = emptyMap(),
    forcedPlacement: Pair<Int, Int>? = null,
    hintOverlayMarks: List<Int> = emptyList(),
    onCellClick: (Int) -> Unit
) {
    val boardColors = LocalSudokuBoardColors.current
    val haptic = LocalHapticFeedback.current

    val highlightedPeers: Set<Int> = remember(values, selectedCell, highlightedDigit, highlightDigitHouses) {
        SudokuUnits.computeHighlightedPeerCells(
            values = values,
            selectedCell = selectedCell,
            highlightedDigit = highlightedDigit,
            includeAllMatchingDigitHouses = highlightDigitHouses
        )
    }

    val conflictCells: Set<Int> = remember(values, highlightConflicts) {
        if (!highlightConflicts) emptySet()
        else {
            val bad = mutableSetOf<Int>()
            for (cell in 0 until 81) {
                val v = values[cell]
                if (v == 0) continue
                for (peer in SudokuUnits.PEERS[cell]) {
                    if (values[peer] == v) {
                        bad.add(cell)
                        bad.add(peer)
                    }
                }
            }
            bad
        }
    }

    val shape = RoundedCornerShape(14.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(boardColors.boardSurface)
            .border(2.dp, boardColors.boxBorder, shape)
    ) {
        val cellDp = maxWidth / 9f
        val mainFontSp = (cellDp.value * 0.56f).coerceIn(17f, 26f).sp
        val markFontSp = (cellDp.value * 0.21f).coerceIn(7.5f, 9.5f).sp

        // 9x9 interactive cells layer
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0..8) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..8) {
                        val idx = SudokuUnits.cellIndex(r, c)
                        val value = values[idx]
                        val isGiven = givens[idx] != 0
                        val isSelected = selectedCell == idx
                        val isPeer = idx in highlightedPeers
                        val isSameDigit = highlightedDigit != null && value == highlightedDigit
                        val isConflict = idx in conflictCells
                        val elimDigitsForCell = eliminations[idx].orEmpty()
                        val isForcedHere = forcedPlacement?.first == idx

                        val targetBg = when {
                            isSelected -> boardColors.selectedCell
                            isConflict -> boardColors.conflictBg
                            isForcedHere -> boardColors.patternCell
                            elimDigitsForCell.isNotEmpty() -> boardColors.eliminationCell
                            idx in patternCells -> boardColors.patternCell
                            idx in secondaryCells -> boardColors.secondaryPatternCell
                            idx in nudgeCells -> boardColors.nudgeCell
                            isSameDigit -> boardColors.matchingDigitCell
                            isPeer -> boardColors.peerCell
                            else -> Color.Transparent
                        }
                        val animatedBg by animateColorAsState(
                            targetValue = targetBg,
                            animationSpec = tween(120),
                            label = "cellBg"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(animatedBg)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(1.75.dp, boardColors.selectedCellBorder)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCellClick(idx)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                value != 0 -> {
                                    Text(
                                        text = value.toString(),
                                        style = TabularNumStyle.copy(
                                            fontSize = mainFontSp,
                                            fontWeight = if (isGiven) FontWeight.Bold else FontWeight.SemiBold,
                                            color = when {
                                                isConflict -> boardColors.conflictInk
                                                isGiven -> boardColors.givenInk
                                                else -> boardColors.userInk
                                            }
                                        )
                                    )
                                }
                                isForcedHere -> {
                                    Text(
                                        text = forcedPlacement!!.second.toString(),
                                        style = TabularNumStyle.copy(
                                            fontSize = mainFontSp,
                                            fontWeight = FontWeight.Bold,
                                            color = boardColors.emeraldAccent
                                        )
                                    )
                                }
                                else -> {
                                    val overlayMask = hintOverlayMarks.getOrElse(idx) { 0 }
                                    val cornerMask = cornerMarks[idx] or overlayMask
                                    val centerMask = centerMarks[idx] or SudokuUnits.digitsToMask(elimDigitsForCell)
                                    if (cornerMask != 0 || centerMask != 0) {
                                        FixedSlotMarksOverlay(
                                            cornerMask = cornerMask,
                                            centerMask = centerMask,
                                            highlightedDigit = highlightedDigit,
                                            eliminatedDigits = elimDigitsForCell,
                                            fontSize = markFontSp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Crisp grid lines & thick 3x3 box borders overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / 9f
            val thinPx = 0.85.dp.toPx()
            val thickPx = 2.1.dp.toPx()

            for (i in 1..8) {
                val pos = step * i
                val isBoxLine = i % 3 == 0
                val stroke = if (isBoxLine) thickPx else thinPx
                val color = if (isBoxLine) boardColors.boxBorder else boardColors.gridHairline
                drawLine(
                    color = color,
                    start = Offset(pos, 0f),
                    end = Offset(pos, size.height),
                    strokeWidth = stroke
                )
                drawLine(
                    color = color,
                    start = Offset(0f, pos),
                    end = Offset(size.width, pos),
                    strokeWidth = stroke
                )
            }
        }
    }
}

/**
 * Renders small, crisp annotations in a fixed 3x3 spatial layout inside every cell:
 *   1 (TL) | 2 (T) | 3 (TR)
 *   4 (ML) | 5 (M) | 6 (MR)
 *   7 (BL) | 8 (B) | 9 (BR)
 *
 * Snyder Corner marks and Center candidates share the exact same predictable positions
 * with zero visual collision, while Corner marks carry a subtle accent weight so they remain distinct.
 */
@Composable
private fun FixedSlotMarksOverlay(
    cornerMask: Int,
    centerMask: Int,
    highlightedDigit: Int?,
    eliminatedDigits: Set<Int>,
    fontSize: TextUnit
) {
    val colors = LocalSudokuBoardColors.current
    val combinedMask = cornerMask or centerMask

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.5.dp)
    ) {
        for (row in 0..2) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0..2) {
                    val d = row * 3 + col + 1
                    val present = SudokuUnits.hasDigit(combinedMask, d)
                    Box(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (present) {
                            val isCorner = SudokuUnits.hasDigit(cornerMask, d)
                            val isElim = d in eliminatedDigits
                            val isMatch = !isElim && highlightedDigit == d

                            val bgModifier = when {
                                isElim -> Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.coralElimination.copy(alpha = 0.24f))
                                    .padding(horizontal = 1.dp)
                                isMatch -> Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.matchingMarkBg)
                                    .padding(horizontal = 1.dp)
                                else -> Modifier
                            }

                            Text(
                                text = d.toString(),
                                modifier = bgModifier,
                                style = TabularNumStyle.copy(
                                    fontSize = fontSize,
                                    lineHeight = fontSize,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    fontWeight = when {
                                        isElim || isMatch -> FontWeight.ExtraBold
                                        isCorner -> FontWeight.Bold
                                        else -> FontWeight.Medium
                                    },
                                    color = when {
                                        isElim -> colors.coralElimination
                                        isMatch -> colors.matchingMarkInk
                                        isCorner -> colors.userInk
                                        else -> colors.centerMarkInk
                                    },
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
