package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.R
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

class RewardedAdManager(context: Context) {

    private val appContext = context.applicationContext
    private val gameId = appContext.getString(R.string.unity_game_id)
    private val rewardedPlacementId = appContext.getString(R.string.unity_rewarded_placement_id)
    private val interstitialPlacementId = appContext.getString(R.string.unity_interstitial_placement_id)
    private val testMode = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private var isInitializing = false
    private var isPreloadingRewarded = false
    private var isRewardedReady = false
    private var rewardedRetryScheduled = false
    private var isPreloadingInterstitial = false
    private var isInterstitialReady = false
    private var interstitialRetryScheduled = false
    private var lastInterstitialShownAtMs = 0L
    private var activityRef = WeakReference<Activity>(null)
    private var pendingRequest: PendingRequest? = null
    private var pendingTimeoutRunnable: Runnable? = null

    private val _isWaitingToShow = MutableStateFlow(false)
    val isWaitingToShow: StateFlow<Boolean> = _isWaitingToShow.asStateFlow()

    private val _isSdkInitialized = MutableStateFlow(UnityAds.isInitialized)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private data class PendingRequest(
        val onPauseForAd: () -> Unit,
        val onResumeAfterAd: () -> Unit,
        val onRewardEarned: () -> Unit,
        val onAdUnavailable: (String) -> Unit
    )

    fun initializeAndPreload(activity: Activity) {
        activityRef = WeakReference(activity)
        if (UnityAds.isInitialized) {
            _isSdkInitialized.value = true
            preloadAd()
            preloadInterstitial()
            return
        }
        if (isInitializing) return
        isInitializing = true
        try {
            UnityAds.initialize(
                appContext,
                gameId,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        mainHandler.post {
                            isInitializing = false
                            _isSdkInitialized.value = true
                            preloadAd()
                            preloadInterstitial()
                        }
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError,
                        message: String
                    ) {
                        Log.w(TAG, "UnityAds init failed ($error): $message")
                        mainHandler.post {
                            isInitializing = false
                            clearPendingTimeout()
                            val pending = pendingRequest
                            if (pending != null) {
                                pendingRequest = null
                                _isWaitingToShow.value = false
                                pending.onAdUnavailable(
                                    "Ad not ready (${error.name}). Check internet & try again."
                                )
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "UnityAds.initialize threw: ${t.message}")
            isInitializing = false
            clearPendingTimeout()
            val pending = pendingRequest
            if (pending != null) {
                pendingRequest = null
                _isWaitingToShow.value = false
                pending.onAdUnavailable("Ads unavailable on this device.")
            }
        }
    }

    fun preloadAd() {
        if (isRewardedReady || isPreloadingRewarded) return
        if (!UnityAds.isInitialized) {
            val host = activityRef.get()
            if (host != null) {
                initializeAndPreload(host)
            }
            return
        }
        isPreloadingRewarded = true
        try {
            UnityAds.load(
                rewardedPlacementId,
                UnityAdsLoadOptions(),
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(id: String) {
                        mainHandler.post {
                            isPreloadingRewarded = false
                            isRewardedReady = true
                            rewardedRetryScheduled = false
                            clearPendingTimeout()
                            val pending = pendingRequest
                            if (pending != null) {
                                pendingRequest = null
                                _isWaitingToShow.value = false
                                val host = activityRef.get()
                                if (host != null && !host.isFinishing && !host.isDestroyed) {
                                    isRewardedReady = false
                                    showLoadedRewardedAd(host, pending)
                                } else {
                                    pending.onAdUnavailable("Unable to play ad right now.")
                                }
                            }
                        }
                    }

                    override fun onUnityAdsFailedToLoad(
                        id: String,
                        error: UnityAds.UnityAdsLoadError,
                        message: String
                    ) {
                        Log.w(TAG, "UnityAds failed to load $id ($error): $message")
                        mainHandler.post {
                            isPreloadingRewarded = false
                            isRewardedReady = false
                            clearPendingTimeout()
                            val pending = pendingRequest
                            if (pending != null) {
                                pendingRequest = null
                                _isWaitingToShow.value = false
                                pending.onAdUnavailable(
                                    "Ad not ready (${error.name}). Check internet & try again."
                                )
                            }
                            if (!rewardedRetryScheduled) {
                                rewardedRetryScheduled = true
                                mainHandler.postDelayed({
                                    rewardedRetryScheduled = false
                                    preloadAd()
                                }, 8000L)
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "UnityAds.load threw: ${t.message}")
            isPreloadingRewarded = false
            isRewardedReady = false
            clearPendingTimeout()
            val pending = pendingRequest
            if (pending != null) {
                pendingRequest = null
                _isWaitingToShow.value = false
                pending.onAdUnavailable("Ads unavailable on this device.")
            }
        }
    }

    fun preloadInterstitial() {
        if (isInterstitialReady || isPreloadingInterstitial || !UnityAds.isInitialized) return
        isPreloadingInterstitial = true
        try {
            UnityAds.load(
                interstitialPlacementId,
                UnityAdsLoadOptions(),
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(id: String) {
                        mainHandler.post {
                            isPreloadingInterstitial = false
                            isInterstitialReady = true
                            interstitialRetryScheduled = false
                        }
                    }

                    override fun onUnityAdsFailedToLoad(
                        id: String,
                        error: UnityAds.UnityAdsLoadError,
                        message: String
                    ) {
                        Log.w(TAG, "UnityAds interstitial failed to load $id ($error): $message")
                        mainHandler.post {
                            isPreloadingInterstitial = false
                            isInterstitialReady = false
                            if (!interstitialRetryScheduled) {
                                interstitialRetryScheduled = true
                                mainHandler.postDelayed({
                                    interstitialRetryScheduled = false
                                    preloadInterstitial()
                                }, 6000L)
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "UnityAds interstitial load threw: ${t.message}")
            isPreloadingInterstitial = false
            isInterstitialReady = false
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

        if (isRewardedReady) {
            clearPendingTimeout()
            isRewardedReady = false
            pendingRequest = null
            _isWaitingToShow.value = false
            showLoadedRewardedAd(activity, request)
        } else {
            pendingRequest = request
            _isWaitingToShow.value = true
            schedulePendingTimeout()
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
        if (!isInterstitialReady || !cooledDown || activity.isFinishing || activity.isDestroyed) {
            preloadInterstitial()
            onDone()
            return
        }
        isInterstitialReady = false
        lastInterstitialShownAtMs = now
        try {
            UnityAds.show(
                activity,
                interstitialPlacementId,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowStart(id: String) = Unit

                    override fun onUnityAdsShowClick(id: String) = Unit

                    override fun onUnityAdsShowComplete(
                        id: String,
                        state: UnityAds.UnityAdsShowCompletionState
                    ) {
                        mainHandler.post {
                            preloadInterstitial()
                            onDone()
                        }
                    }

                    override fun onUnityAdsShowFailure(
                        id: String,
                        error: UnityAds.UnityAdsShowError,
                        message: String
                    ) {
                        Log.w(TAG, "UnityAds interstitial show failed ($error): $message")
                        mainHandler.post {
                            preloadInterstitial()
                            onDone()
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "UnityAds interstitial show threw: ${t.message}")
            preloadInterstitial()
            onDone()
        }
    }

    fun cancelPendingRequest() {
        clearPendingTimeout()
        pendingRequest = null
        _isWaitingToShow.value = false
    }

    private fun schedulePendingTimeout() {
        clearPendingTimeout()
        val runnable = Runnable {
            pendingTimeoutRunnable = null
            val pending = pendingRequest ?: return@Runnable
            pendingRequest = null
            isPreloadingRewarded = false
            _isWaitingToShow.value = false
            pending.onAdUnavailable("Ad took too long to load. Please try again.")
            preloadAd()
        }
        pendingTimeoutRunnable = runnable
        mainHandler.postDelayed(runnable, PENDING_SHOW_TIMEOUT_MS)
    }

    private fun clearPendingTimeout() {
        pendingTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingTimeoutRunnable = null
    }

    private fun showLoadedRewardedAd(
        activity: Activity,
        request: PendingRequest
    ) {
        var pausedForAd = false
        try {
            UnityAds.show(
                activity,
                rewardedPlacementId,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowStart(id: String) {
                        mainHandler.post {
                            pausedForAd = true
                            request.onPauseForAd()
                        }
                    }

                    override fun onUnityAdsShowClick(id: String) = Unit

                    override fun onUnityAdsShowComplete(
                        id: String,
                        state: UnityAds.UnityAdsShowCompletionState
                    ) {
                        mainHandler.post {
                            if (pausedForAd) {
                                request.onResumeAfterAd()
                            }
                            preloadAd()
                            if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                request.onRewardEarned()
                            }
                        }
                    }

                    override fun onUnityAdsShowFailure(
                        id: String,
                        error: UnityAds.UnityAdsShowError,
                        message: String
                    ) {
                        Log.w(TAG, "UnityAds failed to show $id ($error): $message")
                        mainHandler.post {
                            if (pausedForAd) {
                                request.onResumeAfterAd()
                            }
                            preloadAd()
                            request.onAdUnavailable("Unable to play ad right now. Please try again.")
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "UnityAds.show failed: ${t.message}")
            if (pausedForAd) {
                request.onResumeAfterAd()
            }
            preloadAd()
            request.onAdUnavailable("Unable to play ad right now.")
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
        private const val PENDING_SHOW_TIMEOUT_MS = 12_000L
    }
}
