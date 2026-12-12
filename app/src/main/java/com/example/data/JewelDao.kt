package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface JewelDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfile)

    @Query("UPDATE player_profile SET soundEnabled = :soundEnabled, hapticsEnabled = :hapticsEnabled WHERE id = 1")
    suspend fun updatePreferences(soundEnabled: Boolean, hapticsEnabled: Boolean)

    @Query("UPDATE player_profile SET displayName = :displayName WHERE id = 1")
    suspend fun updateDisplayName(displayName: String)

    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    fun observeLevelProgress(): Flow<List<LevelProgress>>

    @Query("SELECT * FROM level_progress WHERE levelNumber = :levelNumber")
    suspend fun getLevelProgressOnce(levelNumber: Int): LevelProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgress(progress: LevelProgress)

    @Query("SELECT * FROM game_runs ORDER BY createdAtMillis DESC LIMIT 30")
    fun observeRecentRuns(): Flow<List<GameRun>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameRun(run: GameRun)
}
