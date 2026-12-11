package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameMode
import com.example.data.GameRun
import com.example.data.JewelRepository
import com.example.data.LevelProgress
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class AppViewModel(
    private val repository: JewelRepository,
    private val currentUserId: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val levelProgressState: StateFlow<UiState<List<LevelProgress>>> =
        repository.observeLevelProgress(currentUserId)
            .map<List<LevelProgress>, UiState<List<LevelProgress>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing level progress", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load level progress"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val gameRunsState: StateFlow<UiState<List<GameRun>>> =
        repository.observeGameRuns(currentUserId)
            .map<List<GameRun>, UiState<List<GameRun>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing game runs", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load run history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun ensureProfile(displayName: String, photoUrl: String?) {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName, photoUrl)
        }
    }

    fun updatePreferences(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences(currentUserId, soundEnabled, hapticsEnabled)
        }
    }

    fun recordRun(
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
        viewModelScope.launch {
            repository.recordCompletedRun(
                userId = currentUserId,
                mode = mode,
                levelNumber = levelNumber,
                score = score,
                starsEarned = starsEarned,
                gemsCleared = gemsCleared,
                maxCombo = maxCombo,
                specialGemsCreated = specialGemsCreated,
                levelCompleted = levelCompleted,
                coinsEarned = coinsEarned
            )
        }
    }

    private companion object {
        const val TAG = "AppViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
