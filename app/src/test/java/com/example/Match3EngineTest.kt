package com.example

import com.example.data.JewelLevels
import com.example.game.GemCell
import com.example.game.GemType
import com.example.game.GridPos
import com.example.game.Match3Engine
import com.example.game.SpecialType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Match3EngineTest {

    @Test
    fun initialBoard_hasNoMatchesAndHasValidMove() {
        val board = Match3Engine.createInitialBoard(numColors = 7, random = Random(42))
        val matches = Match3Engine.findMatches(board)
        assertTrue("Initial board must not have pre-existing matches", matches.allMatched.isEmpty())
        assertTrue("Initial board must have at least one valid move", Match3Engine.hasValidMoves(board))
    }

    @Test
    fun findMatches_detectsFlameStarAndHypercube() {
        // 4-in-a-row -> FLAME
        val board4 = Match3Engine.createInitialBoard(numColors = 7, random = Random(1))
        for (c in 0..3) {
            board4[0][c] = GemCell(id = 100L + c, type = GemType.RUBY)
        }
        val res4 = Match3Engine.findMatches(board4, swapTo = GridPos(0, 2))
        assertTrue(res4.groups.any { it.spawn?.special == SpecialType.FLAME && it.spawn?.pos == GridPos(0, 2) })

        // 5-in-a-row -> HYPERCUBE
        val board5 = Match3Engine.createInitialBoard(numColors = 7, random = Random(2))
        for (c in 1..5) {
            board5[3][c] = GemCell(id = 200L + c, type = GemType.SAPPHIRE)
        }
        val res5 = Match3Engine.findMatches(board5, swapTo = GridPos(3, 3))
        assertTrue(res5.groups.any { it.spawn?.special == SpecialType.HYPERCUBE && it.spawn?.pos == GridPos(3, 3) })

        // L-shape -> STAR
        val boardL = Match3Engine.createInitialBoard(numColors = 7, random = Random(3))
        boardL[4][4] = GemCell(301L, GemType.EMERALD)
        boardL[4][5] = GemCell(302L, GemType.EMERALD)
        boardL[4][6] = GemCell(303L, GemType.EMERALD)
        boardL[5][4] = GemCell(304L, GemType.EMERALD)
        boardL[6][4] = GemCell(305L, GemType.EMERALD)
        val resL = Match3Engine.findMatches(boardL, swapTo = GridPos(4, 4))
        assertTrue(resL.groups.any { it.spawn?.special == SpecialType.STAR })
    }

    @Test
    fun specialTriggers_flameClears3x3_andStarClearsCross() {
        val board = Array(Match3Engine.BOARD_SIZE) { r ->
            Array(Match3Engine.BOARD_SIZE) { c ->
                GemCell(id = (r * 10 + c).toLong(), type = GemType.TOPAZ)
            }
        }
        board[4][4] = GemCell(id = 999L, type = GemType.RUBY, special = SpecialType.FLAME)
        val (flameCleared, _) = Match3Engine.expandSpecialClearedCells(
            board = board,
            initialMatched = setOf(GridPos(4, 4)),
            spawnsToKeep = emptySet()
        )
        assertEquals(9, flameCleared.size)

        board[2][3] = GemCell(id = 888L, type = GemType.SAPPHIRE, special = SpecialType.STAR)
        val (starCleared, _) = Match3Engine.expandSpecialClearedCells(
            board = board,
            initialMatched = setOf(GridPos(2, 3)),
            spawnsToKeep = emptySet()
        )
        assertEquals(15, starCleared.size)
    }

    @Test
    fun findBestHint_returnsValidMove() {
        val board = Match3Engine.createInitialBoard(numColors = 6, random = Random(99))
        val hint = Match3Engine.findBestHint(board)
        assertNotNull(hint)
        assertTrue(hint!!.from.isAdjacentTo(hint.to))
    }

    @Test
    fun jewelLevels_has1000ValidStages() {
        assertEquals(1000, JewelLevels.TOTAL_LEVELS)
        assertEquals(3000, JewelLevels.MAX_STARS)
        assertEquals(1000, JewelLevels.all.size)
        assertEquals(1, JewelLevels.forLevel(1).number)
        assertEquals(1000, JewelLevels.forLevel(1000).number)
        assertEquals(1000, JewelLevels.forLevel(1500).number)
        JewelLevels.all.forEachIndexed { idx, level ->
            assertEquals(idx + 1, level.number)
            assertTrue(level.title.isNotBlank())
            assertTrue(level.chapter.isNotBlank())
            assertTrue(level.targetScore > 0)
            assertTrue(level.twoStarScore > level.targetScore)
            assertTrue(level.threeStarScore > level.twoStarScore)
        }
    }
}
