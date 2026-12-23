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
}
