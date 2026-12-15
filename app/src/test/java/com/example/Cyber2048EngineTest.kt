package com.example

import com.example.game.Cyber2048Engine
import com.example.game.Direction
import com.example.game.Tile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

class Cyber2048EngineTest {

    private fun boardFromInts(rows: List<List<Int>>, idGen: AtomicLong = AtomicLong(1L)): List<List<Tile?>> =
        rows.mapIndexed { r, row ->
            row.mapIndexed { c, value ->
                if (value == 0) null else Tile(id = idGen.getAndIncrement(), value = value, row = r, col = c)
            }
        }

    private fun intsFromBoard(board: List<List<Tile?>>): List<List<Int>> =
        board.map { row -> row.map { it?.value ?: 0 } }

    @Test
    fun `new board starts with exactly two tiles of value 2 or 4`() {
        val ids = AtomicLong(1L)
        val board = Cyber2048Engine.createNewBoard({ ids.getAndIncrement() }, Random(42))
        val tiles = board.flatten().filterNotNull()
        assertEquals(2, tiles.size)
        assertTrue(tiles.all { it.value == 2 || it.value == 4 })
        assertTrue(tiles.all { it.isNew })
    }

    @Test
    fun `single merge per move rule on 2 2 2 2 and 2 2 4 0`() {
        val ids = AtomicLong(100L)
        val board = boardFromInts(
            listOf(
                listOf(2, 2, 2, 2),
                listOf(2, 2, 4, 0),
                listOf(4, 2, 2, 0),
                listOf(0, 0, 0, 0),
            ),
            ids,
        )

        val res = Cyber2048Engine.move(board, Direction.LEFT, { ids.getAndIncrement() }, Random(1))
        assertTrue(res.moved)
        assertEquals(16, res.scoreDelta) // 4 + 4 (row 0) + 4 (row 1) + 4 (row 2)

        val rows = intsFromBoard(res.board)
        // Row 0 -> [4, 4, 0, 0] (plus at most 1 spawned tile on entire board)
        assertEquals(4, rows[0][0])
        assertEquals(4, rows[0][1])
        // Row 1 -> [4, 4, ...]
        assertEquals(4, rows[1][0])
        assertEquals(4, rows[1][1])
        // Row 2 -> [4, 4, ...]
        assertEquals(4, rows[2][0])
        assertEquals(4, rows[2][1])
    }

    @Test
    fun `all four directions slide and merge accurately`() {
        val ids = AtomicLong(100L)
        val rightBoard = boardFromInts(
            listOf(
                listOf(2, 0, 2, 0),
                listOf(0, 4, 4, 0),
                listOf(0, 0, 0, 0),
                listOf(0, 0, 0, 0),
            ),
            ids,
        )
        val rightRes = Cyber2048Engine.move(rightBoard, Direction.RIGHT, { ids.getAndIncrement() }, Random(2))
        val rightInts = intsFromBoard(rightRes.board)
        assertEquals(4, rightInts[0][3])
        assertEquals(8, rightInts[1][3])
        assertEquals(12, rightRes.scoreDelta)

        val upBoard = boardFromInts(
            listOf(
                listOf(8, 0, 0, 0),
                listOf(8, 0, 0, 0),
                listOf(0, 0, 0, 0),
                listOf(4, 0, 0, 0),
            ),
            ids,
        )
        val upRes = Cyber2048Engine.move(upBoard, Direction.UP, { ids.getAndIncrement() }, Random(3))
        val upInts = intsFromBoard(upRes.board)
        assertEquals(16, upInts[0][0])
        assertEquals(4, upInts[1][0])

        val downBoard = boardFromInts(
            listOf(
                listOf(0, 0, 0, 2),
                listOf(0, 0, 0, 0),
                listOf(0, 0, 0, 2),
                listOf(0, 0, 0, 4),
            ),
            ids,
        )
        val downRes = Cyber2048Engine.move(downBoard, Direction.DOWN, { ids.getAndIncrement() }, Random(4))
        val downInts = intsFromBoard(downRes.board)
        assertEquals(4, downInts[3][3])
        assertEquals(4, downInts[2][3])
    }

    @Test
    fun `invalid move returns moved false and does not spawn a new tile`() {
        val ids = AtomicLong(100L)
        val board = boardFromInts(
            listOf(
                listOf(2, 4, 8, 16),
                listOf(0, 0, 0, 0),
                listOf(0, 0, 0, 0),
                listOf(0, 0, 0, 0),
            ),
            ids,
        )
        val beforeCount = board.flatten().count { it != null }
        val res = Cyber2048Engine.move(board, Direction.UP, { ids.getAndIncrement() }, Random(5))
        assertFalse(res.moved)
        assertEquals(0, res.scoreDelta)
        assertEquals(beforeCount, res.board.flatten().count { it != null })
        assertEquals(intsFromBoard(board), intsFromBoard(res.board))
    }

    @Test
    fun `merged tiles retain mergedFrom animation metadata and sliding tiles preserve ids`() {
        val ids = AtomicLong(10L)
        val board = boardFromInts(
            listOf(
                listOf(0, 2, 0, 2),
                listOf(0, 0, 0, 8),
                listOf(0, 0, 0, 0),
                listOf(0, 0, 0, 0),
            ),
            ids,
        )
        val eightId = board[1][3]!!.id
        val res = Cyber2048Engine.move(board, Direction.LEFT, { ids.getAndIncrement() }, Random(6))

        val merged = res.board[0][0]
        assertNotNull(merged)
        assertEquals(4, merged!!.value)
        val mergedPair = merged.mergedFrom
        assertNotNull(mergedPair)
        assertEquals(0, mergedPair!!.first.previousRow)
        assertEquals(1, mergedPair.first.previousCol)
        assertEquals(0, mergedPair.second.previousRow)
        assertEquals(3, mergedPair.second.previousCol)

        val slidEight = res.board[1][0]
        assertNotNull(slidEight)
        assertEquals(eightId, slidEight!!.id)
        assertEquals(1, slidEight.previousRow)
        assertEquals(3, slidEight.previousCol)
        assertNull(slidEight.mergedFrom)
    }

    @Test
    fun `win detection triggers once when reaching 2048 and continues cleanly`() {
        val ids = AtomicLong(10L)
        val board = boardFromInts(
            listOf(
                listOf(1024, 1024, 0, 0),
                listOf(2, 4, 0, 0),
                listOf(0, 0, 0, 0),
                listOf(0, 0, 0, 0),
            ),
            ids,
        )
        val winRes = Cyber2048Engine.move(board, Direction.LEFT, { ids.getAndIncrement() }, Random(7), alreadyWon = false)
        assertTrue(winRes.reached2048Now)
        assertTrue(Cyber2048Engine.containsWinTile(winRes.board))
        assertEquals(2048, winRes.maxMergedValue)

        // Subsequent move with alreadyWon = true should not re-trigger win overlay flag
        val nextRes = Cyber2048Engine.move(winRes.board, Direction.RIGHT, { ids.getAndIncrement() }, Random(7), alreadyWon = true)
        assertFalse(nextRes.reached2048Now)
    }

    @Test
    fun `game over detection checks both empty cells and adjacent matches`() {
        val ids = AtomicLong(10L)
        val deadBoard = boardFromInts(
            listOf(
                listOf(2, 4, 8, 16),
                listOf(16, 8, 4, 2),
                listOf(2, 4, 8, 16),
                listOf(16, 8, 4, 2),
            ),
            ids,
        )
        assertFalse(Cyber2048Engine.hasAvailableMoves(deadBoard))

        val aliveByVerticalMatch = boardFromInts(
            listOf(
                listOf(2, 4, 8, 16),
                listOf(16, 8, 4, 2),
                listOf(2, 4, 4, 16),
                listOf(16, 8, 4, 2),
            ),
            ids,
        )
        assertTrue(Cyber2048Engine.hasAvailableMoves(aliveByVerticalMatch))
    }

    @Test
    fun `rapid 200 sequential moves maintain grid invariants`() {
        val ids = AtomicLong(1L)
        val rng = Random(99)
        var board = Cyber2048Engine.createNewBoard({ ids.getAndIncrement() }, rng)
        val dirs = Direction.entries

        repeat(200) { step ->
            val dir = dirs[step % dirs.size]
            val res = Cyber2048Engine.move(board, dir, { ids.getAndIncrement() }, rng)
            board = res.board
            val tiles = board.flatten().filterNotNull()
            // Every tile's row/col must match its matrix indices and have unique IDs
            assertEquals(tiles.size, tiles.map { it.id }.toSet().size)
            for (r in 0 until 4) {
                for (c in 0 until 4) {
                    board[r][c]?.let { t ->
                        assertEquals(r, t.row)
                        assertEquals(c, t.col)
                        assertTrue(t.value >= 2)
                    }
                }
            }
            if (!Cyber2048Engine.hasAvailableMoves(board)) {
                board = Cyber2048Engine.createNewBoard({ ids.getAndIncrement() }, rng)
            }
        }
    }
}
