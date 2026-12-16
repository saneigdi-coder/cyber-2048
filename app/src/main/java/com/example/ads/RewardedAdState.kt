package com.example.ads

/**
 * Lifecycle states for a rewarded ad request associated with an in-game action (e.g. Undo).
 */
sealed interface RewardedAdState {
    data object Idle : RewardedAdState
    data object Loading : RewardedAdState
    data object Showing : RewardedAdState
    data object Rewarded : RewardedAdState
    data class Failed(val reason: String? = null) : RewardedAdState

    val isBusy: Boolean
        get() = this is Loading || this is Showing
}
