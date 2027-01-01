package com.sudokubeaver.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Curated Light Palette (Warm Editorial Paper)
val LightBackground = Color(0xFFFAF8F4)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF1EDE4)
val LightSurfaceContainer = Color(0xFFF4F0E8)
val LightOnBackground = Color(0xFF1A1917)
val LightOnSurface = Color(0xFF1A1917)
val LightOnSurfaceVariant = Color(0xFF5B564D)
val LightPrimary = Color(0xFF1D4ED8)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDBEAFE)
val LightOnPrimaryContainer = Color(0xFF102A6B)
val LightSecondary = Color(0xFF059669)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD1FAE5)
val LightOnSecondaryContainer = Color(0xFF064E3B)
val LightTertiary = Color(0xFF9A5B2C) // Beaver chestnut accent
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFF7E5D4)
val LightOnTertiaryContainer = Color(0xFF4A250B)
val LightError = Color(0xFFDC2626)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF7F1D1D)
val LightOutline = Color(0xFFD5CFC3)
val LightOutlineVariant = Color(0xFFE6E1D6)

// Curated Dark Palette (Deep Slate-Charcoal, zero harsh pure-black glare)
val DarkBackground = Color(0xFF12151A)
val DarkSurface = Color(0xFF1C2128)
val DarkSurfaceVariant = Color(0xFF252C36)
val DarkSurfaceContainer = Color(0xFF1C2128)
val DarkOnBackground = Color(0xFFECEFF4)
val DarkOnSurface = Color(0xFFECEFF4)
val DarkOnSurfaceVariant = Color(0xFFA6B0BF)
val DarkPrimary = Color(0xFF7AA7FF)
val DarkOnPrimary = Color(0xFF0B2252)
val DarkPrimaryContainer = Color(0xFF1E355E)
val DarkOnPrimaryContainer = Color(0xFFD7E6FF)
val DarkSecondary = Color(0xFF34D399)
val DarkOnSecondary = Color(0xFF053827)
val DarkSecondaryContainer = Color(0xFF123C31)
val DarkOnSecondaryContainer = Color(0xFFA7F3D0)
val DarkTertiary = Color(0xFFD99B66) // Warm beaver tan accent
val DarkOnTertiary = Color(0xFF3D1E07)
val DarkTertiaryContainer = Color(0xFF4A2C16)
val DarkOnTertiaryContainer = Color(0xFFFCE4CE)
val DarkError = Color(0xFFFB7185)
val DarkErrorContainer = Color(0xFF4C1D28)
val DarkOnErrorContainer = Color(0xFFFFD6DC)
val DarkOutline = Color(0xFF3B4554)
val DarkOutlineVariant = Color(0xFF2A323F)

@Immutable
data class SudokuBoardColors(
    val boardSurface: Color,
    val gridHairline: Color,
    val boxBorder: Color,
    val selectedCell: Color,
    val selectedCellBorder: Color,
    val peerCell: Color,
    val matchingDigitCell: Color,
    val nudgeCell: Color,
    val patternCell: Color,
    val secondaryPatternCell: Color,
    val eliminationCell: Color,
    val givenInk: Color,
    val userInk: Color,
    val conflictInk: Color,
    val conflictBg: Color,
    val cornerMarkInk: Color,
    val centerMarkInk: Color,
    val matchingMarkBg: Color,
    val matchingMarkInk: Color,
    val emeraldAccent: Color,
    val coralElimination: Color,
    val amberAccent: Color
)

val LightSudokuBoardColors = SudokuBoardColors(
    boardSurface = Color(0xFFFFFFFF),
    gridHairline = Color(0xFFC7C1B5),
    boxBorder = Color(0xFF24221E),
    selectedCell = Color(0xFF8EC0FC),
    selectedCellBorder = Color(0xFF1D4ED8),
    peerCell = Color(0xFFDCE5F2),
    matchingDigitCell = Color(0xFFB3D2FD),
    nudgeCell = Color(0xFFFEF3C7),
    patternCell = Color(0xFFD1FAE5),
    secondaryPatternCell = Color(0xFFDDD6FE),
    eliminationCell = Color(0xFFFEE2E2),
    givenInk = Color(0xFF1A1917),
    userInk = Color(0xFF1741B8),
    conflictInk = Color(0xFFDC2626),
    conflictBg = Color(0xFFFEE2E2),
    cornerMarkInk = Color(0xFF4B5563),
    centerMarkInk = Color(0xFF374151),
    matchingMarkBg = Color(0xFF1D4ED8).copy(alpha = 0.24f),
    matchingMarkInk = Color(0xFF153AA3),
    emeraldAccent = Color(0xFF059669),
    coralElimination = Color(0xFFE11D48),
    amberAccent = Color(0xFFD97706)
)

val DarkSudokuBoardColors = SudokuBoardColors(
    boardSurface = Color(0xFF141A22),
    gridHairline = Color(0xFF344154),
    boxBorder = Color(0xFF94A3B8),
    selectedCell = Color(0xFF3361AD),
    selectedCellBorder = Color(0xFF93C5FD),
    peerCell = Color(0xFF283447),
    matchingDigitCell = Color(0xFF244A85),
    nudgeCell = Color(0xFF3B311B),
    patternCell = Color(0xFF163D33),
    secondaryPatternCell = Color(0xFF312A5E),
    eliminationCell = Color(0xFF46202A),
    givenInk = Color(0xFFF1F5F9),
    userInk = Color(0xFF93C1FF),
    conflictInk = Color(0xFFFB7185),
    conflictBg = Color(0xFF4A1D28),
    cornerMarkInk = Color(0xFFA3B1C4),
    centerMarkInk = Color(0xFFBAC6D8),
    matchingMarkBg = Color(0xFF7AA7FF).copy(alpha = 0.34f),
    matchingMarkInk = Color(0xFFDCEBFF),
    emeraldAccent = Color(0xFF34D399),
    coralElimination = Color(0xFFFB7185),
    amberAccent = Color(0xFFFBBF24)
)

val LocalSudokuBoardColors = staticCompositionLocalOf { LightSudokuBoardColors }
