package com.example

import com.example.data.GamePreferencesRepository
import com.example.data.PersistedGameSession
import com.example.game.Cyber2048Engine
import com.example.game.Direction
import com.example.game.GameSnapshot
import com.example.game.TileSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

class Cyber2048SerializationAndLogicTest {

    @Test
    fun `session json serialization round-trip preserves board score win flags and undo stack`() {
        val current = GameSnapshot(
            tiles = listOf(
                TileSnapshot(id = 10L, value = 1024, row = 0, col = 0),
                TileSnapshot(id = 11L, value = 2048, row = 2, col = 3),
            ),
            score = 24560,
            hasWon = true,
            keepPlayingAfterWin = true,
        )
        val undo1 = GameSnapshot(
            tiles = listOf(
                TileSnapshot(id = 8L, value = 1024, row = 0, col = 0),
                TileSnapshot(id = 9L, value = 1024, row = 2, col = 2),
            ),
            score = 22512,
            hasWon = false,
            keepPlayingAfterWin = false,
        )

        val encoded = GamePreferencesRepository.encodeSession(
            PersistedGameSession(current = current, undoStack = listOf(undo1))
        )
        val decoded = GamePreferencesRepository.decodeSession(encoded)

        assertNotNull(decoded)
        assertEquals(current, decoded!!.current)
        assertEquals(listOf(undo1), decoded.undoStack)
    }

    @Test
    fun `corrupt or empty json returns null safely`() {
        assertNull(GamePreferencesRepository.decodeSession(""))
        assertNull(GamePreferencesRepository.decodeSession("{not valid json"))
        assertNull(GamePreferencesRepository.decodeSession("{\"current\":{\"tiles\":[]}}"))
    }

    @Test
    fun `snapshot reconstruction restores exact board and allows subsequent moves`() {
        val ids = AtomicLong(1L)
        val board = Cyber2048Engine.createNewBoard({ ids.getAndIncrement() }, Random(11))
        val snapshot = Cyber2048Engine.toSnapshot(board, score = 64, hasWon = false, keepPlayingAfterWin = false)
        val restored = Cyber2048Engine.fromSnapshot(snapshot) { ids.getAndIncrement() }

        assertEquals(
            board.map { row -> row.map { it?.value } },
            restored.map { row -> row.map { it?.value } },
        )

        val next = Cyber2048Engine.move(restored, Direction.LEFT, { ids.getAndIncrement() }, Random(11))
        assertTrue(next.board.flatten().count { it != null } >= 2)
    }
}
