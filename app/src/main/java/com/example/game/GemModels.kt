package com.example.game

enum class GemType(val displayName: String, val colorHex: Long) {
    RUBY("Ruby", 0xFFE41E2B),
    SAPPHIRE("Sapphire", 0xFF157BFF),
    EMERALD("Emerald", 0xFF12C44D),
    TOPAZ("Topaz", 0xFFF9C814),
    AMETHYST("Amethyst", 0xFFB434EB),
    AMBER("Amber", 0xFFFF6D14),
    PEARL("Moonstone", 0xFFDDE4EE);

    companion object {
        fun activePool(numColors: Int): List<GemType> =
            entries.take(numColors.coerceIn(5, entries.size))
    }
}

enum class SpecialType(val title: String, val description: String) {
    NONE("Standard Gem", "Match 3 in a row to clear gems and build cascades."),
    FLAME("Flame Gem", "Match 4 in a row to forge a Flame Gem. Detonates a 3x3 blast!"),
    STAR("Star Gem", "Match an L or T shape to forge a Star Gem. Clears an entire row & column!"),
    HYPERCUBE("Hypercube", "Match 5 in a row to forge a Hypercube. Swap with any gem to shatter all gems of that color!")
}

data class GridPos(val row: Int, val col: Int) {
    fun isAdjacentTo(other: GridPos): Boolean =
        kotlin.math.abs(row - other.row) + kotlin.math.abs(col - other.col) == 1
}

data class GemCell(
    val id: Long,
    val type: GemType,
    val special: SpecialType = SpecialType.NONE,
    val isMatched: Boolean = false
)

data class MatchMove(
    val from: GridPos,
    val to: GridPos,
    val scoreEstimate: Int
)

data class FloatingScore(
    val id: Long,
    val row: Int,
    val col: Int,
    val text: String,
    val colorHex: Long
)

data class ExplosionEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val special: SpecialType,
    val gemType: GemType
)

enum class SwipeDirection {
    UP, DOWN, LEFT, RIGHT
}
