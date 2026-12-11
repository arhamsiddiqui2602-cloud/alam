package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameMode(val title: String, val subtitle: String) {
    CLASSIC("Classic Quest", "Reach the target score across 15 temple stages"),
    BLITZ("Timed Blitz", "90-second rush with cascade time bonuses"),
    ZEN("Zen Endless", "Relaxed jewel matching with no pressure");

    companion object {
        fun fromRaw(raw: String): GameMode =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Jewel Explorer",
    val photoUrl: String? = null,
    val highestUnlockedLevel: Long = 1L,
    val totalScore: Long = 0L,
    val bestClassicScore: Long = 0L,
    val bestBlitzScore: Long = 0L,
    val bestZenScore: Long = 0L,
    val totalGemsCleared: Long = 0L,
    val bestCombo: Long = 0L,
    val coins: Long = 50L,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LevelProgress(
    @DocumentId val id: String = "",
    val levelNumber: Long = 1L,
    val bestScore: Long = 0L,
    val stars: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRun(
    @DocumentId val id: String = "",
    val mode: String = GameMode.CLASSIC.name,
    val levelNumber: Long = 1L,
    val score: Long = 0L,
    val starsEarned: Long = 0L,
    val gemsCleared: Long = 0L,
    val maxCombo: Long = 0L,
    val specialGemsCreated: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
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
    val all: List<LevelDefinition> = listOf(
        LevelDefinition(1, "Mossy Courtyard", "Emerald Ruins", 1500, 2400, 3500, 6),
        LevelDefinition(2, "Sunlit Archway", "Emerald Ruins", 2500, 3800, 5200, 6),
        LevelDefinition(3, "Vine Pillars", "Emerald Ruins", 3600, 5200, 7000, 7),
        LevelDefinition(4, "Jade Fountain", "Emerald Ruins", 4800, 6800, 9000, 7),
        LevelDefinition(5, "Temple Gatekeeper", "Emerald Ruins", 6200, 8500, 11200, 7),
        LevelDefinition(6, "Azure Cascade", "Sapphire Sanctum", 7500, 10200, 13200, 7),
        LevelDefinition(7, "Crystal Vault", "Sapphire Sanctum", 9000, 12000, 15500, 7),
        LevelDefinition(8, "Moonstone Bridge", "Sapphire Sanctum", 10800, 14200, 18000, 7),
        LevelDefinition(9, "Starlight Chamber", "Sapphire Sanctum", 12500, 16500, 21000, 7),
        LevelDefinition(10, "Sanctum Sovereign", "Sapphire Sanctum", 14500, 19000, 24000, 7),
        LevelDefinition(11, "Ember Altar", "Ruby Crown", 16500, 21500, 27000, 7),
        LevelDefinition(12, "Golden Treasury", "Ruby Crown", 19000, 24500, 30500, 7),
        LevelDefinition(13, "Prismatic Hall", "Ruby Crown", 21500, 27500, 34500, 7),
        LevelDefinition(14, "Crown Spire", "Ruby Crown", 24500, 31000, 39000, 7),
        LevelDefinition(15, "Eternal Jewel", "Ruby Crown", 28000, 36000, 45000, 7)
    )

    fun forLevel(number: Int): LevelDefinition =
        all.firstOrNull { it.number == number } ?: all.first()
}
