package com.sudokubeaver.domain

import com.sudokubeaver.domain.model.SudokuUnits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HighlightedHousesTest {

    @Test
    fun clickingADigitHighlightsHousesOfAllInstancesOfThatDigit() {
        val values = MutableList(81) { 0 }
        val firstFour = SudokuUnits.cellIndex(0, 0)  // R1C1 (Box 1)
        val secondFour = SudokuUnits.cellIndex(4, 4) // R5C5 (Box 5)
        val thirdFour = SudokuUnits.cellIndex(7, 8)  // R8C9 (Box 9)
        val otherDigit = SudokuUnits.cellIndex(2, 6) // R3C7 (Box 3)

        values[firstFour] = 4
        values[secondFour] = 4
        values[thirdFour] = 4
        values[otherDigit] = 7

        val peers = SudokuUnits.computeHighlightedPeerCells(
            values = values,
            selectedCell = firstFour,
            highlightedDigit = 4,
            includeAllMatchingDigitHouses = true
        )

        // Row, column, and box of the clicked 4 (R1C1)
        assertTrue(SudokuUnits.cellIndex(0, 5) in peers, "Row of clicked 4 should be highlighted")
        assertTrue(SudokuUnits.cellIndex(6, 0) in peers, "Column of clicked 4 should be highlighted")
        assertTrue(SudokuUnits.cellIndex(1, 2) in peers, "Box of clicked 4 should be highlighted")

        // Row, column, and box of the OTHER 4s (R5C5 and R8C9)
        assertTrue(SudokuUnits.cellIndex(4, 1) in peers, "Row of second 4 should be highlighted")
        assertTrue(SudokuUnits.cellIndex(1, 4) in peers, "Column of second 4 should be highlighted")
        assertTrue(SudokuUnits.cellIndex(3, 5) in peers, "Box of second 4 should be highlighted")

        assertTrue(SudokuUnits.cellIndex(7, 2) in peers, "Row of third 4 should be highlighted")
        assertTrue(SudokuUnits.cellIndex(2, 8) in peers, "Column of third 4 should be highlighted")
        assertTrue(SudokuUnits.cellIndex(6, 7) in peers, "Box of third 4 should be highlighted")

        // A cell NOT seen by any 4 remains unhighlighted (open spot for 4)
        // Row 2 (index 1) has no 4; Col 7 (index 6) has no 4; Box 3 (rows 0..2, cols 6..8) has no 4
        val openCell = SudokuUnits.cellIndex(1, 6)
        assertFalse(openCell in peers, "Cell not in any 4's row, col, or box should remain unhighlighted")

        // The 7's own unrelated houses must not be highlighted
        assertFalse(SudokuUnits.cellIndex(2, 5) in peers, "Unrelated peer of a different digit should not be highlighted")
    }

    @Test
    fun tappingKeypadDigitWithNoSelectionHighlightsAllMatchingDigitHouses() {
        val values = MutableList(81) { 0 }
        val fourA = SudokuUnits.cellIndex(1, 2)
        val fourB = SudokuUnits.cellIndex(6, 7)
        values[fourA] = 4
        values[fourB] = 4

        val peers = SudokuUnits.computeHighlightedPeerCells(
            values = values,
            selectedCell = null,
            highlightedDigit = 4,
            includeAllMatchingDigitHouses = true
        )

        val expected = (SudokuUnits.PEERS[fourA].toSet() + SudokuUnits.PEERS[fourB].toSet())
        assertEquals(expected, peers)
    }

    @Test
    fun selectingEmptyCellOnlyHighlightsSelectedCellsOwnHouses() {
        val values = MutableList(81) { 0 }
        val fourA = SudokuUnits.cellIndex(0, 0)
        val emptyCell = SudokuUnits.cellIndex(5, 5)
        values[fourA] = 4

        val peers = SudokuUnits.computeHighlightedPeerCells(
            values = values,
            selectedCell = emptyCell,
            highlightedDigit = 4,
            includeAllMatchingDigitHouses = true
        )

        assertEquals(SudokuUnits.PEERS[emptyCell].toSet(), peers)
    }

    @Test
    fun disablingAllMatchingDigitHousesFallsBackToSelectedCellPeersOnly() {
        val values = MutableList(81) { 0 }
        val fourA = SudokuUnits.cellIndex(0, 0)
        val fourB = SudokuUnits.cellIndex(4, 4)
        values[fourA] = 4
        values[fourB] = 4

        val peers = SudokuUnits.computeHighlightedPeerCells(
            values = values,
            selectedCell = fourA,
            highlightedDigit = 4,
            includeAllMatchingDigitHouses = false
        )

        assertEquals(SudokuUnits.PEERS[fourA].toSet(), peers)
    }
}
