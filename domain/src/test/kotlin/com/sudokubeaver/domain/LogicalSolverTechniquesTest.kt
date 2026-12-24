package com.sudokubeaver.domain

import com.sudokubeaver.domain.model.GridValidationResult
import com.sudokubeaver.domain.model.SolverGrid
import com.sudokubeaver.domain.model.SolverSettings
import com.sudokubeaver.domain.model.SudokuUnits
import com.sudokubeaver.domain.model.SudokuUnits.cellIndex
import com.sudokubeaver.domain.model.SudokuUnits.digitsToMask
import com.sudokubeaver.domain.model.Technique
import com.sudokubeaver.domain.solver.LogicalSolver
import com.sudokubeaver.domain.solver.UniquenessValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive unit tests covering every single logical technique in LogicalSolver:
 * exact pattern detection, exact eliminations/placements, and zero false positives.
 */
class LogicalSolverTechniquesTest {

    private fun emptyCandidateGrid(setup: (IntArray) -> Unit): SolverGrid {
        val values = IntArray(81)
        val cands = IntArray(81)
        setup(cands)
        return SolverGrid(values, cands)
    }

    @Test
    fun fullHouse_detectsLastEmptyCellInRowAndNoFalsePositiveWhenTwoEmpty() {
        val values = IntArray(81)
        // Fill row 0 except cell (0, 8)
        for (c in 0..7) values[cellIndex(0, c)] = c + 1
        val grid = SolverGrid.fromValues(values)
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.FULL_HOUSE)
        assertNotNull(step)
        assertEquals(Technique.FULL_HOUSE, step!!.technique)
        assertEquals(cellIndex(0, 8) to 9, step.placement)

        // Remove one more digit -> 2 empty cells -> no Full House
        values[cellIndex(0, 7)] = 0
        val grid2 = SolverGrid.fromValues(values)
        assertNull(LogicalSolver.findStepOfTechnique(grid2, Technique.FULL_HOUSE))
    }

    @Test
    fun hiddenSingleBox_detectsUniqueSpotInBox() {
        val grid = emptyCandidateGrid { c ->
            c[cellIndex(0, 0)] = digitsToMask(listOf(1, 2, 7))
            c[cellIndex(0, 1)] = digitsToMask(listOf(1, 2))
            c[cellIndex(1, 0)] = digitsToMask(listOf(1, 2))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_SINGLE_BOX)
        assertNotNull(step)
        assertEquals(cellIndex(0, 0) to 7, step!!.placement)

        // Add 7 to another cell in box 0 -> no hidden single on 7
        grid.candidates[cellIndex(0, 1)] = digitsToMask(listOf(1, 2, 7))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_SINGLE_BOX))
    }

    @Test
    fun hiddenSingleLine_detectsUniqueSpotInRow() {
        val grid = emptyCandidateGrid { c ->
            // Populate Row 2 and mirror digits in Row 5 so columns don't create unrelated hidden singles
            c[cellIndex(2, 0)] = digitsToMask(listOf(3, 4))
            c[cellIndex(2, 4)] = digitsToMask(listOf(3, 4, 9))
            c[cellIndex(2, 8)] = digitsToMask(listOf(3, 4))
            c[cellIndex(5, 0)] = digitsToMask(listOf(3, 4))
            c[cellIndex(5, 4)] = digitsToMask(listOf(3, 4, 9))
            c[cellIndex(5, 8)] = digitsToMask(listOf(3, 4, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_SINGLE_LINE)
        assertNotNull(step)
        assertEquals(cellIndex(2, 4) to 9, step!!.placement)

        grid.candidates[cellIndex(2, 8)] = digitsToMask(listOf(3, 4, 9))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_SINGLE_LINE))
    }

    @Test
    fun nakedSingle_detectsSingleCandidateCell() {
        val grid = emptyCandidateGrid { c ->
            c[cellIndex(4, 4)] = digitsToMask(listOf(6))
            c[cellIndex(4, 5)] = digitsToMask(listOf(2, 6))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.NAKED_SINGLE)
        assertNotNull(step)
        assertEquals(cellIndex(4, 4) to 6, step!!.placement)

        grid.candidates[cellIndex(4, 4)] = digitsToMask(listOf(5, 6))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.NAKED_SINGLE))
    }

    @Test
    fun pointingPair_eliminatesDigitAlongLineOutsideBox() {
        val grid = emptyCandidateGrid { c ->
            // Box 0: digit 5 only in Row 0 (R1C1, R1C2)
            c[cellIndex(0, 0)] = digitsToMask(listOf(5, 8))
            c[cellIndex(0, 1)] = digitsToMask(listOf(5, 9))
            // Outside box 0 on Row 0: R1C6 has 5
            c[cellIndex(0, 5)] = digitsToMask(listOf(4, 5, 7))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.POINTING_PAIR_TRIPLE)
        assertNotNull(step)
        assertEquals(setOf(5), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 0), cellIndex(0, 1)), step.patternCells)
        assertEquals(mapOf(cellIndex(0, 5) to setOf(5)), step.eliminations)

        // Add 5 in box 0 on Row 1 -> no longer pointing
        grid.candidates[cellIndex(1, 0)] = digitsToMask(listOf(5, 8))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.POINTING_PAIR_TRIPLE))
    }

    @Test
    fun claimingBoxLine_eliminatesDigitInBoxOutsideLine() {
        val grid = emptyCandidateGrid { c ->
            // Row 0: digit 4 confined to Box 1 (R1C4, R1C5)
            c[cellIndex(0, 3)] = digitsToMask(listOf(4, 7))
            c[cellIndex(0, 4)] = digitsToMask(listOf(4, 8))
            // Box 1 off Row 0: R2C6 has 4 (different column from R1C4/R1C5 so columns don't claim)
            c[cellIndex(1, 5)] = digitsToMask(listOf(4, 6))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.CLAIMING_BOX_LINE)
        assertNotNull(step)
        assertEquals(setOf(4), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 3), cellIndex(0, 4)), step.patternCells)
        assertEquals(mapOf(cellIndex(1, 5) to setOf(4)), step.eliminations)

        // Add 4 on Row 0 outside Box 1 -> no longer claiming
        grid.candidates[cellIndex(0, 8)] = digitsToMask(listOf(4, 9))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.CLAIMING_BOX_LINE))
    }

    @Test
    fun lockedPair_eliminatesFromBothBoxAndLine() {
        val grid = emptyCandidateGrid { c ->
            // Box 0 / Row 0 intersection: {2, 8}
            c[cellIndex(0, 0)] = digitsToMask(listOf(2, 8))
            c[cellIndex(0, 1)] = digitsToMask(listOf(2, 8))
            // Target inside Box 0 outside Row 0
            c[cellIndex(1, 2)] = digitsToMask(listOf(2, 5, 9))
            // Target on Row 0 outside Box 0
            c[cellIndex(0, 7)] = digitsToMask(listOf(3, 8, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.LOCKED_PAIR_TRIPLE)
        assertNotNull(step)
        assertEquals(setOf(2, 8), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 0), cellIndex(0, 1)), step.patternCells)
        assertEquals(
            mapOf(cellIndex(1, 2) to setOf(2), cellIndex(0, 7) to setOf(8)),
            step.eliminations
        )

        // Remove line-only elimination -> not a dual-house locked pair
        grid.candidates[cellIndex(0, 7)] = digitsToMask(listOf(3, 9))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.LOCKED_PAIR_TRIPLE))
    }

    @Test
    fun nakedPair_eliminatesPairFromHousePeers() {
        val grid = emptyCandidateGrid { c ->
            c[cellIndex(3, 0)] = digitsToMask(listOf(3, 7))
            c[cellIndex(3, 5)] = digitsToMask(listOf(3, 7))
            c[cellIndex(3, 8)] = digitsToMask(listOf(1, 3, 7, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.NAKED_PAIR)
        assertNotNull(step)
        assertEquals(setOf(3, 7), step!!.focusDigits)
        assertEquals(setOf(cellIndex(3, 0), cellIndex(3, 5)), step.patternCells)
        assertEquals(mapOf(cellIndex(3, 8) to setOf(3, 7)), step.eliminations)

        // Give one cell a 3rd candidate -> no naked pair
        grid.candidates[cellIndex(3, 5)] = digitsToMask(listOf(3, 7, 8))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.NAKED_PAIR))
    }

    @Test
    fun hiddenPair_stripsExtraCandidatesFromTwoCells() {
        val grid = emptyCandidateGrid { c ->
            // Box 4: digits 6 & 9 only appear in (3,3) and (5,5); other digits appear in 3+ cells
            c[cellIndex(3, 3)] = digitsToMask(listOf(1, 2, 6, 9))
            c[cellIndex(5, 5)] = digitsToMask(listOf(2, 5, 6, 9))
            c[cellIndex(3, 4)] = digitsToMask(listOf(1, 2, 5))
            c[cellIndex(4, 3)] = digitsToMask(listOf(1, 5))
            c[cellIndex(4, 5)] = digitsToMask(listOf(1, 2, 5))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_PAIR)
        assertNotNull(step)
        assertEquals(setOf(6, 9), step!!.focusDigits)
        assertEquals(setOf(cellIndex(3, 3), cellIndex(5, 5)), step.patternCells)
        assertEquals(
            mapOf(
                cellIndex(3, 3) to setOf(1, 2),
                cellIndex(5, 5) to setOf(2, 5)
            ),
            step.eliminations
        )

        // Add 6 to a third cell -> {6, 9} is no longer a Hidden Pair in Box 4
        grid.candidates[cellIndex(4, 3)] = digitsToMask(listOf(1, 5, 6))
        val after = LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_PAIR)
        assertTrue(after == null || after.focusDigits != setOf(6, 9))
    }

    @Test
    fun nakedTriple_eliminatesThreeDigitsFromHouse() {
        val grid = emptyCandidateGrid { c ->
            c[cellIndex(5, 0)] = digitsToMask(listOf(1, 4))
            c[cellIndex(5, 3)] = digitsToMask(listOf(4, 8))
            c[cellIndex(5, 6)] = digitsToMask(listOf(1, 8))
            c[cellIndex(5, 8)] = digitsToMask(listOf(1, 2, 4, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.NAKED_TRIPLE)
        assertNotNull(step)
        assertEquals(setOf(1, 4, 8), step!!.focusDigits)
        assertEquals(setOf(cellIndex(5, 0), cellIndex(5, 3), cellIndex(5, 6)), step.patternCells)
        assertEquals(mapOf(cellIndex(5, 8) to setOf(1, 4)), step.eliminations)

        // Add a 4th digit to one triple member -> union has 4 digits -> no naked triple
        grid.candidates[cellIndex(5, 6)] = digitsToMask(listOf(1, 7, 8))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.NAKED_TRIPLE))
    }

    @Test
    fun hiddenTriple_stripsOtherCandidatesFromThreeCells() {
        val grid = emptyCandidateGrid { c ->
            // Column 2: digits 2, 5, 8 only in rows 0, 4, 7
            c[cellIndex(0, 2)] = digitsToMask(listOf(1, 2, 5, 9))
            c[cellIndex(4, 2)] = digitsToMask(listOf(3, 5, 8))
            c[cellIndex(7, 2)] = digitsToMask(listOf(2, 8, 9))
            c[cellIndex(1, 2)] = digitsToMask(listOf(1, 3, 9))
            c[cellIndex(5, 2)] = digitsToMask(listOf(1, 3, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.HIDDEN_TRIPLE)
        assertNotNull(step)
        assertEquals(setOf(2, 5, 8), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 2), cellIndex(4, 2), cellIndex(7, 2)), step.patternCells)
        assertEquals(
            mapOf(
                cellIndex(0, 2) to setOf(1, 9),
                cellIndex(4, 2) to setOf(3),
                cellIndex(7, 2) to setOf(9)
            ),
            step.eliminations
        )
    }

    @Test
    fun xWing_detectsRowBasedXWingAndRejectsBrokenCorner() {
        val grid = emptyCandidateGrid { c ->
            // Digit 7 in Row 1 and Row 6 only at Col 2 and Col 7
            c[cellIndex(1, 2)] = digitsToMask(listOf(3, 7))
            c[cellIndex(1, 7)] = digitsToMask(listOf(4, 7))
            c[cellIndex(6, 2)] = digitsToMask(listOf(5, 7))
            c[cellIndex(6, 7)] = digitsToMask(listOf(6, 7))
            // Targets in Col 2 and Col 7 outside Rows 1 & 6
            c[cellIndex(3, 2)] = digitsToMask(listOf(2, 7))
            c[cellIndex(8, 7)] = digitsToMask(listOf(1, 7))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.X_WING)
        assertNotNull(step)
        assertEquals(setOf(7), step!!.focusDigits)
        assertEquals(
            setOf(cellIndex(1, 2), cellIndex(1, 7), cellIndex(6, 2), cellIndex(6, 7)),
            step.patternCells
        )
        assertEquals(
            mapOf(cellIndex(3, 2) to setOf(7), cellIndex(8, 7) to setOf(7)),
            step.eliminations
        )

        // Add a 3rd candidate for 7 in Row 1 -> no X-Wing
        grid.candidates[cellIndex(1, 5)] = digitsToMask(listOf(2, 7))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.X_WING))
    }

    @Test
    fun skyscraper_eliminatesPeersOfBothRoofs() {
        val grid = emptyCandidateGrid { c ->
            // Digit 9: Row 0 has (0,1) & (0,6); Row 4 has (4,1) & (4,8).
            // Base = Col 1 ((0,1) and (4,1)). Roofs = (0,6) [Box 2] and (4,8) [Box 5].
            c[cellIndex(0, 1)] = digitsToMask(listOf(2, 9))
            c[cellIndex(0, 6)] = digitsToMask(listOf(3, 9))
            c[cellIndex(4, 1)] = digitsToMask(listOf(4, 9))
            c[cellIndex(4, 8)] = digitsToMask(listOf(5, 9))
            // Cell (1, 8) sees roof (0,6) via Box 2 AND roof (4,8) via Col 8!
            c[cellIndex(1, 8)] = digitsToMask(listOf(1, 9))
            // Cell (3, 6) sees (0,6) via Col 6 and (4,8) via Box 5!
            c[cellIndex(3, 6)] = digitsToMask(listOf(6, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.SKYSCRAPER)
        assertNotNull(step)
        assertEquals(setOf(9), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 6), cellIndex(4, 8)), step.patternCells)
        assertEquals(setOf(cellIndex(0, 1), cellIndex(4, 1)), step.secondaryCells)
        assertEquals(
            mapOf(cellIndex(1, 8) to setOf(9), cellIndex(3, 6) to setOf(9)),
            step.eliminations
        )
    }

    @Test
    fun twoStringKite_eliminatesIntersectionOfOuterTips() {
        val grid = emptyCandidateGrid { c ->
            // Digit 4: Row 1 has (1,0)[Box 0] and (1,7)[Box 2].
            // Col 2 has (2,2)[Box 0] and (7,2)[Box 6].
            // Inner ends (1,0) & (2,2) share Box 0. Outer ends (1,7) & (7,2) intersect at (7,7).
            c[cellIndex(1, 0)] = digitsToMask(listOf(2, 4))
            c[cellIndex(1, 7)] = digitsToMask(listOf(3, 4))
            c[cellIndex(2, 2)] = digitsToMask(listOf(5, 4))
            c[cellIndex(7, 2)] = digitsToMask(listOf(6, 4))
            c[cellIndex(7, 7)] = digitsToMask(listOf(4, 8))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.TWO_STRING_KITE)
        assertNotNull(step)
        assertEquals(setOf(4), step!!.focusDigits)
        assertEquals(setOf(cellIndex(1, 7), cellIndex(7, 2)), step.patternCells)
        assertEquals(mapOf(cellIndex(7, 7) to setOf(4)), step.eliminations)
    }

    @Test
    fun yWing_eliminatesCommonZFromPincerPeers() {
        val grid = emptyCandidateGrid { c ->
            // Pivot (0,0) = {1,2}, Pincer1 (0,5) = {1,9}, Pincer2 (4,0) = {2,9}
            // Target (4,5) sees both pincers and has 9
            c[cellIndex(0, 0)] = digitsToMask(listOf(1, 2))
            c[cellIndex(0, 5)] = digitsToMask(listOf(1, 9))
            c[cellIndex(4, 0)] = digitsToMask(listOf(2, 9))
            c[cellIndex(4, 5)] = digitsToMask(listOf(3, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.Y_WING)
        assertNotNull(step)
        assertEquals(setOf(1, 2, 9), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 0), cellIndex(0, 5), cellIndex(4, 0)), step.patternCells)
        assertEquals(mapOf(cellIndex(4, 5) to setOf(9)), step.eliminations)

        // Break bivalue property of pivot -> no Y-Wing
        grid.candidates[cellIndex(0, 0)] = digitsToMask(listOf(1, 2, 5))
        assertNull(LogicalSolver.findStepOfTechnique(grid, Technique.Y_WING))
    }

    @Test
    fun swordfish_detectsThreeByThreeFish() {
        val grid = emptyCandidateGrid { c ->
            // Digit 3 in Rows 0, 3, 7 confined to Cols 1, 4, 8
            c[cellIndex(0, 1)] = digitsToMask(listOf(3, 6))
            c[cellIndex(0, 4)] = digitsToMask(listOf(3, 7))
            c[cellIndex(3, 4)] = digitsToMask(listOf(3, 8))
            c[cellIndex(3, 8)] = digitsToMask(listOf(3, 9))
            c[cellIndex(7, 1)] = digitsToMask(listOf(3, 5))
            c[cellIndex(7, 8)] = digitsToMask(listOf(3, 2))
            // Targets in Cols 1, 4, 8 on other rows
            c[cellIndex(5, 1)] = digitsToMask(listOf(3, 4))
            c[cellIndex(2, 8)] = digitsToMask(listOf(3, 1))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.SWORDFISH)
        assertNotNull(step)
        assertEquals(setOf(3), step!!.focusDigits)
        assertEquals(
            mapOf(cellIndex(5, 1) to setOf(3), cellIndex(2, 8) to setOf(3)),
            step.eliminations
        )
    }

    @Test
    fun xyzWing_eliminatesZFromCellsSeeingAllThree() {
        val grid = emptyCandidateGrid { c ->
            // Pivot (0,0) = {1,2,8}, Pincer1 (1,2) in Box 0 = {1,8}, Pincer2 (0,6) in Row 0 = {2,8}
            // Cell (0,2) sees Pivot (Box 0 & Row 0), Pincer1 (Box 0 & Col 2), and Pincer2 (Row 0)!
            c[cellIndex(0, 0)] = digitsToMask(listOf(1, 2, 8))
            c[cellIndex(1, 2)] = digitsToMask(listOf(1, 8))
            c[cellIndex(0, 6)] = digitsToMask(listOf(2, 8))
            c[cellIndex(0, 2)] = digitsToMask(listOf(5, 8))
            // Cell (1,6) sees Pincer1 and Pincer2, NOT Pivot -> must NOT be eliminated!
            c[cellIndex(1, 6)] = digitsToMask(listOf(4, 8))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.XYZ_WING)
        assertNotNull(step)
        assertEquals(setOf(1, 2, 8), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 0), cellIndex(1, 2), cellIndex(0, 6)), step.patternCells)
        assertEquals(mapOf(cellIndex(0, 2) to setOf(8)), step.eliminations)
    }

    @Test
    fun wWing_detectsStrongLinkBridgeBetweenIdenticalBivalues() {
        val grid = emptyCandidateGrid { c ->
            // Identical bivalues U=(0,0)={4,7} and V=(5,4)={4,7}
            // Strong link on digit 4 in Row 8: S1=(8,0) and S2=(8,4)
            // U sees S1 via Col 0; V sees S2 via Col 4.
            // Common peer of U and V: (0,4) and (5,0) -> eliminate 7!
            c[cellIndex(0, 0)] = digitsToMask(listOf(4, 7))
            c[cellIndex(5, 4)] = digitsToMask(listOf(4, 7))
            c[cellIndex(8, 0)] = digitsToMask(listOf(1, 4))
            c[cellIndex(8, 4)] = digitsToMask(listOf(2, 4))
            c[cellIndex(0, 4)] = digitsToMask(listOf(3, 7))
            c[cellIndex(5, 0)] = digitsToMask(listOf(6, 7))
        }
        val step = LogicalSolver.findStepOfTechnique(grid, Technique.W_WING)
        assertNotNull(step)
        assertEquals(setOf(4, 7), step!!.focusDigits)
        assertEquals(setOf(cellIndex(0, 0), cellIndex(5, 4)), step.patternCells)
        assertEquals(setOf(cellIndex(8, 0), cellIndex(8, 4)), step.secondaryCells)
        assertEquals(
            mapOf(cellIndex(0, 4) to setOf(7), cellIndex(5, 0) to setOf(7)),
            step.eliminations
        )
    }

    @Test
    fun simpleColoring_detectsColorTrapAndColorWrap() {
        // Color Trap: conjugate chain on digit 6:
        // (0,0) [A] --Row 0-- (0,5) [B] --Col 5-- (4,5) [A] --Row 4-- (4,8) [B]
        // Target (0,8) sees (0,0)[A] via Row 0 and (4,8)[B] via Col 8? Wait: (0,8) would break Row 0 conjugate pair!
        // Instead target (4,0) sees (0,0)[A] via Col 0 and (4,8)[B] via Row 4? That would break Row 4 conjugate pair!
        // Proper Color Trap: link via Box/Row/Col so target is outside the strong-link houses:
        // (0,0)[A] --Col 0-- (3,0)[B] --Box 3-- (4,2)[A] --Col 2-- (7,2)[B]
        // Target (7,0) is in Col 0 -> wait, avoid Col 0! Target (0,2) is in Col 2 -> avoid Col 2!
        // Use (0,0)[A] --Row 0-- (0,4)[B] --Col 4-- (6,4)[A] --Row 6-- (6,1)[B]
        // Target (1,1) sees (0,0)[A] via Box 0 AND (6,1)[B] via Col 1! None of Row 0, Col 4, Row 6 are broken!
        val trapGrid = emptyCandidateGrid { c ->
            c[cellIndex(0, 0)] = digitsToMask(listOf(2, 6))
            c[cellIndex(0, 4)] = digitsToMask(listOf(3, 6))
            c[cellIndex(6, 4)] = digitsToMask(listOf(4, 6))
            c[cellIndex(6, 1)] = digitsToMask(listOf(5, 6))
            c[cellIndex(1, 1)] = digitsToMask(listOf(1, 6)) // Trap target: sees (0,0)[A] via Box 0 & (6,1)[B] via Col 1
            // Extra candidates in Box 0 & Col 1 so (1,1) isn't itself a conjugate-pair node
            c[cellIndex(2, 2)] = digitsToMask(listOf(7, 6))
            c[cellIndex(3, 1)] = digitsToMask(listOf(8, 6))
        }
        val trapStep = LogicalSolver.findStepOfTechnique(trapGrid, Technique.SIMPLE_COLORING)
        assertNotNull(trapStep)
        assertEquals(setOf(6), trapStep!!.focusDigits)
        assertEquals(mapOf(cellIndex(1, 1) to setOf(6)), trapStep.eliminations)

        // Color Wrap: (0,0)[A] --Row 0-- (0,4)[B] --Col 4-- (4,4)[A] --Row 4-- (4,2)[B] --Col 2-- (1,2)[A]
        // Add a 3rd candidate (2,1) in Box 0 so Box 0 is a weak link (valid puzzle!) and (0,0)[A] & (1,2)[A] wrap!
        val wrapGrid = emptyCandidateGrid { c ->
            c[cellIndex(0, 0)] = digitsToMask(listOf(2, 6))
            c[cellIndex(0, 4)] = digitsToMask(listOf(3, 6))
            c[cellIndex(4, 4)] = digitsToMask(listOf(4, 6))
            c[cellIndex(4, 2)] = digitsToMask(listOf(5, 6))
            c[cellIndex(1, 2)] = digitsToMask(listOf(7, 6))
            c[cellIndex(2, 1)] = digitsToMask(listOf(8, 6))
        }
        val wrapStep = LogicalSolver.findStepOfTechnique(wrapGrid, Technique.SIMPLE_COLORING)
        assertNotNull(wrapStep)
        assertEquals(
            mapOf(
                cellIndex(0, 0) to setOf(6),
                cellIndex(4, 4) to setOf(6),
                cellIndex(1, 2) to setOf(6)
            ),
            wrapStep!!.eliminations
        )
    }

    @Test
    fun uniqueRectangleType1_detectsTwoBoxRectangleAndRejectsFourBoxRectangle() {
        val validUr = emptyCandidateGrid { c ->
            // Rows 0 & 1, Cols 0 & 4 -> spans Box 0 and Box 1 (exactly 2 boxes!)
            c[cellIndex(0, 0)] = digitsToMask(listOf(3, 8))
            c[cellIndex(0, 4)] = digitsToMask(listOf(3, 8))
            c[cellIndex(1, 0)] = digitsToMask(listOf(3, 8))
            c[cellIndex(1, 4)] = digitsToMask(listOf(3, 5, 8, 9))
        }
        val step = LogicalSolver.findStepOfTechnique(validUr, Technique.UNIQUE_RECTANGLE_TYPE_1)
        assertNotNull(step)
        assertEquals(setOf(3, 8), step!!.focusDigits)
        assertEquals(mapOf(cellIndex(1, 4) to setOf(3, 8)), step.eliminations)

        // Setting toggle off must NOT return Unique Rectangle from findNextStep
        val stepDisabled = LogicalSolver.findNextStep(
            validUr,
            SolverSettings(allowUniqueRectangle = false)
        )
        assertTrue(stepDisabled?.technique != Technique.UNIQUE_RECTANGLE_TYPE_1)

        // 4-box rectangle (Rows 0 & 4, Cols 0 & 4 -> Boxes 0, 1, 3, 4) MUST NOT trigger UR!
        val fourBox = emptyCandidateGrid { c ->
            c[cellIndex(0, 0)] = digitsToMask(listOf(3, 8))
            c[cellIndex(0, 4)] = digitsToMask(listOf(3, 8))
            c[cellIndex(4, 0)] = digitsToMask(listOf(3, 8))
            c[cellIndex(4, 4)] = digitsToMask(listOf(3, 5, 8, 9))
        }
        assertNull(LogicalSolver.findStepOfTechnique(fourBox, Technique.UNIQUE_RECTANGLE_TYPE_1))
    }

    @Test
    fun uniquenessValidator_distinguishesZeroOneAndMultipleSolutions() {
        // Unique puzzle
        val unique = SolverGrid.parsePuzzleString(
            "004300209005009001070060043006002087190007400050083000600000105003508690042910300"
        )
        assertTrue(UniquenessValidator.validate(unique) is GridValidationResult.UniqueSolution)

        // Direct duplicate conflict -> NoSolution
        val conflict = unique.copyOf()
        conflict[0] = 4 // Row 0 already has 4 at col 2
        assertEquals(GridValidationResult.NoSolution, UniquenessValidator.validate(conflict))

        // Nearly empty grid -> MultipleSolutions
        val empty = IntArray(81)
        empty[0] = 5
        assertEquals(GridValidationResult.MultipleSolutions, UniquenessValidator.validate(empty))
    }

    @Test
    fun findAllStepsOfTechnique_returnsEveryValidInstanceOnBoard() {
        // Two independent Full Houses with no column conflicts:
        // Row 0: 1,2,3,4,5,6,7,8,_ -> missing (0,8)=9
        // Row 3: _,4,5,6,7,8,9,1,2 -> missing (3,0)=3
        val values = IntArray(81)
        for (c in 0..7) values[cellIndex(0, c)] = c + 1
        val row3 = intArrayOf(0, 4, 5, 6, 7, 8, 9, 1, 2)
        for (c in 1..8) values[cellIndex(3, c)] = row3[c]
        val grid = SolverGrid.fromValues(values)
        val fullHouses = LogicalSolver.findAllStepsOfTechnique(grid, Technique.FULL_HOUSE)
        val placements = fullHouses.mapNotNull { it.placement }.toSet()
        assertEquals(setOf(cellIndex(0, 8) to 9, cellIndex(3, 0) to 3), placements)
    }
}
