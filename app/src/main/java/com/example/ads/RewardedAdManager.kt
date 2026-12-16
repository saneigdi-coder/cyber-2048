package com.example.ads

import android.app.Activity
import ir.tapsell.mediation.Tapsell
import ir.tapsell.mediation.ad.AdStateListener
import ir.tapsell.mediation.ad.request.RequestResultListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface RewardedAdManager {
    val adState: StateFlow<RewardedAdState>

    /** Requests and displays a rewarded ad for the supplied foreground activity. */
    fun requestRewardedAd(activity: Activity)

    /** Resets a terminal state after the consumer has handled the result. */
    fun resetState()
}

/**
 * Tapsell Mediation implementation.
 *
 * The game reward is emitted only from Tapsell's onRewarded callback.
 * Closing or failing to show an ad never grants an undo.
 */
class TapsellRewardedAdManager(
    private val zoneId: String = REWARDED_ZONE_ID,
) : RewardedAdManager {

    private val _adState = MutableStateFlow<RewardedAdState>(RewardedAdState.Idle)
    override val adState: StateFlow<RewardedAdState> = _adState.asStateFlow()

    override fun requestRewardedAd(activity: Activity) {
        if (_adState.value.isBusy) return
        if (activity.isFinishing || activity.isDestroyed) {
            _adState.value = RewardedAdState.Failed("The game activity is not available.")
            return
        }

        _adState.value = RewardedAdState.Loading
        Tapsell.requestRewardedAd(zoneId, object : RequestResultListener {
            override fun onFailure(message: String) {
                _adState.value = RewardedAdState.Failed(message)
            }

            override fun onSuccess(adId: String) {
                if (_adState.value !is RewardedAdState.Loading) return
                if (activity.isFinishing || activity.isDestroyed) {
                    _adState.value = RewardedAdState.Failed("The game activity is no longer available.")
                    return
                }

                _adState.value = RewardedAdState.Showing
                Tapsell.showRewardedAd(adId, activity, object : AdStateListener.Rewarded {
                    override fun onAdClicked() = Unit

                    override fun onAdClosed(completionState: ir.tapsell.mediation.ad.show.AdShowCompletionState) {
                        if (_adState.value is RewardedAdState.Showing) {
                            _adState.value = RewardedAdState.Failed(
                                "The ad was closed before the reward was confirmed."
                            )
                        }
                    }

                    override fun onAdFailed(message: String) {
                        _adState.value = RewardedAdState.Failed(message)
                    }

                    override fun onAdImpression() = Unit

                    override fun onRewarded() {
                        _adState.value = RewardedAdState.Rewarded
                    }
                })
            }
        })
    }

    override fun resetState() {
        if (_adState.value is RewardedAdState.Rewarded || _adState.value is RewardedAdState.Failed) {
            _adState.value = RewardedAdState.Idle
        }
    }

    private companion object {
        const val REWARDED_ZONE_ID = "6b22469c9b608d3f55c29236"
    }
}
