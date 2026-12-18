package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.unity3d.mediation.LevelPlayAdError
import com.unity3d.mediation.LevelPlayAdInfo
import com.unity3d.mediation.LevelPlayAdSize
import com.unity3d.mediation.banner.LevelPlayBannerAdView
import com.unity3d.mediation.banner.LevelPlayBannerAdViewListener

@Composable
fun UnityBannerAdView(
    isSdkInitialized: Boolean,
    modifier: Modifier = Modifier,
    adUnitId: String = stringResource(R.string.levelplay_banner_ad_unit_id)
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    if (!isSdkInitialized || activity == null) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .width(320.dp)
                .height(50.dp),
            factory = {
                var retried = false
                val config = LevelPlayBannerAdView.Config.Builder()
                    .setAdSize(LevelPlayAdSize.BANNER)
                    .setBidFloor(RewardedAdManager.BID_FLOOR_USD)
                    .build()
                LevelPlayBannerAdView(activity, adUnitId, config).apply {
                    setBannerListener(object : LevelPlayBannerAdViewListener {
                        override fun onAdLoaded(adInfo: LevelPlayAdInfo) {
                            Log.d("LevelPlayBanner", "Banner loaded: $adUnitId (${adInfo.adNetwork})")
                        }

                        override fun onAdLoadFailed(error: LevelPlayAdError) {
                            Log.w("LevelPlayBanner", "Banner failed (${error.errorCode}): ${error.errorMessage}")
                            if (!retried) {
                                retried = true
                                mainHandler.postDelayed({
                                    if (!activity.isFinishing && !activity.isDestroyed) {
                                        runCatching { loadAd() }
                                    }
                                }, 5000L)
                            }
                        }

                        override fun onAdDisplayed(adInfo: LevelPlayAdInfo) = Unit
                        override fun onAdDisplayFailed(adInfo: LevelPlayAdInfo, error: LevelPlayAdError) = Unit
                        override fun onAdClicked(adInfo: LevelPlayAdInfo) = Unit
                        override fun onAdCollapsed(adInfo: LevelPlayAdInfo) = Unit
                        override fun onAdExpanded(adInfo: LevelPlayAdInfo) = Unit
                        override fun onAdLeftApplication(adInfo: LevelPlayAdInfo) = Unit
                    })
                    loadAd()
                }
            },
            onRelease = { bannerView ->
                mainHandler.removeCallbacksAndMessages(null)
                runCatching { bannerView.destroy() }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
