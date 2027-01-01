package com.sudokubeaver.domain.model

/**
 * Pure geometry and bitmask utilities for a standard 9x9 Sudoku grid.
 * Cell indices run 0..80 in row-major order: index = row * 9 + col.
 * Digit bitmasks use bit (d - 1) for digit d in 1..9 (0x001..0x100, ALL = 0x1FF).
 */
object SudokuUnits {
    const val GRID_SIZE = 9
    const val CELL_COUNT = 81
    const val ALL_DIGITS_MASK = 0x1FF

    fun rowOf(cell: Int): Int = cell / 9
    fun colOf(cell: Int): Int = cell % 9
    fun boxOf(cell: Int): Int = (cell / 27) * 3 + (cell % 9) / 3
    fun cellIndex(row: Int, col: Int): Int = row * 9 + col

    fun bit(digit: Int): Int = 1 shl (digit - 1)

    fun hasDigit(mask: Int, digit: Int): Boolean = (mask and bit(digit)) != 0

    fun bitCount(mask: Int): Int = Integer.bitCount(mask)

    fun singleDigit(mask: Int): Int {
        require(bitCount(mask) == 1) { "Expected single bit in mask $mask" }
        return Integer.numberOfTrailingZeros(mask) + 1
    }

    fun maskToDigits(mask: Int): List<Int> {
        val result = ArrayList<Int>(9)
        var m = mask and ALL_DIGITS_MASK
        while (m != 0) {
            val lsb = m and -m
            result.add(Integer.numberOfTrailingZeros(lsb) + 1)
            m = m xor lsb
        }
        return result
    }

    fun digitsToMask(digits: Iterable<Int>): Int {
        var mask = 0
        for (d in digits) {
            if (d in 1..9) mask = mask or bit(d)
        }
        return mask
    }

    val ROW_CELLS: Array<IntArray> = Array(9) { r -> IntArray(9) { c -> r * 9 + c } }
    val COL_CELLS: Array<IntArray> = Array(9) { c -> IntArray(9) { r -> r * 9 + c } }
    val BOX_CELLS: Array<IntArray> = Array(9) { b ->
        val br = (b / 3) * 3
        val bc = (b % 3) * 3
        IntArray(9) { i -> (br + i / 3) * 9 + (bc + i % 3) }
    }

    enum class UnitType(val label: String) {
        ROW("Row"),
        COL("Column"),
        BOX("Box")
    }

    data class House(
        val type: UnitType,
        val index: Int, // 0..8
        val cells: IntArray
    ) {
        val displayName: String get() = "${type.label} ${index + 1}"
    }

    val ALL_HOUSES: List<House> = buildList(27) {
        for (b in 0..8) add(House(UnitType.BOX, b, BOX_CELLS[b]))
        for (r in 0..8) add(House(UnitType.ROW, r, ROW_CELLS[r]))
        for (c in 0..8) add(House(UnitType.COL, c, COL_CELLS[c]))
    }

    val PEERS: Array<IntArray> = Array(81) { cell ->
        val r = rowOf(cell)
        val c = colOf(cell)
        val b = boxOf(cell)
        val set = LinkedHashSet<Int>(20)
        for (x in ROW_CELLS[r]) if (x != cell) set.add(x)
        for (x in COL_CELLS[c]) if (x != cell) set.add(x)
        for (x in BOX_CELLS[b]) if (x != cell) set.add(x)
        set.toIntArray()
    }

    val PEER_SETS: Array<Set<Int>> = Array(81) { cell -> PEERS[cell].toSet() }

    fun sees(a: Int, b: Int): Boolean {
        if (a == b) return false
        return rowOf(a) == rowOf(b) || colOf(a) == colOf(b) || boxOf(a) == boxOf(b)
    }

    fun cellName(cell: Int): String = "R${rowOf(cell) + 1}C${colOf(cell) + 1}"

    fun cellsLabel(cells: Collection<Int>): String =
        cells.sorted().joinToString(", ") { cellName(it) }

    fun digitsLabel(digits: Collection<Int>): String =
        digits.sorted().joinToString(", ")

    fun boxName(box: Int): String = "Box ${box + 1}"
    fun rowName(row: Int): String = "Row ${row + 1}"
    fun colName(col: Int): String = "Column ${col + 1}"

    /**
     * Computes true Snyder notation corner marks:
     * For each 3x3 box and each digit 1..9, if the digit has exactly 2 legal spots
     * inside that box, mark it in those 2 cells. Keeps the grid clean and uncluttered.
     */
    fun computeSnyderMarks(values: IntArray, candidates: IntArray): IntArray {
        val snyder = IntArray(CELL_COUNT)
        for (b in 0..8) {
            val boxCells = BOX_CELLS[b]
            for (d in 1..9) {
                var first = -1
                var second = -1
                var count = 0
                for (cell in boxCells) {
                    if (values[cell] == 0 && hasDigit(candidates[cell], d)) {
                        count++
                        if (count == 1) first = cell
                        else if (count == 2) second = cell
                        else break
                    }
                }
                if (count == 2) {
                    val bMask = bit(d)
                    snyder[first] = snyder[first] or bMask
                    snyder[second] = snyder[second] or bMask
                }
            }
        }
        return snyder
    }

    /**
     * Computes minimal candidate marks for ONLY the cells and focus digits involved in a LogicalStep,
     * so showing a hint proof never clutters the rest of the board.
     */
    fun computeFocusedStepMarks(candidates: IntArray, step: LogicalStep): IntArray {
        val focused = IntArray(CELL_COUNT)
        val focusMask = digitsToMask(step.focusDigits)
        for (cell in step.patternCells) {
            focused[cell] = candidates[cell] and focusMask
        }
        for (cell in step.secondaryCells) {
            focused[cell] = candidates[cell] and focusMask
        }
        for ((cell, elimDigits) in step.eliminations) {
            focused[cell] = focused[cell] or digitsToMask(elimDigits)
        }
        return focused
    }

    /**
     * Computes every cell whose house (row, column, or 3x3 box) should be highlighted:
     * - All peers of [selectedCell], if any.
     * - When [includeAllMatchingDigitHouses] is true and [highlightedDigit] is in 1..9
     *   (either with no cell selected, or when [selectedCell] holds [highlightedDigit]),
     *   all peers (row, column, and 3x3 box) of EVERY placed instance of [highlightedDigit]
     *   on the board — highlighting every house already solved for that digit.
     */
    fun computeHighlightedPeerCells(
        values: List<Int>,
        selectedCell: Int?,
        highlightedDigit: Int?,
        includeAllMatchingDigitHouses: Boolean = true
    ): Set<Int> {
        val covered = HashSet<Int>(64)

        if (selectedCell != null && selectedCell in 0 until CELL_COUNT) {
            for (peer in PEERS[selectedCell]) {
                covered.add(peer)
            }
        }

        val digit = highlightedDigit
        val shouldHighlightDigitHouses = includeAllMatchingDigitHouses &&
            digit != null &&
            digit in 1..9 &&
            (selectedCell == null || (selectedCell in values.indices && values[selectedCell] == digit))

        if (shouldHighlightDigitHouses) {
            val limit = minOf(CELL_COUNT, values.size)
            for (cell in 0 until limit) {
                if (values[cell] == digit) {
                    for (peer in PEERS[cell]) {
                        covered.add(peer)
                    }
                }
            }
        }

        return covered
    }
}
