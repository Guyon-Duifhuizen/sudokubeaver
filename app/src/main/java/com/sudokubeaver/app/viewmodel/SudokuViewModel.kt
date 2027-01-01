package com.sudokubeaver.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sudokubeaver.app.data.SudokuRepository
import com.sudokubeaver.domain.generator.PracticeDrill
import com.sudokubeaver.domain.generator.PuzzleGenerator
import com.sudokubeaver.domain.model.AppSettings
import com.sudokubeaver.domain.model.BoardSnapshot
import com.sudokubeaver.domain.model.DifficultyTier
import com.sudokubeaver.domain.model.GridValidationResult
import com.sudokubeaver.domain.model.LogicalStep
import com.sudokubeaver.domain.model.NotationMode
import com.sudokubeaver.domain.model.SavedGame
import com.sudokubeaver.domain.model.SolverGrid
import com.sudokubeaver.domain.model.SolverSettings
import com.sudokubeaver.domain.model.SudokuUnits
import com.sudokubeaver.domain.model.Technique
import com.sudokubeaver.domain.model.TechniqueStats
import com.sudokubeaver.domain.model.ThemeMode
import com.sudokubeaver.domain.solver.LogicalSolver
import com.sudokubeaver.domain.solver.UniquenessValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class InputMode { DIGIT, CORNER, CENTER }

enum class ImportEntryRole { GIVEN, USER_PROGRESS }

data class HintUiState(
    val step: LogicalStep,
    val level: Int = 1 // 1 = Nudge, 2 = Pattern & Proof
)

data class ActiveGameUiState(
    val game: SavedGame,
    val selectedCell: Int? = null,
    val highlightedDigit: Int? = null,
    val inputMode: InputMode = InputMode.DIGIT,
    val activeHint: HintUiState? = null,
    val statusBanner: String? = null,
    val showSolvedDialog: Boolean = false
)

sealed class DrillFeedback {
    data class Correct(val message: String) : DrillFeedback()
    data class Partial(val message: String) : DrillFeedback()
    data class TrueButDifferentTechnique(val message: String) : DrillFeedback()
    data class Incorrect(val message: String) : DrillFeedback()
}

data class DrillUiState(
    val drill: PracticeDrill,
    val activeStep: LogicalStep,
    val lockedToActiveStep: Boolean = false,
    val notationMode: NotationMode = NotationMode.SNYDER,
    val isMixedMode: Boolean,
    val mixedPool: List<Technique>,
    val currentValues: List<Int>,
    val currentCandidates: List<Int>,
    val remainingEliminations: Map<Int, Set<Int>>,
    val selectedCell: Int? = null,
    val highlightedDigit: Int? = null,
    val highlightDigitHouses: Boolean = false,
    val hintLevel: Int = 0, // 0 = hidden, 1 = nudge, 2 = pattern & proof
    val feedback: DrillFeedback? = null,
    val completed: Boolean = false,
    val mistakeMade: Boolean = false,
    val sessionStreak: Int = 0
)

data class ExampleUiState(
    val technique: Technique,
    val examples: List<PracticeDrill>,
    val currentIndex: Int = 0,
    val stepStage: Int = 0,
    val notationMode: NotationMode = NotationMode.SNYDER,
    val selectedCell: Int? = null
) {
    val currentExample: PracticeDrill get() = examples[currentIndex]
    val activeStep: LogicalStep get() = currentExample.expectedStep
    val stages: List<com.sudokubeaver.domain.model.ExampleWalkthroughStage>
        get() = com.sudokubeaver.domain.model.ExampleWalkthroughBuilder.build(
            values = currentExample.initialValues,
            candidates = currentExample.initialCandidates,
            step = activeStep
        )
    val isStandardExample: Boolean get() = currentIndex == 0
    val canGoPreviousExample: Boolean get() = currentIndex > 0
    val hasNextCachedExample: Boolean get() = currentIndex < examples.lastIndex
}

data class ImportUiState(
    val givens: List<Int> = List(81) { 0 },
    val userDigits: List<Int> = List(81) { 0 },
    val selectedCell: Int? = 0,
    val entryRole: ImportEntryRole = ImportEntryRole.GIVEN,
    val pasteText: String = "",
    val pasteError: String? = null,
    val validation: GridValidationResult? = null,
    val progressConflictCells: Set<Int> = emptySet(),
    val title: String = "Paper Rescue",
    val isValidating: Boolean = false,
    val isLaunching: Boolean = false
)

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SudokuRepository(application.applicationContext)

    val savedGames: StateFlow<List<SavedGame>> = repository.savedGames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val practiceStats: StateFlow<Map<Technique, TechniqueStats>> = repository.practiceStats
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            Technique.ALL_IN_ORDER.associateWith { TechniqueStats(it) }
        )

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _activeGame = MutableStateFlow<ActiveGameUiState?>(null)
    val activeGame: StateFlow<ActiveGameUiState?> = _activeGame.asStateFlow()

    private val _activeDrill = MutableStateFlow<DrillUiState?>(null)
    val activeDrill: StateFlow<DrillUiState?> = _activeDrill.asStateFlow()

    private val _activeExample = MutableStateFlow<ExampleUiState?>(null)
    val activeExample: StateFlow<ExampleUiState?> = _activeExample.asStateFlow()

    private val _importState = MutableStateFlow(ImportUiState())
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    private var importValidationJob: Job? = null

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    // -------------------------------------------------------------------------
    // PLAY & GAME MANAGEMENT
    // -------------------------------------------------------------------------

    fun startNewGame(tier: DifficultyTier, onReady: () -> Unit) {
        if (_isGenerating.value) return
        _isGenerating.value = true
        viewModelScope.launch {
            val generated = withContext(Dispatchers.Default) {
                PuzzleGenerator.generate(
                    tier = tier,
                    settings = SolverSettings(allowUniqueRectangle = settings.value.allowUniqueRectangle)
                )
            }
            val givensList = generated.givens.toList()
            val newGame = SavedGame(
                id = UUID.randomUUID().toString(),
                title = "${tier.displayName} • ${generated.hardestTechnique.shortName}",
                difficulty = generated.difficulty,
                givens = givensList,
                solution = generated.solution.toList(),
                current = BoardSnapshot(
                    values = givensList,
                    cornerMarks = List(81) { 0 },
                    centerMarks = List(81) { 0 },
                    suppressedCandidates = List(81) { 0 }
                ),
                lastPlayedEpochMs = System.currentTimeMillis()
            )
            repository.upsertGame(newGame)
            _activeGame.value = ActiveGameUiState(game = newGame)
            _isGenerating.value = false
            onReady()
        }
    }

    fun resumeGame(game: SavedGame, openHintImmediately: Boolean = false, onReady: () -> Unit) {
        val updated = game.copy(lastPlayedEpochMs = System.currentTimeMillis())
        _activeGame.value = ActiveGameUiState(game = updated)
        viewModelScope.launch { repository.upsertGame(updated) }
        onReady()
        if (openHintImmediately) {
            requestSmartHint()
        }
    }

    fun deleteSavedGame(gameId: String) {
        viewModelScope.launch {
            repository.deleteGame(gameId)
            if (_activeGame.value?.game?.id == gameId) {
                _activeGame.value = null
            }
        }
    }

    fun tickGameTimer() {
        val state = _activeGame.value ?: return
        if (state.game.isCompleted || state.showSolvedDialog) return
        val updatedGame = state.game.copy(
            elapsedSeconds = state.game.elapsedSeconds + 1L,
            lastPlayedEpochMs = System.currentTimeMillis()
        )
        _activeGame.value = state.copy(game = updatedGame)
        if (updatedGame.elapsedSeconds % 5L == 0L) {
            viewModelScope.launch { repository.upsertGame(updatedGame) }
        }
    }

    fun persistActiveGameNow() {
        val game = _activeGame.value?.game ?: return
        viewModelScope.launch { repository.upsertGame(game) }
    }

    fun selectCell(cell: Int) {
        _activeGame.update { state ->
            state ?: return@update null
            val v = state.game.current.values[cell]
            val nextHighlight = if (v in 1..9) v else state.highlightedDigit
            state.copy(
                selectedCell = cell,
                highlightedDigit = nextHighlight,
                statusBanner = null
            )
        }
    }

    fun setInputMode(mode: InputMode) {
        _activeGame.update { it?.copy(inputMode = mode, statusBanner = null) }
    }

    fun onDigitTap(digit: Int) {
        val state = _activeGame.value ?: return
        val cell = state.selectedCell
        if (cell == null) {
            // Tapping a keypad digit without a selected cell highlights all instances & marks of that digit
            _activeGame.value = state.copy(
                highlightedDigit = if (state.highlightedDigit == digit) null else digit
            )
            return
        }

        val game = state.game
        // If selected cell is a given, switch highlight cleanly to the tapped digit
        if (game.givens[cell] != 0) {
            val nextSelected = if (game.current.values[cell] == digit) cell else null
            _activeGame.value = state.copy(
                selectedCell = nextSelected,
                highlightedDigit = digit
            )
            return
        }

        val current = game.current
        val values = current.values.toMutableList()
        val corners = current.cornerMarks.toMutableList()
        val centers = current.centerMarks.toMutableList()
        val suppressed = current.suppressedCandidates.toMutableList()

        when (state.inputMode) {
            InputMode.DIGIT -> {
                val newDigit = if (values[cell] == digit) 0 else digit
                values[cell] = newDigit
                if (newDigit != 0) {
                    corners[cell] = 0
                    centers[cell] = 0
                    if (settings.value.autoRemoveMarks) {
                        val bitInv = SudokuUnits.bit(newDigit).inv()
                        for (peer in SudokuUnits.PEERS[cell]) {
                            corners[peer] = corners[peer] and bitInv
                            centers[peer] = centers[peer] and bitInv
                        }
                    }
                }
            }
            InputMode.CORNER -> {
                if (values[cell] != 0) {
                    val nextSelected = if (values[cell] == digit) cell else null
                    _activeGame.value = state.copy(
                        selectedCell = nextSelected,
                        highlightedDigit = digit
                    )
                    return
                }
                corners[cell] = corners[cell] xor SudokuUnits.bit(digit)
            }
            InputMode.CENTER -> {
                if (values[cell] != 0) {
                    val nextSelected = if (values[cell] == digit) cell else null
                    _activeGame.value = state.copy(
                        selectedCell = nextSelected,
                        highlightedDigit = digit
                    )
                    return
                }
                val bit = SudokuUnits.bit(digit)
                centers[cell] = centers[cell] xor bit
                // If user manually turns off a candidate, track it cleanly; if turned on, unsuppress it
                if ((centers[cell] and bit) != 0) {
                    suppressed[cell] = suppressed[cell] and bit.inv()
                }
            }
        }

        val nextSnap = BoardSnapshot(values, corners, centers, suppressed)
        commitBoardMutation(
            state = state,
            nextSnap = nextSnap,
            nextHighlight = digit
        )
    }

    fun eraseSelectedCell() {
        val state = _activeGame.value ?: return
        val cell = state.selectedCell ?: return
        val game = state.game
        if (game.givens[cell] != 0) return

        val cur = game.current
        if (cur.values[cell] == 0 && cur.cornerMarks[cell] == 0 && cur.centerMarks[cell] == 0) return

        val values = cur.values.toMutableList()
        val corners = cur.cornerMarks.toMutableList()
        val centers = cur.centerMarks.toMutableList()
        if (values[cell] != 0) {
            values[cell] = 0
        } else {
            corners[cell] = 0
            centers[cell] = 0
        }
        commitBoardMutation(state, cur.copy(values = values, cornerMarks = corners, centerMarks = centers))
    }

    fun undo() {
        val state = _activeGame.value ?: return
        val game = state.game
        if (game.undoStack.isEmpty()) return
        val prev = game.undoStack.last()
        val updated = game.copy(
            current = prev,
            undoStack = game.undoStack.dropLast(1),
            redoStack = (game.redoStack + game.current).takeLast(60),
            lastPlayedEpochMs = System.currentTimeMillis()
        )
        _activeGame.value = state.copy(game = updated, activeHint = null, statusBanner = null)
        viewModelScope.launch { repository.upsertGame(updated) }
    }

    fun redo() {
        val state = _activeGame.value ?: return
        val game = state.game
        if (game.redoStack.isEmpty()) return
        val next = game.redoStack.last()
        val updated = game.copy(
            current = next,
            undoStack = (game.undoStack + game.current).takeLast(60),
            redoStack = game.redoStack.dropLast(1),
            lastPlayedEpochMs = System.currentTimeMillis()
        )
        _activeGame.value = state.copy(game = updated, activeHint = null, statusBanner = null)
        viewModelScope.launch { repository.upsertGame(updated) }
    }

    enum class FastFillScope { SNYDER_BOX, SNYDER_ALL, ROW, COL, BOX, ALL, CLEAR_ALL }

    fun fastFillCandidates(scope: FastFillScope) {
        val state = _activeGame.value ?: return
        val game = state.game
        if (scope == FastFillScope.CLEAR_ALL) {
            val hasAnyMarks = game.current.cornerMarks.any { it != 0 } || game.current.centerMarks.any { it != 0 }
            if (hasAnyMarks) {
                commitBoardMutation(
                    state,
                    game.current.copy(
                        cornerMarks = List(81) { 0 },
                        centerMarks = List(81) { 0 }
                    )
                )
            }
            return
        }

        val solverGrid = game.toSolverGrid()

        if (scope == FastFillScope.SNYDER_BOX || scope == FastFillScope.SNYDER_ALL) {
            val snyderAll = SudokuUnits.computeSnyderMarks(solverGrid.values, solverGrid.candidates)
            val targetCells: List<Int> = if (scope == FastFillScope.SNYDER_BOX) {
                val cell = state.selectedCell ?: return
                SudokuUnits.BOX_CELLS[SudokuUnits.boxOf(cell)].toList()
            } else {
                (0 until 81).toList()
            }
            val corners = game.current.cornerMarks.toMutableList()
            var changed = false
            for (cell in targetCells) {
                if (game.current.values[cell] == 0) {
                    val mark = snyderAll[cell]
                    if (corners[cell] != mark) {
                        corners[cell] = mark
                        changed = true
                    }
                }
            }
            if (changed) {
                commitBoardMutation(state, game.current.copy(cornerMarks = corners))
            }
            return
        }

        val targetCells: List<Int> = when (scope) {
            FastFillScope.ALL -> (0 until 81).toList()
            FastFillScope.ROW -> {
                val cell = state.selectedCell ?: return
                SudokuUnits.ROW_CELLS[SudokuUnits.rowOf(cell)].toList()
            }
            FastFillScope.COL -> {
                val cell = state.selectedCell ?: return
                SudokuUnits.COL_CELLS[SudokuUnits.colOf(cell)].toList()
            }
            FastFillScope.BOX -> {
                val cell = state.selectedCell ?: return
                SudokuUnits.BOX_CELLS[SudokuUnits.boxOf(cell)].toList()
            }
            else -> return
        }
        val centers = game.current.centerMarks.toMutableList()
        var changed = false
        for (cell in targetCells) {
            if (game.current.values[cell] == 0) {
                val legal = solverGrid.candidates[cell]
                if (centers[cell] != legal) {
                    centers[cell] = legal
                    changed = true
                }
            }
        }
        if (changed) {
            commitBoardMutation(state, game.current.copy(centerMarks = centers))
        }
    }

    private fun commitBoardMutation(
        state: ActiveGameUiState,
        nextSnap: BoardSnapshot,
        nextHighlight: Int? = state.highlightedDigit,
        incrementHints: Boolean = false
    ) {
        val game = state.game
        val isSolved = nextSnap.values == game.solution
        val updated = game.copy(
            current = nextSnap,
            undoStack = (game.undoStack + game.current).takeLast(60),
            redoStack = emptyList(),
            hintsUsed = game.hintsUsed + if (incrementHints) 1 else 0,
            isCompleted = isSolved,
            lastPlayedEpochMs = System.currentTimeMillis()
        )
        _activeGame.value = state.copy(
            game = updated,
            highlightedDigit = nextHighlight,
            activeHint = null,
            statusBanner = null,
            showSolvedDialog = isSolved
        )
        viewModelScope.launch { repository.upsertGame(updated) }
    }

    fun dismissSolvedDialog() {
        _activeGame.update { it?.copy(showSolvedDialog = false) }
    }

    // -------------------------------------------------------------------------
    // PROGRESSIVE NON-SPOILER SMART HINT SYSTEM
    // -------------------------------------------------------------------------

    fun requestSmartHint() {
        val state = _activeGame.value ?: return
        val game = state.game
        if (game.isCompleted) return

        // Check if any user-entered digit contradicts the unique solution (without revealing the right digit!)
        val wrongCells = (0 until 81).filter { idx ->
            val v = game.current.values[idx]
            v != 0 && v != game.solution[idx]
        }
        if (wrongCells.isNotEmpty()) {
            _activeGame.value = state.copy(
                selectedCell = wrongCells.first(),
                statusBanner = "At least one placed digit (${SudokuUnits.cellName(wrongCells.first())}) contradicts the unique solution. Undo or fix it before asking for a logical hint."
            )
            return
        }

        val grid = game.toSolverGrid()
        val solverSettings = SolverSettings(allowUniqueRectangle = settings.value.allowUniqueRectangle)
        val step = LogicalSolver.findNextStep(grid, solverSettings)
        if (step == null) {
            _activeGame.value = state.copy(
                statusBanner = "No step found within the currently enabled pure-logic techniques. Try enabling Unique Rectangle in Settings or double-checking candidate marks."
            )
            return
        }

        _activeGame.value = state.copy(
            activeHint = HintUiState(step = step, level = 1),
            highlightedDigit = step.focusDigits.firstOrNull(),
            statusBanner = null
        )
    }

    fun advanceHintToProof() {
        _activeGame.update { state ->
            val hint = state?.activeHint ?: return@update state
            state.copy(activeHint = hint.copy(level = 2))
        }
    }

    fun dismissHint() {
        _activeGame.update { it?.copy(activeHint = null) }
    }

    fun applyHintStep() {
        val state = _activeGame.value ?: return
        val hint = state.activeHint ?: return
        val step = hint.step
        val game = state.game
        val cur = game.current

        val values = cur.values.toMutableList()
        val corners = cur.cornerMarks.toMutableList()
        val centers = cur.centerMarks.toMutableList()
        val suppressed = cur.suppressedCandidates.toMutableList()

        step.placement?.let { (cell, digit) ->
            values[cell] = digit
            corners[cell] = 0
            centers[cell] = 0
            val bitInv = SudokuUnits.bit(digit).inv()
            if (settings.value.autoRemoveMarks) {
                for (peer in SudokuUnits.PEERS[cell]) {
                    corners[peer] = corners[peer] and bitInv
                    centers[peer] = centers[peer] and bitInv
                }
            }
        }

        for ((cell, elimDigits) in step.eliminations) {
            val elimMask = SudokuUnits.digitsToMask(elimDigits)
            suppressed[cell] = suppressed[cell] or elimMask
            if (centers[cell] != 0) {
                centers[cell] = centers[cell] and elimMask.inv()
            }
            corners[cell] = corners[cell] and elimMask.inv()
        }

        commitBoardMutation(
            state = state,
            nextSnap = BoardSnapshot(values, corners, centers, suppressed),
            nextHighlight = step.focusDigits.firstOrNull(),
            incrementHints = true
        )
    }

    // -------------------------------------------------------------------------
    // TECHNIQUE PRACTICE & DRILLS
    // -------------------------------------------------------------------------

    fun startTechniqueDrill(technique: Technique, onReady: () -> Unit) {
        launchDrill(
            technique = technique,
            isMixed = false,
            mixedPool = listOf(technique),
            previousStreak = 0,
            onReady = onReady
        )
    }

    fun startMixedDrill(pool: List<Technique> = Technique.ALL_IN_ORDER, onReady: () -> Unit) {
        val effectivePool = pool.ifEmpty { Technique.ALL_IN_ORDER }
        val chosen = effectivePool.random()
        launchDrill(
            technique = chosen,
            isMixed = true,
            mixedPool = effectivePool,
            previousStreak = 0,
            onReady = onReady
        )
    }

    fun nextDrill() {
        val current = _activeDrill.value ?: return
        val nextTech = if (current.isMixedMode) {
            current.mixedPool.random()
        } else {
            current.drill.technique
        }
        launchDrill(
            technique = nextTech,
            isMixed = current.isMixedMode,
            mixedPool = current.mixedPool,
            previousStreak = current.sessionStreak,
            onReady = {}
        )
    }

    private fun launchDrill(
        technique: Technique,
        isMixed: Boolean,
        mixedPool: List<Technique>,
        previousStreak: Int,
        onReady: () -> Unit
    ) {
        _isGenerating.value = true
        viewModelScope.launch {
            val drill = withContext(Dispatchers.Default) {
                PuzzleGenerator.generateDrill(technique)
            }
            val step = drill.expectedStep
            val defaultMode = settings.value.drillNotationMode
            _activeDrill.value = DrillUiState(
                drill = drill,
                activeStep = step,
                lockedToActiveStep = false,
                notationMode = defaultMode,
                isMixedMode = isMixed,
                mixedPool = mixedPool,
                currentValues = drill.initialValues.toList(),
                currentCandidates = drill.initialCandidates.toList(),
                remainingEliminations = step.eliminations.mapValues { it.value.toSet() },
                selectedCell = null,
                highlightedDigit = if (defaultMode != NotationMode.OFF) step.focusDigits.firstOrNull() else null,
                hintLevel = 0,
                feedback = null,
                completed = false,
                mistakeMade = false,
                sessionStreak = previousStreak
            )
            _isGenerating.value = false
            onReady()
        }
    }

    fun cycleDrillNotationMode() {
        _activeDrill.update { state ->
            state ?: return@update null
            val next = when (state.notationMode) {
                NotationMode.OFF -> NotationMode.SNYDER
                NotationMode.SNYDER -> NotationMode.FULL
                NotationMode.FULL -> NotationMode.OFF
            }
            state.copy(notationMode = next)
        }
    }

    fun selectDrillCell(cell: Int) {
        _activeDrill.update { state ->
            state ?: return@update null
            val v = state.currentValues[cell]
            state.copy(
                selectedCell = cell,
                highlightedDigit = if (v in 1..9) v else state.highlightedDigit,
                highlightDigitHouses = true
            )
        }
    }

    fun onDrillDigitAction(digit: Int) {
        val state = _activeDrill.value ?: return
        if (state.completed) return
        val cell = state.selectedCell
        if (cell == null) {
            val nextDigit = if (state.highlightedDigit == digit && state.highlightDigitHouses) null else digit
            _activeDrill.value = state.copy(
                highlightedDigit = nextDigit,
                highlightDigitHouses = nextDigit != null
            )
            return
        }

        val activeStep = state.activeStep
        val targetTech = state.drill.technique

        if (activeStep.isPlacement) {
            // Check EVERY valid instance of the target technique on this board!
            val matched = state.drill.allValidSteps.firstOrNull { it.placement == (cell to digit) }
            if (matched != null) {
                val nextValues = state.currentValues.toMutableList().apply { this[cell] = digit }
                val nextCands = state.currentCandidates.toMutableList().apply { this[cell] = 0 }
                val cleanSuccess = !state.mistakeMade && state.hintLevel < 2
                val nextStreak = if (cleanSuccess) state.sessionStreak + 1 else 0
                _activeDrill.value = state.copy(
                    activeStep = matched,
                    currentValues = nextValues,
                    currentCandidates = nextCands,
                    completed = true,
                    sessionStreak = nextStreak,
                    feedback = DrillFeedback.Correct("Spot on! ${matched.explanation}")
                )
                viewModelScope.launch { repository.recordDrillResult(matched.technique, cleanSuccess) }
                return
            }

            // In Mixed Drill mode, also accept any other valid Single currently on the board
            val currentGrid = SolverGrid(state.currentValues.toIntArray(), state.currentCandidates.toIntArray())
            val otherSingleMatch = listOf(
                Technique.FULL_HOUSE,
                Technique.HIDDEN_SINGLE_BOX,
                Technique.HIDDEN_SINGLE_LINE,
                Technique.NAKED_SINGLE
            ).firstNotNullOfOrNull { tech ->
                LogicalSolver.findAllStepsOfTechnique(currentGrid, tech)
                    .firstOrNull { it.placement == (cell to digit) }
            }

            if (state.isMixedMode && otherSingleMatch != null) {
                val nextValues = state.currentValues.toMutableList().apply { this[cell] = digit }
                val nextCands = state.currentCandidates.toMutableList().apply { this[cell] = 0 }
                val cleanSuccess = !state.mistakeMade && state.hintLevel < 2
                val nextStreak = if (cleanSuccess) state.sessionStreak + 1 else 0
                _activeDrill.value = state.copy(
                    activeStep = otherSingleMatch,
                    currentValues = nextValues,
                    currentCandidates = nextCands,
                    completed = true,
                    sessionStreak = nextStreak,
                    feedback = DrillFeedback.Correct("Nice find (${otherSingleMatch.technique.shortName})! ${otherSingleMatch.explanation}")
                )
                viewModelScope.launch { repository.recordDrillResult(otherSingleMatch.technique, cleanSuccess) }
                return
            }

            // If the digit IS genuinely true for that cell (just a different technique!), don't penalize!
            if (state.drill.solution[cell] == digit) {
                val foundName = otherSingleMatch?.technique?.shortName ?: "another deduction"
                val goalHint = when (targetTech) {
                    Technique.FULL_HOUSE -> "a row, column, or box with only 1 empty cell left"
                    Technique.HIDDEN_SINGLE_BOX -> "a digit with only 1 spot left inside a 3×3 box"
                    Technique.HIDDEN_SINGLE_LINE -> "a digit with only 1 spot left in a row or column"
                    Technique.NAKED_SINGLE -> "a cell with only 1 legal candidate left"
                    else -> targetTech.displayName
                }
                _activeDrill.value = state.copy(
                    feedback = DrillFeedback.TrueButDifferentTechnique(
                        "${SudokuUnits.cellName(cell)} = $digit is actually right ($foundName)! For this ${targetTech.shortName} drill, look for $goalHint."
                    )
                )
                return
            }

            // Genuinely wrong digit for this cell
            _activeDrill.value = state.copy(
                mistakeMade = true,
                feedback = DrillFeedback.Incorrect(
                    "${SudokuUnits.cellName(cell)} cannot be $digit. Try another spot or tap Nudge for a region clue."
                )
            )
        } else {
            // Elimination drill: user taps the candidate digit to eliminate in the selected cell
            if (state.currentValues[cell] != 0 || !SudokuUnits.hasDigit(state.currentCandidates[cell], digit)) {
                _activeDrill.value = state.copy(
                    highlightedDigit = digit,
                    feedback = DrillFeedback.TrueButDifferentTechnique(
                        "${SudokuUnits.cellName(cell)} doesn't contain candidate $digit."
                    )
                )
                return
            }

            // Match against locked activeStep (if partway through a multi-elim pattern) OR ANY valid step of the technique!
            val matchedStep: LogicalStep?
            val remainingMap: Map<Int, Set<Int>>
            if (state.lockedToActiveStep) {
                val expectedInCell = state.remainingEliminations[cell]
                if (expectedInCell != null && digit in expectedInCell) {
                    matchedStep = activeStep
                    remainingMap = state.remainingEliminations
                } else {
                    matchedStep = null
                    remainingMap = state.remainingEliminations
                }
            } else {
                val hit = state.drill.allValidSteps.firstOrNull { step ->
                    step.eliminations[cell]?.contains(digit) == true
                }
                matchedStep = hit
                remainingMap = hit?.eliminations?.mapValues { it.value.toSet() } ?: state.remainingEliminations
            }

            if (matchedStep != null) {
                val updatedCands = state.currentCandidates.toMutableList()
                updatedCands[cell] = updatedCands[cell] and SudokuUnits.bit(digit).inv()

                val updatedRemaining = remainingMap.toMutableMap()
                val leftInCell = (updatedRemaining[cell].orEmpty()) - digit
                if (leftInCell.isEmpty()) updatedRemaining.remove(cell) else updatedRemaining[cell] = leftInCell

                if (updatedRemaining.isEmpty()) {
                    val cleanSuccess = !state.mistakeMade && state.hintLevel < 2
                    val nextStreak = if (cleanSuccess) state.sessionStreak + 1 else 0
                    _activeDrill.value = state.copy(
                        activeStep = matchedStep,
                        lockedToActiveStep = true,
                        currentCandidates = updatedCands,
                        remainingEliminations = emptyMap(),
                        completed = true,
                        sessionStreak = nextStreak,
                        feedback = DrillFeedback.Correct("Nailed the ${matchedStep.technique.shortName}! ${matchedStep.explanation}")
                    )
                    viewModelScope.launch { repository.recordDrillResult(matchedStep.technique, cleanSuccess) }
                } else {
                    val remainingCount = updatedRemaining.values.sumOf { it.size }
                    _activeDrill.value = state.copy(
                        activeStep = matchedStep,
                        lockedToActiveStep = true,
                        currentCandidates = updatedCands,
                        remainingEliminations = updatedRemaining,
                        feedback = DrillFeedback.Partial(
                            "Nice elimination! Removed $digit from ${SudokuUnits.cellName(cell)} — $remainingCount more elimination${if (remainingCount == 1) "" else "s"} left in this pattern."
                        )
                    )
                }
            } else if (state.drill.solution[cell] == digit) {
                // User tried to eliminate the TRUE solution digit!
                _activeDrill.value = state.copy(
                    mistakeMade = true,
                    feedback = DrillFeedback.Incorrect(
                        "Careful — ${SudokuUnits.cellName(cell)} actually needs digit $digit in the solution, so it can't be eliminated!"
                    )
                )
            } else {
                // Candidate is false in final solution, just not eliminated by the drilled technique
                _activeDrill.value = state.copy(
                    feedback = DrillFeedback.TrueButDifferentTechnique(
                        "Candidate $digit in ${SudokuUnits.cellName(cell)} isn't eliminated by this ${if (state.isMixedMode) "pattern" else targetTech.shortName} yet. Keep scanning or tap Nudge!"
                    )
                )
            }
        }
    }

    fun advanceDrillHint() {
        val state = _activeDrill.value ?: return
        if (state.completed) return
        val nextLevel = (state.hintLevel + 1).coerceAtMost(2)
        _activeDrill.value = state.copy(
            hintLevel = nextLevel,
            highlightedDigit = state.activeStep.focusDigits.firstOrNull()
        )
    }

    fun revealDrillSolution() {
        val state = _activeDrill.value ?: return
        if (state.completed) return
        val step = state.activeStep
        val nextValues = state.currentValues.toMutableList()
        val nextCands = state.currentCandidates.toMutableList()
        step.placement?.let { (c, d) ->
            nextValues[c] = d
            nextCands[c] = 0
        }
        for ((c, digits) in step.eliminations) {
            nextCands[c] = nextCands[c] and SudokuUnits.digitsToMask(digits).inv()
        }
        _activeDrill.value = state.copy(
            currentValues = nextValues,
            currentCandidates = nextCands,
            remainingEliminations = emptyMap(),
            hintLevel = 2,
            completed = true,
            mistakeMade = true,
            sessionStreak = 0,
            feedback = DrillFeedback.Correct("Revealed: ${step.explanation}")
        )
        viewModelScope.launch { repository.recordDrillResult(step.technique, success = false) }
    }

    // -------------------------------------------------------------------------
    // PAPER RESCUE / IMPORT
    // -------------------------------------------------------------------------

    fun selectImportCell(cell: Int) {
        _importState.update { it.copy(selectedCell = cell) }
    }

    fun setImportEntryRole(role: ImportEntryRole) {
        _importState.update { it.copy(entryRole = role) }
    }

    fun setImportTitle(title: String) {
        _importState.update { it.copy(title = title) }
    }

    fun onImportDigitTap(digit: Int) {
        val state = _importState.value
        val cell = state.selectedCell ?: 0
        val givens = state.givens.toMutableList()
        val userDigits = state.userDigits.toMutableList()
        when (state.entryRole) {
            ImportEntryRole.GIVEN -> {
                givens[cell] = if (givens[cell] == digit) 0 else digit
                if (givens[cell] != 0) userDigits[cell] = 0
            }
            ImportEntryRole.USER_PROGRESS -> {
                if (givens[cell] != 0) return
                userDigits[cell] = if (userDigits[cell] == digit) 0 else digit
            }
        }
        _importState.update { it.copy(selectedCell = cell) }
        updateImportGrid(givens = givens, userDigits = userDigits, syncPasteText = true)
    }

    fun eraseImportCell() {
        val state = _importState.value
        val cell = state.selectedCell ?: return
        val givens = state.givens.toMutableList()
        val userDigits = state.userDigits.toMutableList()
        givens[cell] = 0
        userDigits[cell] = 0
        updateImportGrid(givens = givens, userDigits = userDigits, syncPasteText = true)
    }

    fun clearImportGrid() {
        importValidationJob?.cancel()
        importValidationJob = null
        _importState.value = ImportUiState()
    }

    fun onImportPasteChange(text: String) {
        val cleaned = text.filter { it in '0'..'9' || it == '.' || it == '-' || it == '_' || it == '*' }
        if (text.isBlank()) {
            importValidationJob?.cancel()
            importValidationJob = null
            _importState.update {
                it.copy(
                    givens = List(81) { 0 },
                    userDigits = List(81) { 0 },
                    pasteText = "",
                    pasteError = null,
                    validation = null,
                    progressConflictCells = emptySet(),
                    isValidating = false
                )
            }
            return
        }

        val parsed = List(81) { i ->
            if (i < cleaned.length) {
                val ch = cleaned[i]
                if (ch in '1'..'9') ch - '0' else 0
            } else {
                0
            }
        }
        val errorMsg = when {
            cleaned.length == 81 -> null
            cleaned.length < 81 -> "${cleaned.length}/81 cells recognized — enter ${81 - cleaned.length} more (use 0, ., -, or _ for blanks)"
            else -> "${cleaned.length}/81 cells — remove ${cleaned.length - 81} extra character(s)"
        }
        _importState.update { it.copy(pasteText = text, pasteError = errorMsg) }
        updateImportGrid(
            givens = parsed,
            userDigits = List(81) { 0 },
            syncPasteText = false,
            allowUniqueLaunch = cleaned.length == 81
        )
    }

    private fun hasDirectConflict(values: IntArray): Boolean {
        for (cell in 0 until 81) {
            val d = values[cell]
            if (d == 0) continue
            for (peer in SudokuUnits.PEERS[cell]) {
                if (values[peer] == d) return true
            }
        }
        return false
    }

    private fun updateImportGrid(
        givens: List<Int>,
        userDigits: List<Int>,
        syncPasteText: Boolean = true,
        allowUniqueLaunch: Boolean = true
    ) {
        importValidationJob?.cancel()
        val combined = IntArray(81) { i -> if (givens[i] != 0) givens[i] else userDigits[i] }
        val nonZeroCount = combined.count { it != 0 }
        val syncedPaste = if (syncPasteText) {
            if (nonZeroCount == 0) "" else combined.joinToString("") { if (it == 0) "." else it.toString() }
        } else {
            _importState.value.pasteText
        }

        if (nonZeroCount == 0) {
            _importState.update {
                it.copy(
                    givens = givens,
                    userDigits = userDigits,
                    pasteText = syncedPaste,
                    pasteError = if (syncPasteText) null else it.pasteError,
                    validation = null,
                    progressConflictCells = emptySet(),
                    isValidating = false
                )
            }
            return
        }

        // Fast O(81) duplicate check before any backtracking
        val givensArr = givens.toIntArray()
        val givensCount = givensArr.count { it != 0 }
        if (nonZeroCount < 17) {
            val conflict = hasDirectConflict(combined)
            _importState.update {
                it.copy(
                    givens = givens,
                    userDigits = userDigits,
                    pasteText = syncedPaste,
                    pasteError = if (syncPasteText) null else it.pasteError,
                    validation = if (conflict) GridValidationResult.NoSolution else null,
                    progressConflictCells = emptySet(),
                    isValidating = false
                )
            }
            return
        }

        _importState.update {
            it.copy(
                givens = givens,
                userDigits = userDigits,
                pasteText = syncedPaste,
                pasteError = if (syncPasteText) null else it.pasteError,
                isValidating = true
            )
        }

        importValidationJob = viewModelScope.launch {
            val (result, progressConflicts) = withContext(Dispatchers.Default) {
                if (!allowUniqueLaunch) {
                    val conflict = hasDirectConflict(combined)
                    return@withContext (if (conflict) GridValidationResult.NoSolution else null) to emptySet()
                }
                // Validate Printed Givens first so Paper Rescue works even if Your Progress has a typo!
                if (givensCount >= 17) {
                    val givensCheck = UniquenessValidator.validate(givensArr)
                    if (givensCheck is GridValidationResult.UniqueSolution) {
                        val wrongProgress = (0 until 81).filter { idx ->
                            userDigits[idx] != 0 && userDigits[idx] != givensCheck.solution[idx]
                        }.toSet()
                        return@withContext givensCheck to wrongProgress
                    }
                    // If givens alone had multiple solutions, check combined in case user put some givens in Progress
                    if (givensCheck is GridValidationResult.MultipleSolutions && nonZeroCount > givensCount) {
                        return@withContext UniquenessValidator.validate(combined) to emptySet()
                    }
                    return@withContext givensCheck to emptySet()
                }
                UniquenessValidator.validate(combined) to emptySet()
            }
            _importState.update {
                it.copy(
                    validation = result,
                    progressConflictCells = progressConflicts,
                    isValidating = false
                )
            }
        }
    }

    fun launchImportedGame(openHintImmediately: Boolean, onReady: () -> Unit) {
        val state = _importState.value
        if (state.isLaunching || state.isValidating) return
        val valid = state.validation as? GridValidationResult.UniqueSolution ?: return
        val combined = List(81) { i -> if (state.givens[i] != 0) state.givens[i] else state.userDigits[i] }
        val givens = if (state.givens.any { it != 0 }) state.givens else combined
        _importState.update { it.copy(isLaunching = true) }
        viewModelScope.launch {
            val tier = withContext(Dispatchers.Default) {
                LogicalSolver.solveLogically(
                    givens.toIntArray(),
                    SolverSettings(allowUniqueRectangle = settings.value.allowUniqueRectangle)
                ).difficultyTier ?: DifficultyTier.EXPERT
            }
            val game = SavedGame(
                id = UUID.randomUUID().toString(),
                title = state.title.ifBlank { "Paper Rescue" },
                difficulty = tier,
                givens = givens,
                solution = valid.solution.toList(),
                current = BoardSnapshot(
                    values = combined,
                    cornerMarks = List(81) { 0 },
                    centerMarks = List(81) { 0 },
                    suppressedCandidates = List(81) { 0 }
                ),
                isImported = true,
                lastPlayedEpochMs = System.currentTimeMillis()
            )
            repository.upsertGame(game)
            _activeGame.value = ActiveGameUiState(game = game)
            _importState.update { it.copy(isLaunching = false) }
            onReady()
            if (openHintImmediately) {
                requestSmartHint()
            }
        }
    }

    // -------------------------------------------------------------------------
    // INTERACTIVE TECHNIQUE EXAMPLES (STANDARD + DIFFERENT + BACK HISTORY)
    // -------------------------------------------------------------------------

    fun openTechniqueExample(technique: Technique, onReady: () -> Unit) {
        if (_isGenerating.value) return
        _isGenerating.value = true
        viewModelScope.launch {
            val standard = withContext(Dispatchers.Default) {
                PuzzleGenerator.generateStandardExample(technique)
            }
            _activeExample.value = ExampleUiState(
                technique = technique,
                examples = listOf(standard),
                currentIndex = 0,
                stepStage = 0,
                notationMode = settings.value.drillNotationMode,
                selectedCell = null
            )
            _isGenerating.value = false
            onReady()
        }
    }

    fun nextOrDifferentExample() {
        val state = _activeExample.value ?: return
        if (state.hasNextCachedExample) {
            _activeExample.value = state.copy(
                currentIndex = state.currentIndex + 1,
                stepStage = 0,
                selectedCell = null
            )
            return
        }
        if (_isGenerating.value) return
        _isGenerating.value = true
        viewModelScope.launch {
            val fresh = withContext(Dispatchers.Default) {
                var candidate = PuzzleGenerator.generateDrill(state.technique)
                repeat(3) {
                    if (!candidate.initialValues.contentEquals(state.currentExample.initialValues)) {
                        return@withContext candidate
                    }
                    candidate = PuzzleGenerator.generateDrill(state.technique)
                }
                candidate
            }
            _activeExample.update { current ->
                current ?: return@update null
                val updated = current.examples + fresh
                current.copy(
                    examples = updated,
                    currentIndex = updated.lastIndex,
                    stepStage = 0,
                    selectedCell = null
                )
            }
            _isGenerating.value = false
        }
    }

    fun previousExample() {
        _activeExample.update { state ->
            state ?: return@update null
            if (!state.canGoPreviousExample) return@update state
            state.copy(
                currentIndex = state.currentIndex - 1,
                stepStage = 0,
                selectedCell = null
            )
        }
    }

    fun jumpToStandardExample() {
        _activeExample.update { state ->
            state ?: return@update null
            state.copy(
                currentIndex = 0,
                stepStage = 0,
                selectedCell = null
            )
        }
    }

    fun nextExampleStage() {
        _activeExample.update { state ->
            state ?: return@update null
            val maxStage = (state.stages.size - 1).coerceAtLeast(0)
            state.copy(stepStage = (state.stepStage + 1).coerceAtMost(maxStage))
        }
    }

    fun previousExampleStage() {
        _activeExample.update { state ->
            state ?: return@update null
            state.copy(stepStage = (state.stepStage - 1).coerceAtLeast(0))
        }
    }

    fun selectExampleCell(cell: Int) {
        _activeExample.update { state ->
            state ?: return@update null
            state.copy(selectedCell = if (state.selectedCell == cell) null else cell)
        }
    }

    fun cycleExampleNotationMode() {
        _activeExample.update { state ->
            state ?: return@update null
            val next = when (state.notationMode) {
                NotationMode.OFF -> NotationMode.SNYDER
                NotationMode.SNYDER -> NotationMode.FULL
                NotationMode.FULL -> NotationMode.OFF
            }
            state.copy(notationMode = next)
        }
    }

    // -------------------------------------------------------------------------
    // SETTINGS
    // -------------------------------------------------------------------------

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.updateSettings { it.copy(themeMode = mode) } }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(useDynamicColor = enabled) } }
    }

    fun setAutoRemoveMarks(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(autoRemoveMarks = enabled) } }
    }

    fun setHighlightConflicts(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(highlightConflicts = enabled) } }
    }

    fun setAllowUniqueRectangle(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(allowUniqueRectangle = enabled) } }
    }

    fun setDrillNotationMode(mode: NotationMode) {
        viewModelScope.launch { repository.updateSettings { it.copy(drillNotationMode = mode) } }
    }
}
