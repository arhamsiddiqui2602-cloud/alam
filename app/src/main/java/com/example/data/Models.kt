package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class GameMode(val title: String, val subtitle: String) {
    CLASSIC("Classic Quest", "Reach the target score across 1,000 temple stages"),
    BLITZ("Timed Blitz", "90-second rush with cascade time bonuses"),
    ZEN("Zen Endless", "Relaxed jewel matching with no pressure");

    companion object {
        fun fromRaw(raw: String): GameMode =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

@Entity(tableName = "player_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Jewel Explorer",
    val highestUnlockedLevel: Int = 1,
    val totalScore: Long = 0L,
    val bestClassicScore: Long = 0L,
    val bestBlitzScore: Long = 0L,
    val bestZenScore: Long = 0L,
    val totalGemsCleared: Long = 0L,
    val bestCombo: Int = 0,
    val coins: Long = 50L,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

@Entity(tableName = "level_progress")
data class LevelProgress(
    @PrimaryKey val levelNumber: Int,
    val bestScore: Long = 0L,
    val stars: Int = 0,
    val completed: Boolean = false
)

@Entity(tableName = "game_runs")
data class GameRun(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: String = GameMode.CLASSIC.name,
    val levelNumber: Int = 1,
    val score: Long = 0L,
    val starsEarned: Int = 0,
    val gemsCleared: Int = 0,
    val maxCombo: Int = 0,
    val specialGemsCreated: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class LevelDefinition(
    val number: Int,
    val title: String,
    val chapter: String,
    val targetScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val numColors: Int
)

object JewelLevels {
    const val TOTAL_LEVELS = 1000
    const val MAX_STARS = TOTAL_LEVELS * 3

    private val chapters = listOf(
        "Emerald Ruins",
        "Sapphire Sanctum",
        "Ruby Crown",
        "Topaz Citadel",
        "Amethyst Abyss",
        "Amber Forge",
        "Moonstone Spire",
        "Celestial Vault",
        "Imperial Temple",
        "Eternal Sanctuary"
    )

    private val stagePrefixes = listOf(
        "Mossy", "Sunlit", "Ancient", "Jade", "Golden",
        "Crystal", "Moonlit", "Radiant", "Sacred", "Starlight",
        "Royal", "Mystic", "Obsidian", "Sovereign", "Eternal"
    )

    private val stageNouns = listOf(
        "Courtyard", "Archway", "Pillars", "Fountain", "Gatekeeper",
        "Cascade", "Vault", "Bridge", "Chamber", "Altar",
        "Treasury", "Hall", "Spire", "Shrine", "Sanctum"
    )

    private val starterLevels = listOf(
        LevelDefinition(1, "Mossy Courtyard", "Emerald Ruins", 1500, 2400, 3500, 6),
        LevelDefinition(2, "Sunlit Archway", "Emerald Ruins", 2500, 3800, 5200, 6),
        LevelDefinition(3, "Vine Pillars", "Emerald Ruins", 3600, 5200, 7000, 7),
        LevelDefinition(4, "Jade Fountain", "Emerald Ruins", 4800, 6800, 9000, 7),
        LevelDefinition(5, "Temple Gatekeeper", "Emerald Ruins", 6200, 8500, 11200, 7),
        LevelDefinition(6, "Azure Cascade", "Emerald Ruins", 7500, 10200, 13200, 7),
        LevelDefinition(7, "Crystal Vault", "Emerald Ruins", 9000, 12000, 15500, 7),
        LevelDefinition(8, "Moonstone Bridge", "Emerald Ruins", 10800, 14200, 18000, 7),
        LevelDefinition(9, "Starlight Chamber", "Emerald Ruins", 12500, 16500, 21000, 7),
        LevelDefinition(10, "Sanctum Sovereign", "Emerald Ruins", 14500, 19000, 24000, 7)
    )

    val all: List<LevelDefinition> = List(TOTAL_LEVELS) { index ->
        val num = index + 1
        if (num <= starterLevels.size) {
            starterLevels[index]
        } else {
            val chapterIdx = ((num - 1) / 100).coerceIn(0, chapters.lastIndex)
            val chapterName = chapters[chapterIdx]
            val prefix = stagePrefixes[(num - 1) % stagePrefixes.size]
            val noun = stageNouns[((num - 1) / stagePrefixes.size + num) % stageNouns.size]
            val wavePos = (num - 1) % 10
            val bossBonus = if (num % 10 == 0) 3500 else 0
            val rawTarget = 12000 + chapterIdx * 3600 + wavePos * 1200 + ((num - 1) / 10) * 180 + bossBonus
            val target = ((rawTarget + 249) / 500) * 500
            val twoStar = (((target * 1.32).toInt() + 249) / 500) * 500
            val threeStar = (((target * 1.68).toInt() + 249) / 500) * 500
            LevelDefinition(
                number = num,
                title = "$prefix $noun",
                chapter = chapterName,
                targetScore = target,
                twoStarScore = twoStar,
                threeStarScore = threeStar,
                numColors = if (num <= 2) 6 else 7
            )
        }
    }

    fun forLevel(number: Int): LevelDefinition =
        all[(number - 1).coerceIn(0, all.lastIndex)]
}
