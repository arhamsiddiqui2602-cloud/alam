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
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

@Composable
fun UnityBannerAdView(
    isSdkInitialized: Boolean,
    modifier: Modifier = Modifier,
    placementId: String = stringResource(R.string.unity_banner_placement_id)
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
                BannerView(activity, placementId, UnityBannerSize(320, 50)).apply {
                    listener = object : BannerView.Listener() {
                        override fun onBannerLoaded(bannerAdView: BannerView) {
                            Log.d("UnityBanner", "Banner loaded: $placementId")
                        }

                        override fun onBannerFailedToLoad(
                            bannerAdView: BannerView,
                            errorInfo: BannerErrorInfo
                        ) {
                            Log.w("UnityBanner", "Banner failed (${errorInfo.errorCode}): ${errorInfo.errorMessage}")
                            if (!retried) {
                                retried = true
                                mainHandler.postDelayed({
                                    if (!activity.isFinishing && !activity.isDestroyed) {
                                        runCatching { bannerAdView.load() }
                                    }
                                }, 5000L)
                            }
                        }
                    }
                    load()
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
