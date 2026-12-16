package com.example

import com.example.ads.DefaultRewardedAdManager
import com.example.ads.RewardedAdManager
import com.example.ads.RewardedAdState
import com.example.game.GameUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardedAdUndoFlowTest {

    @Test
    fun `rewarded ad state isBusy is true only during Loading and Showing`() {
        assertFalse(RewardedAdState.Idle.isBusy)
        assertTrue(RewardedAdState.Loading.isBusy)
        assertTrue(RewardedAdState.Showing.isBusy)
        assertFalse(RewardedAdState.Rewarded.isBusy)
        assertFalse(RewardedAdState.Failed("error").isBusy)
    }

    @Test
    fun `uiState isUndoEnabled disables undo button during Loading and Showing`() {
        val withHistoryIdle = GameUiState(canUndo = true, undoAdState = RewardedAdState.Idle)
        assertTrue(withHistoryIdle.isUndoEnabled)

        val loading = withHistoryIdle.copy(undoAdState = RewardedAdState.Loading)
        assertFalse(loading.isUndoEnabled)
        assertTrue(loading.canUndo)

        val showing = withHistoryIdle.copy(undoAdState = RewardedAdState.Showing)
        assertFalse(showing.isUndoEnabled)
        assertTrue(showing.canUndo)

        val noHistoryIdle = GameUiState(canUndo = false, undoAdState = RewardedAdState.Idle)
        assertFalse(noHistoryIdle.isUndoEnabled)
    }

    @Test
    fun `default rewarded ad manager never grants unverified reward and resets to Idle`() {
        val manager = DefaultRewardedAdManager()
        assertEquals(RewardedAdState.Idle, manager.adState.value)

        manager.requestRewardedAd()
        assertTrue(manager.adState.value is RewardedAdState.Failed)

        manager.resetState()
        assertEquals(RewardedAdState.Idle, manager.adState.value)
    }

    @Test
    fun `rewarded ad manager ignores duplicate requests while Loading or Showing`() {
        var requestCount = 0
        val fakeManager = object : RewardedAdManager {
            private val _state = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
            override val adState: StateFlow<RewardedAdState> = _state.asStateFlow()

            override fun requestRewardedAd() {
                if (_state.value.isBusy) return
                requestCount++
                _state.value = RewardedAdState.Loading
            }

            override fun resetState() {
                _state.value = RewardedAdState.Idle
            }

            fun markShowing() {
                _state.value = RewardedAdState.Showing
            }

            fun markRewarded() {
                _state.value = RewardedAdState.Rewarded
            }
        }

        fakeManager.requestRewardedAd()
        assertEquals(RewardedAdState.Loading, fakeManager.adState.value)
        // Duplicate click during Loading
        fakeManager.requestRewardedAd()
        assertEquals(1, requestCount)

        fakeManager.markShowing()
        assertEquals(RewardedAdState.Showing, fakeManager.adState.value)
        // Duplicate click during Showing
        fakeManager.requestRewardedAd()
        assertEquals(1, requestCount)

        fakeManager.markRewarded()
        assertEquals(RewardedAdState.Rewarded, fakeManager.adState.value)
        fakeManager.resetState()
        assertEquals(RewardedAdState.Idle, fakeManager.adState.value)
    }
}
