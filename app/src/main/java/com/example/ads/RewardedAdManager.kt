package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

class RewardedAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val adUnitId = appContext.getString(R.string.admob_rewarded_ad_unit_id)

    private var sdkInitialized = false
    private var isPreloading = false
    private var rewardedAd: RewardedAd? = null
    private var activityRef = WeakReference<Activity>(null)
    private var pendingRequest: PendingRequest? = null

    private val _isWaitingToShow = MutableStateFlow(false)
    val isWaitingToShow: StateFlow<Boolean> = _isWaitingToShow.asStateFlow()

    private data class PendingRequest(
        val onPauseForAd: () -> Unit,
        val onResumeAfterAd: () -> Unit,
        val onRewardEarned: () -> Unit,
        val onAdUnavailable: (String) -> Unit
    )

    fun initializeAndPreload(activity: Activity) {
        activityRef = WeakReference(activity)
        if (!sdkInitialized) {
            sdkInitialized = true
            try {
                MobileAds.initialize(appContext) {
                    preloadAd()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "MobileAds.initialize failed: ${t.message}")
            }
        } else {
            preloadAd()
        }
    }

    fun preloadAd() {
        if (rewardedAd != null || isPreloading) return
        isPreloading = true
        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                adUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isPreloading = false
                        rewardedAd = ad
                        val pending = pendingRequest
                        if (pending != null) {
                            pendingRequest = null
                            _isWaitingToShow.value = false
                            val host = activityRef.get()
                            if (host != null && !host.isFinishing && !host.isDestroyed) {
                                rewardedAd = null
                                showLoadedAd(host, ad, pending)
                            }
                        }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w(TAG, "RewardedAd failed to load (${error.code}): ${error.message}")
                        isPreloading = false
                        rewardedAd = null
                        val pending = pendingRequest
                        if (pending != null) {
                            pendingRequest = null
                            _isWaitingToShow.value = false
                            pending.onAdUnavailable(
                                "Ad not ready (${error.code}). Check internet & try again."
                            )
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "RewardedAd.load threw: ${t.message}")
            isPreloading = false
            rewardedAd = null
            val pending = pendingRequest
            if (pending != null) {
                pendingRequest = null
                _isWaitingToShow.value = false
                pending.onAdUnavailable("Ads unavailable on this device.")
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onPauseForAd: () -> Unit,
        onResumeAfterAd: () -> Unit,
        onRewardEarned: () -> Unit,
        onAdUnavailable: (String) -> Unit
    ) {
        activityRef = WeakReference(activity)
        val request = PendingRequest(
            onPauseForAd = onPauseForAd,
            onResumeAfterAd = onResumeAfterAd,
            onRewardEarned = onRewardEarned,
            onAdUnavailable = onAdUnavailable
        )

        val readyAd = rewardedAd
        if (readyAd != null) {
            rewardedAd = null
            pendingRequest = null
            _isWaitingToShow.value = false
            showLoadedAd(activity, readyAd, request)
        } else {
            pendingRequest = request
            _isWaitingToShow.value = true
            preloadAd()
        }
    }

    fun cancelPendingRequest() {
        pendingRequest = null
        _isWaitingToShow.value = false
    }

    private fun showLoadedAd(
        activity: Activity,
        ad: RewardedAd,
        request: PendingRequest
    ) {
        var rewardEarned = false
        var pausedForAd = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                pausedForAd = true
                request.onPauseForAd()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "RewardedAd failed to show (${error.code}): ${error.message}")
                if (pausedForAd) {
                    request.onResumeAfterAd()
                }
                preloadAd()
                request.onAdUnavailable("Unable to open ad right now. Please try again.")
            }

            override fun onAdDismissedFullScreenContent() {
                if (pausedForAd) {
                    request.onResumeAfterAd()
                }
                // Immediately preload the next rewarded ad so the next tap shows an ad again.
                preloadAd()
                if (rewardEarned) {
                    request.onRewardEarned()
                }
            }
        }

        try {
            ad.show(activity) {
                rewardEarned = true
            }
        } catch (t: Throwable) {
            Log.w(TAG, "ad.show failed: ${t.message}")
            if (pausedForAd) {
                request.onResumeAfterAd()
            }
            preloadAd()
            request.onAdUnavailable("Unable to open ad right now.")
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
    }
}
