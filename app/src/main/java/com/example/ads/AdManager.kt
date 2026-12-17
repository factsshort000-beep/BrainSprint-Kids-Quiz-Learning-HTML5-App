package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdMobIds {
    val bannerUnitId: String
        get() = if (BuildConfig.DEBUG) {
            "ca-app-pub-3940256099942544/9214589741"
        } else {
            "ca-app-pub-8270222141185971/9936200346"
        }

    val rewardedUnitId: String
        get() = if (BuildConfig.DEBUG) {
            "ca-app-pub-3940256099942544/5224354917"
        } else {
            "ca-app-pub-8270222141185971/2274421455"
        }

    val interstitialUnitId: String
        get() = if (BuildConfig.DEBUG) {
            "ca-app-pub-3940256099942544/1033173712"
        } else {
            "ca-app-pub-8270222141185971/9277457898"
        }
}

class AdManager(private val appContext: Context) {

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingRewarded = false
    private var isLoadingInterstitial = false

    private var lastInterstitialShownAtMs: Long = 0L
    private var completedLevelsSinceInterstitial: Int = 0

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    companion object {
        private const val INTERSTITIAL_COOLDOWN_MS = 180_000L
        private const val LEVELS_PER_INTERSTITIAL = 3
    }

    fun initialize() {
        if (initialized) return
        initialized = true
        try {
            MobileAds.initialize(appContext) {
                preloadRewarded()
                preloadInterstitial()
            }
        } catch (_: Throwable) {
            // Gracefully handle offline / non-Play-Services environments
        }
    }

    fun preloadRewarded() {
        if (rewardedAd != null || isLoadingRewarded) return
        isLoadingRewarded = true
        try {
            RewardedAd.load(
                appContext,
                AdMobIds.rewardedUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoadingRewarded = false
                        rewardedAd = ad
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewarded = false
                        rewardedAd = null
                        _isRewardedReady.value = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingRewarded = false
        }
    }

    fun preloadInterstitial() {
        if (interstitialAd != null || isLoadingInterstitial) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                appContext,
                AdMobIds.interstitialUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoadingInterstitial = false
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingInterstitial = false
                        interstitialAd = null
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingInterstitial = false
        }
    }

    fun recordLevelCompletedForInterstitial() {
        completedLevelsSinceInterstitial++
    }

    fun maybeShowInterstitialAtBreak(
        activity: Activity?,
        onFinished: () -> Unit
    ) {
        val now = System.currentTimeMillis()
        val elapsedSinceLast = now - lastInterstitialShownAtMs
        val capSatisfied = completedLevelsSinceInterstitial >= LEVELS_PER_INTERSTITIAL &&
            (lastInterstitialShownAtMs == 0L || elapsedSinceLast >= INTERSTITIAL_COOLDOWN_MS)

        val ad = interstitialAd
        if (!capSatisfied || ad == null || activity == null || activity.isFinishing) {
            onFinished()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preloadInterstitial()
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                preloadInterstitial()
                onFinished()
            }

            override fun onAdShowedFullScreenContent() {
                lastInterstitialShownAtMs = System.currentTimeMillis()
                completedLevelsSinceInterstitial = 0
            }
        }
        ad.show(activity)
    }

    fun showRewardedForRevive(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null || activity == null || activity.isFinishing) {
            preloadRewarded()
            onUnavailable()
            return
        }

        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
                if (earned) {
                    onRewardEarned()
                } else {
                    onDismissedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
                onUnavailable()
            }
        }

        ad.show(activity) {
            earned = true
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Dedicated non-overlapping adaptive banner container for Menu & Level Select screens.
 * Collapses gracefully when offline or if no ad fills (never draws fake/placeholder ads).
 */
@Composable
fun BannerAdSlot(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val adWidthDp = config.screenWidthDp.coerceAtLeast(320)
    var adLoaded by remember { mutableStateOf(false) }

    val adView = remember(adWidthDp) {
        runCatching {
            AdView(context).apply {
                adUnitId = AdMobIds.bannerUnitId
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setAdSize(
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
                )
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }.getOrNull()
    }

    DisposableEffect(adView) {
        onDispose {
            runCatching { adView?.destroy() }
        }
    }

    if (adLoaded && adView != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { adView },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
