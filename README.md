<p align="center">
  <img src="assets/app-icon.png" alt="SudokuBeaver app icon" width="128" height="128" />
</p>

<h1 align="center">SudokuBeaver</h1>

A native Android Sudoku learning and practice app built with **Kotlin**, **Jetpack Compose**, and **Material 3** — zero ads, zero login walls, 100% offline.

SudokuBeaver helps classic Sudoku solvers learn advanced pure-logic techniques quickly, drill specific patterns on demand, and rescue paper puzzles with a progressive non-spoiler Smart Logic Coach.

## Features

- **Pure-Logic Deterministic Solver (`:domain`):**
  - 20 human-style logical techniques searched in strict difficulty order (zero guessing, zero brute-force hints):
    - **Singles:** Full House, Hidden Single (Box), Hidden Single (Row/Col), Naked Single
    - **Locked Candidates:** Pointing Pairs/Triples, Claiming (Box-Line Reduction)
    - **Subsets:** Locked Pairs/Triples, Naked Pairs & Triples, Hidden Pairs & Triples
    - **Expert & Master:** X-Wing, Skyscraper, Two-String Kite, Y-Wing (XY-Wing), Swordfish, XYZ-Wing, W-Wing, Simple Coloring (Color Wrap & Color Trap), Unique Rectangle Type 1 (optional toggle)
  - Fast MRV bitmask `UniquenessValidator` (capped at 2 solutions) strictly for validating generated and user-imported puzzles.
- **Play & Pick Up:** Multiple saved games with progress rings, timers, full undo/redo history, and 5 difficulty tiers calibrated strictly by hardest required logical technique (*Easy* → *Master*).
- **Paper-Friendly Notation:** Coexisting **Corner (Snyder)** and **Center (Cell Candidate)** marks, selective/all Fast Fill Candidates, digit highlighting, remaining digit counts, and optional conflict highlighting.
- **Progressive 3-Level Smart Hint Coach:**
  1. **Nudge** (highlights focus region only)
  2. **Pattern & Proof** (highlights locked cells + struck-through eliminations + 2-sentence explanation)
  3. **Apply Step** (applies that single deduction + one-tap *"Drill this technique"* shortcut)
- **Technique Drills & Spaced Review:** Pre-advanced boards that drop you directly into the exact moment a chosen technique fires, plus Mixed Interleaved Drills and per-technique mastery tracking.
- **Paper Rescue / Import:** Enter booklet puzzles via tap-to-fill 9×9 entry (Printed Givens vs. Your Progress) or 81-character string paste with instant uniqueness validation and immediate Smart Hint rescue.
- **Technique Library:** Concise visual micro-cards with schematic mini-diagrams, scan cues, and one-tap drills.
- **Material 3 Theming:** Curated editorial Light & deep slate Dark modes, Follow System toggle, and optional Android 12+ Material You Dynamic Color.

## Project Structure

- `:domain` — Pure Kotlin/JVM module containing the solver, uniqueness validator, puzzle/drill generators, and comprehensive JUnit test suite.
- `:app` — Native Android Jetpack Compose + Material 3 UI, ViewModel (`StateFlow`), Compose Navigation, and DataStore persistence.

## Building & Testing

```bash
# Run pure-logic domain unit tests (all 20 techniques, tiers, and drills)
./gradlew :domain:test

# Assemble debug APK
./gradlew :app:assembleDebug
```
