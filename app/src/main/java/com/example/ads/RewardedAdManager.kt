package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.R
import com.unity3d.mediation.LevelPlay
import com.unity3d.mediation.LevelPlayAdError
import com.unity3d.mediation.LevelPlayAdInfo
import com.unity3d.mediation.LevelPlayConfiguration
import com.unity3d.mediation.LevelPlayInitError
import com.unity3d.mediation.LevelPlayInitListener
import com.unity3d.mediation.LevelPlayInitRequest
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAd
import com.unity3d.mediation.interstitial.LevelPlayInterstitialAdListener
import com.unity3d.mediation.rewarded.LevelPlayReward
import com.unity3d.mediation.rewarded.LevelPlayRewardedAd
import com.unity3d.mediation.rewarded.LevelPlayRewardedAdListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

class RewardedAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val appKey = appContext.getString(R.string.levelplay_app_key)
    private val rewardedAdUnitId = appContext.getString(R.string.levelplay_rewarded_ad_unit_id)
    private val interstitialAdUnitId = appContext.getString(R.string.levelplay_interstitial_ad_unit_id)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var isInitializing = false
    private var isSdkReady = false
    private var isPreloadingRewarded = false
    private var isPreloadingInterstitial = false
    private var interstitialRetryScheduled = false
    private var lastInterstitialShownAtMs = 0L
    private var activityRef = WeakReference<Activity>(null)

    private var rewardedAd: LevelPlayRewardedAd? = null
    private var interstitialAd: LevelPlayInterstitialAd? = null

    private var pendingRequest: PendingRequest? = null
    private var activeRewardedRequest: PendingRequest? = null
    private var activeRewardEarned = false
    private var activeInterstitialDone: (() -> Unit)? = null

    private val _isWaitingToShow = MutableStateFlow(false)
    val isWaitingToShow: StateFlow<Boolean> = _isWaitingToShow.asStateFlow()

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private data class PendingRequest(
        val onPauseForAd: () -> Unit,
        val onResumeAfterAd: () -> Unit,
        val onRewardEarned: () -> Unit,
        val onAdUnavailable: (String) -> Unit
    )

    fun initializeAndPreload(activity: Activity) {
        activityRef = WeakReference(activity)
        if (isSdkReady) {
            _isSdkInitialized.value = true
            preloadAd()
            preloadInterstitial()
            return
        }
        if (isInitializing) return
        isInitializing = true
        try {
            val initRequest = LevelPlayInitRequest.Builder(appKey).build()
            LevelPlay.init(
                appContext,
                initRequest,
                object : LevelPlayInitListener {
                    override fun onInitSuccess(configuration: LevelPlayConfiguration) {
                        mainHandler.post {
                            isInitializing = false
                            isSdkReady = true
                            _isSdkInitialized.value = true
                            ensureAdInstances()
                            preloadAd()
                            preloadInterstitial()
                        }
                    }

                    override fun onInitFailed(error: LevelPlayInitError) {
                        Log.w(TAG, "LevelPlay init failed (${error.errorCode}): ${error.errorMessage}")
                        mainHandler.post {
                            isInitializing = false
                            val pending = pendingRequest
                            if (pending != null) {
                                pendingRequest = null
                                _isWaitingToShow.value = false
                                pending.onAdUnavailable(
                                    "Ad not ready (${error.errorCode}). Check internet & try again."
                                )
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "LevelPlay.init threw: ${t.message}")
            isInitializing = false
            val pending = pendingRequest
            if (pending != null) {
                pendingRequest = null
                _isWaitingToShow.value = false
                pending.onAdUnavailable("Ads unavailable on this device.")
            }
        }
    }

    private fun ensureAdInstances() {
        if (rewardedAd == null) {
            val rewardedConfig = LevelPlayRewardedAd.Config.Builder()
                .setBidFloor(BID_FLOOR_USD)
                .build()
            rewardedAd = LevelPlayRewardedAd(rewardedAdUnitId, rewardedConfig).apply {
                setListener(object : LevelPlayRewardedAdListener {
                    override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                        mainHandler.post {
                            isPreloadingRewarded = false
                            val pending = pendingRequest
                            if (pending != null) {
                                pendingRequest = null
                                _isWaitingToShow.value = false
                                val host = activityRef.get()
                                if (host != null && !host.isFinishing && !host.isDestroyed) {
                                    showLoadedRewardedAd(host, pending)
                                }
                            }
                        }
                    }

                    override fun onAdLoadFailed(error: LevelPlayAdError) {
                        Log.w(TAG, "Rewarded failed to load (${error.errorCode}): ${error.errorMessage}")
                        mainHandler.post {
                            isPreloadingRewarded = false
                            val pending = pendingRequest
                            if (pending != null) {
                                pendingRequest = null
                                _isWaitingToShow.value = false
                                pending.onAdUnavailable(
                                    "Ad not ready (${error.errorCode}). Check internet & try again."
                                )
                            }
                        }
                    }

                    override fun onAdDisplayed(adInfo: LevelPlayAdInfo) {
                        mainHandler.post {
                            activeRewardedRequest?.onPauseForAd?.invoke()
                        }
                    }

                    override fun onAdDisplayFailed(error: LevelPlayAdError, adInfo: LevelPlayAdInfo) {
                        Log.w(TAG, "Rewarded failed to display (${error.errorCode}): ${error.errorMessage}")
                        mainHandler.post {
                            val req = activeRewardedRequest
                            activeRewardedRequest = null
                            activeRewardEarned = false
                            req?.onResumeAfterAd?.invoke()
                            preloadAd()
                            req?.onAdUnavailable("Unable to play ad right now. Please try again.")
                        }
                    }

                    override fun onAdClicked(adInfo: LevelPlayAdInfo) = Unit

                    override fun onAdRewarded(reward: LevelPlayReward, adInfo: LevelPlayAdInfo) {
                        mainHandler.post {
                            activeRewardEarned = true
                        }
                    }

                    override fun onAdClosed(adInfo: LevelPlayAdInfo) {
                        mainHandler.post {
                            val req = activeRewardedRequest
                            val earned = activeRewardEarned
                            activeRewardedRequest = null
                            activeRewardEarned = false
                            req?.onResumeAfterAd?.invoke()
                            preloadAd()
                            if (earned) {
                                req?.onRewardEarned?.invoke()
                            }
                        }
                    }
                })
            }
        }

        if (interstitialAd == null) {
            val interstitialConfig = LevelPlayInterstitialAd.Config.Builder()
                .setBidFloor(BID_FLOOR_USD)
                .build()
            interstitialAd = LevelPlayInterstitialAd(interstitialAdUnitId, interstitialConfig).apply {
                setListener(object : LevelPlayInterstitialAdListener {
                    override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                        mainHandler.post {
                            isPreloadingInterstitial = false
                            interstitialRetryScheduled = false
                        }
                    }

                    override fun onAdLoadFailed(error: LevelPlayAdError) {
                        Log.w(TAG, "Interstitial failed to load (${error.errorCode}): ${error.errorMessage}")
                        mainHandler.post {
                            isPreloadingInterstitial = false
                            if (!interstitialRetryScheduled) {
                                interstitialRetryScheduled = true
                                mainHandler.postDelayed({ preloadInterstitial() }, 6000L)
                            }
                        }
                    }

                    override fun onAdDisplayed(adInfo: LevelPlayAdInfo) = Unit

                    override fun onAdDisplayFailed(error: LevelPlayAdError, adInfo: LevelPlayAdInfo) {
                        Log.w(TAG, "Interstitial display failed (${error.errorCode}): ${error.errorMessage}")
                        mainHandler.post {
                            val done = activeInterstitialDone
                            activeInterstitialDone = null
                            preloadInterstitial()
                            done?.invoke()
                        }
                    }

                    override fun onAdClicked(adInfo: LevelPlayAdInfo) = Unit

                    override fun onAdClosed(adInfo: LevelPlayAdInfo) {
                        mainHandler.post {
                            val done = activeInterstitialDone
                            activeInterstitialDone = null
                            preloadInterstitial()
                            done?.invoke()
                        }
                    }
                })
            }
        }
    }

    fun preloadAd() {
        if (!isSdkReady) {
            val host = activityRef.get()
            if (host != null) {
                initializeAndPreload(host)
            }
            return
        }
        ensureAdInstances()
        val ad = rewardedAd ?: return
        if (ad.isAdReady() || isPreloadingRewarded) return
        isPreloadingRewarded = true
        runCatching { ad.loadAd() }.onFailure {
            Log.w(TAG, "Rewarded loadAd threw: ${it.message}")
            isPreloadingRewarded = false
        }
    }

    fun preloadInterstitial() {
        if (!isSdkReady) return
        ensureAdInstances()
        val ad = interstitialAd ?: return
        if (ad.isAdReady() || isPreloadingInterstitial) return
        isPreloadingInterstitial = true
        runCatching { ad.loadAd() }.onFailure {
            Log.w(TAG, "Interstitial loadAd threw: ${it.message}")
            isPreloadingInterstitial = false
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

        val ad = rewardedAd
        if (isSdkReady && ad != null && ad.isAdReady()) {
            pendingRequest = null
            _isWaitingToShow.value = false
            showLoadedRewardedAd(activity, request)
        } else {
            pendingRequest = request
            _isWaitingToShow.value = true
            preloadAd()
        }
    }

    fun showInterstitialIfReady(
        activity: Activity,
        onDone: () -> Unit
    ) {
        activityRef = WeakReference(activity)
        val now = System.currentTimeMillis()
        val cooledDown = now - lastInterstitialShownAtMs >= 30_000L
        val ad = interstitialAd
        if (!isSdkReady || ad == null || !ad.isAdReady() || !cooledDown || activity.isFinishing || activity.isDestroyed) {
            preloadInterstitial()
            onDone()
            return
        }
        lastInterstitialShownAtMs = now
        activeInterstitialDone = onDone
        try {
            ad.showAd(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "Interstitial showAd threw: ${t.message}")
            activeInterstitialDone = null
            preloadInterstitial()
            onDone()
        }
    }

    fun cancelPendingRequest() {
        pendingRequest = null
        _isWaitingToShow.value = false
    }

    private fun showLoadedRewardedAd(
        activity: Activity,
        request: PendingRequest
    ) {
        val ad = rewardedAd
        if (ad == null || !ad.isAdReady()) {
            preloadAd()
            request.onAdUnavailable("Unable to play ad right now. Please try again.")
            return
        }
        activeRewardedRequest = request
        activeRewardEarned = false
        try {
            ad.showAd(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "Rewarded showAd threw: ${t.message}")
            activeRewardedRequest = null
            activeRewardEarned = false
            preloadAd()
            request.onAdUnavailable("Unable to play ad right now.")
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
        const val BID_FLOOR_USD = 0.10
    }
}
