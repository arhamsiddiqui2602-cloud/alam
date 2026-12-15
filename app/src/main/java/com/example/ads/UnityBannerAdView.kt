package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    var isBannerLoaded by remember { mutableStateOf(false) }

    if (!isSdkInitialized || activity == null) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isBannerLoaded) 50.dp else 1.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = {
                BannerView(activity, placementId, UnityBannerSize(320, 50)).apply {
                    listener = object : BannerView.Listener() {
                        override fun onBannerLoaded(bannerAdView: BannerView) {
                            isBannerLoaded = true
                        }

                        override fun onBannerFailedToLoad(
                            bannerAdView: BannerView,
                            errorInfo: BannerErrorInfo
                        ) {
                            Log.w("UnityBanner", "Banner failed (${errorInfo.errorCode}): ${errorInfo.errorMessage}")
                            isBannerLoaded = false
                        }
                    }
                    load()
                }
            },
            onRelease = { bannerView ->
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
