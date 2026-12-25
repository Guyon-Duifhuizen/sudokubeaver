package com.sudokubeaver.domain.generator

import com.sudokubeaver.domain.model.DifficultyTier
import com.sudokubeaver.domain.model.GridValidationResult
import com.sudokubeaver.domain.model.LogicalStep
import com.sudokubeaver.domain.model.SolverGrid
import com.sudokubeaver.domain.model.SolverSettings
import com.sudokubeaver.domain.model.SudokuUnits
import com.sudokubeaver.domain.model.Technique
import com.sudokubeaver.domain.solver.LogicalSolver
import com.sudokubeaver.domain.solver.UniquenessValidator
import kotlin.random.Random

data class GeneratedPuzzle(
    val givens: IntArray,
    val solution: IntArray,
    val difficulty: DifficultyTier,
    val hardestTechnique: Technique,
    val techniquesRequired: Set<Technique>
)

data class PracticeDrill(
    val technique: Technique,
    val initialValues: IntArray,
    val initialCandidates: IntArray,
    val solution: IntArray,
    val expectedStep: LogicalStep,
    val allValidSteps: List<LogicalStep> = listOf(expectedStep)
)

/**
 * Generates unique-solution Sudoku puzzles calibrated strictly by hardest required
 * human-logic technique, plus targeted pre-advanced technique drills.
 */
object PuzzleGenerator {

    fun generate(
        tier: DifficultyTier,
        random: Random = Random.Default,
        settings: SolverSettings = SolverSettings()
    ): GeneratedPuzzle {
        // For Easy/Medium we can synthesize fresh boards dynamically very quickly;
        // for Hard/Expert/Master (or fallback) we apply random symmetries to verified pure-logic seeds
        // so generation is instantaneous and 100% calibrated to the exact tier.
        if (tier == DifficultyTier.EASY || tier == DifficultyTier.MEDIUM) {
            val fresh = trySynthesizeForTier(tier, maxAttempts = if (tier == DifficultyTier.EASY) 6 else 18, random = random, settings = settings)
            if (fresh != null) return fresh
        }

        val seeds = PuzzleSeedBank.seedsForTier(tier)
        val chosenSeed = seeds[random.nextInt(seeds.size)]
        val transform = GridIsomorphism.randomTransform(random)
        val givens = transform.applyToValues(SolverGrid.parsePuzzleString(chosenSeed))
        val validation = UniquenessValidator.validate(givens)
        require(validation is GridValidationResult.UniqueSolution) {
            "Seed puzzle for $tier must have a unique solution"
        }
        val report = LogicalSolver.solveLogically(givens, settings)
        require(report.solved && report.hardestTechnique != null) {
            "Seed puzzle for $tier must be 100% logically solvable"
        }
        return GeneratedPuzzle(
            givens = givens,
            solution = validation.solution,
            difficulty = report.difficultyTier ?: tier,
            hardestTechnique = report.hardestTechnique,
            techniquesRequired = report.techniquesUsed
        )
    }

    /**
     * Generates the single deterministic Standard Example for [technique].
     * Always produces the exact same clear 9x9 board and step so learners have
     * one reliable textbook reference they can always return to.
     */
    fun generateStandardExample(technique: Technique): PracticeDrill {
        val deterministicSeed = (technique.ordinal + 1).toLong() * 7919L + 1337L
        return generateDrill(technique = technique, random = Random(deterministicSeed))
    }

    /**
     * Generates a board already advanced to the exact moment the requested [technique]
     * is the required next logical move.
     */
    fun generateDrill(
        technique: Technique,
        random: Random = Random.Default
    ): PracticeDrill {
        val settings = SolverSettings(
            allowUniqueRectangle = technique == Technique.UNIQUE_RECTANGLE_TYPE_1
        )
        val seeds = PuzzleSeedBank.seedsForTechnique(technique)
        val seedPuzzle = seeds[random.nextInt(seeds.size)]
        val transform = GridIsomorphism.randomTransform(random)
        val givens = transform.applyToValues(SolverGrid.parsePuzzleString(seedPuzzle))
        val validation = UniquenessValidator.validate(givens)
        require(validation is GridValidationResult.UniqueSolution) {
            "Drill seed for $technique must have a unique solution"
        }

        // Advance using LogicalSolver right up to the exact step where `technique` fires!
        val grid = SolverGrid.fromValues(givens)
        var guard = 0
        while (!grid.isSolved() && guard < 1200) {
            guard++
            val step = LogicalSolver.findNextStep(grid, settings) ?: break
            if (step.technique == technique) {
                val allMatches = LogicalSolver.findAllStepsOfTechnique(grid, technique).ifEmpty { listOf(step) }
                return PracticeDrill(
                    technique = technique,
                    initialValues = grid.values.copyOf(),
                    initialCandidates = grid.candidates.copyOf(),
                    solution = validation.solution,
                    expectedStep = allMatches.first(),
                    allValidSteps = allMatches
                )
            }
            grid.applyStep(step)
        }

        // Fallback: if isomorphism changed scan order slightly before the target technique,
        // advance the untransformed seed directly to the exact moment and transform that snapshot!
        val baseGivens = SolverGrid.parsePuzzleString(seedPuzzle)
        val baseVal = UniquenessValidator.validate(baseGivens) as GridValidationResult.UniqueSolution
        val baseGrid = SolverGrid.fromValues(baseGivens)
        guard = 0
        while (!baseGrid.isSolved() && guard < 1200) {
            guard++
            val step = LogicalSolver.findNextStep(baseGrid, settings) ?: break
            if (step.technique == technique) {
                val transformedGrid = transform.applyToGrid(baseGrid)
                val transformedSolution = transform.applyToValues(baseVal.solution)
                val allMatches = LogicalSolver.findAllStepsOfTechnique(transformedGrid, technique)
                    .ifEmpty { listOf(LogicalSolver.findNextStep(transformedGrid, settings)!!) }
                return PracticeDrill(
                    technique = technique,
                    initialValues = transformedGrid.values.copyOf(),
                    initialCandidates = transformedGrid.candidates.copyOf(),
                    solution = transformedSolution,
                    expectedStep = allMatches.first(),
                    allValidSteps = allMatches
                )
            }
            baseGrid.applyStep(step)
        }

        error("Could not reach drill moment for technique $technique")
    }

    /**
     * Generates a random solved 9x9 Sudoku grid and carves clues symmetrically while
     * maintaining uniqueness and pure-logic solvability for the target tier.
     */
    fun generateCompleteBoard(random: Random = Random.Default): IntArray {
        val board = IntArray(81)
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)

        fun fill(cell: Int): Boolean {
            if (cell == 81) return true
            val r = SudokuUnits.rowOf(cell)
            val c = SudokuUnits.colOf(cell)
            val b = SudokuUnits.boxOf(cell)
            val avail = SudokuUnits.ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
            if (avail == 0) return false
            val digits = SudokuUnits.maskToDigits(avail).shuffled(random)
            for (d in digits) {
                val bit = SudokuUnits.bit(d)
                board[cell] = d
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                if (fill(cell + 1)) return true
                board[cell] = 0
                rowMask[r] = rowMask[r] xor bit
                colMask[c] = colMask[c] xor bit
                boxMask[b] = boxMask[b] xor bit
            }
            return false
        }

        fill(0)
        return board
    }

    private fun trySynthesizeForTier(
        targetTier: DifficultyTier,
        maxAttempts: Int,
        random: Random,
        settings: SolverSettings
    ): GeneratedPuzzle? {
        val targetMinClues = when (targetTier) {
            DifficultyTier.EASY -> 34
            DifficultyTier.MEDIUM -> 28
            else -> 24
        }
        repeat(maxAttempts) {
            val solution = generateCompleteBoard(random)
            val puzzle = solution.copyOf()
            // Remove clues in symmetric pairs
            val pairs = (0..40).shuffled(random)
            var clues = 81
            for (idx in pairs) {
                if (clues <= targetMinClues) break
                val sym = 80 - idx
                val savedA = puzzle[idx]
                val savedB = puzzle[sym]
                puzzle[idx] = 0
                puzzle[sym] = 0
                if (UniquenessValidator.hasUniqueSolution(puzzle)) {
                    clues -= if (idx == sym) 1 else 2
                } else {
                    puzzle[idx] = savedA
                    puzzle[sym] = savedB
                }
            }
            val report = LogicalSolver.solveLogically(puzzle, settings)
            if (report.solved && report.difficultyTier == targetTier && report.hardestTechnique != null) {
                return GeneratedPuzzle(
                    givens = puzzle,
                    solution = solution,
                    difficulty = targetTier,
                    hardestTechnique = report.hardestTechnique,
                    techniquesRequired = report.techniquesUsed
                )
            }
        }
        return null
    }
}
