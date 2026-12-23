package com.sudokubeaver.domain.generator

import com.sudokubeaver.domain.model.SolverGrid
import com.sudokubeaver.domain.model.SudokuUnits
import kotlin.random.Random

/**
 * Applies validity-preserving Sudoku symmetries (digit relabeling, band/stack swaps,
 * intra-band row swaps, intra-stack col swaps, and optional transpose) so a verified
 * puzzle or drill snapshot produces millions of distinct boards with identical logic.
 */
object GridIsomorphism {

    data class Transform(
        val digitMap: IntArray, // size 10, index 0->0, 1..9 -> 1..9
        val rowMap: IntArray,   // oldRow -> newRow
        val colMap: IntArray,   // oldCol -> newCol
        val transpose: Boolean
    ) {
        fun mapCell(oldCell: Int): Int {
            val r = rowMap[SudokuUnits.rowOf(oldCell)]
            val c = colMap[SudokuUnits.colOf(oldCell)]
            return if (transpose) SudokuUnits.cellIndex(c, r) else SudokuUnits.cellIndex(r, c)
        }

        fun mapMask(oldMask: Int): Int {
            var out = 0
            for (d in 1..9) {
                if (SudokuUnits.hasDigit(oldMask, d)) {
                    out = out or SudokuUnits.bit(digitMap[d])
                }
            }
            return out
        }

        fun applyToValues(values: IntArray): IntArray {
            val out = IntArray(81)
            for (cell in 0 until 81) {
                val v = values[cell]
                out[mapCell(cell)] = if (v in 1..9) digitMap[v] else 0
            }
            return out
        }

        fun applyToGrid(grid: SolverGrid): SolverGrid {
            val newValues = IntArray(81)
            val newCandidates = IntArray(81)
            for (cell in 0 until 81) {
                val dest = mapCell(cell)
                val v = grid.values[cell]
                newValues[dest] = if (v in 1..9) digitMap[v] else 0
                newCandidates[dest] = mapMask(grid.candidates[cell])
            }
            return SolverGrid(newValues, newCandidates)
        }
    }

    fun randomTransform(random: Random = Random.Default): Transform {
        val digits = (1..9).shuffled(random)
        val digitMap = IntArray(10) { if (it == 0) 0 else digits[it - 1] }

        val bands = (0..2).shuffled(random)
        val rowMap = IntArray(9)
        for (b in 0..2) {
            val inner = (0..2).shuffled(random)
            for (i in 0..2) {
                rowMap[b * 3 + i] = bands[b] * 3 + inner[i]
            }
        }

        val stacks = (0..2).shuffled(random)
        val colMap = IntArray(9)
        for (s in 0..2) {
            val inner = (0..2).shuffled(random)
            for (i in 0..2) {
                colMap[s * 3 + i] = stacks[s] * 3 + inner[i]
            }
        }

        return Transform(
            digitMap = digitMap,
            rowMap = rowMap,
            colMap = colMap,
            transpose = random.nextBoolean()
        )
    }

    fun randomizeValues(values: IntArray, random: Random = Random.Default): IntArray =
        randomTransform(random).applyToValues(values)
}
