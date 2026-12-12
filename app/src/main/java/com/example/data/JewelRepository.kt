package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlin.math.max

class JewelRepository(
    private val dao: JewelDao
) {
    fun observeUserProfile(): Flow<UserProfile?> = dao.observeProfile()

    fun observeLevelProgress(): Flow<List<LevelProgress>> = dao.observeLevelProgress()

    fun observeGameRuns(): Flow<List<GameRun>> = dao.observeRecentRuns()

    suspend fun ensureUserProfile() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(UserProfile())
        }
    }

    suspend fun updatePreferences(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        ensureUserProfile()
        dao.updatePreferences(soundEnabled = soundEnabled, hapticsEnabled = hapticsEnabled)
    }

    suspend fun updateDisplayName(name: String) {
        ensureUserProfile()
        val safeName = name.trim().ifBlank { "Jewel Explorer" }.take(30)
        dao.updateDisplayName(safeName)
    }

    suspend fun recordCompletedRun(
        mode: GameMode,
        levelNumber: Int,
        score: Int,
        starsEarned: Int,
        gemsCleared: Int,
        maxCombo: Int,
        specialGemsCreated: Int,
        levelCompleted: Boolean,
        coinsEarned: Int
    ) {
        ensureUserProfile()
        val safeLevel = levelNumber.coerceIn(1, JewelLevels.TOTAL_LEVELS)
        val safeScore = max(0, score)
        val safeStars = starsEarned.coerceIn(0, 3)
        val safeGems = max(0, gemsCleared)
        val safeCombo = max(0, maxCombo)
        val safeSpecial = max(0, specialGemsCreated)
        val safeCoins = max(0, coinsEarned)

        val currentProfile = dao.getProfileOnce() ?: UserProfile()
        val nextUnlocked = if (mode == GameMode.CLASSIC && levelCompleted) {
            max(currentProfile.highestUnlockedLevel, (safeLevel + 1).coerceAtMost(JewelLevels.TOTAL_LEVELS))
        } else {
            currentProfile.highestUnlockedLevel.coerceIn(1, JewelLevels.TOTAL_LEVELS)
        }

        val updatedProfile = currentProfile.copy(
            highestUnlockedLevel = nextUnlocked,
            totalScore = currentProfile.totalScore + safeScore,
            bestClassicScore = if (mode == GameMode.CLASSIC) {
                max(currentProfile.bestClassicScore, safeScore.toLong())
            } else {
                currentProfile.bestClassicScore
            },
            bestBlitzScore = if (mode == GameMode.BLITZ) {
                max(currentProfile.bestBlitzScore, safeScore.toLong())
            } else {
                currentProfile.bestBlitzScore
            },
            bestZenScore = if (mode == GameMode.ZEN) {
                max(currentProfile.bestZenScore, safeScore.toLong())
            } else {
                currentProfile.bestZenScore
            },
            totalGemsCleared = currentProfile.totalGemsCleared + safeGems,
            bestCombo = max(currentProfile.bestCombo, safeCombo),
            coins = currentProfile.coins + safeCoins
        )
        dao.upsertProfile(updatedProfile)

        if (mode == GameMode.CLASSIC) {
            val prev = dao.getLevelProgressOnce(safeLevel)
            dao.upsertLevelProgress(
                LevelProgress(
                    levelNumber = safeLevel,
                    bestScore = max(prev?.bestScore ?: 0L, safeScore.toLong()),
                    stars = max(prev?.stars ?: 0, safeStars),
                    completed = (prev?.completed ?: false) || levelCompleted
                )
            )
        }

        dao.insertGameRun(
            GameRun(
                mode = mode.name,
                levelNumber = safeLevel,
                score = safeScore.toLong(),
                starsEarned = safeStars,
                gemsCleared = safeGems,
                maxCombo = safeCombo,
                specialGemsCreated = safeSpecial,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }
}
