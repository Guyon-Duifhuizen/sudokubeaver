package com.sudokubeaver.domain.model

import com.sudokubeaver.domain.model.SudokuUnits.BOX_CELLS
import com.sudokubeaver.domain.model.SudokuUnits.CELL_COUNT
import com.sudokubeaver.domain.model.SudokuUnits.COL_CELLS
import com.sudokubeaver.domain.model.SudokuUnits.PEERS
import com.sudokubeaver.domain.model.SudokuUnits.ROW_CELLS
import com.sudokubeaver.domain.model.SudokuUnits.bit
import com.sudokubeaver.domain.model.SudokuUnits.boxName
import com.sudokubeaver.domain.model.SudokuUnits.boxOf
import com.sudokubeaver.domain.model.SudokuUnits.cellName
import com.sudokubeaver.domain.model.SudokuUnits.cellsLabel
import com.sudokubeaver.domain.model.SudokuUnits.colName
import com.sudokubeaver.domain.model.SudokuUnits.colOf
import com.sudokubeaver.domain.model.SudokuUnits.computeFocusedStepMarks
import com.sudokubeaver.domain.model.SudokuUnits.digitsLabel
import com.sudokubeaver.domain.model.SudokuUnits.digitsToMask
import com.sudokubeaver.domain.model.SudokuUnits.hasDigit
import com.sudokubeaver.domain.model.SudokuUnits.rowName
import com.sudokubeaver.domain.model.SudokuUnits.rowOf
import com.sudokubeaver.domain.model.SudokuUnits.sees

/**
 * A single visual teaching stage inside the ExampleScreen walkthrough.
 * Uses only the standard SudokuBoardView highlights and bottom card copy.
 */
data class ExampleWalkthroughStage(
    val title: String,
    val body: String,
    val nextButtonLabel: String,
    val nudgeCells: Set<Int> = emptySet(),
    val patternCells: Set<Int> = emptySet(),
    val secondaryCells: Set<Int> = emptySet(),
    val eliminations: Map<Int, Set<Int>> = emptyMap(),
    val forcedPlacement: Pair<Int, Int>? = null,
    val hintOverlayMarks: List<Int> = emptyList(),
    val highlightedDigit: Int? = null,
    val showResultSummary: Boolean = false
)

/**
 * Breaks any LogicalStep into slow, beginner-friendly visual stages directly from
 * the live board values and candidate bitmasks.
 */
object ExampleWalkthroughBuilder {

    fun build(
        values: IntArray,
        candidates: IntArray,
        step: LogicalStep
    ): List<ExampleWalkthroughStage> = when (step.technique) {
        Technique.FULL_HOUSE -> buildFullHouse(values, step)
        Technique.NAKED_SINGLE -> buildNakedEliminationWalkthrough(values, candidates, step)
        Technique.HIDDEN_SINGLE_BOX,
        Technique.HIDDEN_SINGLE_LINE -> buildHiddenSingle(values, candidates, step)
        Technique.POINTING_PAIR_TRIPLE -> buildPointing(values, candidates, step)
        Technique.CLAIMING_BOX_LINE -> buildClaiming(values, candidates, step)
        Technique.LOCKED_PAIR_TRIPLE,
        Technique.NAKED_PAIR,
        Technique.NAKED_TRIPLE -> buildNakedEliminationWalkthrough(values, candidates, step)
        Technique.HIDDEN_PAIR,
        Technique.HIDDEN_TRIPLE -> buildHiddenSubset(values, candidates, step)
        Technique.X_WING,
        Technique.SWORDFISH -> buildFish(candidates, step)
        Technique.SKYSCRAPER,
        Technique.TWO_STRING_KITE,
        Technique.SIMPLE_COLORING -> buildChain(candidates, step)
        Technique.Y_WING,
        Technique.XYZ_WING,
        Technique.W_WING -> buildWing(candidates, step)
        Technique.UNIQUE_RECTANGLE_TYPE_1 -> buildUniqueRectangle(candidates, step)
    }

    // ------------------------------------------------------------------------
    // 1. Full House
    // ------------------------------------------------------------------------
    private fun buildFullHouse(values: IntArray, step: LogicalStep): List<ExampleWalkthroughStage> {
        val (targetCell, digit) = step.placement!!
        val filledCells = step.nudgeRegionCells.filter { values[it] != 0 }.toSet()
        val filledDigits = filledCells.map { values[it] }.sorted()
        return listOf(
            ExampleWalkthroughStage(
                title = "Look Here",
                body = step.nudgeText,
                nextButtonLabel = "Count Digits",
                nudgeCells = step.nudgeRegionCells
            ),
            ExampleWalkthroughStage(
                title = "8 Digits Already Placed",
                body = "This group already contains ${digitsLabel(filledDigits)} — only one empty square (${cellName(targetCell)}) is left.",
                nextButtonLabel = "Find Missing Digit",
                nudgeCells = setOf(targetCell),
                secondaryCells = filledCells
            ),
            ExampleWalkthroughStage(
                title = "Only $digit Is Missing",
                body = "Counting 1 to 9, the only missing digit is $digit, so it must go in ${cellName(targetCell)}.",
                nextButtonLabel = "Show Move",
                patternCells = setOf(targetCell),
                hintOverlayMarks = singleOverlay(targetCell, digit),
                highlightedDigit = digit
            ),
            ExampleWalkthroughStage(
                title = "The Move",
                body = step.explanation,
                nextButtonLabel = "Done",
                patternCells = setOf(targetCell),
                forcedPlacement = step.placement,
                highlightedDigit = digit,
                showResultSummary = true
            )
        )
    }

    // ------------------------------------------------------------------------
    // 2. Hidden Single (Box / Line)
    // ------------------------------------------------------------------------
    private fun buildHiddenSingle(
        values: IntArray,
        candidates: IntArray,
        step: LogicalStep
    ): List<ExampleWalkthroughStage> {
        val (targetCell, digit) = step.placement!!
        val otherEmpty = step.nudgeRegionCells.filter { it != targetCell && values[it] == 0 }
        val blockers = findPlacedBlockersForDigit(values, otherEmpty, digit)
        val unblockedByPlaced = otherEmpty.filter { cell -> blockers.none { sees(cell, it) } }

        val stages = mutableListOf<ExampleWalkthroughStage>()
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = "Focus on digit $digit inside this highlighted group. Let's check which empty cells can hold $digit.",
            nextButtonLabel = "Check Blockers",
            nudgeCells = step.nudgeRegionCells,
            highlightedDigit = digit
        )

        if (blockers.isNotEmpty()) {
            val blockerNames = cellsLabel(blockers)
            val extraNote = if (unblockedByPlaced.isNotEmpty()) {
                " (${cellsLabel(unblockedByPlaced)} had $digit ruled out earlier.)"
            } else {
                ""
            }
            stages += ExampleWalkthroughStage(
                title = "Blocked by Existing ${digit}s",
                body = "The highlighted ${digit}s at $blockerNames rule $digit out of the other empty cells in this group.$extraNote",
                nextButtonLabel = "See Last Spot",
                nudgeCells = step.nudgeRegionCells,
                secondaryCells = blockers,
                highlightedDigit = digit
            )
        } else if (unblockedByPlaced.isNotEmpty()) {
            stages += ExampleWalkthroughStage(
                title = "Other Spots Ruled Out",
                body = "Every other empty cell in this group (${cellsLabel(unblockedByPlaced)}) already had $digit eliminated by earlier logic.",
                nextButtonLabel = "See Last Spot",
                nudgeCells = step.nudgeRegionCells,
                highlightedDigit = digit
            )
        }

        stages += ExampleWalkthroughStage(
            title = "Only One Spot Left",
            body = "${cellName(targetCell)} is the only cell left in this group that can hold $digit.",
            nextButtonLabel = "Show Move",
            patternCells = setOf(targetCell),
            hintOverlayMarks = singleOverlay(targetCell, digit),
            highlightedDigit = digit
        )

        stages += ExampleWalkthroughStage(
            title = "The Move",
            body = step.explanation,
            nextButtonLabel = "Done",
            patternCells = setOf(targetCell),
            forcedPlacement = step.placement,
            highlightedDigit = digit,
            showResultSummary = true
        )

        return stages
    }

    // ------------------------------------------------------------------------
    // 3. Pointing Pair / Triple
    // ------------------------------------------------------------------------
    private fun buildPointing(
        values: IntArray,
        candidates: IntArray,
        step: LogicalStep
    ): List<ExampleWalkthroughStage> {
        val digit = step.focusDigits.first()
        val box = boxOf(step.patternCells.first())
        val sameRow = step.patternCells.map { rowOf(it) }.distinct().size == 1
        val lineLabel = if (sameRow) rowName(rowOf(step.patternCells.first())) else colName(colOf(step.patternCells.first()))
        val lineCells = if (sameRow) ROW_CELLS[rowOf(step.patternCells.first())].toSet() else COL_CELLS[colOf(step.patternCells.first())].toSet()
        val otherEmptyInBox = BOX_CELLS[box].filter { values[it] == 0 && it !in step.patternCells }
        val blockers = findPlacedBlockersForDigit(values, otherEmptyInBox, digit)
        val patternMarks = marksForCells(step.patternCells, setOf(digit))
        val focusedMarks = computeFocusedStepMarks(candidates, step).toList()

        val stages = mutableListOf<ExampleWalkthroughStage>()
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = "Focus on digit $digit inside ${boxName(box)}. Let's see where $digit can still fit.",
            nextButtonLabel = "Check Blockers",
            nudgeCells = BOX_CELLS[box].toSet(),
            highlightedDigit = digit
        )

        if (blockers.isNotEmpty()) {
            stages += ExampleWalkthroughStage(
                title = "Where $digit Can Fit",
                body = "Existing ${digit}s at ${cellsLabel(blockers)} block the other spots in ${boxName(box)}, squeezing $digit into ${cellsLabel(step.patternCells)}.",
                nextButtonLabel = "Follow the Line",
                patternCells = step.patternCells,
                secondaryCells = blockers,
                hintOverlayMarks = patternMarks,
                highlightedDigit = digit
            )
        } else {
            stages += ExampleWalkthroughStage(
                title = "Where $digit Can Fit",
                body = "Inside ${boxName(box)}, $digit can only go in ${cellsLabel(step.patternCells)}.",
                nextButtonLabel = "Follow the Line",
                patternCells = step.patternCells,
                hintOverlayMarks = patternMarks,
                highlightedDigit = digit
            )
        }

        stages += ExampleWalkthroughStage(
            title = "Pointing Along $lineLabel",
            body = "All of ${boxName(box)}'s spots for $digit lie in $lineLabel. So $lineLabel must get its $digit from ${boxName(box)} — nowhere else in $lineLabel.",
            nextButtonLabel = "Show Move",
            nudgeCells = lineCells - step.patternCells,
            patternCells = step.patternCells,
            hintOverlayMarks = focusedMarks,
            highlightedDigit = digit
        )

        stages += ExampleWalkthroughStage(
            title = "The Move",
            body = step.explanation,
            nextButtonLabel = "Done",
            patternCells = step.patternCells,
            eliminations = step.eliminations,
            hintOverlayMarks = focusedMarks,
            highlightedDigit = digit,
            showResultSummary = true
        )

        return stages
    }

    // ------------------------------------------------------------------------
    // 4. Claiming (Box-Line Reduction)
    // ------------------------------------------------------------------------
    private fun buildClaiming(
        values: IntArray,
        candidates: IntArray,
        step: LogicalStep
    ): List<ExampleWalkthroughStage> {
        val digit = step.focusDigits.first()
        val box = boxOf(step.patternCells.first())
        val sameRow = step.nudgeRegionCells.map { rowOf(it) }.distinct().size == 1
        val lineLabel = if (sameRow) rowName(rowOf(step.patternCells.first())) else colName(colOf(step.patternCells.first()))
        val otherEmptyInLine = step.nudgeRegionCells.filter { values[it] == 0 && it !in step.patternCells }
        val blockers = findPlacedBlockersForDigit(values, otherEmptyInLine, digit)
        val patternMarks = marksForCells(step.patternCells, setOf(digit))
        val focusedMarks = computeFocusedStepMarks(candidates, step).toList()

        val stages = mutableListOf<ExampleWalkthroughStage>()
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = "Focus on digit $digit along $lineLabel. Let's check which cells in $lineLabel can still hold $digit.",
            nextButtonLabel = "Check Blockers",
            nudgeCells = step.nudgeRegionCells,
            highlightedDigit = digit
        )

        if (blockers.isNotEmpty()) {
            stages += ExampleWalkthroughStage(
                title = "Where $digit Fits in $lineLabel",
                body = "Existing ${digit}s at ${cellsLabel(blockers)} block every spot outside ${boxName(box)}, so $lineLabel's $digit must land in ${cellsLabel(step.patternCells)}.",
                nextButtonLabel = "Check ${boxName(box)}",
                patternCells = step.patternCells,
                secondaryCells = blockers,
                hintOverlayMarks = patternMarks,
                highlightedDigit = digit
            )
        } else {
            stages += ExampleWalkthroughStage(
                title = "Where $digit Fits in $lineLabel",
                body = "Along $lineLabel, $digit can only go in ${cellsLabel(step.patternCells)} — all inside ${boxName(box)}.",
                nextButtonLabel = "Check ${boxName(box)}",
                patternCells = step.patternCells,
                hintOverlayMarks = patternMarks,
                highlightedDigit = digit
            )
        }

        stages += ExampleWalkthroughStage(
            title = "$lineLabel Claims $digit for ${boxName(box)}",
            body = "Because $lineLabel's $digit is locked inside ${boxName(box)}, ${boxName(box)} gets its $digit from $lineLabel — no other cell in ${boxName(box)} can be $digit.",
            nextButtonLabel = "Show Move",
            nudgeCells = BOX_CELLS[box].toSet() - step.patternCells,
            patternCells = step.patternCells,
            hintOverlayMarks = focusedMarks,
            highlightedDigit = digit
        )

        stages += ExampleWalkthroughStage(
            title = "The Move",
            body = step.explanation,
            nextButtonLabel = "Done",
            patternCells = step.patternCells,
            eliminations = step.eliminations,
            hintOverlayMarks = focusedMarks,
            highlightedDigit = digit,
            showResultSummary = true
        )

        return stages
    }

    // ------------------------------------------------------------------------
    // 5. Naked Single, Locked Pair/Triple, Naked Pair, Naked Triple
    //    Slow digit-by-digit elimination breakdown (Box -> Lines -> Hidden Prior -> Pair/Single -> Move)
    // ------------------------------------------------------------------------
    private fun buildNakedEliminationWalkthrough(
        values: IntArray,
        candidates: IntArray,
        step: LogicalStep
    ): List<ExampleWalkthroughStage> {
        val targetCells = step.patternCells
        val allowedDigits = if (step.placement != null) {
            setOf(step.placement.second)
        } else {
            step.focusDigits
        }
        val otherDigits = (1..9).filter { it !in allowedDigits }

        // Classify each ruled-out digit: Box blocker, Line (Row/Col) blocker, or Hidden prior elimination
        val boxBlockedDigits = mutableListOf<Int>()
        val boxBlockerCells = LinkedHashSet<Int>()

        val lineBlockedDigits = mutableListOf<Int>()
        val lineBlockerCells = LinkedHashSet<Int>()

        val hiddenDigits = mutableListOf<Int>()

        for (d in otherDigits) {
            val allBlockedByBox = targetCells.all { cell ->
                BOX_CELLS[boxOf(cell)].any { values[it] == d }
            }
            if (allBlockedByBox) {
                boxBlockedDigits += d
                for (cell in targetCells) {
                    BOX_CELLS[boxOf(cell)].firstOrNull { values[it] == d }?.let { boxBlockerCells += it }
                }
                continue
            }

            val allBlockedByPeer = targetCells.all { cell ->
                PEERS[cell].any { values[it] == d }
            }
            if (allBlockedByPeer) {
                lineBlockedDigits += d
                for (cell in targetCells) {
                    val peer = ROW_CELLS[rowOf(cell)].firstOrNull { values[it] == d }
                        ?: COL_CELLS[colOf(cell)].firstOrNull { values[it] == d }
                        ?: BOX_CELLS[boxOf(cell)].firstOrNull { values[it] == d }
                    if (peer != null) lineBlockerCells += peer
                }
                continue
            }

            hiddenDigits += d
        }

        val stages = mutableListOf<ExampleWalkthroughStage>()
        val targetLabel = cellsLabel(targetCells)

        // Stage 1: Look Here (focus on the exact target cells)
        val firstNextLabel = when {
            boxBlockedDigits.isNotEmpty() -> "Check Box"
            lineBlockedDigits.isNotEmpty() -> "Check Lines"
            hiddenDigits.isNotEmpty() -> "Check Digit ${hiddenDigits.first()}"
            else -> "See Candidates"
        }
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = if (step.technique == Technique.NAKED_SINGLE) {
                "Focus on $targetLabel. Let's check digits 1–9 to see which ones are already ruled out."
            } else {
                "Start by asking which digits can go in $targetLabel. Let's rule out impossible digits one step at a time."
            },
            nextButtonLabel = firstNextLabel,
            nudgeCells = targetCells
        )

        var remaining = (1..9).toMutableList()

        // Stage 2: Box blockers (if any)
        if (boxBlockedDigits.isNotEmpty()) {
            remaining.removeAll(boxBlockedDigits)
            val boxes = targetCells.map { boxOf(it) }.distinct().sorted()
            val boxDesc = boxes.joinToString(" & ") { boxName(it) }
            val nextLabel = when {
                lineBlockedDigits.isNotEmpty() -> "Check Lines"
                hiddenDigits.isNotEmpty() -> "Why ${digitsLabel(hiddenDigits)} Is Out"
                else -> "See What's Left"
            }
            stages += ExampleWalkthroughStage(
                title = "Ruled Out by $boxDesc",
                body = "$boxDesc already has ${digitsLabel(boxBlockedDigits)}, leaving only ${digitsLabel(remaining)} for $targetLabel.",
                nextButtonLabel = nextLabel,
                nudgeCells = targetCells,
                secondaryCells = boxBlockerCells.toSet()
            )
        }

        // Stage 3: Row / Column blockers (if any)
        if (lineBlockedDigits.isNotEmpty()) {
            remaining.removeAll(lineBlockedDigits)
            val nextLabel = when {
                hiddenDigits.isNotEmpty() -> "Why ${digitsLabel(hiddenDigits)} Is Out"
                else -> "See What's Left"
            }
            stages += ExampleWalkthroughStage(
                title = "Ruled Out by Rows & Columns",
                body = "Placed digits at ${cellsLabel(lineBlockerCells)} rule out ${digitsLabel(lineBlockedDigits)} from $targetLabel — leaving ${digitsLabel(remaining)}.",
                nextButtonLabel = nextLabel,
                nudgeCells = targetCells,
                secondaryCells = lineBlockerCells.toSet()
            )
        }

        // Stage 4+: Hidden / prior eliminations (one crystal-clear stage per hidden digit, e.g. Claiming 7 in Col 6!)
        for ((idx, d) in hiddenDigits.withIndex()) {
            remaining.remove(d)
            val unblockedTargets = targetCells.filter { cell -> PEERS[cell].none { values[it] == d } }.toSet()
            val nextLabel = if (idx < hiddenDigits.lastIndex) {
                "Why ${hiddenDigits[idx + 1]} Is Out"
            } else {
                "See What's Left"
            }
            stages += buildHiddenBlockerStage(
                values = values,
                candidates = candidates,
                digit = d,
                targetCells = targetCells,
                unblockedTargets = unblockedTargets,
                remainingAfter = remaining.toList(),
                nextButtonLabel = nextLabel
            )
        }

        // Penultimate stage: Pattern confirmed (the Pair / Triple / Single)
        val focusedMarks = computeFocusedStepMarks(candidates, step).toList()
        if (step.technique == Technique.NAKED_SINGLE) {
            val digit = step.placement!!.second
            stages += ExampleWalkthroughStage(
                title = "Only $digit Is Left",
                body = "Every other digit is ruled out of $targetLabel, so only $digit can go there.",
                nextButtonLabel = "Show Move",
                patternCells = targetCells,
                hintOverlayMarks = singleOverlay(step.placement.first, digit),
                highlightedDigit = digit
            )
            stages += ExampleWalkthroughStage(
                title = "The Move",
                body = step.explanation,
                nextButtonLabel = "Done",
                patternCells = targetCells,
                forcedPlacement = step.placement,
                highlightedDigit = digit,
                showResultSummary = true
            )
        } else {
            val subsetWord = if (targetCells.size == 2) "Pair" else "Triple"
            val pairTitle = if (step.technique == Technique.LOCKED_PAIR_TRIPLE) {
                "Locked $subsetWord {${digitsLabel(allowedDigits)}}"
            } else {
                "Naked $subsetWord {${digitsLabel(allowedDigits)}}"
            }
            val pairMarks = marksForCells(targetCells, allowedDigits)
            stages += ExampleWalkthroughStage(
                title = pairTitle,
                body = "Now $targetLabel can only be ${digitsLabel(allowedDigits)}. Because ${targetCells.size} cells share just ${allowedDigits.size} digits, those digits are locked into $targetLabel.",
                nextButtonLabel = "Show Move",
                patternCells = targetCells,
                hintOverlayMarks = pairMarks,
                highlightedDigit = allowedDigits.firstOrNull()
            )
            stages += ExampleWalkthroughStage(
                title = "The Move",
                body = step.explanation,
                nextButtonLabel = "Done",
                patternCells = targetCells,
                eliminations = step.eliminations,
                hintOverlayMarks = focusedMarks,
                highlightedDigit = allowedDigits.firstOrNull(),
                showResultSummary = true
            )
        }

        return stages
    }

    /**
     * Explains why a digit [digit] with NO placed peer in [unblockedTargets] is still absent
     * from their candidates (e.g., Claiming in an intersecting line, Pointing from an intersecting box,
     * or an earlier logical elimination).
     */
    private fun buildHiddenBlockerStage(
        values: IntArray,
        candidates: IntArray,
        digit: Int,
        targetCells: Set<Int>,
        unblockedTargets: Set<Int>,
        remainingAfter: List<Int>,
        nextButtonLabel: String
    ): ExampleWalkthroughStage {
        val elims = unblockedTargets.associateWith { setOf(digit) }
        val boxes = unblockedTargets.map { boxOf(it) }.distinct()

        // 1. Check Claiming: a row or column intersecting one of the target boxes has all its spots for `digit` inside that box
        for (b in boxes) {
            val boxSet = BOX_CELLS[b].toSet()
            val br = (b / 3) * 3
            val bc = (b % 3) * 3

            val linesToCheck = buildList<Pair<String, IntArray>> {
                for (r in br until br + 3) add(rowName(r) to ROW_CELLS[r])
                for (c in bc until bc + 3) add(colName(c) to COL_CELLS[c])
            }

            for ((lineLabel, lineCells) in linesToCheck) {
                val spots = lineCells.filter { values[it] == 0 && hasDigit(candidates[it], digit) }
                if (spots.isNotEmpty() && spots.all { it in boxSet } && spots.none { it in unblockedTargets }) {
                    val otherEmptyInLine = lineCells.filter { values[it] == 0 && it !in boxSet }
                    val lineBlockers = findPlacedBlockersForDigit(values, otherEmptyInLine, digit)
                    val snyderNote = if (spots.size >= 3) {
                        " (Snyder hides $digit here since it has ${spots.size} spots.)"
                    } else {
                        ""
                    }
                    return ExampleWalkthroughStage(
                        title = "Why $digit Is Ruled Out",
                        body = "In $lineLabel, $digit can only fit inside ${boxName(b)} (${cellsLabel(spots)}), so $digit is claimed by $lineLabel and ruled out of ${cellsLabel(targetCells)} — leaving ${digitsLabel(remainingAfter)}.$snyderNote",
                        nextButtonLabel = nextButtonLabel,
                        patternCells = spots.toSet(),
                        secondaryCells = lineBlockers,
                        eliminations = elims,
                        hintOverlayMarks = marksForCells(spots, setOf(digit)),
                        highlightedDigit = digit
                    )
                }
            }
        }

        // 2. Check Pointing: an intersecting box has all its spots for `digit` aligned with one of our target cells' row/col
        val targetRows = unblockedTargets.map { rowOf(it) }.distinct()
        for (r in targetRows) {
            val rowSet = ROW_CELLS[r].toSet()
            for (b in 0..8) {
                if (b in boxes) continue
                if (BOX_CELLS[b].none { it in rowSet }) continue
                val spots = BOX_CELLS[b].filter { values[it] == 0 && hasDigit(candidates[it], digit) }
                if (spots.isNotEmpty() && spots.all { it in rowSet }) {
                    val otherEmpty = BOX_CELLS[b].filter { values[it] == 0 && it !in spots }
                    val boxBlockers = findPlacedBlockersForDigit(values, otherEmpty, digit)
                    return ExampleWalkthroughStage(
                        title = "Why $digit Is Ruled Out",
                        body = "In ${boxName(b)}, $digit can only sit along ${rowName(r)} (${cellsLabel(spots)}), ruling $digit out of ${cellsLabel(targetCells)} — leaving ${digitsLabel(remainingAfter)}.",
                        nextButtonLabel = nextButtonLabel,
                        patternCells = spots.toSet(),
                        secondaryCells = boxBlockers,
                        eliminations = elims,
                        hintOverlayMarks = marksForCells(spots, setOf(digit)),
                        highlightedDigit = digit
                    )
                }
            }
        }
        val targetCols = unblockedTargets.map { colOf(it) }.distinct()
        for (c in targetCols) {
            val colSet = COL_CELLS[c].toSet()
            for (b in 0..8) {
                if (b in boxes) continue
                if (BOX_CELLS[b].none { it in colSet }) continue
                val spots = BOX_CELLS[b].filter { values[it] == 0 && hasDigit(candidates[it], digit) }
                if (spots.isNotEmpty() && spots.all { it in colSet }) {
                    val otherEmpty = BOX_CELLS[b].filter { values[it] == 0 && it !in spots }
                    val boxBlockers = findPlacedBlockersForDigit(values, otherEmpty, digit)
                    return ExampleWalkthroughStage(
                        title = "Why $digit Is Ruled Out",
                        body = "In ${boxName(b)}, $digit can only sit along ${colName(c)} (${cellsLabel(spots)}), ruling $digit out of ${cellsLabel(targetCells)} — leaving ${digitsLabel(remainingAfter)}.",
                        nextButtonLabel = nextButtonLabel,
                        patternCells = spots.toSet(),
                        secondaryCells = boxBlockers,
                        eliminations = elims,
                        hintOverlayMarks = marksForCells(spots, setOf(digit)),
                        highlightedDigit = digit
                    )
                }
            }
        }

        // 3. Fallback: earlier logical deduction (e.g., an earlier pair/wing)
        return ExampleWalkthroughStage(
            title = "Why $digit Is Ruled Out",
            body = "Digit $digit was already eliminated from ${cellsLabel(unblockedTargets)} by an earlier step — leaving only ${digitsLabel(remainingAfter)}. (Tap Snyder → Full to see all remaining candidates.)",
            nextButtonLabel = nextButtonLabel,
            nudgeCells = targetCells,
            eliminations = elims,
            highlightedDigit = digit
        )
    }

    // ------------------------------------------------------------------------
    // 6. Hidden Pair / Hidden Triple
    // ------------------------------------------------------------------------
    private fun buildHiddenSubset(
        values: IntArray,
        candidates: IntArray,
        step: LogicalStep
    ): List<ExampleWalkthroughStage> {
        val digits = step.focusDigits.sorted()
        val otherEmpty = step.nudgeRegionCells.filter { values[it] == 0 && it !in step.patternCells }
        val blockers = LinkedHashSet<Int>()
        for (d in digits) {
            blockers += findPlacedBlockersForDigit(values, otherEmpty, d)
        }
        val focusMarks = marksForCells(step.patternCells, step.focusDigits)
        val focusedWithElims = computeFocusedStepMarks(candidates, step).toList()
        val extraDigits = step.eliminations.values.flatten().distinct().sorted()
        val subsetWord = if (digits.size == 2) "Pair" else "Triple"

        val stages = mutableListOf<ExampleWalkthroughStage>()
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = step.nudgeText,
            nextButtonLabel = "Check Blockers",
            nudgeCells = step.nudgeRegionCells,
            highlightedDigit = digits.firstOrNull()
        )
        if (blockers.isNotEmpty()) {
            stages += ExampleWalkthroughStage(
                title = "Blocked Elsewhere",
                body = "Placed digits at ${cellsLabel(blockers)} block ${digitsLabel(digits)} from the other empty cells in this group.",
                nextButtonLabel = "See Shared Cells",
                nudgeCells = step.nudgeRegionCells,
                secondaryCells = blockers,
                hintOverlayMarks = focusMarks,
                highlightedDigit = digits.firstOrNull()
            )
        }
        stages += ExampleWalkthroughStage(
            title = "Hidden $subsetWord {${digitsLabel(digits)}}",
            body = "Inside this group, ${digitsLabel(digits)} can ONLY fit into ${cellsLabel(step.patternCells)} — ${digits.size} digits squeezed into the exact same ${step.patternCells.size} cells.",
            nextButtonLabel = "Spot Extra Marks",
            patternCells = step.patternCells,
            hintOverlayMarks = focusMarks,
            highlightedDigit = digits.firstOrNull()
        )
        stages += ExampleWalkthroughStage(
            title = "No Room for ${digitsLabel(extraDigits)}",
            body = "Because ${cellsLabel(step.patternCells)} must hold ${digitsLabel(digits)}, there is no room left for ${digitsLabel(extraDigits)} inside those cells.",
            nextButtonLabel = "Show Move",
            patternCells = step.patternCells,
            hintOverlayMarks = focusedWithElims,
            highlightedDigit = digits.firstOrNull()
        )
        stages += ExampleWalkthroughStage(
            title = "The Move",
            body = step.explanation,
            nextButtonLabel = "Done",
            patternCells = step.patternCells,
            eliminations = step.eliminations,
            hintOverlayMarks = focusedWithElims,
            highlightedDigit = digits.firstOrNull(),
            showResultSummary = true
        )
        return stages
    }

    // ------------------------------------------------------------------------
    // 7. Fish (X-Wing / Swordfish)
    // ------------------------------------------------------------------------
    private fun buildFish(candidates: IntArray, step: LogicalStep): List<ExampleWalkthroughStage> {
        val digit = step.focusDigits.first()
        val patternMarks = marksForCells(step.patternCells, setOf(digit))
        val focusedMarks = computeFocusedStepMarks(candidates, step).toList()
        val rows = step.patternCells.map { rowOf(it) }.distinct().sorted()
        val cols = step.patternCells.map { colOf(it) }.distinct().sorted()
        val rowBased = step.nudgeRegionCells.any { rowOf(it) in rows && colOf(it) !in cols }
        val baseLabel = if (rowBased) rows.joinToString(", ") { rowName(it) } else cols.joinToString(", ") { colName(it) }
        val coverLabel = if (rowBased) cols.joinToString(", ") { colName(it) } else rows.joinToString(", ") { rowName(it) }
        val coverCells = if (rowBased) {
            cols.flatMap { COL_CELLS[it].toList() }.toSet()
        } else {
            rows.flatMap { ROW_CELLS[it].toList() }.toSet()
        }

        return listOf(
            ExampleWalkthroughStage(
                title = "Look Here",
                body = step.nudgeText,
                nextButtonLabel = "Check Base Lines",
                nudgeCells = step.nudgeRegionCells,
                highlightedDigit = digit
            ),
            ExampleWalkthroughStage(
                title = "Spots in $baseLabel",
                body = "In each of $baseLabel, digit $digit only fits into the highlighted green cells (${cellsLabel(step.patternCells)}).",
                nextButtonLabel = "Check Cross-Lines",
                patternCells = step.patternCells,
                hintOverlayMarks = patternMarks,
                highlightedDigit = digit
            ),
            ExampleWalkthroughStage(
                title = "Locked Into $coverLabel",
                body = "All of those spots line up in $coverLabel. So $coverLabel must get their ${digit}s from these exact intersections — nowhere else in $coverLabel.",
                nextButtonLabel = "Show Move",
                nudgeCells = coverCells - step.patternCells,
                patternCells = step.patternCells,
                hintOverlayMarks = focusedMarks,
                highlightedDigit = digit
            ),
            ExampleWalkthroughStage(
                title = "The Move",
                body = step.explanation,
                nextButtonLabel = "Done",
                patternCells = step.patternCells,
                eliminations = step.eliminations,
                hintOverlayMarks = focusedMarks,
                highlightedDigit = digit,
                showResultSummary = true
            )
        )
    }

    // ------------------------------------------------------------------------
    // 8. Single-Digit Chains (Skyscraper, 2-String Kite, Simple Coloring)
    // ------------------------------------------------------------------------
    private fun buildChain(candidates: IntArray, step: LogicalStep): List<ExampleWalkthroughStage> {
        val digit = step.focusDigits.first()
        val focusedMarks = computeFocusedStepMarks(candidates, step).toList()
        val secondaryMarks = marksForCells(step.secondaryCells, setOf(digit))
        val bothMarks = marksForCells(step.patternCells + step.secondaryCells, setOf(digit))

        val stages = mutableListOf<ExampleWalkthroughStage>()
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = step.nudgeText,
            nextButtonLabel = "See Links",
            nudgeCells = step.nudgeRegionCells,
            highlightedDigit = digit
        )
        if (step.secondaryCells.isNotEmpty()) {
            stages += ExampleWalkthroughStage(
                title = "First Half of the Chain",
                body = "Start with the linked $digit spots at ${cellsLabel(step.secondaryCells)}.",
                nextButtonLabel = "See Other Ends",
                secondaryCells = step.secondaryCells,
                hintOverlayMarks = secondaryMarks,
                highlightedDigit = digit
            )
        }
        stages += ExampleWalkthroughStage(
            title = "Trace Both Outcomes",
            body = "Follow the 2-spot links for $digit between ${cellsLabel(step.patternCells)} and ${cellsLabel(step.secondaryCells)}: whichever way you choose, the eliminated cells cannot hold $digit.",
            nextButtonLabel = "Show Move",
            patternCells = step.patternCells,
            secondaryCells = step.secondaryCells,
            hintOverlayMarks = bothMarks,
            highlightedDigit = digit
        )
        stages += ExampleWalkthroughStage(
            title = "The Move",
            body = step.explanation,
            nextButtonLabel = "Done",
            patternCells = step.patternCells,
            secondaryCells = step.secondaryCells,
            eliminations = step.eliminations,
            hintOverlayMarks = focusedMarks,
            highlightedDigit = digit,
            showResultSummary = true
        )
        return stages
    }

    // ------------------------------------------------------------------------
    // 9. Wings (Y-Wing, XYZ-Wing, W-Wing)
    // ------------------------------------------------------------------------
    private fun buildWing(candidates: IntArray, step: LogicalStep): List<ExampleWalkthroughStage> {
        val digit = step.focusDigits.first()
        val allWingMarks = IntArray(CELL_COUNT).apply {
            for (c in step.patternCells) this[c] = candidates[c]
            for (c in step.secondaryCells) this[c] = candidates[c]
        }.toList()
        val secondaryAllMarks = IntArray(CELL_COUNT).apply {
            for (c in step.secondaryCells) this[c] = candidates[c]
        }.toList()
        val focusedMarks = computeFocusedStepMarks(candidates, step).toList().let { base ->
            // Keep full candidates on the wing/hinge cells so learners can trace A/B -> C
            List(CELL_COUNT) { i -> base[i] or allWingMarks[i] }
        }

        val stages = mutableListOf<ExampleWalkthroughStage>()
        stages += ExampleWalkthroughStage(
            title = "Look Here",
            body = step.nudgeText,
            nextButtonLabel = "See the Hinge",
            nudgeCells = step.nudgeRegionCells,
            highlightedDigit = digit
        )
        if (step.secondaryCells.isNotEmpty()) {
            val label = if (step.technique == Technique.W_WING) "Bridge Cells" else "The Hinge Cell"
            stages += ExampleWalkthroughStage(
                title = label,
                body = "Look at ${cellsLabel(step.secondaryCells)} with its candidates — this links the two wings together.",
                nextButtonLabel = "Connect Wings",
                secondaryCells = step.secondaryCells,
                hintOverlayMarks = secondaryAllMarks,
                highlightedDigit = digit
            )
        }
        stages += ExampleWalkthroughStage(
            title = "Either Way, $digit Appears",
            body = "Test each option in ${cellsLabel(step.secondaryCells)}: in every case, at least one highlighted cell must be $digit — so any cell seeing all of them can't be $digit.",
            nextButtonLabel = "Show Move",
            patternCells = step.patternCells,
            secondaryCells = step.secondaryCells,
            hintOverlayMarks = allWingMarks,
            highlightedDigit = digit
        )
        stages += ExampleWalkthroughStage(
            title = "The Move",
            body = step.explanation,
            nextButtonLabel = "Done",
            patternCells = step.patternCells,
            secondaryCells = step.secondaryCells,
            eliminations = step.eliminations,
            hintOverlayMarks = focusedMarks,
            highlightedDigit = digit,
            showResultSummary = true
        )
        return stages
    }

    // ------------------------------------------------------------------------
    // 10. Unique Rectangle (Type 1)
    // ------------------------------------------------------------------------
    private fun buildUniqueRectangle(candidates: IntArray, step: LogicalStep): List<ExampleWalkthroughStage> {
        val pairDigits = step.focusDigits.sorted()
        val floorMarks = marksForCells(step.patternCells, step.focusDigits)
        val allMarks = IntArray(CELL_COUNT).apply {
            for (c in step.patternCells) this[c] = candidates[c]
            for (c in step.secondaryCells) this[c] = candidates[c]
        }.toList()

        return listOf(
            ExampleWalkthroughStage(
                title = "Look Here",
                body = step.nudgeText,
                nextButtonLabel = "Check 3 Corners",
                nudgeCells = step.nudgeRegionCells,
                highlightedDigit = pairDigits.firstOrNull()
            ),
            ExampleWalkthroughStage(
                title = "Three Matching Corners",
                body = "${cellsLabel(step.patternCells)} form three corners of a rectangle across two boxes, and each can ONLY be ${digitsLabel(pairDigits)}.",
                nextButtonLabel = "Check 4th Corner",
                patternCells = step.patternCells,
                hintOverlayMarks = floorMarks,
                highlightedDigit = pairDigits.firstOrNull()
            ),
            ExampleWalkthroughStage(
                title = "Avoid a Deadly Pattern",
                body = "If the 4th corner (${cellsLabel(step.secondaryCells)}) were also ${digitsLabel(pairDigits)}, the four corners could be swapped — breaking puzzle uniqueness.",
                nextButtonLabel = "Show Move",
                patternCells = step.patternCells,
                secondaryCells = step.secondaryCells,
                hintOverlayMarks = allMarks,
                highlightedDigit = pairDigits.firstOrNull()
            ),
            ExampleWalkthroughStage(
                title = "The Move",
                body = step.explanation,
                nextButtonLabel = "Done",
                patternCells = step.patternCells,
                secondaryCells = step.secondaryCells,
                eliminations = step.eliminations,
                hintOverlayMarks = allMarks,
                highlightedDigit = pairDigits.firstOrNull(),
                showResultSummary = true
            )
        )
    }

    // ------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------
    private fun findPlacedBlockersForDigit(
        values: IntArray,
        blockedEmptyCells: Collection<Int>,
        digit: Int
    ): Set<Int> {
        val blockers = LinkedHashSet<Int>()
        for (cell in blockedEmptyCells) {
            for (peer in PEERS[cell]) {
                if (values[peer] == digit) {
                    blockers += peer
                }
            }
        }
        return blockers
    }

    private fun singleOverlay(cell: Int, digit: Int): List<Int> =
        IntArray(CELL_COUNT).apply { this[cell] = bit(digit) }.toList()

    private fun marksForCells(cells: Collection<Int>, digits: Set<Int>): List<Int> {
        val mask = digitsToMask(digits)
        return IntArray(CELL_COUNT).apply {
            for (cell in cells) this[cell] = mask
        }.toList()
    }
}
