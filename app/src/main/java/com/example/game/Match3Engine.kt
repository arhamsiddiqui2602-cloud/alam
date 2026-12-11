package com.example.game

import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

data class SpecialSpawn(
    val pos: GridPos,
    val type: GemType,
    val special: SpecialType
)

data class MatchGroup(
    val positions: Set<GridPos>,
    val gemType: GemType,
    val spawn: SpecialSpawn?
)

data class MatchAnalysis(
    val allMatched: Set<GridPos>,
    val groups: List<MatchGroup>
)

data class CollapseResult(
    val board: Array<Array<GemCell>>,
    val spawnedCount: Int
)

object Match3Engine {
    const val BOARD_SIZE = 8
    private val idGenerator = AtomicLong(1L)

    fun nextCellId(): Long = idGenerator.getAndIncrement()

    fun createInitialBoard(numColors: Int = 7, random: Random = Random.Default): Array<Array<GemCell>> {
        val pool = GemType.activePool(numColors)
        var attempts = 0
        while (attempts < 40) {
            attempts++
            val board = Array(BOARD_SIZE) { row ->
                Array(BOARD_SIZE) { col ->
                    GemCell(id = nextCellId(), type = pool[random.nextInt(pool.size)])
                }
            }
            // Eliminate any accidental starting 3-matches
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val forbidden = mutableSetOf<GemType>()
                    if (c >= 2 && board[r][c - 1].type == board[r][c - 2].type) {
                        forbidden.add(board[r][c - 1].type)
                    }
                    if (r >= 2 && board[r - 1][c].type == board[r - 2][c].type) {
                        forbidden.add(board[r - 1][c].type)
                    }
                    if (board[r][c].type in forbidden) {
                        val candidates = pool.filter { it !in forbidden }
                        val replacement = candidates[random.nextInt(candidates.size)]
                        board[r][c] = board[r][c].copy(type = replacement)
                    }
                }
            }
            if (hasValidMoves(board)) {
                return board
            }
        }
        // Guaranteed fallback with a forced valid move
        val fallback = Array(BOARD_SIZE) { row ->
            Array(BOARD_SIZE) { col ->
                val type = pool[(row * 2 + col) % pool.size]
                GemCell(id = nextCellId(), type = type)
            }
        }
        val t = pool[0]
        val alt = pool[1]
        fallback[0][0] = fallback[0][0].copy(type = t)
        fallback[0][1] = fallback[0][1].copy(type = t)
        fallback[0][2] = fallback[0][2].copy(type = alt)
        fallback[1][2] = fallback[1][2].copy(type = t)
        return fallback
    }

    fun copyBoard(board: Array<Array<GemCell>>): Array<Array<GemCell>> =
        Array(BOARD_SIZE) { r -> Array(BOARD_SIZE) { c -> board[r][c] } }

    fun findMatches(
        board: Array<Array<GemCell>>,
        swapFrom: GridPos? = null,
        swapTo: GridPos? = null
    ): MatchAnalysis {
        val horizontalRuns = mutableListOf<List<GridPos>>()
        val verticalRuns = mutableListOf<List<GridPos>>()

        // Horizontal runs
        for (r in 0 until BOARD_SIZE) {
            var c = 0
            while (c < BOARD_SIZE) {
                val cell = board[r][c]
                if (cell.special == SpecialType.HYPERCUBE) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < BOARD_SIZE &&
                    board[r][end].special != SpecialType.HYPERCUBE &&
                    board[r][end].type == cell.type
                ) {
                    end++
                }
                if (end - c >= 3) {
                    horizontalRuns.add((c until end).map { GridPos(r, it) })
                }
                c = end
            }
        }

        // Vertical runs
        for (c in 0 until BOARD_SIZE) {
            var r = 0
            while (r < BOARD_SIZE) {
                val cell = board[r][c]
                if (cell.special == SpecialType.HYPERCUBE) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < BOARD_SIZE &&
                    board[end][c].special != SpecialType.HYPERCUBE &&
                    board[end][c].type == cell.type
                ) {
                    end++
                }
                if (end - r >= 3) {
                    verticalRuns.add((r until end).map { GridPos(it, c) })
                }
                r = end
            }
        }

        if (horizontalRuns.isEmpty() && verticalRuns.isEmpty()) {
            return MatchAnalysis(emptySet(), emptyList())
        }

        val allRuns = horizontalRuns + verticalRuns
        val visitedRun = BooleanArray(allRuns.size)
        val groups = mutableListOf<MatchGroup>()
        val allMatched = mutableSetOf<GridPos>()

        for (i in allRuns.indices) {
            if (visitedRun[i]) continue
            val queue = ArrayDeque<Int>()
            queue.add(i)
            visitedRun[i] = true

            val componentPositions = mutableSetOf<GridPos>()
            var hasH = false
            var hasV = false
            var maxLineLen = 0
            val type = board[allRuns[i].first().row][allRuns[i].first().col].type

            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val run = allRuns[idx]
                if (idx < horizontalRuns.size) hasH = true else hasV = true
                if (run.size > maxLineLen) maxLineLen = run.size
                componentPositions.addAll(run)

                for (j in allRuns.indices) {
                    if (!visitedRun[j]) {
                        val other = allRuns[j]
                        val otherType = board[other.first().row][other.first().col].type
                        if (otherType == type && other.any { it in componentPositions }) {
                            visitedRun[j] = true
                            queue.add(j)
                        }
                    }
                }
            }

            allMatched.addAll(componentPositions)

            val specialToSpawn = when {
                maxLineLen >= 5 -> SpecialType.HYPERCUBE
                hasH && hasV -> SpecialType.STAR
                maxLineLen == 4 -> SpecialType.FLAME
                else -> SpecialType.NONE
            }

            val spawn = if (specialToSpawn != SpecialType.NONE) {
                val spawnPos = when {
                    swapTo != null && swapTo in componentPositions -> swapTo
                    swapFrom != null && swapFrom in componentPositions -> swapFrom
                    else -> componentPositions.elementAt(componentPositions.size / 2)
                }
                SpecialSpawn(pos = spawnPos, type = type, special = specialToSpawn)
            } else {
                null
            }

            groups.add(MatchGroup(positions = componentPositions, gemType = type, spawn = spawn))
        }

        return MatchAnalysis(allMatched = allMatched, groups = groups)
    }

    /**
     * Expands matched positions to include chained Flame, Star, and Hypercube explosions.
     */
    fun expandSpecialClearedCells(
        board: Array<Array<GemCell>>,
        initialMatched: Set<GridPos>,
        spawnsToKeep: Set<GridPos>
    ): Pair<Set<GridPos>, List<GridPos>> {
        val cleared = initialMatched.toMutableSet()
        val triggeredSpecials = mutableListOf<GridPos>()
        val queue = ArrayDeque<GridPos>()
        val processedSpecials = mutableSetOf<GridPos>()

        initialMatched.forEach { queue.add(it) }

        while (queue.isNotEmpty()) {
            val pos = queue.removeFirst()
            val cell = board[pos.row][pos.col]
            if (cell.special == SpecialType.NONE || pos in processedSpecials) continue
            // If this exact position is receiving a newly spawned special from this turn, don't double-detonate unless it ALREADY held a special before
            processedSpecials.add(pos)
            triggeredSpecials.add(pos)

            when (cell.special) {
                SpecialType.FLAME -> {
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val nr = pos.row + dr
                            val nc = pos.col + dc
                            if (nr in 0 until BOARD_SIZE && nc in 0 until BOARD_SIZE) {
                                val next = GridPos(nr, nc)
                                if (cleared.add(next)) queue.add(next)
                            }
                        }
                    }
                }
                SpecialType.STAR -> {
                    for (c in 0 until BOARD_SIZE) {
                        val next = GridPos(pos.row, c)
                        if (cleared.add(next)) queue.add(next)
                    }
                    for (r in 0 until BOARD_SIZE) {
                        val next = GridPos(r, pos.col)
                        if (cleared.add(next)) queue.add(next)
                    }
                }
                SpecialType.HYPERCUBE -> {
                    val targetType = cell.type
                    for (r in 0 until BOARD_SIZE) {
                        for (c in 0 until BOARD_SIZE) {
                            if (board[r][c].type == targetType) {
                                val next = GridPos(r, c)
                                if (cleared.add(next)) queue.add(next)
                            }
                        }
                    }
                }
                SpecialType.NONE -> Unit
            }
        }

        // Remove spawn target positions from clearing ONLY if we handle placing the spawned gem after
        return cleared to triggeredSpecials
    }

    fun applyClearAndCollapse(
        board: Array<Array<GemCell>>,
        cleared: Set<GridPos>,
        spawns: List<SpecialSpawn>,
        numColors: Int,
        random: Random = Random.Default
    ): CollapseResult {
        val pool = GemType.activePool(numColors)
        val grid = Array<Array<GemCell?>>(BOARD_SIZE) { r ->
            Array(BOARD_SIZE) { c ->
                val pos = GridPos(r, c)
                if (pos in cleared) null else board[r][c]
            }
        }

        // Place newly forged special gems at their spawn positions
        for (spawn in spawns) {
            grid[spawn.pos.row][spawn.pos.col] = GemCell(
                id = nextCellId(),
                type = spawn.type,
                special = spawn.special
            )
        }

        var spawnedCount = 0
        val finalBoard = Array(BOARD_SIZE) { Array(BOARD_SIZE) { GemCell(0L, GemType.RUBY) } }

        for (c in 0 until BOARD_SIZE) {
            val columnSurvivors = mutableListOf<GemCell>()
            for (r in BOARD_SIZE - 1 downTo 0) {
                val cell = grid[r][c]
                if (cell != null) {
                    columnSurvivors.add(cell)
                }
            }
            var writeRow = BOARD_SIZE - 1
            for (survivor in columnSurvivors) {
                finalBoard[writeRow][c] = survivor.copy(isMatched = false)
                writeRow--
            }
            while (writeRow >= 0) {
                finalBoard[writeRow][c] = GemCell(
                    id = nextCellId(),
                    type = pool[random.nextInt(pool.size)]
                )
                spawnedCount++
                writeRow--
            }
        }

        return CollapseResult(board = finalBoard, spawnedCount = spawnedCount)
    }

    fun findBestHint(board: Array<Array<GemCell>>): MatchMove? {
        // 1. Check Hypercube swaps first (always valid!)
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (board[r][c].special == SpecialType.HYPERCUBE) {
                    val neighbors = listOf(
                        GridPos(r, c + 1),
                        GridPos(r + 1, c),
                        GridPos(r, c - 1),
                        GridPos(r - 1, c)
                    ).filter { it.row in 0 until BOARD_SIZE && it.col in 0 until BOARD_SIZE }
                    if (neighbors.isNotEmpty()) {
                        return MatchMove(GridPos(r, c), neighbors.first(), 1000)
                    }
                }
            }
        }

        var bestMove: MatchMove? = null
        val testBoard = copyBoard(board)

        fun evaluateSwap(r1: Int, c1: Int, r2: Int, c2: Int) {
            if (testBoard[r1][c1].type == testBoard[r2][c2].type &&
                testBoard[r1][c1].special == SpecialType.NONE &&
                testBoard[r2][c2].special == SpecialType.NONE
            ) return

            val tmp = testBoard[r1][c1]
            testBoard[r1][c1] = testBoard[r2][c2]
            testBoard[r2][c2] = tmp

            val analysis = findMatches(testBoard, GridPos(r1, c1), GridPos(r2, c2))
            if (analysis.allMatched.isNotEmpty()) {
                val bonus = analysis.groups.sumOf { group ->
                    when (group.spawn?.special) {
                        SpecialType.HYPERCUBE -> 500
                        SpecialType.STAR -> 300
                        SpecialType.FLAME -> 200
                        else -> 0
                    }
                }
                val score = analysis.allMatched.size * 50 + bonus
                if (bestMove == null || score > bestMove!!.scoreEstimate) {
                    bestMove = MatchMove(GridPos(r1, c1), GridPos(r2, c2), score)
                }
            }

            // Swap back
            testBoard[r2][c2] = testBoard[r1][c1]
            testBoard[r1][c1] = tmp
        }

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (c + 1 < BOARD_SIZE) evaluateSwap(r, c, r, c + 1)
                if (r + 1 < BOARD_SIZE) evaluateSwap(r, c, r + 1, c)
            }
        }

        return bestMove
    }

    fun hasValidMoves(board: Array<Array<GemCell>>): Boolean = findBestHint(board) != null

    fun shuffleBoard(
        board: Array<Array<GemCell>>,
        numColors: Int,
        random: Random = Random.Default
    ): Array<Array<GemCell>> {
        val specials = mutableListOf<GemCell>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (board[r][c].special != SpecialType.NONE) {
                    specials.add(board[r][c])
                }
            }
        }
        val fresh = createInitialBoard(numColors, random)
        // Re-place any existing special gems onto non-matching positions if possible
        var idx = 0
        for (specialCell in specials) {
            val r = (idx * 3 + 1) % BOARD_SIZE
            val c = (idx * 5 + 2) % BOARD_SIZE
            fresh[r][c] = specialCell
            idx++
        }
        // If placing specials created an accidental match or no valid move, fall back to clean initial board
        if (findMatches(fresh).allMatched.isNotEmpty() || !hasValidMoves(fresh)) {
            return createInitialBoard(numColors, random)
        }
        return fresh
    }
}
