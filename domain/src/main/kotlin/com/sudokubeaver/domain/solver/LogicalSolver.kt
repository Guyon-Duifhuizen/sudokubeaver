package com.sudokubeaver.domain.solver

import com.sudokubeaver.domain.model.LogicalSolveReport
import com.sudokubeaver.domain.model.LogicalStep
import com.sudokubeaver.domain.model.SolverGrid
import com.sudokubeaver.domain.model.SolverSettings
import com.sudokubeaver.domain.model.SudokuUnits
import com.sudokubeaver.domain.model.SudokuUnits.ALL_HOUSES
import com.sudokubeaver.domain.model.SudokuUnits.BOX_CELLS
import com.sudokubeaver.domain.model.SudokuUnits.COL_CELLS
import com.sudokubeaver.domain.model.SudokuUnits.PEERS
import com.sudokubeaver.domain.model.SudokuUnits.ROW_CELLS
import com.sudokubeaver.domain.model.SudokuUnits.bit
import com.sudokubeaver.domain.model.SudokuUnits.bitCount
import com.sudokubeaver.domain.model.SudokuUnits.boxName
import com.sudokubeaver.domain.model.SudokuUnits.boxOf
import com.sudokubeaver.domain.model.SudokuUnits.cellIndex
import com.sudokubeaver.domain.model.SudokuUnits.cellName
import com.sudokubeaver.domain.model.SudokuUnits.cellsLabel
import com.sudokubeaver.domain.model.SudokuUnits.colName
import com.sudokubeaver.domain.model.SudokuUnits.colOf
import com.sudokubeaver.domain.model.SudokuUnits.digitsLabel
import com.sudokubeaver.domain.model.SudokuUnits.hasDigit
import com.sudokubeaver.domain.model.SudokuUnits.maskToDigits
import com.sudokubeaver.domain.model.SudokuUnits.rowName
import com.sudokubeaver.domain.model.SudokuUnits.rowOf
import com.sudokubeaver.domain.model.SudokuUnits.sees
import com.sudokubeaver.domain.model.SudokuUnits.singleDigit
import com.sudokubeaver.domain.model.Technique

/**
 * Deterministic human-style pure-logic Sudoku solver.
 * Searches techniques strictly in ascending difficulty order and never uses guessing or brute force.
 */
object LogicalSolver {

    fun findNextStep(
        grid: SolverGrid,
        settings: SolverSettings = SolverSettings()
    ): LogicalStep? {
        for (technique in Technique.ALL_IN_ORDER) {
            if (technique == Technique.UNIQUE_RECTANGLE_TYPE_1 && !settings.allowUniqueRectangle) {
                continue
            }
            val step = findStepOfTechnique(grid, technique)
            if (step != null) return step
        }
        return null
    }

    fun findStepOfTechnique(grid: SolverGrid, technique: Technique): LogicalStep? =
        findAllStepsOfTechnique(grid, technique, limit = 1).firstOrNull()

    /**
     * Finds all valid, distinct instances of [technique] currently available on [grid].
     * Used by Practice Drills so any valid matching pattern on the board is accepted.
     */
    fun findAllStepsOfTechnique(
        grid: SolverGrid,
        technique: Technique,
        limit: Int = 32
    ): List<LogicalStep> {
        val results = mutableListOf<LogicalStep>()
        when (technique) {
            Technique.FULL_HOUSE -> {
                val seen = mutableSetOf<Int>()
                for (house in ALL_HOUSES) {
                    var emptyCell = -1
                    var emptyCount = 0
                    for (cell in house.cells) {
                        if (grid.values[cell] == 0) {
                            emptyCell = cell
                            emptyCount++
                            if (emptyCount > 1) break
                        }
                    }
                    if (emptyCount == 1 && bitCount(grid.candidates[emptyCell]) == 1 && seen.add(emptyCell)) {
                        val digit = singleDigit(grid.candidates[emptyCell])
                        results.add(
                            LogicalStep(
                                technique = Technique.FULL_HOUSE,
                                focusDigits = setOf(digit),
                                patternCells = setOf(emptyCell),
                                placement = emptyCell to digit,
                                nudgeRegionCells = house.cells.toSet(),
                                nudgeText = "Look for a Full House (last remaining digit) in ${house.displayName}.",
                                explanation = "${house.displayName} has eight digits already placed, leaving only ${cellName(emptyCell)} empty. The sole missing digit $digit must go there."
                            )
                        )
                        if (results.size >= limit) return results
                    }
                }
            }
            Technique.HIDDEN_SINGLE_BOX -> {
                val seen = mutableSetOf<Pair<Int, Int>>()
                for (b in 0..8) {
                    val cells = BOX_CELLS[b]
                    for (d in 1..9) {
                        var target = -1
                        var count = 0
                        for (cell in cells) {
                            if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                target = cell
                                count++
                                if (count > 1) break
                            }
                        }
                        if (count == 1 && seen.add(target to d)) {
                            results.add(
                                LogicalStep(
                                    technique = Technique.HIDDEN_SINGLE_BOX,
                                    focusDigits = setOf(d),
                                    patternCells = setOf(target),
                                    placement = target to d,
                                    nudgeRegionCells = cells.toSet(),
                                    nudgeText = "Try looking for a Hidden Single on digit $d inside ${boxName(b)}.",
                                    explanation = "Inside ${boxName(b)}, digit $d can only fit in ${cellName(target)} because every other open cell in the box is blocked. Therefore ${cellName(target)} must be $d."
                                )
                            )
                            if (results.size >= limit) return results
                        }
                    }
                }
            }
            Technique.HIDDEN_SINGLE_LINE -> {
                val seen = mutableSetOf<Pair<Int, Int>>()
                for (r in 0..8) {
                    val cells = ROW_CELLS[r]
                    for (d in 1..9) {
                        var target = -1
                        var count = 0
                        for (cell in cells) {
                            if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                target = cell
                                count++
                                if (count > 1) break
                            }
                        }
                        if (count == 1 && seen.add(target to d)) {
                            results.add(
                                LogicalStep(
                                    technique = Technique.HIDDEN_SINGLE_LINE,
                                    focusDigits = setOf(d),
                                    patternCells = setOf(target),
                                    placement = target to d,
                                    nudgeRegionCells = cells.toSet(),
                                    nudgeText = "Try looking for a Hidden Single on digit $d in ${rowName(r)}.",
                                    explanation = "In ${rowName(r)}, ${cellName(target)} is the only remaining cell that can legally hold digit $d. All other empty cells in the row see $d elsewhere, so ${cellName(target)} = $d."
                                )
                            )
                            if (results.size >= limit) return results
                        }
                    }
                }
                for (c in 0..8) {
                    val cells = COL_CELLS[c]
                    for (d in 1..9) {
                        var target = -1
                        var count = 0
                        for (cell in cells) {
                            if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                target = cell
                                count++
                                if (count > 1) break
                            }
                        }
                        if (count == 1 && seen.add(target to d)) {
                            results.add(
                                LogicalStep(
                                    technique = Technique.HIDDEN_SINGLE_LINE,
                                    focusDigits = setOf(d),
                                    patternCells = setOf(target),
                                    placement = target to d,
                                    nudgeRegionCells = cells.toSet(),
                                    nudgeText = "Try looking for a Hidden Single on digit $d in ${colName(c)}.",
                                    explanation = "In ${colName(c)}, ${cellName(target)} is the only remaining cell that can legally hold digit $d. No other spot in the column allows $d, so ${cellName(target)} = $d."
                                )
                            )
                            if (results.size >= limit) return results
                        }
                    }
                }
            }
            Technique.NAKED_SINGLE -> {
                for (cell in 0 until 81) {
                    if (grid.values[cell] == 0 && bitCount(grid.candidates[cell]) == 1) {
                        val d = singleDigit(grid.candidates[cell])
                        results.add(
                            LogicalStep(
                                technique = Technique.NAKED_SINGLE,
                                focusDigits = setOf(d),
                                patternCells = setOf(cell),
                                placement = cell to d,
                                nudgeRegionCells = BOX_CELLS[boxOf(cell)].toSet(),
                                nudgeText = "Look for a Naked Single inside ${boxName(boxOf(cell))} (${rowName(rowOf(cell))}).",
                                explanation = "Every digit except $d is already eliminated from ${cellName(cell)} by its row, column, and box peers. That leaves $d as the only legal value for ${cellName(cell)}."
                            )
                        )
                        if (results.size >= limit) return results
                    }
                }
            }
            else -> {
                // For elimination techniques, iteratively find all independent instances currently present
                // on the original grid by temporarily masking out already-found eliminations on a scratch copy
                val scratch = grid.copy()
                val seenKeys = mutableSetOf<Pair<Set<Int>, Map<Int, Set<Int>>>>()
                while (results.size < limit) {
                    val step = findSingleEliminationStep(scratch, technique) ?: break
                    val key = step.patternCells to step.eliminations
                    if (!seenKeys.add(key)) break
                    // Verify all eliminations exist on the ORIGINAL grid (not created as a chain side-effect)
                    val allPresentOnOriginal = step.eliminations.all { (cell, digits) ->
                        grid.values[cell] == 0 && digits.all { d -> hasDigit(grid.candidates[cell], d) }
                    }
                    val patternUnmodifiedOnOriginal =
                        step.patternCells.all { cell -> scratch.candidates[cell] == grid.candidates[cell] } &&
                            step.secondaryCells.all { cell -> scratch.candidates[cell] == grid.candidates[cell] }
                    if (allPresentOnOriginal && patternUnmodifiedOnOriginal) {
                        results.add(step)
                    }
                    // Strip only the found eliminations from scratch so other independent instances of the same technique surface
                    for ((cell, digits) in step.eliminations) {
                        for (d in digits) scratch.eliminate(cell, d)
                    }
                }
            }
        }
        return results
    }

    private fun findSingleEliminationStep(grid: SolverGrid, technique: Technique): LogicalStep? = when (technique) {
        Technique.FULL_HOUSE -> findFullHouse(grid)
        Technique.HIDDEN_SINGLE_BOX -> findHiddenSingleBox(grid)
        Technique.HIDDEN_SINGLE_LINE -> findHiddenSingleLine(grid)
        Technique.NAKED_SINGLE -> findNakedSingle(grid)
        Technique.POINTING_PAIR_TRIPLE -> findPointing(grid)
        Technique.CLAIMING_BOX_LINE -> findClaiming(grid)
        Technique.LOCKED_PAIR_TRIPLE -> findLockedSubset(grid)
        Technique.NAKED_PAIR -> findNakedPair(grid)
        Technique.HIDDEN_PAIR -> findHiddenPair(grid)
        Technique.NAKED_TRIPLE -> findNakedTriple(grid)
        Technique.HIDDEN_TRIPLE -> findHiddenTriple(grid)
        Technique.X_WING -> findXWing(grid)
        Technique.SKYSCRAPER -> findSkyscraper(grid)
        Technique.TWO_STRING_KITE -> findTwoStringKite(grid)
        Technique.Y_WING -> findYWing(grid)
        Technique.SWORDFISH -> findSwordfish(grid)
        Technique.XYZ_WING -> findXYZWing(grid)
        Technique.W_WING -> findWWing(grid)
        Technique.SIMPLE_COLORING -> findSimpleColoring(grid)
        Technique.UNIQUE_RECTANGLE_TYPE_1 -> findUniqueRectangleType1(grid)
    }

    fun solveLogically(
        initialValues: IntArray,
        settings: SolverSettings = SolverSettings()
    ): LogicalSolveReport = solveLogicallyFromGrid(SolverGrid.fromValues(initialValues), settings)

    fun solveLogicallyFromGrid(
        initialGrid: SolverGrid,
        settings: SolverSettings = SolverSettings()
    ): LogicalSolveReport {
        val grid = initialGrid.copy()
        val steps = mutableListOf<LogicalStep>()
        var guard = 0
        while (!grid.isSolved() && guard < 1200) {
            guard++
            val step = findNextStep(grid, settings) ?: break
            steps.add(step)
            grid.applyStep(step)
        }
        val hardest = steps.maxByOrNull { it.technique.ordinal }?.technique
        return LogicalSolveReport(
            solved = grid.isSolved(),
            steps = steps,
            hardestTechnique = hardest,
            difficultyTier = hardest?.tier,
            finalValues = grid.values.copyOf()
        )
    }

    // -------------------------------------------------------------------------
    // 1. SINGLES
    // -------------------------------------------------------------------------

    private fun findFullHouse(grid: SolverGrid): LogicalStep? {
        for (house in ALL_HOUSES) {
            var emptyCell = -1
            var emptyCount = 0
            for (cell in house.cells) {
                if (grid.values[cell] == 0) {
                    emptyCell = cell
                    emptyCount++
                    if (emptyCount > 1) break
                }
            }
            if (emptyCount == 1 && bitCount(grid.candidates[emptyCell]) == 1) {
                val digit = singleDigit(grid.candidates[emptyCell])
                return LogicalStep(
                    technique = Technique.FULL_HOUSE,
                    focusDigits = setOf(digit),
                    patternCells = setOf(emptyCell),
                    placement = emptyCell to digit,
                    nudgeRegionCells = house.cells.toSet(),
                    nudgeText = "Look for a Full House (last remaining digit) in ${house.displayName}.",
                    explanation = "${house.displayName} has eight digits already placed, leaving only ${cellName(emptyCell)} empty. The sole missing digit $digit must go there."
                )
            }
        }
        return null
    }

    private fun findHiddenSingleBox(grid: SolverGrid): LogicalStep? {
        for (b in 0..8) {
            val cells = BOX_CELLS[b]
            for (d in 1..9) {
                var target = -1
                var count = 0
                for (cell in cells) {
                    if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                        target = cell
                        count++
                        if (count > 1) break
                    }
                }
                if (count == 1) {
                    return LogicalStep(
                        technique = Technique.HIDDEN_SINGLE_BOX,
                        focusDigits = setOf(d),
                        patternCells = setOf(target),
                        placement = target to d,
                        nudgeRegionCells = cells.toSet(),
                        nudgeText = "Try looking for a Hidden Single on digit $d inside ${boxName(b)}.",
                        explanation = "Inside ${boxName(b)}, digit $d can only fit in ${cellName(target)} because every other open cell in the box is blocked. Therefore ${cellName(target)} must be $d."
                    )
                }
            }
        }
        return null
    }

    private fun findHiddenSingleLine(grid: SolverGrid): LogicalStep? {
        for (r in 0..8) {
            val cells = ROW_CELLS[r]
            for (d in 1..9) {
                var target = -1
                var count = 0
                for (cell in cells) {
                    if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                        target = cell
                        count++
                        if (count > 1) break
                    }
                }
                if (count == 1) {
                    return LogicalStep(
                        technique = Technique.HIDDEN_SINGLE_LINE,
                        focusDigits = setOf(d),
                        patternCells = setOf(target),
                        placement = target to d,
                        nudgeRegionCells = cells.toSet(),
                        nudgeText = "Try looking for a Hidden Single on digit $d in ${rowName(r)}.",
                        explanation = "In ${rowName(r)}, ${cellName(target)} is the only remaining cell that can legally hold digit $d. All other empty cells in the row see $d elsewhere, so ${cellName(target)} = $d."
                    )
                }
            }
        }
        for (c in 0..8) {
            val cells = COL_CELLS[c]
            for (d in 1..9) {
                var target = -1
                var count = 0
                for (cell in cells) {
                    if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                        target = cell
                        count++
                        if (count > 1) break
                    }
                }
                if (count == 1) {
                    return LogicalStep(
                        technique = Technique.HIDDEN_SINGLE_LINE,
                        focusDigits = setOf(d),
                        patternCells = setOf(target),
                        placement = target to d,
                        nudgeRegionCells = cells.toSet(),
                        nudgeText = "Try looking for a Hidden Single on digit $d in ${colName(c)}.",
                        explanation = "In ${colName(c)}, ${cellName(target)} is the only remaining cell that can legally hold digit $d. No other spot in the column allows $d, so ${cellName(target)} = $d."
                    )
                }
            }
        }
        return null
    }

    private fun findNakedSingle(grid: SolverGrid): LogicalStep? {
        for (cell in 0 until 81) {
            if (grid.values[cell] == 0 && bitCount(grid.candidates[cell]) == 1) {
                val d = singleDigit(grid.candidates[cell])
                return LogicalStep(
                    technique = Technique.NAKED_SINGLE,
                    focusDigits = setOf(d),
                    patternCells = setOf(cell),
                    placement = cell to d,
                    nudgeRegionCells = BOX_CELLS[boxOf(cell)].toSet(),
                    nudgeText = "Look for a Naked Single inside ${boxName(boxOf(cell))} (${rowName(rowOf(cell))}).",
                    explanation = "Every digit except $d is already eliminated from ${cellName(cell)} by its row, column, and box peers. That leaves $d as the only legal value for ${cellName(cell)}."
                )
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // 2. LOCKED CANDIDATES
    // -------------------------------------------------------------------------

    private fun findPointing(grid: SolverGrid): LogicalStep? {
        for (b in 0..8) {
            for (d in 1..9) {
                val spots = BOX_CELLS[b].filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (spots.size !in 2..3) continue

                val rows = spots.map { rowOf(it) }.distinct()
                if (rows.size == 1) {
                    val r = rows[0]
                    val elims = ROW_CELLS[r]
                        .filter { boxOf(it) != b && grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                        .associateWith { setOf(d) }
                    if (elims.isNotEmpty()) {
                        val kind = if (spots.size == 2) "Pointing Pair" else "Pointing Triple"
                        return LogicalStep(
                            technique = Technique.POINTING_PAIR_TRIPLE,
                            focusDigits = setOf(d),
                            patternCells = spots.toSet(),
                            eliminations = elims,
                            nudgeRegionCells = BOX_CELLS[b].toSet(),
                            nudgeText = "Look for a $kind on digit $d in ${boxName(b)} pointing along ${rowName(r)}.",
                            explanation = "All candidates for $d inside ${boxName(b)} lie on ${rowName(r)} (${cellsLabel(spots)}), so ${boxName(b)} must place its $d there. That eliminates $d from the rest of ${rowName(r)} (${cellsLabel(elims.keys)})."
                        )
                    }
                }

                val cols = spots.map { colOf(it) }.distinct()
                if (cols.size == 1) {
                    val c = cols[0]
                    val elims = COL_CELLS[c]
                        .filter { boxOf(it) != b && grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                        .associateWith { setOf(d) }
                    if (elims.isNotEmpty()) {
                        val kind = if (spots.size == 2) "Pointing Pair" else "Pointing Triple"
                        return LogicalStep(
                            technique = Technique.POINTING_PAIR_TRIPLE,
                            focusDigits = setOf(d),
                            patternCells = spots.toSet(),
                            eliminations = elims,
                            nudgeRegionCells = BOX_CELLS[b].toSet(),
                            nudgeText = "Look for a $kind on digit $d in ${boxName(b)} pointing down ${colName(c)}.",
                            explanation = "All candidates for $d inside ${boxName(b)} lie on ${colName(c)} (${cellsLabel(spots)}), locking $d to that segment. That eliminates $d from the rest of ${colName(c)} (${cellsLabel(elims.keys)})."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findClaiming(grid: SolverGrid): LogicalStep? {
        for (r in 0..8) {
            for (d in 1..9) {
                val spots = ROW_CELLS[r].filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (spots.size !in 2..3) continue
                val boxes = spots.map { boxOf(it) }.distinct()
                if (boxes.size == 1) {
                    val b = boxes[0]
                    val elims = BOX_CELLS[b]
                        .filter { rowOf(it) != r && grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                        .associateWith { setOf(d) }
                    if (elims.isNotEmpty()) {
                        return LogicalStep(
                            technique = Technique.CLAIMING_BOX_LINE,
                            focusDigits = setOf(d),
                            patternCells = spots.toSet(),
                            eliminations = elims,
                            nudgeRegionCells = ROW_CELLS[r].toSet(),
                            nudgeText = "Try looking for Claiming (Box-Line Reduction) on digit $d in ${rowName(r)}.",
                            explanation = "In ${rowName(r)}, digit $d is confined strictly to ${boxName(b)} (${cellsLabel(spots)}). Because ${rowName(r)} must place $d inside ${boxName(b)}, remove $d from the rest of ${boxName(b)} (${cellsLabel(elims.keys)})."
                        )
                    }
                }
            }
        }
        for (c in 0..8) {
            for (d in 1..9) {
                val spots = COL_CELLS[c].filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (spots.size !in 2..3) continue
                val boxes = spots.map { boxOf(it) }.distinct()
                if (boxes.size == 1) {
                    val b = boxes[0]
                    val elims = BOX_CELLS[b]
                        .filter { colOf(it) != c && grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                        .associateWith { setOf(d) }
                    if (elims.isNotEmpty()) {
                        return LogicalStep(
                            technique = Technique.CLAIMING_BOX_LINE,
                            focusDigits = setOf(d),
                            patternCells = spots.toSet(),
                            eliminations = elims,
                            nudgeRegionCells = COL_CELLS[c].toSet(),
                            nudgeText = "Try looking for Claiming (Box-Line Reduction) on digit $d in ${colName(c)}.",
                            explanation = "In ${colName(c)}, digit $d is confined strictly to ${boxName(b)} (${cellsLabel(spots)}). Since ${colName(c)} claims $d inside ${boxName(b)}, eliminate $d from all other cells in ${boxName(b)} (${cellsLabel(elims.keys)})."
                        )
                    }
                }
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // 3. SUBSETS (Locked, Naked & Hidden Pairs / Triples)
    // -------------------------------------------------------------------------

    private fun findLockedSubset(grid: SolverGrid): LogicalStep? {
        for (b in 0..8) {
            val br = (b / 3) * 3
            val bc = (b % 3) * 3

            // Check the 3 row-chutes and 3 col-chutes of box b
            val chutes = buildList {
                for (dr in 0..2) {
                    val r = br + dr
                    add(Triple(ROW_CELLS[r].filter { boxOf(it) == b }, ROW_CELLS[r], rowName(r)))
                }
                for (dc in 0..2) {
                    val c = bc + dc
                    add(Triple(COL_CELLS[c].filter { boxOf(it) == b }, COL_CELLS[c], colName(c)))
                }
            }

            for ((chute, lineCells, lineLabel) in chutes) {
                val empty = chute.filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) in 2..3 }
                // Check locked pair (size 2)
                if (empty.size >= 2) {
                    for (i in empty.indices) {
                        for (j in i + 1 until empty.size) {
                            val c1 = empty[i]
                            val c2 = empty[j]
                            val union = grid.candidates[c1] or grid.candidates[c2]
                            if (bitCount(union) == 2) {
                                val step = buildLockedSubsetStep(
                                    grid = grid,
                                    subset = setOf(c1, c2),
                                    unionMask = union,
                                    box = b,
                                    lineCells = lineCells,
                                    lineLabel = lineLabel
                                )
                                if (step != null) return step
                            }
                        }
                    }
                }
                // Check locked triple (size 3)
                if (empty.size == 3) {
                    val union = grid.candidates[empty[0]] or grid.candidates[empty[1]] or grid.candidates[empty[2]]
                    if (bitCount(union) == 3) {
                        val step = buildLockedSubsetStep(
                            grid = grid,
                            subset = empty.toSet(),
                            unionMask = union,
                            box = b,
                            lineCells = lineCells,
                            lineLabel = lineLabel
                        )
                        if (step != null) return step
                    }
                }
            }
        }
        return null
    }

    private fun buildLockedSubsetStep(
        grid: SolverGrid,
        subset: Set<Int>,
        unionMask: Int,
        box: Int,
        lineCells: IntArray,
        lineLabel: String
    ): LogicalStep? {
        val digits = maskToDigits(unionMask).toSet()
        val lineSet = lineCells.toSet()
        val boxOnlyElims = mutableMapOf<Int, Set<Int>>()
        val lineOnlyElims = mutableMapOf<Int, Set<Int>>()

        for (cell in BOX_CELLS[box]) {
            if (cell in subset || cell in lineSet || grid.values[cell] != 0) continue
            val overlap = grid.candidates[cell] and unionMask
            if (overlap != 0) boxOnlyElims[cell] = maskToDigits(overlap).toSet()
        }
        for (cell in lineCells) {
            if (cell in subset || boxOf(cell) == box || grid.values[cell] != 0) continue
            val overlap = grid.candidates[cell] and unionMask
            if (overlap != 0) lineOnlyElims[cell] = maskToDigits(overlap).toSet()
        }
        // True Locked Pair/Triple eliminates from BOTH the intersecting box and the line
        if (boxOnlyElims.isEmpty() || lineOnlyElims.isEmpty()) return null

        val allElims = LinkedHashMap<Int, Set<Int>>()
        allElims.putAll(boxOnlyElims)
        allElims.putAll(lineOnlyElims)
        // Also check any 3rd cell inside the chute itself (for locked pair)
        for (cell in BOX_CELLS[box]) {
            if (cell in lineSet && cell !in subset && grid.values[cell] == 0) {
                val overlap = grid.candidates[cell] and unionMask
                if (overlap != 0) allElims[cell] = maskToDigits(overlap).toSet()
            }
        }

        val kind = if (subset.size == 2) "Locked Pair" else "Locked Triple"
        return LogicalStep(
            technique = Technique.LOCKED_PAIR_TRIPLE,
            focusDigits = digits,
            patternCells = subset,
            eliminations = allElims,
            nudgeRegionCells = (BOX_CELLS[box].toSet() intersect lineSet),
            nudgeText = "Look for a $kind on digits ${digitsLabel(digits)} where ${boxName(box)} meets $lineLabel.",
            explanation = "Cells ${cellsLabel(subset)} share only {${digitsLabel(digits)}} and sit at the intersection of ${boxName(box)} and $lineLabel. Those digits can be removed from every other cell in both ${boxName(box)} and $lineLabel."
        )
    }

    private fun findNakedPair(grid: SolverGrid): LogicalStep? {
        for (house in ALL_HOUSES) {
            val bivalues = house.cells.filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) == 2 }
            for (i in bivalues.indices) {
                for (j in i + 1 until bivalues.size) {
                    val c1 = bivalues[i]
                    val c2 = bivalues[j]
                    val mask = grid.candidates[c1]
                    if (mask != grid.candidates[c2]) continue

                    val elims = LinkedHashMap<Int, Set<Int>>()
                    for (cell in house.cells) {
                        if (cell == c1 || cell == c2 || grid.values[cell] != 0) continue
                        val overlap = grid.candidates[cell] and mask
                        if (overlap != 0) elims[cell] = maskToDigits(overlap).toSet()
                    }
                    if (elims.isNotEmpty()) {
                        val digits = maskToDigits(mask).toSet()
                        return LogicalStep(
                            technique = Technique.NAKED_PAIR,
                            focusDigits = digits,
                            patternCells = setOf(c1, c2),
                            eliminations = elims,
                            nudgeRegionCells = house.cells.toSet(),
                            nudgeText = "Look for a Naked Pair on digits ${digitsLabel(digits)} in ${house.displayName}.",
                            explanation = "${cellName(c1)} and ${cellName(c2)} in ${house.displayName} can only contain {${digitsLabel(digits)}}, so those two digits are reserved for them. Eliminate ${digitsLabel(digits)} from the remaining cells of ${house.displayName}."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findHiddenPair(grid: SolverGrid): LogicalStep? {
        for (house in ALL_HOUSES) {
            val digitPositions = Array(10) { d ->
                if (d == 0) emptyList()
                else house.cells.filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
            }
            for (d1 in 1..8) {
                val p1 = digitPositions[d1]
                if (p1.size != 2) continue
                for (d2 in d1 + 1..9) {
                    val p2 = digitPositions[d2]
                    if (p2.size != 2 || p1 != p2) continue
                    val pairMask = bit(d1) or bit(d2)
                    val elims = LinkedHashMap<Int, Set<Int>>()
                    for (cell in p1) {
                        val extra = grid.candidates[cell] and pairMask.inv()
                        if (extra != 0) elims[cell] = maskToDigits(extra).toSet()
                    }
                    if (elims.isNotEmpty()) {
                        val digits = setOf(d1, d2)
                        return LogicalStep(
                            technique = Technique.HIDDEN_PAIR,
                            focusDigits = digits,
                            patternCells = p1.toSet(),
                            eliminations = elims,
                            nudgeRegionCells = house.cells.toSet(),
                            nudgeText = "Look for a Hidden Pair on digits $d1 and $d2 in ${house.displayName}.",
                            explanation = "Inside ${house.displayName}, digits $d1 and $d2 can only appear in ${cellsLabel(p1)}. Because both digits must occupy those two cells, all other candidates can be cleared from ${cellsLabel(p1)}."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findNakedTriple(grid: SolverGrid): LogicalStep? {
        for (house in ALL_HOUSES) {
            val pool = house.cells.filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) in 2..3 }
            if (pool.size < 3) continue
            for (i in 0 until pool.size - 2) {
                for (j in i + 1 until pool.size - 1) {
                    val m12 = grid.candidates[pool[i]] or grid.candidates[pool[j]]
                    if (bitCount(m12) > 3) continue
                    for (k in j + 1 until pool.size) {
                        val union = m12 or grid.candidates[pool[k]]
                        if (bitCount(union) != 3) continue
                        val subset = setOf(pool[i], pool[j], pool[k])
                        val elims = LinkedHashMap<Int, Set<Int>>()
                        for (cell in house.cells) {
                            if (cell in subset || grid.values[cell] != 0) continue
                            val overlap = grid.candidates[cell] and union
                            if (overlap != 0) elims[cell] = maskToDigits(overlap).toSet()
                        }
                        if (elims.isNotEmpty()) {
                            val digits = maskToDigits(union).toSet()
                            return LogicalStep(
                                technique = Technique.NAKED_TRIPLE,
                                focusDigits = digits,
                                patternCells = subset,
                                eliminations = elims,
                                nudgeRegionCells = house.cells.toSet(),
                                nudgeText = "Look for a Naked Triple on digits ${digitsLabel(digits)} in ${house.displayName}.",
                                explanation = "Cells ${cellsLabel(subset)} in ${house.displayName} contain candidates drawn exclusively from {${digitsLabel(digits)}}. Those three digits must fill those three cells, eliminating them from the rest of ${house.displayName}."
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findHiddenTriple(grid: SolverGrid): LogicalStep? {
        for (house in ALL_HOUSES) {
            val digitCells = (1..9).mapNotNull { d ->
                val cells = house.cells.filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (cells.size in 2..3) d to cells.toSet() else null
            }
            if (digitCells.size < 3) continue
            for (i in 0 until digitCells.size - 2) {
                for (j in i + 1 until digitCells.size - 1) {
                    val u12 = digitCells[i].second union digitCells[j].second
                    if (u12.size > 3) continue
                    for (k in j + 1 until digitCells.size) {
                        val unionCells = u12 union digitCells[k].second
                        if (unionCells.size != 3) continue
                        val d1 = digitCells[i].first
                        val d2 = digitCells[j].first
                        val d3 = digitCells[k].first
                        val tripleMask = bit(d1) or bit(d2) or bit(d3)
                        val elims = LinkedHashMap<Int, Set<Int>>()
                        for (cell in unionCells) {
                            val extra = grid.candidates[cell] and tripleMask.inv()
                            if (extra != 0) elims[cell] = maskToDigits(extra).toSet()
                        }
                        if (elims.isNotEmpty()) {
                            val digits = setOf(d1, d2, d3)
                            return LogicalStep(
                                technique = Technique.HIDDEN_TRIPLE,
                                focusDigits = digits,
                                patternCells = unionCells,
                                eliminations = elims,
                                nudgeRegionCells = house.cells.toSet(),
                                nudgeText = "Look for a Hidden Triple on digits ${digitsLabel(digits)} in ${house.displayName}.",
                                explanation = "In ${house.displayName}, digits {${digitsLabel(digits)}} are restricted exclusively to ${cellsLabel(unionCells)}. Any other candidate inside those three cells can be eliminated."
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // 4. ADVANCED / EXPERT (X-Wing, Skyscraper, 2-String Kite, Y-Wing,
    //    Swordfish, XYZ-Wing, W-Wing, Simple Coloring, Unique Rectangle Type 1)
    // -------------------------------------------------------------------------

    private fun findXWing(grid: SolverGrid): LogicalStep? {
        for (d in 1..9) {
            // Row-based X-Wing
            val rowPairs = (0..8).mapNotNull { r ->
                val cols = (0..8).filter { c ->
                    val cell = cellIndex(r, c)
                    grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)
                }
                if (cols.size == 2) r to cols else null
            }
            for (i in rowPairs.indices) {
                for (j in i + 1 until rowPairs.size) {
                    if (rowPairs[i].second == rowPairs[j].second) {
                        val r1 = rowPairs[i].first
                        val r2 = rowPairs[j].first
                        val (c1, c2) = rowPairs[i].second
                        val elims = LinkedHashMap<Int, Set<Int>>()
                        for (r in 0..8) {
                            if (r == r1 || r == r2) continue
                            for (c in listOf(c1, c2)) {
                                val cell = cellIndex(r, c)
                                if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                    elims[cell] = setOf(d)
                                }
                            }
                        }
                        if (elims.isNotEmpty()) {
                            val corners = setOf(
                                cellIndex(r1, c1), cellIndex(r1, c2),
                                cellIndex(r2, c1), cellIndex(r2, c2)
                            )
                            return LogicalStep(
                                technique = Technique.X_WING,
                                focusDigits = setOf(d),
                                patternCells = corners,
                                eliminations = elims,
                                nudgeRegionCells = (ROW_CELLS[r1].toSet() union ROW_CELLS[r2].toSet()),
                                nudgeText = "Look for an X-Wing on digit $d across ${rowName(r1)} and ${rowName(r2)}.",
                                explanation = "In ${rowName(r1)} and ${rowName(r2)}, digit $d only appears in ${colName(c1)} and ${colName(c2)}. That locks $d into two diagonal corners, eliminating $d from all other rows in ${colName(c1)} and ${colName(c2)}."
                            )
                        }
                    }
                }
            }

            // Column-based X-Wing
            val colPairs = (0..8).mapNotNull { c ->
                val rows = (0..8).filter { r ->
                    val cell = cellIndex(r, c)
                    grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)
                }
                if (rows.size == 2) c to rows else null
            }
            for (i in colPairs.indices) {
                for (j in i + 1 until colPairs.size) {
                    if (colPairs[i].second == colPairs[j].second) {
                        val c1 = colPairs[i].first
                        val c2 = colPairs[j].first
                        val (r1, r2) = colPairs[i].second
                        val elims = LinkedHashMap<Int, Set<Int>>()
                        for (c in 0..8) {
                            if (c == c1 || c == c2) continue
                            for (r in listOf(r1, r2)) {
                                val cell = cellIndex(r, c)
                                if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                    elims[cell] = setOf(d)
                                }
                            }
                        }
                        if (elims.isNotEmpty()) {
                            val corners = setOf(
                                cellIndex(r1, c1), cellIndex(r1, c2),
                                cellIndex(r2, c1), cellIndex(r2, c2)
                            )
                            return LogicalStep(
                                technique = Technique.X_WING,
                                focusDigits = setOf(d),
                                patternCells = corners,
                                eliminations = elims,
                                nudgeRegionCells = (COL_CELLS[c1].toSet() union COL_CELLS[c2].toSet()),
                                nudgeText = "Look for an X-Wing on digit $d across ${colName(c1)} and ${colName(c2)}.",
                                explanation = "In ${colName(c1)} and ${colName(c2)}, digit $d only appears in ${rowName(r1)} and ${rowName(r2)}. That locks $d into two opposite corners, eliminating $d from all other columns in ${rowName(r1)} and ${rowName(r2)}."
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findSkyscraper(grid: SolverGrid): LogicalStep? {
        for (d in 1..9) {
            // Row-based Skyscraper (base in a shared column)
            val rowPairs = (0..8).mapNotNull { r ->
                val cols = (0..8).filter { c ->
                    val cell = cellIndex(r, c)
                    grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)
                }
                if (cols.size == 2) r to cols else null
            }
            for (i in rowPairs.indices) {
                for (j in i + 1 until rowPairs.size) {
                    val (r1, cols1) = rowPairs[i]
                    val (r2, cols2) = rowPairs[j]
                    val shared = cols1.intersect(cols2.toSet())
                    if (shared.size != 1) continue
                    val baseCol = shared.first()
                    val roofCol1 = cols1.first { it != baseCol }
                    val roofCol2 = cols2.first { it != baseCol }

                    val base1 = cellIndex(r1, baseCol)
                    val base2 = cellIndex(r2, baseCol)
                    val roof1 = cellIndex(r1, roofCol1)
                    val roof2 = cellIndex(r2, roofCol2)
                    val pattern = setOf(base1, base2, roof1, roof2)

                    val elims = LinkedHashMap<Int, Set<Int>>()
                    for (cell in 0 until 81) {
                        if (cell in pattern || grid.values[cell] != 0) continue
                        if (hasDigit(grid.candidates[cell], d) && sees(cell, roof1) && sees(cell, roof2)) {
                            elims[cell] = setOf(d)
                        }
                    }
                    if (elims.isNotEmpty()) {
                        return LogicalStep(
                            technique = Technique.SKYSCRAPER,
                            focusDigits = setOf(d),
                            patternCells = setOf(roof1, roof2),
                            secondaryCells = setOf(base1, base2),
                            eliminations = elims,
                            nudgeRegionCells = (ROW_CELLS[r1].toSet() union ROW_CELLS[r2].toSet()),
                            nudgeText = "Look for a Skyscraper on digit $d built on ${rowName(r1)} and ${rowName(r2)}.",
                            explanation = "Digit $d has only two spots in ${rowName(r1)} and ${rowName(r2)}, sharing a base in ${colName(baseCol)}. Because both base cells can't hold $d, at least one roof (${cellName(roof1)} or ${cellName(roof2)}) must be $d—eliminating $d from ${cellsLabel(elims.keys)}."
                        )
                    }
                }
            }

            // Column-based Skyscraper (base in a shared row)
            val colPairs = (0..8).mapNotNull { c ->
                val rows = (0..8).filter { r ->
                    val cell = cellIndex(r, c)
                    grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)
                }
                if (rows.size == 2) c to rows else null
            }
            for (i in colPairs.indices) {
                for (j in i + 1 until colPairs.size) {
                    val (c1, rows1) = colPairs[i]
                    val (c2, rows2) = colPairs[j]
                    val shared = rows1.intersect(rows2.toSet())
                    if (shared.size != 1) continue
                    val baseRow = shared.first()
                    val roofRow1 = rows1.first { it != baseRow }
                    val roofRow2 = rows2.first { it != baseRow }

                    val base1 = cellIndex(baseRow, c1)
                    val base2 = cellIndex(baseRow, c2)
                    val roof1 = cellIndex(roofRow1, c1)
                    val roof2 = cellIndex(roofRow2, c2)
                    val pattern = setOf(base1, base2, roof1, roof2)

                    val elims = LinkedHashMap<Int, Set<Int>>()
                    for (cell in 0 until 81) {
                        if (cell in pattern || grid.values[cell] != 0) continue
                        if (hasDigit(grid.candidates[cell], d) && sees(cell, roof1) && sees(cell, roof2)) {
                            elims[cell] = setOf(d)
                        }
                    }
                    if (elims.isNotEmpty()) {
                        return LogicalStep(
                            technique = Technique.SKYSCRAPER,
                            focusDigits = setOf(d),
                            patternCells = setOf(roof1, roof2),
                            secondaryCells = setOf(base1, base2),
                            eliminations = elims,
                            nudgeRegionCells = (COL_CELLS[c1].toSet() union COL_CELLS[c2].toSet()),
                            nudgeText = "Look for a Skyscraper on digit $d built on ${colName(c1)} and ${colName(c2)}.",
                            explanation = "Digit $d has only two spots in ${colName(c1)} and ${colName(c2)}, sharing a base in ${rowName(baseRow)}. At least one roof (${cellName(roof1)} or ${cellName(roof2)}) must hold $d, eliminating $d from ${cellsLabel(elims.keys)}."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findTwoStringKite(grid: SolverGrid): LogicalStep? {
        for (d in 1..9) {
            val rowPairs = (0..8).mapNotNull { r ->
                val cells = ROW_CELLS[r].filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (cells.size == 2) r to cells else null
            }
            val colPairs = (0..8).mapNotNull { c ->
                val cells = COL_CELLS[c].filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (cells.size == 2) c to cells else null
            }

            for ((r, rCells) in rowPairs) {
                for ((c, cCells) in colPairs) {
                    for (ri in 0..1) {
                        val rIn = rCells[ri]
                        val rEnd = rCells[1 - ri]
                        for (ci in 0..1) {
                            val cIn = cCells[ci]
                            val cEnd = cCells[1 - ci]
                            if (rIn == cIn || rEnd == cEnd) continue
                            val pivotBox = boxOf(rIn)
                            if (boxOf(cIn) != pivotBox) continue
                            if (boxOf(rEnd) == pivotBox || boxOf(cEnd) == pivotBox) continue

                            val pattern = setOf(rIn, rEnd, cIn, cEnd)
                            val elims = LinkedHashMap<Int, Set<Int>>()
                            for (cell in 0 until 81) {
                                if (cell in pattern || grid.values[cell] != 0) continue
                                if (hasDigit(grid.candidates[cell], d) && sees(cell, rEnd) && sees(cell, cEnd)) {
                                    elims[cell] = setOf(d)
                                }
                            }
                            if (elims.isNotEmpty()) {
                                return LogicalStep(
                                    technique = Technique.TWO_STRING_KITE,
                                    focusDigits = setOf(d),
                                    patternCells = setOf(rEnd, cEnd),
                                    secondaryCells = setOf(rIn, cIn),
                                    eliminations = elims,
                                    nudgeRegionCells = (BOX_CELLS[pivotBox].toSet() union ROW_CELLS[r].toSet() union COL_CELLS[c].toSet()),
                                    nudgeText = "Look for a Two-String Kite on digit $d linking ${rowName(r)} and ${colName(c)} through ${boxName(pivotBox)}.",
                                    explanation = "The 2-spot ${rowName(r)} and 2-spot ${colName(c)} for digit $d both meet inside ${boxName(pivotBox)} (${cellName(rIn)}, ${cellName(cIn)}). Since both inner ends can't be $d, at least one outer tip (${cellName(rEnd)} or ${cellName(cEnd)}) must be $d—eliminating $d from ${cellsLabel(elims.keys)}."
                                )
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findYWing(grid: SolverGrid): LogicalStep? {
        val bivalues = (0 until 81).filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) == 2 }
        val bivalueSet = bivalues.toSet()

        for (pivot in bivalues) {
            val mp = grid.candidates[pivot]
            val peerBivalues = PEERS[pivot].filter { it in bivalueSet && bitCount(grid.candidates[it] and mp) == 1 }
            if (peerBivalues.size < 2) continue

            for (i in peerBivalues.indices) {
                val p1 = peerBivalues[i]
                val m1 = grid.candidates[p1]
                val shared1 = m1 and mp
                val zMask1 = m1 and mp.inv()
                for (j in i + 1 until peerBivalues.size) {
                    val p2 = peerBivalues[j]
                    val m2 = grid.candidates[p2]
                    val shared2 = m2 and mp
                    if (shared1 == shared2) continue
                    val zMask2 = m2 and mp.inv()
                    if (zMask1 != zMask2) continue

                    val z = singleDigit(zMask1)
                    val elims = LinkedHashMap<Int, Set<Int>>()
                    for (cell in 0 until 81) {
                        if (cell == pivot || cell == p1 || cell == p2 || grid.values[cell] != 0) continue
                        if (hasDigit(grid.candidates[cell], z) && sees(cell, p1) && sees(cell, p2)) {
                            elims[cell] = setOf(z)
                        }
                    }
                    if (elims.isNotEmpty()) {
                        val pivotDigits = maskToDigits(mp)
                        return LogicalStep(
                            technique = Technique.Y_WING,
                            focusDigits = setOf(pivotDigits[0], pivotDigits[1], z),
                            patternCells = setOf(pivot, p1, p2),
                            secondaryCells = setOf(pivot),
                            eliminations = elims,
                            nudgeRegionCells = BOX_CELLS[boxOf(pivot)].toSet(),
                            nudgeText = "Look for a Y-Wing (XY-Wing) pivoting in ${boxName(boxOf(pivot))} eliminating digit $z.",
                            explanation = "Pivot ${cellName(pivot)} {${digitsLabel(pivotDigits)}} sees pincers ${cellName(p1)} {${digitsLabel(maskToDigits(m1))}} and ${cellName(p2)} {${digitsLabel(maskToDigits(m2))}}. Whichever digit goes in ${cellName(pivot)}, one of the two pincers is forced to be $z, eliminating $z from ${cellsLabel(elims.keys)}."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findSwordfish(grid: SolverGrid): LogicalStep? {
        for (d in 1..9) {
            // Row-based Swordfish
            val rowSets = (0..8).mapNotNull { r ->
                val cols = (0..8).filter { c ->
                    val cell = cellIndex(r, c)
                    grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)
                }
                if (cols.size in 2..3) r to cols.toSet() else null
            }
            if (rowSets.size >= 3) {
                for (i in 0 until rowSets.size - 2) {
                    for (j in i + 1 until rowSets.size - 1) {
                        val u12 = rowSets[i].second union rowSets[j].second
                        if (u12.size > 3) continue
                        for (k in j + 1 until rowSets.size) {
                            val cols = u12 union rowSets[k].second
                            if (cols.size != 3) continue
                            val rows = setOf(rowSets[i].first, rowSets[j].first, rowSets[k].first)
                            val elims = LinkedHashMap<Int, Set<Int>>()
                            for (r in 0..8) {
                                if (r in rows) continue
                                for (c in cols) {
                                    val cell = cellIndex(r, c)
                                    if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                        elims[cell] = setOf(d)
                                    }
                                }
                            }
                            if (elims.isNotEmpty()) {
                                val pattern = mutableSetOf<Int>()
                                for (r in rows) {
                                    for (c in cols) {
                                        val cell = cellIndex(r, c)
                                        if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                            pattern.add(cell)
                                        }
                                    }
                                }
                                val rList = rows.sorted()
                                val cList = cols.sorted()
                                return LogicalStep(
                                    technique = Technique.SWORDFISH,
                                    focusDigits = setOf(d),
                                    patternCells = pattern,
                                    eliminations = elims,
                                    nudgeRegionCells = rows.flatMap { ROW_CELLS[it].toList() }.toSet(),
                                    nudgeText = "Look for a Swordfish on digit $d across Rows ${rList.joinToString(", ") { (it + 1).toString() }}.",
                                    explanation = "Across Rows ${rList.joinToString(", ") { (it + 1).toString() }}, digit $d is confined strictly to Columns ${cList.joinToString(", ") { (it + 1).toString() }}. Those three rows consume all three copies of $d in those columns, eliminating $d from ${cellsLabel(elims.keys)}."
                                )
                            }
                        }
                    }
                }
            }

            // Column-based Swordfish
            val colSets = (0..8).mapNotNull { c ->
                val rows = (0..8).filter { r ->
                    val cell = cellIndex(r, c)
                    grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)
                }
                if (rows.size in 2..3) c to rows.toSet() else null
            }
            if (colSets.size >= 3) {
                for (i in 0 until colSets.size - 2) {
                    for (j in i + 1 until colSets.size - 1) {
                        val u12 = colSets[i].second union colSets[j].second
                        if (u12.size > 3) continue
                        for (k in j + 1 until colSets.size) {
                            val rows = u12 union colSets[k].second
                            if (rows.size != 3) continue
                            val cols = setOf(colSets[i].first, colSets[j].first, colSets[k].first)
                            val elims = LinkedHashMap<Int, Set<Int>>()
                            for (c in 0..8) {
                                if (c in cols) continue
                                for (r in rows) {
                                    val cell = cellIndex(r, c)
                                    if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                        elims[cell] = setOf(d)
                                    }
                                }
                            }
                            if (elims.isNotEmpty()) {
                                val pattern = mutableSetOf<Int>()
                                for (c in cols) {
                                    for (r in rows) {
                                        val cell = cellIndex(r, c)
                                        if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                                            pattern.add(cell)
                                        }
                                    }
                                }
                                val rList = rows.sorted()
                                val cList = cols.sorted()
                                return LogicalStep(
                                    technique = Technique.SWORDFISH,
                                    focusDigits = setOf(d),
                                    patternCells = pattern,
                                    eliminations = elims,
                                    nudgeRegionCells = cols.flatMap { COL_CELLS[it].toList() }.toSet(),
                                    nudgeText = "Look for a Swordfish on digit $d across Columns ${cList.joinToString(", ") { (it + 1).toString() }}.",
                                    explanation = "Across Columns ${cList.joinToString(", ") { (it + 1).toString() }}, digit $d is confined strictly to Rows ${rList.joinToString(", ") { (it + 1).toString() }}. Those three columns lock $d out of all other cells in those rows (${cellsLabel(elims.keys)})."
                                )
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findXYZWing(grid: SolverGrid): LogicalStep? {
        val trivalues = (0 until 81).filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) == 3 }
        val bivalueSet = (0 until 81).filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) == 2 }.toSet()

        for (pivot in trivalues) {
            val mp = grid.candidates[pivot]
            val peerPincers = PEERS[pivot].filter { it in bivalueSet && (grid.candidates[it] and mp) == grid.candidates[it] }
            if (peerPincers.size < 2) continue

            for (i in peerPincers.indices) {
                val p1 = peerPincers[i]
                val m1 = grid.candidates[p1]
                for (j in i + 1 until peerPincers.size) {
                    val p2 = peerPincers[j]
                    val m2 = grid.candidates[p2]
                    if (m1 == m2) continue
                    val commonMask = m1 and m2
                    if (bitCount(commonMask) != 1) continue
                    val z = singleDigit(commonMask)

                    val elims = LinkedHashMap<Int, Set<Int>>()
                    for (cell in PEERS[pivot]) {
                        if (cell == p1 || cell == p2 || grid.values[cell] != 0) continue
                        if (hasDigit(grid.candidates[cell], z) && sees(cell, p1) && sees(cell, p2)) {
                            elims[cell] = setOf(z)
                        }
                    }
                    if (elims.isNotEmpty()) {
                        val digits = maskToDigits(mp).toSet()
                        return LogicalStep(
                            technique = Technique.XYZ_WING,
                            focusDigits = digits,
                            patternCells = setOf(pivot, p1, p2),
                            secondaryCells = setOf(pivot),
                            eliminations = elims,
                            nudgeRegionCells = BOX_CELLS[boxOf(pivot)].toSet(),
                            nudgeText = "Look for an XYZ-Wing pivoting in ${boxName(boxOf(pivot))} eliminating digit $z.",
                            explanation = "Trivalue pivot ${cellName(pivot)} {${digitsLabel(digits)}} sees pincers ${cellName(p1)} {${digitsLabel(maskToDigits(m1))}} and ${cellName(p2)} {${digitsLabel(maskToDigits(m2))}}. Every choice forces $z into one of those three cells, eliminating $z from common peers (${cellsLabel(elims.keys)})."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findWWing(grid: SolverGrid): LogicalStep? {
        val byMask = (0 until 81)
            .filter { grid.values[it] == 0 && bitCount(grid.candidates[it]) == 2 }
            .groupBy { grid.candidates[it] }

        // Precompute strong links per digit: list of (s1, s2, houseName)
        val strongLinksByDigit = Array(10) { mutableListOf<Triple<Int, Int, String>>() }
        for (house in ALL_HOUSES) {
            for (d in 1..9) {
                var a = -1
                var b = -1
                var count = 0
                for (cell in house.cells) {
                    if (grid.values[cell] == 0 && hasDigit(grid.candidates[cell], d)) {
                        count++
                        if (count == 1) a = cell
                        else if (count == 2) b = cell
                        else break
                    }
                }
                if (count == 2) {
                    strongLinksByDigit[d].add(Triple(a, b, house.displayName))
                }
            }
        }

        for ((mask, cells) in byMask) {
            if (cells.size < 2) continue
            val (dA, dB) = maskToDigits(mask)
            for (i in cells.indices) {
                for (j in i + 1 until cells.size) {
                    val u = cells[i]
                    val v = cells[j]
                    if (sees(u, v)) continue // identical bivalues in same house is already a Naked Pair

                    val commonPeers = PEERS[u].filter { it != v && grid.values[it] == 0 && sees(it, v) }
                    if (commonPeers.isEmpty()) continue

                    for ((linkDigit, elimDigit) in listOf(dA to dB, dB to dA)) {
                        val targets = commonPeers.filter { hasDigit(grid.candidates[it], elimDigit) }
                        if (targets.isEmpty()) continue

                        for ((s1, s2, houseName) in strongLinksByDigit[linkDigit]) {
                            if (s1 == u || s1 == v || s2 == u || s2 == v) continue
                            val linked = (sees(u, s1) && sees(v, s2)) || (sees(u, s2) && sees(v, s1))
                            if (!linked) continue

                            val elims = targets.associateWith { setOf(elimDigit) }
                            return LogicalStep(
                                technique = Technique.W_WING,
                                focusDigits = setOf(dA, dB),
                                patternCells = setOf(u, v),
                                secondaryCells = setOf(s1, s2),
                                eliminations = elims,
                                nudgeRegionCells = setOf(u, v, s1, s2),
                                nudgeText = "Look for a W-Wing on bivalue pair {$dA, $dB} bridged by a strong link on $linkDigit in $houseName.",
                                explanation = "Bivalue cells ${cellName(u)} and ${cellName(v)} both hold {$dA, $dB} and connect to the strong link for $linkDigit in $houseName (${cellName(s1)}–${cellName(s2)}). Both can't be $linkDigit, so at least one must be $elimDigit—eliminating $elimDigit from ${cellsLabel(elims.keys)}."
                            )
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findSimpleColoring(grid: SolverGrid): LogicalStep? {
        for (d in 1..9) {
            val adj = HashMap<Int, MutableSet<Int>>()
            for (house in ALL_HOUSES) {
                val spots = house.cells.filter { grid.values[it] == 0 && hasDigit(grid.candidates[it], d) }
                if (spots.size == 2) {
                    val (u, v) = spots
                    adj.getOrPut(u) { LinkedHashSet() }.add(v)
                    adj.getOrPut(v) { LinkedHashSet() }.add(u)
                }
            }
            if (adj.size < 3) continue

            val visited = HashSet<Int>()
            for (start in adj.keys.sorted()) {
                if (start in visited) continue
                val color = HashMap<Int, Int>()
                val queue = ArrayDeque<Int>()
                color[start] = 0
                visited.add(start)
                queue.add(start)

                var validBipartite = true
                while (queue.isNotEmpty()) {
                    val cur = queue.removeFirst()
                    val nextColor = 1 - color[cur]!!
                    for (nb in adj[cur].orEmpty()) {
                        val existing = color[nb]
                        if (existing == null) {
                            color[nb] = nextColor
                            visited.add(nb)
                            queue.add(nb)
                        } else if (existing != nextColor) {
                            validBipartite = false
                        }
                    }
                }
                if (!validBipartite || color.size < 3) continue

                val groupA = color.filterValues { it == 0 }.keys
                val groupB = color.filterValues { it == 1 }.keys

                // Rule 1: Color Wrap (two cells of same color see each other -> that color is false)
                val wrapA = hasInternalConflict(groupA)
                val wrapB = hasInternalConflict(groupB)
                if (wrapA != wrapB) {
                    val falseGroup = if (wrapA) groupA else groupB
                    val trueGroup = if (wrapA) groupB else groupA
                    val elims = falseGroup.associateWith { setOf(d) }
                    return LogicalStep(
                        technique = Technique.SIMPLE_COLORING,
                        focusDigits = setOf(d),
                        patternCells = trueGroup,
                        secondaryCells = falseGroup,
                        eliminations = elims,
                        nudgeRegionCells = (groupA union groupB),
                        nudgeText = "Try Simple Coloring (Color Wrap) on digit $d along its conjugate-pair chain.",
                        explanation = "Coloring alternating conjugate pairs of digit $d places two same-colored cells in the same house, creating a contradiction. That rules out that entire color group, eliminating $d from ${cellsLabel(falseGroup)}."
                    )
                }

                // Rule 2: Color Trap (uncolored cell sees both colors)
                val allColored = groupA union groupB
                val trapElims = LinkedHashMap<Int, Set<Int>>()
                for (cell in 0 until 81) {
                    if (cell in allColored || grid.values[cell] != 0) continue
                    if (!hasDigit(grid.candidates[cell], d)) continue
                    val seesA = groupA.any { sees(cell, it) }
                    val seesB = groupB.any { sees(cell, it) }
                    if (seesA && seesB) {
                        trapElims[cell] = setOf(d)
                    }
                }
                if (trapElims.isNotEmpty()) {
                    return LogicalStep(
                        technique = Technique.SIMPLE_COLORING,
                        focusDigits = setOf(d),
                        patternCells = groupA,
                        secondaryCells = groupB,
                        eliminations = trapElims,
                        nudgeRegionCells = allColored,
                        nudgeText = "Try Simple Coloring (Color Trap) on digit $d—trace its conjugate pairs and look for a cell seeing both colors.",
                        explanation = "Alternating conjugate pairs of digit $d split into two mutually exclusive color groups; one group must be true. Because ${cellsLabel(trapElims.keys)} sees cells of both colors, digit $d is eliminated there."
                    )
                }
            }
        }
        return null
    }

    private fun hasInternalConflict(cells: Set<Int>): Boolean {
        val list = cells.toList()
        for (i in list.indices) {
            for (j in i + 1 until list.size) {
                if (sees(list[i], list[j])) return true
            }
        }
        return false
    }

    private fun findUniqueRectangleType1(grid: SolverGrid): LogicalStep? {
        for (r1 in 0..7) {
            for (r2 in r1 + 1..8) {
                for (c1 in 0..7) {
                    for (c2 in c1 + 1..8) {
                        val corners = listOf(
                            cellIndex(r1, c1),
                            cellIndex(r1, c2),
                            cellIndex(r2, c1),
                            cellIndex(r2, c2)
                        )
                        // Must span exactly 2 boxes
                        if (corners.map { boxOf(it) }.distinct().size != 2) continue
                        if (corners.any { grid.values[it] != 0 }) continue

                        val bivalueCorners = corners.filter { bitCount(grid.candidates[it]) == 2 }
                        if (bivalueCorners.size != 3) continue

                        val pairMask = grid.candidates[bivalueCorners[0]]
                        if (!bivalueCorners.all { grid.candidates[it] == pairMask }) continue

                        val roof = corners.first { it !in bivalueCorners }
                        val roofMask = grid.candidates[roof]
                        if ((roofMask and pairMask) != pairMask || roofMask == pairMask) continue

                        val pairDigits = maskToDigits(pairMask).toSet()
                        return LogicalStep(
                            technique = Technique.UNIQUE_RECTANGLE_TYPE_1,
                            focusDigits = pairDigits,
                            patternCells = bivalueCorners.toSet(),
                            secondaryCells = setOf(roof),
                            eliminations = mapOf(roof to pairDigits),
                            nudgeRegionCells = corners.toSet(),
                            nudgeText = "Look for a Unique Rectangle (Type 1) on pair {${digitsLabel(pairDigits)}} in ${rowName(r1)} and ${rowName(r2)}.",
                            explanation = "Three corners (${cellsLabel(bivalueCorners)}) across two boxes hold only {${digitsLabel(pairDigits)}}. To avoid an illegal two-solution deadly pattern, ${cellName(roof)} cannot be ${digitsLabel(pairDigits)}, eliminating both there."
                        )
                    }
                }
            }
        }
        return null
    }
}
