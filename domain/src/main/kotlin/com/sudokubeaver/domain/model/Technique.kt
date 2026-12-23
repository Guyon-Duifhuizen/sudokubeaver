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
        oneSentenceRule = "When eight cells of a row, column, or box are filled, the remaining empty cell must hold the single missing digit.",
        scanCue = "Scan rows, columns, and boxes with only 1 empty cell left."
    ),
    HIDDEN_SINGLE_BOX(
        displayName = "Hidden Single (Box)",
        shortName = "Hidden Single (Box)",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "If a digit can only fit in one cell inside a 3×3 box, that cell must contain that digit regardless of its other candidates.",
        scanCue = "Cross-hatch a digit across bands and stacks, checking boxes with 2–4 open spots."
    ),
    HIDDEN_SINGLE_LINE(
        displayName = "Hidden Single (Row / Column)",
        shortName = "Hidden Single (Line)",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "If a digit has only one legal cell left in a row or column, it must be placed there.",
        scanCue = "Check nearly full rows and columns (2–4 empty cells) for missing digits."
    ),
    NAKED_SINGLE(
        displayName = "Naked Single",
        shortName = "Naked Single",
        tier = DifficultyTier.EASY,
        category = TechniqueCategory.SINGLES,
        isPlacement = true,
        oneSentenceRule = "When all eight other digits already appear in a cell's row, column, or box, only one candidate remains for that cell.",
        scanCue = "Look at empty cells where a busy row, column, and box intersect."
    ),
    POINTING_PAIR_TRIPLE(
        displayName = "Pointing Pair / Triple",
        shortName = "Pointing",
        tier = DifficultyTier.MEDIUM,
        category = TechniqueCategory.LOCKED_CANDIDATES,
        isPlacement = false,
        oneSentenceRule = "When all candidates for a digit inside a 3×3 box lie on one row or column, that digit can be eliminated from the rest of that line.",
        scanCue = "Look for 2-spot Snyder corner marks in a box that align horizontally or vertically."
    ),
    CLAIMING_BOX_LINE(
        displayName = "Claiming (Box-Line Reduction)",
        shortName = "Claiming",
        tier = DifficultyTier.MEDIUM,
        category = TechniqueCategory.LOCKED_CANDIDATES,
        isPlacement = false,
        oneSentenceRule = "When all candidates for a digit in a row or column fall inside a single 3×3 box, remove that digit from the rest of that box.",
        scanCue = "Scan rows and columns where a missing digit is confined to one box chute."
    ),
    LOCKED_PAIR_TRIPLE(
        displayName = "Locked Pair / Triple",
        shortName = "Locked Subset",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "When two or three cells share the same two or three candidates and sit inside both a box and a line, eliminate those digits from both the box and the line.",
        scanCue = "Watch 2–3 aligned cells inside a box chute that share identical pencil marks."
    ),
    NAKED_PAIR(
        displayName = "Naked Pair",
        shortName = "Naked Pair",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "When two cells in the same house contain only the exact same two candidates, those two digits cannot appear anywhere else in that house.",
        scanCue = "Spot matching bivalue cells inside a tight row, column, or box."
    ),
    HIDDEN_PAIR(
        displayName = "Hidden Pair",
        shortName = "Hidden Pair",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "When two digits only appear in the exact same two cells of a house, all other candidates can be stripped from those two cells.",
        scanCue = "Use 2-spot Snyder marks in a box: two digits sharing the exact same two corners form a Hidden Pair."
    ),
    NAKED_TRIPLE(
        displayName = "Naked Triple",
        shortName = "Naked Triple",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "When three cells in a house contain candidates drawn exclusively from three digits, remove those three digits from all other cells in that house.",
        scanCue = "Look in houses with 4–6 empty cells for three cells with 2 or 3 candidates each sharing 3 total digits."
    ),
    HIDDEN_TRIPLE(
        displayName = "Hidden Triple",
        shortName = "Hidden Triple",
        tier = DifficultyTier.HARD,
        category = TechniqueCategory.SUBSETS,
        isPlacement = false,
        oneSentenceRule = "When three digits are restricted to the exact same three cells of a house, remove all other candidates from those three cells.",
        scanCue = "Check crowded boxes or lines where 3 missing digits can only fit into 3 shared cells."
    ),
    X_WING(
        displayName = "X-Wing",
        shortName = "X-Wing",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.FISH,
        isPlacement = false,
        oneSentenceRule = "When a digit has only two candidate spots in each of two rows and they align in the same two columns, eliminate it from the rest of those columns (and vice versa).",
        scanCue = "Highlight a single digit and scan for two parallel 2-spot lines forming a rectangle."
    ),
    SKYSCRAPER(
        displayName = "Skyscraper",
        shortName = "Skyscraper",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.CHAINS,
        isPlacement = false,
        oneSentenceRule = "Two parallel 2-spot lines for a digit that align on one end (base) force at least one of the two misaligned roof cells to hold that digit, eliminating it from cells seeing both roofs.",
        scanCue = "When scanning for an X-Wing and one side is offset, check peers of the two unaligned roof cells."
    ),
    TWO_STRING_KITE(
        displayName = "Two-String Kite",
        shortName = "2-String Kite",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.CHAINS,
        isPlacement = false,
        oneSentenceRule = "A 2-spot row and a 2-spot column for the same digit that meet inside one box force at least one of their outer ends to hold that digit, eliminating it where those ends intersect.",
        scanCue = "Look for a box containing one end of a 2-spot row and one end of a 2-spot column for the same digit."
    ),
    Y_WING(
        displayName = "Y-Wing (XY-Wing)",
        shortName = "Y-Wing",
        tier = DifficultyTier.EXPERT,
        category = TechniqueCategory.WINGS,
        isPlacement = false,
        oneSentenceRule = "A bivalue pivot (AB) seeing two bivalue pincers (AC and BC) guarantees at least one pincer is C, eliminating C from any cell seeing both pincers.",
        scanCue = "Scan bivalue cells: pick a pivot AB and look for two linked bivalue peers sharing one digit each plus a common Z."
    ),
    SWORDFISH(
        displayName = "Swordfish",
        shortName = "Swordfish",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.FISH,
        isPlacement = false,
        oneSentenceRule = "When a digit in three rows is confined to the same three columns (2–3 spots per row), eliminate that digit from all other cells in those three columns (and vice versa).",
        scanCue = "Highlight a single digit and look for three rows or columns with 2–3 candidates aligned in 3 cross-lines."
    ),
    XYZ_WING(
        displayName = "XYZ-Wing",
        shortName = "XYZ-Wing",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.WINGS,
        isPlacement = false,
        oneSentenceRule = "A trivalue pivot (ABC) seeing two bivalue pincers (AC and BC) forces C into one of the three cells, eliminating C from any cell seeing all three.",
        scanCue = "Check trivalue cells inside a box that see one bivalue peer in the same box and another along a row or column."
    ),
    W_WING(
        displayName = "W-Wing",
        shortName = "W-Wing",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.WINGS,
        isPlacement = false,
        oneSentenceRule = "Two identical bivalue cells (AB) whose A candidates are linked by a conjugate pair on A cannot both be A, so at least one must be B—eliminating B from cells seeing both.",
        scanCue = "Find two identical bivalue cells (like 4/7) and check if one of their digits has a strong 2-spot link bridging them."
    ),
    SIMPLE_COLORING(
        displayName = "Simple Coloring",
        shortName = "Coloring",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.CHAINS,
        isPlacement = false,
        oneSentenceRule = "Alternate two colors along conjugate pairs of a single digit: any cell seeing both colors loses that digit (Trap), and if two same-colored cells see each other that entire color is eliminated (Wrap).",
        scanCue = "Highlight a digit with several 2-spot rows, columns, and boxes and trace alternating ON/OFF chains."
    ),
    UNIQUE_RECTANGLE_TYPE_1(
        displayName = "Unique Rectangle (Type 1)",
        shortName = "UR Type 1",
        tier = DifficultyTier.MASTER,
        category = TechniqueCategory.UNIQUENESS,
        isPlacement = false,
        oneSentenceRule = "If three corners of a rectangle across exactly two boxes hold only the same pair (AB) and the fourth holds AB plus extra digits, eliminate A and B from that fourth corner to prevent two solutions.",
        scanCue = "Spot three matching bivalue cells forming three corners of a rectangle inside one band or stack."
    );

    companion object {
        val ALL_IN_ORDER: List<Technique> = entries.toList()
    }
}
