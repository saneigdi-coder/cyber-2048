package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ads.RewardedAdState
import com.example.game.AnimationSpeed
import com.example.game.Direction
import com.example.game.GameUiState

@Composable
fun Cyber2048Screen(
    uiState: GameUiState,
    onSwipe: (Direction) -> Unit,
    onUndo: () -> Unit,
    onDismissUndoAdError: () -> Unit,
    onRequestNewGame: () -> Unit,
    onConfirmNewGame: () -> Unit,
    onDismissRestartConfirmation: () -> Unit,
    onContinueAfterWin: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSelectAnimationSpeed: (AnimationSpeed) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = uiState.showSettings || uiState.showRestartConfirmation) {
        when {
            uiState.showSettings -> onCloseSettings()
            uiState.showRestartConfirmation -> onDismissRestartConfirmation()
        }
    }

    val gesturesEnabled = uiState.isLoaded &&
        !uiState.isGameOver &&
        !uiState.showWinOverlay &&
        !uiState.showSettings &&
        !uiState.showRestartConfirmation &&
        !uiState.undoAdState.isBusy

    Box(
        modifier = modifier
            .fillMaxSize()
            .cyberpunkGridBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (!gesturesEnabled || keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionUp, Key.W -> {
                        onSwipe(Direction.UP)
                        true
                    }
                    Key.DirectionDown, Key.S -> {
                        onSwipe(Direction.DOWN)
                        true
                    }
                    Key.DirectionLeft, Key.A -> {
                        onSwipe(Direction.LEFT)
                        true
                    }
                    Key.DirectionRight, Key.D -> {
                        onSwipe(Direction.RIGHT)
                        true
                    }
                    else -> false
                }
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val isWideLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

            if (isWideLandscape) {
                val maxBoardSide = (maxHeight - 16.dp).coerceAtMost(maxWidth * 0.54f).coerceAtLeast(220.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 980.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CyberHeader(
                            score = uiState.score,
                            bestScore = uiState.bestScore,
                            lastScoreDelta = uiState.lastScoreDelta,
                            isNewBestScore = uiState.isNewBestScore,
                            onOpenSettings = onOpenSettings,
                        )
                        Column {
                            CyberControlsRow(
                                canUndo = uiState.isUndoEnabled,
                                onUndo = onUndo,
                                onNewGame = onRequestNewGame,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            CyberFooter()
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(maxBoardSide),
                    ) {
                        CyberBoard(
                            board = uiState.board,
                            moveSequence = uiState.moveSequence,
                            animationSpeed = uiState.settings.animationSpeed,
                            gestureEnabled = gesturesEnabled,
                            onSwipe = onSwipe,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            BoardStateOverlay(
                                showWin = uiState.showWinOverlay,
                                showGameOver = uiState.isGameOver && !uiState.showWinOverlay,
                                canUndo = uiState.canUndo,
                                isUndoEnabled = uiState.isUndoEnabled,
                                score = uiState.score,
                                onContinuePlaying = onContinueAfterWin,
                                onUndo = onUndo,
                                onRestart = onConfirmNewGame,
                            )
                        }
                    }
                }
            } else {
                // Portrait / Handheld / Foldable vertical layout
                // Reserve vertical space cleanly for header (~140dp), controls (~58dp), footer (~44dp), gaps (~48dp)
                val availableForBoardHeight = (maxHeight - 280.dp).coerceAtLeast(220.dp)
                val boardSide = minOf(maxWidth, availableForBoardHeight, 480.dp)

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    CyberHeader(
                        score = uiState.score,
                        bestScore = uiState.bestScore,
                        lastScoreDelta = uiState.lastScoreDelta,
                        isNewBestScore = uiState.isNewBestScore,
                        onOpenSettings = onOpenSettings,
                    )

                    // Playfield wrapper allows comfortable one-handed swipes around the board too
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .cyberSwipeInput(enabled = gesturesEnabled, onSwipe = onSwipe),
                    ) {
                        CyberBoard(
                            board = uiState.board,
                            moveSequence = uiState.moveSequence,
                            animationSpeed = uiState.settings.animationSpeed,
                            gestureEnabled = false, // Handled by outer playfield wrapper to prevent double-firing
                            onSwipe = onSwipe,
                            modifier = Modifier.size(boardSide),
                        ) {
                            BoardStateOverlay(
                                showWin = uiState.showWinOverlay,
                                showGameOver = uiState.isGameOver && !uiState.showWinOverlay,
                                canUndo = uiState.canUndo,
                                isUndoEnabled = uiState.isUndoEnabled,
                                score = uiState.score,
                                onContinuePlaying = onContinueAfterWin,
                                onUndo = onUndo,
                                onRestart = onConfirmNewGame,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CyberControlsRow(
                            canUndo = uiState.isUndoEnabled,
                            onUndo = onUndo,
                            onNewGame = onRequestNewGame,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CyberFooter()
                    }
                }
            }
        }

        (uiState.undoAdState as? RewardedAdState.Failed)?.let { failure ->
            AlertDialog(
                onDismissRequest = onDismissUndoAdError,
                title = { Text("تبلیغ قابل نمایش نیست") },
                text = {
                    Text(
                        failure.reason?.takeIf { it.isNotBlank() }
                            ?: "در دریافت یا نمایش تبلیغ مشکلی پیش آمد. لطفاً اتصال اینترنت و تنظیمات تبلیغ را بررسی کنید."
                    )
                },
                confirmButton = {
                    TextButton(onClick = onDismissUndoAdError) {
                        Text("متوجه شدم")
                    }
                },
            )
        }

        if (uiState.showRestartConfirmation) {
            RestartConfirmationDialog(
                onConfirm = onConfirmNewGame,
                onDismiss = onDismissRestartConfirmation,
            )
        }

        if (uiState.showSettings) {
            SettingsDialog(
                settings = uiState.settings,
                onToggleSound = onToggleSound,
                onToggleVibration = onToggleVibration,
                onSelectAnimationSpeed = onSelectAnimationSpeed,
                onDismiss = onCloseSettings,
            )
        }
    }
}
