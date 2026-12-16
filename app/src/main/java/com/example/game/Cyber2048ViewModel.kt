package com.example.game

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.TapsellRewardedAdManager
import com.example.ads.RewardedAdManager
import com.example.ads.RewardedAdState
import com.example.data.GamePreferencesRepository
import com.example.data.PersistedGameSession
import com.example.feedback.CyberFeedbackManager
import com.example.feedback.FeedbackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

class Cyber2048ViewModel(
    application: Application,
    private val repository: GamePreferencesRepository,
    private val feedback: FeedbackController,
    private val rewardedAdManager: RewardedAdManager,
    private val random: Random = Random.Default,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repository = GamePreferencesRepository(application),
        feedback = CyberFeedbackManager(application),
        rewardedAdManager = TapsellRewardedAdManager(),
    )

    private val idCounter = AtomicLong(1L)
    private val undoStack = ArrayDeque<GameSnapshot>()
    private val maxUndoHistory = 30

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.loadInitialState()
            val maxId = saved.session?.let { s ->
                (s.current.tiles.maxOfOrNull { it.id } ?: 0L)
                    .coerceAtLeast(s.undoStack.flatMap { it.tiles }.maxOfOrNull { it.id } ?: 0L)
            } ?: 0L
            idCounter.set(maxId + 1L)

            if (saved.session != null) {
                undoStack.clear()
                saved.session.undoStack.forEach { undoStack.addLast(it) }
                val board = Cyber2048Engine.fromSnapshot(saved.session.current, ::nextId)
                val isGameOver = !Cyber2048Engine.hasAvailableMoves(board)
                val best = maxOf(saved.bestScore, saved.session.current.score)

                _uiState.value = GameUiState(
                    board = board,
                    score = saved.session.current.score,
                    bestScore = best,
                    canUndo = undoStack.isNotEmpty(),
                    hasWon = saved.session.current.hasWon,
                    keepPlayingAfterWin = saved.session.current.keepPlayingAfterWin,
                    isGameOver = isGameOver,
                    settings = saved.settings,
                    isLoaded = true,
                )
            } else {
                val board = Cyber2048Engine.createNewBoard(::nextId, random)
                _uiState.value = GameUiState(
                    board = board,
                    score = 0,
                    bestScore = saved.bestScore,
                    canUndo = false,
                    hasWon = false,
                    keepPlayingAfterWin = false,
                    isGameOver = false,
                    settings = saved.settings,
                    isLoaded = true,
                )
                persistCurrentState()
            }
        }

        viewModelScope.launch {
            rewardedAdManager.adState.collect { adState ->
                _uiState.update { it.copy(undoAdState = adState) }
                when (adState) {
                    RewardedAdState.Rewarded -> {
                        performUndoInternal()
                        rewardedAdManager.resetState()
                    }
                    is RewardedAdState.Failed -> {
                        // Keep the failure visible until the user dismisses the diagnostic dialog.
                    }
                    RewardedAdState.Idle,
                    RewardedAdState.Loading,
                    RewardedAdState.Showing -> Unit
                }
            }
        }
    }

    fun onSwipe(direction: Direction) {
        val current = _uiState.value
        if (!current.isLoaded) return
        if (current.isGameOver ||
            current.showWinOverlay ||
            current.showSettings ||
            current.showRestartConfirmation ||
            current.undoAdState.isBusy
        ) {
            return
        }

        val snapshotBeforeMove = Cyber2048Engine.toSnapshot(
            board = current.board,
            score = current.score,
            hasWon = current.hasWon,
            keepPlayingAfterWin = current.keepPlayingAfterWin,
        )

        val result = Cyber2048Engine.move(
            board = current.board,
            direction = direction,
            nextId = ::nextId,
            random = random,
            alreadyWon = current.hasWon,
        )

        if (!result.moved) return

        undoStack.addLast(snapshotBeforeMove)
        while (undoStack.size > maxUndoHistory) {
            undoStack.removeFirst()
        }

        val newScore = current.score + result.scoreDelta
        val newBest = maxOf(current.bestScore, newScore)
        val brokeBest = newScore > current.bestScore && current.bestScore > 0
        val newHasWon = current.hasWon || result.reached2048Now || Cyber2048Engine.containsWinTile(result.board)
        val isGameOver = !Cyber2048Engine.hasAvailableMoves(result.board)
        val nextMoveSeq = current.moveSequence + 1L

        _uiState.update { state ->
            state.copy(
                board = result.board,
                score = newScore,
                bestScore = newBest,
                canUndo = undoStack.isNotEmpty(),
                hasWon = newHasWon,
                isGameOver = isGameOver,
                moveSequence = nextMoveSeq,
                lastScoreDelta = if (result.scoreDelta > 0) ScoreDeltaEvent(nextMoveSeq, result.scoreDelta) else null,
                isNewBestScore = state.isNewBestScore || brokeBest,
            )
        }

        // Audio & haptic feedback
        val settings = current.settings
        when {
            result.reached2048Now -> feedback.onWin2048(settings.soundEnabled, settings.vibrationEnabled)
            isGameOver -> feedback.onGameOver(settings.soundEnabled, settings.vibrationEnabled)
            result.maxMergedValue > 0 -> feedback.onMerge(
                mergedValue = result.maxMergedValue,
                soundEnabled = settings.soundEnabled,
                vibrationEnabled = settings.vibrationEnabled,
            )
            else -> feedback.onMove(settings.soundEnabled)
        }

        persistCurrentState()
    }

    fun undo(activity: Activity) {
        val current = _uiState.value
        if (!current.isLoaded || undoStack.isEmpty() || current.undoAdState.isBusy) return

        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)
        rewardedAdManager.requestRewardedAd(activity)
    }

    fun dismissUndoAdError() {
        if (_uiState.value.undoAdState is RewardedAdState.Failed) {
            rewardedAdManager.resetState()
        }
    }

    private fun performUndoInternal() {
        val current = _uiState.value
        if (!current.isLoaded || undoStack.isEmpty()) return

        val previous = undoStack.removeLast()
        val restoredBoard = Cyber2048Engine.fromSnapshot(previous, ::nextId)
        val isGameOver = !Cyber2048Engine.hasAvailableMoves(restoredBoard)

        _uiState.update { state ->
            state.copy(
                board = restoredBoard,
                score = previous.score,
                canUndo = undoStack.isNotEmpty(),
                hasWon = previous.hasWon,
                keepPlayingAfterWin = previous.keepPlayingAfterWin,
                isGameOver = isGameOver,
                moveSequence = state.moveSequence + 1L,
                lastScoreDelta = null,
            )
        }
        persistCurrentState()
    }

    fun requestNewGame() {
        val current = _uiState.value
        if (!current.isLoaded || current.undoAdState.isBusy) return
        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)

        val isFreshGame = current.score == 0 && !current.canUndo && !current.isGameOver && !current.hasWon
        if (isFreshGame || current.isGameOver || current.showWinOverlay) {
            startNewGameInternal()
        } else {
            _uiState.update { it.copy(showRestartConfirmation = true) }
        }
    }

    fun confirmNewGame() {
        val current = _uiState.value
        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)
        startNewGameInternal()
    }

    fun dismissRestartConfirmation() {
        val current = _uiState.value
        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)
        _uiState.update { it.copy(showRestartConfirmation = false) }
    }

    fun continueAfterWin() {
        val current = _uiState.value
        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)
        _uiState.update { it.copy(keepPlayingAfterWin = true) }
        persistCurrentState()
    }

    fun openSettings() {
        val current = _uiState.value
        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)
        _uiState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        val current = _uiState.value
        feedback.onButtonClick(current.settings.soundEnabled, current.settings.vibrationEnabled)
        _uiState.update { it.copy(showSettings = false) }
    }

    fun toggleSound(enabled: Boolean) {
        val updated = _uiState.value.settings.copy(soundEnabled = enabled)
        _uiState.update { it.copy(settings = updated) }
        feedback.onButtonClick(soundEnabled = enabled, vibrationEnabled = updated.vibrationEnabled)
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    fun toggleVibration(enabled: Boolean) {
        val updated = _uiState.value.settings.copy(vibrationEnabled = enabled)
        _uiState.update { it.copy(settings = updated) }
        feedback.onButtonClick(soundEnabled = updated.soundEnabled, vibrationEnabled = enabled)
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        val updated = _uiState.value.settings.copy(animationSpeed = speed)
        _uiState.update { it.copy(settings = updated) }
        feedback.onButtonClick(soundEnabled = updated.soundEnabled, vibrationEnabled = updated.vibrationEnabled)
        viewModelScope.launch { repository.saveSettings(updated) }
    }

    private fun startNewGameInternal() {
        undoStack.clear()
        val newBoard = Cyber2048Engine.createNewBoard(::nextId, random)
        _uiState.update { state ->
            state.copy(
                board = newBoard,
                score = 0,
                canUndo = false,
                hasWon = false,
                keepPlayingAfterWin = false,
                isGameOver = false,
                showRestartConfirmation = false,
                moveSequence = state.moveSequence + 1L,
                lastScoreDelta = null,
                isNewBestScore = false,
            )
        }
        persistCurrentState()
    }

    private fun persistCurrentState() {
        val state = _uiState.value
        if (!state.isLoaded || state.board.isEmpty()) return
        val currentSnapshot = Cyber2048Engine.toSnapshot(
            board = state.board,
            score = state.score,
            hasWon = state.hasWon,
            keepPlayingAfterWin = state.keepPlayingAfterWin,
        )
        val session = PersistedGameSession(
            current = currentSnapshot,
            undoStack = undoStack.toList(),
        )
        val best = state.bestScore
        viewModelScope.launch {
            repository.saveGameState(bestScore = best, session = session)
        }
    }

    private fun nextId(): Long = idCounter.getAndIncrement()

    override fun onCleared() {
        super.onCleared()
        feedback.release()
    }
}
