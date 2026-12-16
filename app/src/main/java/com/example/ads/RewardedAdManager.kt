package com.example.ads

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Independent abstraction layer for rewarded ad orchestration.
 * Future ad SDK integrations (such as Tapsell) should implement this interface
 * and drive [adState] through the Idle -> Loading -> Showing -> Rewarded / Failed lifecycle.
 */
interface RewardedAdManager {
    val adState: StateFlow<RewardedAdState>

    /**
     * Initiates a request to load and display a rewarded ad.
     * Implementations must ignore duplicate calls while [adState] is Loading or Showing.
     */
    fun requestRewardedAd()

    /**
     * Resets terminal states ([RewardedAdState.Rewarded] or [RewardedAdState.Failed])
     * back to [RewardedAdState.Idle] once the consumer has handled the outcome.
     */
    fun resetState()
}

/**
 * Default placeholder implementation used until an ad SDK is attached to the project.
 * Never grants unverified rewards; transitions safely to [RewardedAdState.Failed].
 */
class DefaultRewardedAdManager : RewardedAdManager {

    private val _adState = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
    override val adState: StateFlow<RewardedAdState> = _adState.asStateFlow()

    override fun requestRewardedAd() {
        if (_adState.value.isBusy) return
        _adState.value = RewardedAdState.Loading
        _adState.value = RewardedAdState.Failed(reason = "Rewarded ad provider is not connected.")
    }

    override fun resetState() {
        if (_adState.value is RewardedAdState.Rewarded || _adState.value is RewardedAdState.Failed) {
            _adState.value = RewardedAdState.Idle
        }
    }
}
