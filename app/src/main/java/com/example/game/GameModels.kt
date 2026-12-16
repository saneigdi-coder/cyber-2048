package com.example.game

import com.example.ads.RewardedAdState

enum class Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
}

enum class AnimationSpeed(
    val slideDurationMs: Int,
    val mergeDurationMs: Int,
    val label: String,
    val description: String,
) {
    STANDARD(
        slideDurationMs = 120,
        mergeDurationMs = 135,
        label = "Standard",
        description = "Balanced kinetic glide & pulse",
    ),
    FAST(
        slideDurationMs = 70,
        mergeDurationMs = 85,
        label = "Turbo",
        description = "Ultra-snappy competitive response",
    ),
    MINIMAL(
        slideDurationMs = 0,
        mergeDurationMs = 0,
        label = "Instant",
        description = "Zero-delay direct grid updates",
    ),
}

data class Tile(
    val id: Long,
    val value: Int,
    val row: Int,
    val col: Int,
    val previousRow: Int? = null,
    val previousCol: Int? = null,
    val mergedFrom: Pair<Tile, Tile>? = null,
    val isNew: Boolean = false,
)

data class TileSnapshot(
    val id: Long,
    val value: Int,
    val row: Int,
    val col: Int,
)

data class GameSnapshot(
    val tiles: List<TileSnapshot>,
    val score: Int,
    val hasWon: Boolean,
    val keepPlayingAfterWin: Boolean,
)

data class MoveResult(
    val board: List<List<Tile?>>,
    val scoreDelta: Int,
    val moved: Boolean,
    val maxMergedValue: Int,
    val reached2048Now: Boolean,
)

data class GameSettings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.STANDARD,
)

data class ScoreDeltaEvent(
    val id: Long,
    val delta: Int,
)

data class GameUiState(
    val board: List<List<Tile?>> = emptyList(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val canUndo: Boolean = false,
    val hasWon: Boolean = false,
    val keepPlayingAfterWin: Boolean = false,
    val isGameOver: Boolean = false,
    val showRestartConfirmation: Boolean = false,
    val showSettings: Boolean = false,
    val moveSequence: Long = 0L,
    val lastScoreDelta: ScoreDeltaEvent? = null,
    val isNewBestScore: Boolean = false,
    val settings: GameSettings = GameSettings(),
    val isLoaded: Boolean = false,
    val undoAdState: RewardedAdState = RewardedAdState.Idle,
) {
    val showWinOverlay: Boolean
        get() = hasWon && !keepPlayingAfterWin

    val isUndoEnabled: Boolean
        get() = canUndo && !undoAdState.isBusy
}
