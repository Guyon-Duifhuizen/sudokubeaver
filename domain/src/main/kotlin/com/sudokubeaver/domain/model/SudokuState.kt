package com.sudokubeaver.domain.model

import kotlinx.serialization.Serializable

/**
 * Internal mutable state used by LogicalSolver while stepping through deductions.
 */
class SolverGrid(
    val values: IntArray,
    val candidates: IntArray
) {
    fun copy(): SolverGrid = SolverGrid(values.copyOf(), candidates.copyOf())

    fun isSolved(): Boolean = values.all { it in 1..9 }

    fun placeDigit(cell: Int, digit: Int) {
        values[cell] = digit
        candidates[cell] = 0
        val bit = SudokuUnits.bit(digit)
        for (peer in SudokuUnits.PEERS[cell]) {
            candidates[peer] = candidates[peer] and bit.inv()
        }
    }

    fun eliminate(cell: Int, digit: Int): Boolean {
        val bit = SudokuUnits.bit(digit)
        if ((candidates[cell] and bit) == 0) return false
        candidates[cell] = candidates[cell] and bit.inv()
        return true
    }

    fun applyStep(step: LogicalStep) {
        step.placement?.let { (cell, digit) ->
            placeDigit(cell, digit)
        }
        for ((cell, digits) in step.eliminations) {
            for (d in digits) {
                eliminate(cell, d)
            }
        }
    }

    fun toPuzzleString(): String = buildString(81) {
        for (v in values) append(if (v in 1..9) ('0' + v) else '.')
    }

    companion object {
        fun fromValues(values: IntArray): SolverGrid {
            require(values.size == 81) { "Board must have 81 cells" }
            val v = values.copyOf()
            val cand = IntArray(81)
            for (cell in 0 until 81) {
                if (v[cell] in 1..9) {
                    cand[cell] = 0
                } else {
                    var used = 0
                    for (peer in SudokuUnits.PEERS[cell]) {
                        val pv = v[peer]
                        if (pv in 1..9) used = used or SudokuUnits.bit(pv)
                    }
                    cand[cell] = SudokuUnits.ALL_DIGITS_MASK and used.inv()
                }
            }
            return SolverGrid(v, cand)
        }

        fun fromString(puzzle: String): SolverGrid = fromValues(parsePuzzleString(puzzle))

        fun parsePuzzleString(puzzle: String): IntArray {
            val cleaned = puzzle.filter { it in '0'..'9' || it == '.' || it == '-' || it == '_' || it == '*' }
            require(cleaned.length == 81) {
                "Expected 81 Sudoku characters (digits 1-9 and 0, ., -, _, or * for blanks), got ${cleaned.length}"
            }
            return IntArray(81) { i ->
                val ch = cleaned[i]
                if (ch in '1'..'9') ch - '0' else 0
            }
        }
    }
}

/**
 * Serializable board snapshot for persisted games and undo/redo history.
 */
@Serializable
data class BoardSnapshot(
    val values: List<Int>,
    val cornerMarks: List<Int>,
    val centerMarks: List<Int>,
    val suppressedCandidates: List<Int> = List(81) { 0 }
)

@Serializable
data class SavedGame(
    val id: String,
    val title: String,
    val difficulty: DifficultyTier,
    val givens: List<Int>,
    val solution: List<Int>,
    val current: BoardSnapshot,
    val undoStack: List<BoardSnapshot> = emptyList(),
    val redoStack: List<BoardSnapshot> = emptyList(),
    val elapsedSeconds: Long = 0L,
    val hintsUsed: Int = 0,
    val isImported: Boolean = false,
    val isCompleted: Boolean = false,
    val lastPlayedEpochMs: Long = System.currentTimeMillis()
) {
    val filledCount: Int get() = current.values.count { it in 1..9 }
    val givenCount: Int get() = givens.count { it in 1..9 }
    val progressFraction: Float
        get() {
            val remainingTotal = (81 - givenCount).coerceAtLeast(1)
            val userFilled = (filledCount - givenCount).coerceAtLeast(0)
            return (userFilled.toFloat() / remainingTotal.toFloat()).coerceIn(0f, 1f)
        }

    fun toSolverGrid(): SolverGrid {
        val grid = SolverGrid.fromValues(current.values.toIntArray())
        // Also respect user-applied logical eliminations stored in suppressedCandidates
        // (and if center marks were manually narrowed on a cell, keep legal candidates minus suppressed)
        for (i in 0 until 81) {
            if (grid.values[i] == 0) {
                grid.candidates[i] = grid.candidates[i] and current.suppressedCandidates.getOrElse(i) { 0 }.inv()
            }
        }
        return grid
    }
}

@Serializable
data class TechniqueStats(
    val technique: Technique,
    val attempts: Int = 0,
    val successes: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastPracticedEpochMs: Long = 0L
) {
    val accuracy: Float get() = if (attempts == 0) 0f else successes.toFloat() / attempts.toFloat()
    val masteryScore: Float
        get() {
            if (attempts == 0) return 0f
            val volumeWeight = (attempts.coerceAtMost(8) / 8f)
            val streakBonus = (currentStreak.coerceAtMost(5) / 5f) * 0.2f
            return (accuracy * 0.8f * volumeWeight + streakBonus).coerceIn(0f, 1f)
        }
}

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable
enum class NotationMode(val shortLabel: String, val description: String) {
    OFF("Clean", "No automatic marks — pure scanning."),
    SNYDER("Snyder", "Only mark a digit when it has 2 spots in a box."),
    FULL("All Notes", "Show every legal candidate in empty cells.")
}

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val autoRemoveMarks: Boolean = true,
    val highlightConflicts: Boolean = false,
    val allowUniqueRectangle: Boolean = true,
    val drillNotationMode: NotationMode = NotationMode.SNYDER
)
