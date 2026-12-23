package com.sudokubeaver.domain.model

/**
 * A single deterministic human-logic deduction produced by LogicalSolver.
 */
data class LogicalStep(
    val technique: Technique,
    val focusDigits: Set<Int>,
    val patternCells: Set<Int>,
    val secondaryCells: Set<Int> = emptySet(),
    val eliminations: Map<Int, Set<Int>> = emptyMap(),
    val placement: Pair<Int, Int>? = null,
    val nudgeRegionCells: Set<Int> = emptySet(),
    val nudgeText: String,
    val explanation: String
) {
    val isPlacement: Boolean get() = placement != null

    val affectedEliminationCells: Set<Int> get() = eliminations.keys
}

/**
 * Result of validating a 9x9 Sudoku puzzle with UniquenessValidator.
 */
sealed class GridValidationResult {
    data object NoSolution : GridValidationResult()
    data class UniqueSolution(val solution: IntArray) : GridValidationResult() {
        override fun equals(other: Any?): Boolean =
            other is UniqueSolution && solution.contentEquals(other.solution)

        override fun hashCode(): Int = solution.contentHashCode()
    }
    data object MultipleSolutions : GridValidationResult()
}

data class SolverSettings(
    val allowUniqueRectangle: Boolean = true
)

/**
 * Full solve trace returned by LogicalSolver.solveLogically().
 */
data class LogicalSolveReport(
    val solved: Boolean,
    val steps: List<LogicalStep>,
    val hardestTechnique: Technique?,
    val difficultyTier: DifficultyTier?,
    val finalValues: IntArray
) {
    val techniquesUsed: Set<Technique> get() = steps.mapTo(LinkedHashSet()) { it.technique }
}
