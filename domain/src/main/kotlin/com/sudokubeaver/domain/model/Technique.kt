package com.sudokubeaver.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DifficultyTier(
    val displayName: String,
    val subtitle: String,
    val rank: Int
) {
    EASY("Easy", "Full House & Singles", 1),
    MEDIUM("Medium", "Snyder & Locked Candidates", 2),
    HARD("Hard", "Hidden & Naked Subsets", 3),
    EXPERT("Expert", "X-Wing, Skyscraper, Kite & Y-Wing", 4),
    MASTER("Master", "Swordfish, XYZ/W-Wing & Coloring", 5)
}

@Serializable
enum class TechniqueCategory(val displayName: String) {
    SINGLES("Singles"),
    LOCKED_CANDIDATES("Locked Candidates"),
    SUBSETS("Subsets"),
    FISH("Fish"),
    CHAINS("Single-Digit Chains"),
    WINGS("Wings"),
    UNIQUENESS("Uniqueness")
}

@Serializable
enum class Technique(
    val displayName: String,
    val shortName: String,
    val tier: DifficultyTier,
    val category: TechniqueCategory,
    val isPlacement: Boolean,
    val oneSentenceRule: String,
    val scanCue: String
) {
    FULL_HOUSE(
        displayName = "Full House (Last Digit)",
        shortName = "Full House",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "When 8 cells in a row, column, or box are filled, the last empty cell must hold the one missing digit.",
        scanCue = "Look for any row, column, or box with just 1 empty square left."
    ),
    HIDDEN_SINGLE_BOX(
        displayName = "Hidden Single (Box)",
        shortName = "Hidden Single (Box)",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "If a digit can only fit in 1 cell inside a 3×3 box, place it there — no other options in that cell matter.",
        scanCue = "Scan one digit at a time across boxes. With Snyder marks, if one of your 2 marks gets blocked, the other is forced."
    ),
    HIDDEN_SINGLE_LINE(
        displayName = "Hidden Single (Row / Column)",
        shortName = "Hidden Single (Line)",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "If a digit only has 1 legal spot left in a row or column, it must go there.",
        scanCue = "Check nearly full rows and columns (2–4 empty squares) for a missing digit that is blocked everywhere else."
    ),
    NAKED_SINGLE(
        displayName = "Naked Single",
        shortName = "Naked Single",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "When all 8 other digits already appear in a cell's row, column, or box, only 1 digit is left for that cell.",
        scanCue = "Check an empty cell where a busy row, column, and box cross — count 1 to 9 to see which single digit is missing."
    ),
    POINTING_PAIR_TRIPLE(
        displayName = "Pointing Pair / Triple",
        shortName = "Pointing",
        tier = DifficultyTier.MEDIUM,
        category = TechniqueCategory.LOCKED_CANDIDATES,
        isPlacement = false,
        oneSentenceRule = "If a digit inside a 3×3 box can only sit in one row or column, remove that digit from the rest of that row or column.",
        scanCue = "Classic Snyder move: spot 2 Snyder marks in a box that line up horizontally or vertically — they point out and clear that line."
    ),
    CLAIMING_BOX_LINE(
        displayName = "Claiming (Box-Line Reduction)",
        shortName = "Claiming",
        tier = DifficultyTier.MEDIUM,
        category = TechniqueCategory.LOCKED_CANDIDATES,
        isPlacement = false,
        oneSentenceRule = "If a digit in a row or column can only fit inside one 3×3 box, remove it from the other cells of that box.",
        scanCue = "Check a row or column where a missing digit can only land inside one box — that line claims the digit for that box."
    ),
    LOCKED_PAIR_TRIPLE(
        displayName = "Locked Pair / Triple",
        shortName = "Locked Subset",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "When 2 or 3 aligned cells inside a box share the exact same 2 or 3 options, remove those digits from both the box and the line.",
        scanCue = "Look for 2 or 3 cells in a row or column inside the same box that only allow the same small set of digits."
    ),
    NAKED_PAIR(
        displayName = "Naked Pair",
        shortName = "Naked Pair",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "If 2 cells in the same row, column, or box can only be the same 2 digits, no other cell in that group can be either digit.",
        scanCue = "Look for two cells in the same row, column, or box that both have only the same 2 options."
    ),
    HIDDEN_PAIR(
        displayName = "Hidden Pair",
        shortName = "Hidden Pair",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "If 2 digits can only fit in the exact same 2 cells of a row, column, or box, clear all other options from those 2 cells.",
        scanCue = "Great with Snyder notation: when two different digits share the exact same 2 Snyder cells in a box, those cells can't hold anything else."
    ),
    NAKED_TRIPLE(
        displayName = "Naked Triple",
        shortName = "Naked Triple",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "If 3 cells in a row, column, or box only contain options from the same 3 digits, remove those 3 digits from all other cells in that group.",
        scanCue = "In a row, column, or box with 4–6 empty cells, look for 3 cells whose options all come from just 3 digits."
    ),
    HIDDEN_TRIPLE(
        displayName = "Hidden Triple",
        shortName = "Hidden Triple",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "If 3 digits can only fit into the same 3 cells of a row, column, or box, remove every other option from those 3 cells.",
        scanCue = "Check crowded boxes or lines where 3 missing digits are squeezed into the same 3 squares."
    ),
    X_WING(
        displayName = "X-Wing",
        shortName = "X-Wing",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.FISH,
        isPlacement = false,
        oneSentenceRule = "If a digit only has 2 spots in two different rows and they line up in the same two columns, remove it from the rest of those columns (and vice versa).",
        scanCue = "Highlight one digit and look for two rows (or two columns) that each have only 2 spots forming a rectangle."
    ),
    SKYSCRAPER(
        displayName = "Skyscraper",
        shortName = "Skyscraper",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.CHAINS,
        isPlacement = false,
        oneSentenceRule = "Two rows (or columns) with 2 spots each for a digit that line up on one side force at least one of the two uneven ends to hold that digit — removing it from any cell seeing both ends.",
        scanCue = "Like an X-Wing where one side is slightly off: check any cell that can see both uneven corners."
    ),
    TWO_STRING_KITE(
        displayName = "Two-String Kite",
        shortName = "2-String Kite",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.CHAINS,
        isPlacement = false,
        oneSentenceRule = "A 2-spot row and a 2-spot column for the same digit that meet in one box force at least one outer end to hold that digit — removing it where those ends cross.",
        scanCue = "Highlight one digit and look for a box holding one end of a 2-spot row and one end of a 2-spot column."
    ),
    Y_WING(
        displayName = "Y-Wing (XY-Wing)",
        shortName = "Y-Wing",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.WINGS,
        isPlacement = false,
        oneSentenceRule = "A 2-option hinge cell (A/B) that sees two 2-option wings (A/C and B/C) guarantees one wing is C — so any cell seeing both wings can't be C.",
        scanCue = "Pick a cell with 2 options (A/B) and look for two 2-option neighbors (A/C and B/C) that share a third digit C."
    ),
    SWORDFISH(
        displayName = "Swordfish",
        shortName = "Swordfish",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.FISH,
        isPlacement = false,
        oneSentenceRule = "If a digit in 3 rows only fits into the same 3 columns (2–3 spots per row), remove that digit from all other cells in those 3 columns (and vice versa).",
        scanCue = "Highlight one digit and look for 3 rows (or columns) whose spots all line up in the same 3 cross-lines."
    ),
    XYZ_WING(
        displayName = "XYZ-Wing",
        shortName = "XYZ-Wing",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.WINGS,
        isPlacement = false,
        oneSentenceRule = "A 3-option hinge cell (A/B/C) seeing two 2-option wings (A/C and B/C) forces C into one of the three cells — removing C from any cell seeing all three.",
        scanCue = "Check a 3-option cell inside a box that sees one 2-option wing in the same box and another along a row or column."
    ),
    W_WING(
        displayName = "W-Wing",
        shortName = "W-Wing",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.WINGS,
        isPlacement = false,
        oneSentenceRule = "Two identical 2-option cells (A/B) connected by a 2-spot line for A can't both be A, so at least one must be B — removing B from any cell seeing both.",
        scanCue = "Spot two identical 2-option cells (like 4/7) and check if a 2-spot row, column, or box bridges one of their digits."
    ),
    SIMPLE_COLORING(
        displayName = "Simple Coloring",
        shortName = "Coloring",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.CHAINS,
        isPlacement = false,
        oneSentenceRule = "Follow a chain of 2-spot links for one digit using two alternating colors: any cell seeing both colors can't hold it, and if two same-colored cells see each other, that whole color is false.",
        scanCue = "Highlight one digit and trace chains where the digit only has 2 spots in a row, column, or box."
    ),
    UNIQUE_RECTANGLE_TYPE_1(
        displayName = "Unique Rectangle (Type 1)",
        shortName = "UR Type 1",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.UNIQUENESS,
        isPlacement = false,
        oneSentenceRule = "If 3 corners of a rectangle across 2 boxes hold only the same 2 digits (A/B) and the 4th corner has extra options, remove A and B from that 4th corner so the puzzle stays uniquely solvable.",
        scanCue = "Spot 3 matching 2-option cells forming three corners of a rectangle across two boxes."
    );

    companion object {
        val ALL_IN_ORDER: List<Technique> = entries.toList()
    }
}
