package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameMode
import com.example.data.JewelLevels
import com.example.data.LevelDefinition
import com.example.game.ExplosionEffect
import com.example.game.FloatingScore
import com.example.game.GemCell
import com.example.game.GemType
import com.example.game.GridPos
import com.example.game.Match3Engine
import com.example.game.SoundEffects
import com.example.game.SpecialSpawn
import com.example.game.SpecialType
import com.example.game.SwipeDirection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class GameUiState(
    val mode: GameMode = GameMode.CLASSIC,
    val level: LevelDefinition = JewelLevels.forLevel(1),
    val board: List<List<GemCell>> = emptyList(),
    val score: Int = 0,
    val selectedPos: GridPos? = null,
    val hintPositions: Set<GridPos> = emptySet(),
    val floatingScores: List<FloatingScore> = emptyList(),
    val explosions: List<ExplosionEffect> = emptyList(),
    val isAnimating: Boolean = false,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val gemsCleared: Int = 0,
    val specialGemsCreated: Int = 0,
    val timeRemainingSec: Int = 90,
    val isPaused: Boolean = false,
    val isAdPaused: Boolean = false,
    val isLevelComplete: Boolean = false,
    val isGameOver: Boolean = false,
    val starsEarned: Int = 0,
    val coinsEarned: Int = 0,
    val bannerMessage: String? = null,
    val runSaved: Boolean = false
)

class GameViewModel(
    val soundEffects: SoundEffects = SoundEffects()
) : ViewModel() {

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private val effectIdGen = AtomicLong(1L)
    private var timerJob: Job? = null
    private var animationJob: Job? = null
    private var bannerJob: Job? = null
    private var hapticCallback: (() -> Unit)? = null
    private var runCompletionListener: ((GameUiState) -> Unit)? = null

    fun configureCallbacks(
        onHaptic: () -> Unit,
        onRunCompleted: (GameUiState) -> Unit
    ) {
        hapticCallback = onHaptic
        runCompletionListener = onRunCompleted
    }

    fun startGame(mode: GameMode, levelNumber: Int) {
        timerJob?.cancel()
        animationJob?.cancel()

        val levelDef = JewelLevels.forLevel(levelNumber)
        val colors = if (mode == GameMode.CLASSIC) levelDef.numColors else 7
        val initial = Match3Engine.createInitialBoard(numColors = colors)

        _state.value = GameUiState(
            mode = mode,
            level = levelDef,
            board = initial.map { it.toList() },
            timeRemainingSec = if (mode == GameMode.BLITZ) 90 else 0
        )

        if (mode == GameMode.BLITZ) {
            startBlitzTimer()
        }
    }

    private fun startBlitzTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                if (current.isGameOver || current.isLevelComplete) break
                if (current.isPaused || current.isAdPaused) continue

                val nextTime = (current.timeRemainingSec - 1).coerceAtLeast(0)
                _state.update { it.copy(timeRemainingSec = nextTime) }
                if (nextTime == 0) {
                    if (!current.isAnimating) {
                        finishBlitzGame()
                    }
                    break
                }
            }
        }
    }

    fun togglePause() {
        _state.update { it.copy(isPaused = !it.isPaused) }
    }

    fun setPaused(paused: Boolean) {
        _state.update { it.copy(isPaused = paused) }
    }

    fun setAdPaused(paused: Boolean) {
        _state.update { it.copy(isAdPaused = paused) }
    }

    fun showTransientBanner(message: String) {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            _state.update { it.copy(bannerMessage = message) }
            delay(2400L)
            _state.update { current ->
                if (current.bannerMessage == message) current.copy(bannerMessage = null) else current
            }
        }
    }

    fun onCellTapped(pos: GridPos) {
        val current = _state.value
        if (current.isAnimating || current.isPaused || current.isAdPaused || current.isLevelComplete || current.isGameOver) return

        val selected = current.selectedPos
        if (selected == null) {
            _state.update { it.copy(selectedPos = pos) }
        } else if (selected == pos) {
            _state.update { it.copy(selectedPos = null) }
        } else if (selected.isAdjacentTo(pos)) {
            _state.update { it.copy(selectedPos = null, hintPositions = emptySet()) }
            attemptSwap(selected, pos)
        } else {
            _state.update { it.copy(selectedPos = pos) }
        }
    }

    fun onSwipe(from: GridPos, direction: SwipeDirection) {
        val current = _state.value
        if (current.isAnimating || current.isPaused || current.isAdPaused || current.isLevelComplete || current.isGameOver) return

        val target = when (direction) {
            SwipeDirection.UP -> GridPos(from.row - 1, from.col)
            SwipeDirection.DOWN -> GridPos(from.row + 1, from.col)
            SwipeDirection.LEFT -> GridPos(from.row, from.col - 1)
            SwipeDirection.RIGHT -> GridPos(from.row, from.col + 1)
        }
        if (target.row !in 0 until Match3Engine.BOARD_SIZE ||
            target.col !in 0 until Match3Engine.BOARD_SIZE
        ) {
            return
        }
        _state.update { it.copy(selectedPos = null, hintPositions = emptySet()) }
        attemptSwap(from, target)
    }

    fun onHintClicked() {
        val current = _state.value
        if (current.isAnimating || current.isPaused || current.isAdPaused || current.isLevelComplete || current.isGameOver) return
        val boardArr = toArray(current.board)
        val move = Match3Engine.findBestHint(boardArr)
        if (move != null) {
            soundEffects.playHint()
            _state.update { it.copy(hintPositions = setOf(move.from, move.to), selectedPos = null) }
        } else {
            onShuffleClicked()
        }
    }

    fun onShuffleClicked() {
        val current = _state.value
        if (current.isAnimating || current.isPaused || current.isAdPaused || current.isLevelComplete || current.isGameOver) return
        animationJob?.cancel()
        animationJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    isAnimating = true,
                    selectedPos = null,
                    hintPositions = emptySet(),
                    bannerMessage = "Shuffling Gems..."
                )
            }
            delay(320L)
            val colors = if (current.mode == GameMode.CLASSIC) current.level.numColors else 7
            val shuffled = Match3Engine.shuffleBoard(toArray(current.board), colors)
            _state.update {
                it.copy(
                    board = shuffled.map { row -> row.toList() },
                    isAnimating = false,
                    bannerMessage = null
                )
            }
        }
    }

    fun finishZenSession() {
        val current = _state.value
        if (current.runSaved) return
        val finalized = current.copy(
            isGameOver = true,
            coinsEarned = (current.score / 250).coerceAtLeast(5),
            runSaved = true
        )
        _state.value = finalized
        runCompletionListener?.invoke(finalized)
    }

    private fun attemptSwap(a: GridPos, b: GridPos) {
        animationJob?.cancel()
        animationJob = viewModelScope.launch {
            val startState = _state.value
            val board = toArray(startState.board)
            val colors = if (startState.mode == GameMode.CLASSIC) startState.level.numColors else 7

            soundEffects.playSwap()

            // Perform swap visually
            val cellA = board[a.row][a.col]
            val cellB = board[b.row][b.col]
            board[a.row][a.col] = cellB
            board[b.row][b.col] = cellA
            _state.update {
                it.copy(
                    board = board.map { row -> row.toList() },
                    isAnimating = true,
                    comboCount = 0
                )
            }
            delay(170L)

            // Special case: Hypercube swap
            if (cellA.special == SpecialType.HYPERCUBE || cellB.special == SpecialType.HYPERCUBE) {
                val clearedSet = mutableSetOf<GridPos>()
                val explosions = mutableListOf<ExplosionEffect>()
                if (cellA.special == SpecialType.HYPERCUBE && cellB.special == SpecialType.HYPERCUBE) {
                    for (r in 0 until Match3Engine.BOARD_SIZE) {
                        for (c in 0 until Match3Engine.BOARD_SIZE) {
                            clearedSet.add(GridPos(r, c))
                        }
                    }
                    explosions.add(ExplosionEffect(effectIdGen.getAndIncrement(), b.row, b.col, SpecialType.HYPERCUBE, GemType.PEARL))
                } else {
                    val hyperPos = if (board[a.row][a.col].special == SpecialType.HYPERCUBE) a else b
                    val otherCell = if (hyperPos == a) board[b.row][b.col] else board[a.row][a.col]
                    clearedSet.add(hyperPos)
                    for (r in 0 until Match3Engine.BOARD_SIZE) {
                        for (c in 0 until Match3Engine.BOARD_SIZE) {
                            if (board[r][c].type == otherCell.type) {
                                clearedSet.add(GridPos(r, c))
                            }
                        }
                    }
                    val expanded = Match3Engine.expandSpecialClearedCells(board, clearedSet, emptySet())
                    clearedSet.addAll(expanded.first)
                    explosions.add(ExplosionEffect(effectIdGen.getAndIncrement(), hyperPos.row, hyperPos.col, SpecialType.HYPERCUBE, otherCell.type))
                }

                soundEffects.playHypercube()
                hapticCallback?.invoke()

                val points = clearedSet.size * 75
                val popup = FloatingScore(
                    id = effectIdGen.getAndIncrement(),
                    row = b.row,
                    col = b.col,
                    text = "+$points HYPER!",
                    colorHex = 0xFFFFE07D
                )

                val marked = Match3Engine.copyBoard(board)
                clearedSet.forEach { p -> marked[p.row][p.col] = marked[p.row][p.col].copy(isMatched = true) }

                _state.update {
                    it.copy(
                        board = marked.map { row -> row.toList() },
                        score = it.score + points,
                        gemsCleared = it.gemsCleared + clearedSet.size,
                        comboCount = 1,
                        maxCombo = maxOf(it.maxCombo, 1),
                        floatingScores = listOf(popup),
                        explosions = explosions,
                        bannerMessage = "HYPERCUBE BLAST!"
                    )
                }
                delay(320L)

                val collapsed = Match3Engine.applyClearAndCollapse(board, clearedSet, emptyList(), colors).board
                _state.update {
                    it.copy(
                        board = collapsed.map { row -> row.toList() },
                        floatingScores = emptyList(),
                        explosions = emptyList(),
                        bannerMessage = null
                    )
                }
                delay(210L)
                resolveCascadeLoop(collapsed, colors, startingCombo = 1, swapFrom = null, swapTo = null)
                return@launch
            }

            // Standard match check
            val initialAnalysis = Match3Engine.findMatches(board, swapFrom = a, swapTo = b)
            if (initialAnalysis.allMatched.isEmpty()) {
                // Invalid swap: bounce back
                soundEffects.playInvalidSwap()
                board[a.row][a.col] = cellA
                board[b.row][b.col] = cellB
                _state.update {
                    it.copy(
                        board = board.map { row -> row.toList() },
                        isAnimating = false
                    )
                }
                return@launch
            }

            resolveCascadeLoop(board, colors, startingCombo = 0, swapFrom = a, swapTo = b)
        }
    }

    private suspend fun resolveCascadeLoop(
        startBoard: Array<Array<GemCell>>,
        numColors: Int,
        startingCombo: Int,
        swapFrom: GridPos?,
        swapTo: GridPos?
    ) {
        var board = startBoard
        var combo = startingCombo
        var firstPass = true

        while (true) {
            val analysis = Match3Engine.findMatches(
                board = board,
                swapFrom = if (firstPass) swapFrom else null,
                swapTo = if (firstPass) swapTo else null
            )
            firstPass = false
            if (analysis.allMatched.isEmpty()) break

            combo++
            val spawns = analysis.groups.mapNotNull { it.spawn }
            val spawnPosSet = spawns.map { it.pos }.toSet()

            // Expand Flame / Star / Hypercube triggers, EXCEPT keep newly spawned cells intact
            val (rawCleared, triggeredSpecialPositions) = Match3Engine.expandSpecialClearedCells(
                board = board,
                initialMatched = analysis.allMatched,
                spawnsToKeep = spawnPosSet
            )

            // Play appropriate sound & haptic
            hapticCallback?.invoke()
            val triggeredTypes = triggeredSpecialPositions.map { board[it.row][it.col].special }
            when {
                SpecialType.HYPERCUBE in triggeredTypes -> soundEffects.playHypercube()
                SpecialType.STAR in triggeredTypes -> soundEffects.playStarZap()
                SpecialType.FLAME in triggeredTypes -> soundEffects.playFlameBlast()
                else -> soundEffects.playMatch(combo)
            }

            val baseGemScore = rawCleared.size * 50
            val comboMultiplier = combo.coerceAtLeast(1)
            val specialBonus = spawns.size * 150 + triggeredSpecialPositions.size * 120
            val stepPoints = baseGemScore * comboMultiplier + specialBonus

            val popups = mutableListOf<FloatingScore>()
            for (group in analysis.groups) {
                val anchor = group.positions.first()
                val groupPts = (group.positions.size * 50 * comboMultiplier)
                popups.add(
                    FloatingScore(
                        id = effectIdGen.getAndIncrement(),
                        row = anchor.row,
                        col = anchor.col,
                        text = "+$groupPts",
                        colorHex = group.gemType.colorHex
                    )
                )
            }

            val explosions = triggeredSpecialPositions.map { pos ->
                ExplosionEffect(
                    id = effectIdGen.getAndIncrement(),
                    row = pos.row,
                    col = pos.col,
                    special = board[pos.row][pos.col].special,
                    gemType = board[pos.row][pos.col].type
                )
            }

            val banner = when {
                combo >= 4 -> "UNSTOPPABLE x$combo!"
                combo == 3 -> "AMAZING x3!"
                combo == 2 -> "COMBO x2!"
                spawns.any { it.special == SpecialType.HYPERCUBE } -> "HYPERCUBE FORGED!"
                spawns.any { it.special == SpecialType.STAR } -> "STAR GEM FORGED!"
                spawns.any { it.special == SpecialType.FLAME } -> "FLAME GEM FORGED!"
                else -> null
            }

            val marked = Match3Engine.copyBoard(board)
            rawCleared.forEach { p ->
                if (p !in spawnPosSet) {
                    marked[p.row][p.col] = marked[p.row][p.col].copy(isMatched = true)
                }
            }

            val bonusSeconds = if (_state.value.mode == GameMode.BLITZ && combo >= 2) 2 else 0

            _state.update {
                it.copy(
                    board = marked.map { row -> row.toList() },
                    score = it.score + stepPoints,
                    gemsCleared = it.gemsCleared + rawCleared.size,
                    specialGemsCreated = it.specialGemsCreated + spawns.size,
                    comboCount = combo,
                    maxCombo = maxOf(it.maxCombo, combo),
                    timeRemainingSec = if (it.mode == GameMode.BLITZ) it.timeRemainingSec + bonusSeconds else it.timeRemainingSec,
                    floatingScores = popups,
                    explosions = explosions,
                    bannerMessage = banner
                )
            }

            delay(240L)

            val collapsed = Match3Engine.applyClearAndCollapse(
                board = board,
                cleared = rawCleared,
                spawns = spawns,
                numColors = numColors
            ).board

            board = collapsed
            _state.update {
                it.copy(
                    board = board.map { row -> row.toList() },
                    floatingScores = emptyList(),
                    explosions = emptyList()
                )
            }

            delay(200L)
        }

        // Check if board has valid moves; auto-shuffle if deadlocked
        if (!Match3Engine.hasValidMoves(board)) {
            _state.update { it.copy(bannerMessage = "No Moves — Shuffling!") }
            delay(450L)
            board = Match3Engine.shuffleBoard(board, numColors)
            _state.update { it.copy(board = board.map { row -> row.toList() }) }
        }

        _state.update {
            it.copy(
                isAnimating = false,
                comboCount = 0,
                bannerMessage = null
            )
        }

        // Check win/end conditions
        val settled = _state.value
        if (settled.mode == GameMode.CLASSIC && settled.score >= settled.level.targetScore && !settled.isLevelComplete) {
            val stars = when {
                settled.score >= settled.level.threeStarScore -> 3
                settled.score >= settled.level.twoStarScore -> 2
                else -> 1
            }
            val coins = 25 + stars * 15
            soundEffects.playLevelUp()
            val completedState = settled.copy(
                isLevelComplete = true,
                starsEarned = stars,
                coinsEarned = coins,
                runSaved = true
            )
            _state.value = completedState
            runCompletionListener?.invoke(completedState)
        } else if (settled.mode == GameMode.BLITZ && settled.timeRemainingSec <= 0 && !settled.isGameOver) {
            finishBlitzGame()
        }
    }

    private fun finishBlitzGame() {
        val settled = _state.value
        if (settled.isGameOver) return
        val coins = (settled.score / 200).coerceAtLeast(10)
        val stars = when {
            settled.score >= 12000 -> 3
            settled.score >= 6000 -> 2
            settled.score >= 2000 -> 1
            else -> 0
        }
        soundEffects.playLevelUp()
        val endState = settled.copy(
            isGameOver = true,
            isAnimating = false,
            starsEarned = stars,
            coinsEarned = coins,
            runSaved = true
        )
        _state.value = endState
        runCompletionListener?.invoke(endState)
    }

    private fun toArray(board: List<List<GemCell>>): Array<Array<GemCell>> =
        Array(Match3Engine.BOARD_SIZE) { r ->
            Array(Match3Engine.BOARD_SIZE) { c ->
                board[r][c]
            }
        }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        animationJob?.cancel()
        bannerJob?.cancel()
    }
}
