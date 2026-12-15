package com.example.game

import kotlin.random.Random

object Cyber2048Engine {
    const val GRID_SIZE = 4
    const val WIN_VALUE = 2048

    fun emptyBoard(): List<List<Tile?>> =
        List(GRID_SIZE) { List(GRID_SIZE) { null } }

    fun createNewBoard(
        nextId: () -> Long,
        random: Random = Random.Default,
    ): List<List<Tile?>> {
        val mutable = MutableList(GRID_SIZE) { MutableList<Tile?>(GRID_SIZE) { null } }
        spawnRandomTile(mutable, nextId, random)
        spawnRandomTile(mutable, nextId, random)
        return mutable.map { it.toList() }
    }

    fun move(
        board: List<List<Tile?>>,
        direction: Direction,
        nextId: () -> Long,
        random: Random = Random.Default,
        alreadyWon: Boolean = false,
    ): MoveResult {
        val mutable = MutableList(GRID_SIZE) { MutableList<Tile?>(GRID_SIZE) { null } }
        var scoreDelta = 0
        var moved = false
        var maxMergedValue = 0
        var reached2048Now = false

        for (lineIndex in 0 until GRID_SIZE) {
            // Extract coordinates along the direction of movement (from target front to back).
            val coords = lineCoordinates(lineIndex, direction)
            val existingTiles = coords.mapNotNull { (r, c) -> board[r][c] }

            val resultTiles = mutableListOf<Tile>()
            var i = 0
            while (i < existingTiles.size) {
                val targetIndex = resultTiles.size
                val (targetR, targetC) = coords[targetIndex]
                val first = existingTiles[i]

                if (i + 1 < existingTiles.size && existingTiles[i + 1].value == first.value) {
                    val second = existingTiles[i + 1]
                    val mergedValue = first.value * 2
                    scoreDelta += mergedValue
                    if (mergedValue > maxMergedValue) {
                        maxMergedValue = mergedValue
                    }
                    if (!alreadyWon && mergedValue >= WIN_VALUE) {
                        reached2048Now = true
                    }

                    val firstMoved = first.copy(
                        row = targetR,
                        col = targetC,
                        previousRow = first.row,
                        previousCol = first.col,
                        mergedFrom = null,
                        isNew = false,
                    )
                    val secondMoved = second.copy(
                        row = targetR,
                        col = targetC,
                        previousRow = second.row,
                        previousCol = second.col,
                        mergedFrom = null,
                        isNew = false,
                    )

                    resultTiles.add(
                        Tile(
                            id = nextId(),
                            value = mergedValue,
                            row = targetR,
                            col = targetC,
                            previousRow = null,
                            previousCol = null,
                            mergedFrom = firstMoved to secondMoved,
                            isNew = false,
                        )
                    )
                    moved = true
                    i += 2
                } else {
                    if (first.row != targetR || first.col != targetC) {
                        moved = true
                    }
                    resultTiles.add(
                        first.copy(
                            row = targetR,
                            col = targetC,
                            previousRow = first.row,
                            previousCol = first.col,
                            mergedFrom = null,
                            isNew = false,
                        )
                    )
                    i += 1
                }
            }

            for (tile in resultTiles) {
                mutable[tile.row][tile.col] = tile
            }
        }

        if (!moved) {
            // Preserve existing board cleanly without spurious previous positions
            val cleanBoard = board.map { row ->
                row.map { tile ->
                    tile?.copy(
                        previousRow = null,
                        previousCol = null,
                        mergedFrom = null,
                        isNew = false,
                    )
                }
            }
            return MoveResult(
                board = cleanBoard,
                scoreDelta = 0,
                moved = false,
                maxMergedValue = 0,
                reached2048Now = false,
            )
        }

        spawnRandomTile(mutable, nextId, random)
        return MoveResult(
            board = mutable.map { it.toList() },
            scoreDelta = scoreDelta,
            moved = true,
            maxMergedValue = maxMergedValue,
            reached2048Now = reached2048Now,
        )
    }

    fun hasAvailableMoves(board: List<List<Tile?>>): Boolean {
        for (r in 0 until GRID_SIZE) {
            for (c in 0 until GRID_SIZE) {
                val tile = board[r][c] ?: return true
                if (c + 1 < GRID_SIZE && board[r][c + 1]?.value == tile.value) return true
                if (r + 1 < GRID_SIZE && board[r + 1][c]?.value == tile.value) return true
            }
        }
        return false
    }

    fun containsWinTile(board: List<List<Tile?>>): Boolean =
        board.any { row -> row.any { tile -> (tile?.value ?: 0) >= WIN_VALUE } }

    fun toSnapshot(
        board: List<List<Tile?>>,
        score: Int,
        hasWon: Boolean,
        keepPlayingAfterWin: Boolean,
    ): GameSnapshot {
        val tiles = buildList {
            for (r in 0 until GRID_SIZE) {
                for (c in 0 until GRID_SIZE) {
                    board[r][c]?.let { tile ->
                        add(TileSnapshot(id = tile.id, value = tile.value, row = r, col = c))
                    }
                }
            }
        }
        return GameSnapshot(
            tiles = tiles,
            score = score,
            hasWon = hasWon,
            keepPlayingAfterWin = keepPlayingAfterWin,
        )
    }

    fun fromSnapshot(
        snapshot: GameSnapshot,
        idAllocator: () -> Long,
    ): List<List<Tile?>> {
        val mutable = MutableList(GRID_SIZE) { MutableList<Tile?>(GRID_SIZE) { null } }
        for (cell in snapshot.tiles) {
            if (cell.row in 0 until GRID_SIZE && cell.col in 0 until GRID_SIZE && cell.value > 0) {
                val safeId = if (cell.id > 0L) cell.id else idAllocator()
                mutable[cell.row][cell.col] = Tile(
                    id = safeId,
                    value = cell.value,
                    row = cell.row,
                    col = cell.col,
                )
            }
        }
        return mutable.map { it.toList() }
    }

    private fun lineCoordinates(lineIndex: Int, direction: Direction): List<Pair<Int, Int>> =
        when (direction) {
            Direction.LEFT -> List(GRID_SIZE) { i -> lineIndex to i }
            Direction.RIGHT -> List(GRID_SIZE) { i -> lineIndex to (GRID_SIZE - 1 - i) }
            Direction.UP -> List(GRID_SIZE) { i -> i to lineIndex }
            Direction.DOWN -> List(GRID_SIZE) { i -> (GRID_SIZE - 1 - i) to lineIndex }
        }

    private fun spawnRandomTile(
        board: MutableList<MutableList<Tile?>>,
        nextId: () -> Long,
        random: Random,
    ): Boolean {
        val emptyCells = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until GRID_SIZE) {
            for (c in 0 until GRID_SIZE) {
                if (board[r][c] == null) {
                    emptyCells.add(r to c)
                }
            }
        }
        if (emptyCells.isEmpty()) return false
        val (r, c) = emptyCells[random.nextInt(emptyCells.size)]
        val value = if (random.nextFloat() < 0.9f) 2 else 4
        board[r][c] = Tile(
            id = nextId(),
            value = value,
            row = r,
            col = c,
            isNew = true,
        )
        return true
    }
}
