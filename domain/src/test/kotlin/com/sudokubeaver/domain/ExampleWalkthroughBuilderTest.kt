package com.sudokubeaver.domain

import com.sudokubeaver.domain.generator.PuzzleGenerator
import com.sudokubeaver.domain.model.ExampleWalkthroughBuilder
import com.sudokubeaver.domain.model.Technique
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleWalkthroughBuilderTest {

    @Test
    fun allStandardExamples_generateRichMultiStageWalkthroughs() {
        for (technique in Technique.ALL_IN_ORDER) {
            val example = PuzzleGenerator.generateStandardExample(technique)
            val stages = ExampleWalkthroughBuilder.build(
                values = example.initialValues,
                candidates = example.initialCandidates,
                step = example.expectedStep
            )

            assertTrue(
                "Expected at least 4 slow stages for $technique, got ${stages.size}",
                stages.size >= 4
            )
            for ((idx, stage) in stages.withIndex()) {
                assertTrue("Stage $idx title must not be blank for $technique", stage.title.isNotBlank())
                assertTrue("Stage $idx body must not be blank for $technique", stage.body.isNotBlank())
                if (idx < stages.lastIndex) {
                    assertFalse("Only final stage should show result summary for $technique", stage.showResultSummary)
                }
            }

            val finalStage = stages.last()
            assertTrue("Final stage must show result summary for $technique", finalStage.showResultSummary)
            assertEquals("Final stage placement mismatch for $technique", example.expectedStep.placement, finalStage.forcedPlacement)
            assertEquals("Final stage eliminations mismatch for $technique", example.expectedStep.eliminations, finalStage.eliminations)
        }
    }

    @Test
    fun lockedPairStandardExample_explainsHiddenClaimingElimination() {
        val example = PuzzleGenerator.generateStandardExample(Technique.LOCKED_PAIR_TRIPLE)
        val stages = ExampleWalkthroughBuilder.build(
            values = example.initialValues,
            candidates = example.initialCandidates,
            step = example.expectedStep
        )

        assertTrue("Expected 6 slow stages for Locked Pair #1, got ${stages.size}", stages.size >= 6)
        assertTrue(
            "Expected a dedicated hidden-elimination stage explaining why 7 is ruled out",
            stages.any { it.title.contains("Why 7 Is Ruled Out") && it.body.contains("claimed") }
        )
    }
}
