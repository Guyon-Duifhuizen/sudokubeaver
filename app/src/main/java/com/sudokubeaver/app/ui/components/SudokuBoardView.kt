package com.sudokubeaver.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokubeaver.app.ui.theme.LocalSudokuBoardColors
import com.sudokubeaver.app.ui.theme.TabularNumStyle
import com.sudokubeaver.domain.model.SudokuUnits

/**
 * High-contrast, paper-friendly 9x9 Sudoku grid supporting:
 * - Distinct printed givens vs user placements (tabular-nums)
 * - Coexisting Corner marks (Snyder) and Center marks (Cell candidates) with zero collision
 * - Soft matching-digit & matching-pencil-mark highlights
 * - Progressive Hint visual overlays (Nudge region, Pattern cells, Secondary bridge cells,
 *   and struck-through coral candidate eliminations)
 * - Thick 3x3 box borders vs thin cell hairlines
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
    nudgeCells: Set<Int> = emptySet(),
    patternCells: Set<Int> = emptySet(),
    secondaryCells: Set<Int> = emptySet(),
    eliminations: Map<Int, Set<Int>> = emptyMap(),
    forcedPlacement: Pair<Int, Int>? = null,
    onCellClick: (Int) -> Unit
) {
    val boardColors = LocalSudokuBoardColors.current
    val haptic = LocalHapticFeedback.current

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
        val cornerFontSp = (cellDp.value * 0.21f).coerceIn(7.5f, 10.5f).sp
        val centerFontSp = (cellDp.value * 0.22f).coerceIn(8f, 11f).sp

        // 9x9 interactive cells layer
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0..8) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..8) {
                        val idx = SudokuUnits.cellIndex(r, c)
                        val value = values[idx]
                        val isGiven = givens[idx] != 0
                        val isSelected = selectedCell == idx
                        val isPeer = selectedCell != null && SudokuUnits.sees(selectedCell, idx)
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
                            animationSpec = tween(140),
                            label = "cellBg"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(animatedBg)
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
                                    // Coexisting Corner marks (Snyder) + Center marks (Cell candidates)
                                    val cornerList = SudokuUnits.maskToDigits(cornerMarks[idx])
                                    val centerMask = centerMarks[idx] or SudokuUnits.digitsToMask(elimDigitsForCell)
                                    val centerList = SudokuUnits.maskToDigits(centerMask)

                                    if (cornerList.isNotEmpty()) {
                                        CornerMarksOverlay(
                                            digits = cornerList,
                                            highlightedDigit = highlightedDigit,
                                            fontSize = cornerFontSp
                                        )
                                    }
                                    if (centerList.isNotEmpty()) {
                                        CenterMarksOverlay(
                                            digits = centerList,
                                            highlightedDigit = highlightedDigit,
                                            eliminatedDigits = elimDigitsForCell,
                                            hasCorners = cornerList.isNotEmpty(),
                                            fontSize = centerFontSp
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

@Composable
private fun CornerMarksOverlay(
    digits: List<Int>,
    highlightedDigit: Int?,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    val colors = LocalSudokuBoardColors.current
    val alignments = listOf(
        Alignment.TopStart,
        Alignment.TopEnd,
        Alignment.BottomStart,
        Alignment.BottomEnd,
        Alignment.TopCenter,
        Alignment.BottomCenter,
        Alignment.CenterStart,
        Alignment.CenterEnd
    )

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 2.5.dp, vertical = 1.dp)) {
        digits.take(8).forEachIndexed { i, d ->
            val matched = highlightedDigit == d
            Text(
                text = d.toString(),
                modifier = Modifier
                    .align(alignments[i])
                    .then(
                        if (matched) Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.matchingMarkBg)
                            .padding(horizontal = 1.5.dp)
                        else Modifier
                    ),
                style = TabularNumStyle.copy(
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    fontWeight = if (matched) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (matched) colors.matchingMarkInk else colors.cornerMarkInk
                )
            )
        }
    }
}

@Composable
private fun CenterMarksOverlay(
    digits: List<Int>,
    highlightedDigit: Int?,
    eliminatedDigits: Set<Int>,
    hasCorners: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    val colors = LocalSudokuBoardColors.current
    // Keep center marks compact in the center band so corner marks never collide visually
    val chunkSize = when {
        digits.size <= 3 -> digits.size
        digits.size <= 6 -> 3
        else -> 3
    }
    val rows = digits.chunked(chunkSize)
    val effectiveFont = if (hasCorners && digits.size > 4) (fontSize.value * 0.86f).sp else fontSize

    Column(
        modifier = Modifier
            .padding(horizontal = if (hasCorners) 7.dp else 2.dp, vertical = if (hasCorners) 7.dp else 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        rows.forEach { rowDigits ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowDigits.forEach { d ->
                    val isElim = d in eliminatedDigits
                    val isMatch = !isElim && highlightedDigit == d
                    Text(
                        text = d.toString(),
                        modifier = Modifier
                            .then(
                                when {
                                    isElim -> Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.coralElimination.copy(alpha = 0.22f))
                                        .padding(horizontal = 1.dp)
                                    isMatch -> Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.matchingMarkBg)
                                        .padding(horizontal = 1.dp)
                                    else -> Modifier
                                }
                            ),
                        style = TabularNumStyle.copy(
                            fontSize = effectiveFont,
                            lineHeight = effectiveFont,
                            fontWeight = when {
                                isElim -> FontWeight.ExtraBold
                                isMatch -> FontWeight.Bold
                                else -> FontWeight.Medium
                            },
                            color = when {
                                isElim -> colors.coralElimination
                                isMatch -> colors.matchingMarkInk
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
