package com.sudokubeaver.domain

import com.sudokubeaver.domain.generator.PuzzleGenerator
import com.sudokubeaver.domain.generator.PuzzleSeedBank
import com.sudokubeaver.domain.model.DifficultyTier
import com.sudokubeaver.domain.model.GridValidationResult
import com.sudokubeaver.domain.model.SolverGrid
import com.sudokubeaver.domain.model.SolverSettings
import com.sudokubeaver.domain.model.Technique
import com.sudokubeaver.domain.solver.LogicalSolver
import com.sudokubeaver.domain.solver.UniquenessValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Verifies every difficulty tier and every technique drill generates unique-solution boards
 * that are 100% logically solvable without guessing and agree strictly with the unique solution.
 */
class PuzzleGeneratorAndDrillsTest {

    @Test
    fun allTierSeeds_haveUniqueSolutionsAndSolvePurelyLogically() {
        val settings = SolverSettings(allowUniqueRectangle = false)
        for (tier in DifficultyTier.entries) {
            val seeds = PuzzleSeedBank.seedsForTier(tier)
            assertTrue("Tier $tier should have seeds", seeds.isNotEmpty())
            for (seed in seeds) {
                val values = SolverGrid.parsePuzzleString(seed)
                val validation = UniquenessValidator.validate(values)
                assertTrue("Seed for $tier must have unique solution", validation is GridValidationResult.UniqueSolution)
                val expectedSolution = (validation as GridValidationResult.UniqueSolution).solution

                val report = LogicalSolver.solveLogically(values, settings)
                assertTrue("Seed for $tier must solve 100% purely logically", report.solved)
                assertEquals("Tier mismatch for seed", tier, report.difficultyTier)
                assertTrue(
                    "Logical solution must match unique solution",
                    expectedSolution.contentEquals(report.finalValues)
                )
            }
        }
    }

    @Test
    fun generatedPuzzlesForEveryTier_areUniqueAndPureLogicSolvable() {
        val random = Random(12345)
        for (tier in DifficultyTier.entries) {
            val puzzle = PuzzleGenerator.generate(tier, random)
            val validation = UniquenessValidator.validate(puzzle.givens)
            assertTrue("Generated $tier puzzle must have unique solution", validation is GridValidationResult.UniqueSolution)
            val report = LogicalSolver.solveLogically(puzzle.givens)
            assertTrue("Generated $tier puzzle must solve purely logically", report.solved)
            assertEquals("Generated puzzle tier must match", tier, puzzle.difficulty)
            assertTrue(
                "Generated solution must match solver output",
                puzzle.solution.contentEquals(report.finalValues)
            )
        }
    }

    @Test
    fun generatedDrillsForEverySingleTechnique_landOnExactTechniqueWithValidDeduction() {
        val random = Random(2026)
        for (technique in Technique.ALL_IN_ORDER) {
            val drill = PuzzleGenerator.generateDrill(technique, random)
            assertEquals("Drill technique mismatch", technique, drill.expectedStep.technique)
            assertTrue("allValidSteps must be non-empty for $technique", drill.allValidSteps.isNotEmpty())

            // Every placement or elimination in EVERY valid step must be 100% sound against the unique solution!
            for (step in drill.allValidSteps) {
                assertEquals(technique, step.technique)
                step.placement?.let { (cell, digit) ->
                    assertEquals(
                        "Placement for $technique at cell $cell must match unique solution",
                        drill.solution[cell],
                        digit
                    )
                }
                for ((cell, eliminatedDigits) in step.eliminations) {
                    val trueDigit = drill.solution[cell]
                    for (d in eliminatedDigits) {
                        assertNotEquals(
                            "Technique $technique must NEVER eliminate true solution digit $trueDigit at cell $cell",
                            trueDigit,
                            d
                        )
                    }
                }
            }
        }
    }
}
