package com.sudokubeaver.domain.solver

import com.sudokubeaver.domain.model.GridValidationResult
import com.sudokubeaver.domain.model.SudokuUnits

/**
 * Fast MRV bitmask backtracking solver strictly capped at 2 solutions.
 * Used ONLY to validate generated and user-imported puzzles — never for generating hints.
 */
object UniquenessValidator {

    fun validate(values: IntArray): GridValidationResult {
        require(values.size == 81) { "Expected 81 cells" }
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)
        val board = IntArray(81)

        for (cell in 0 until 81) {
            val d = values[cell]
            if (d == 0) continue
            if (d !in 1..9) return GridValidationResult.NoSolution
            val bit = SudokuUnits.bit(d)
            val r = SudokuUnits.rowOf(cell)
            val c = SudokuUnits.colOf(cell)
            val b = SudokuUnits.boxOf(cell)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return GridValidationResult.NoSolution
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
            board[cell] = d
        }

        var solutionsFound = 0
        var firstSolution: IntArray? = null

        fun backtrack(): Boolean {
            // Find empty cell with Minimum Remaining Values (MRV)
            var bestCell = -1
            var bestMask = 0
            var bestCount = 10

            for (cell in 0 until 81) {
                if (board[cell] != 0) continue
                val r = SudokuUnits.rowOf(cell)
                val c = SudokuUnits.colOf(cell)
                val b = SudokuUnits.boxOf(cell)
                val avail = SudokuUnits.ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
                val count = Integer.bitCount(avail)
                if (count == 0) return false
                if (count < bestCount) {
                    bestCount = count
                    bestCell = cell
                    bestMask = avail
                    if (count == 1) break
                }
            }

            if (bestCell == -1) {
                solutionsFound++
                if (solutionsFound == 1) {
                    firstSolution = board.copyOf()
                    return false // keep searching for a second solution
                }
                return true // found 2nd solution -> stop immediately
            }

            val r = SudokuUnits.rowOf(bestCell)
            val c = SudokuUnits.colOf(bestCell)
            val b = SudokuUnits.boxOf(bestCell)
            var mask = bestMask
            while (mask != 0) {
                val bit = mask and -mask
                mask = mask xor bit
                val digit = Integer.numberOfTrailingZeros(bit) + 1
                board[bestCell] = digit
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit

                if (backtrack()) return true

                board[bestCell] = 0
                rowMask[r] = rowMask[r] xor bit
                colMask[c] = colMask[c] xor bit
                boxMask[b] = boxMask[b] xor bit
            }
            return false
        }

        backtrack()

        return when (solutionsFound) {
            0 -> GridValidationResult.NoSolution
            1 -> GridValidationResult.UniqueSolution(firstSolution!!)
            else -> GridValidationResult.MultipleSolutions
        }
    }

    fun hasUniqueSolution(values: IntArray): Boolean =
        validate(values) is GridValidationResult.UniqueSolution
}
