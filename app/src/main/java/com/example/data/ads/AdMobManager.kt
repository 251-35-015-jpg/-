package com.example.data.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdMobManager {
    private const val TAG = "BondhumelaAds"
    private const val MIN_INTERSTITIAL_INTERVAL_MS = 120_000L

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private val _interstitialStatus = MutableStateFlow("প্রস্তুত নয়")
    val interstitialStatus: StateFlow<String> = _interstitialStatus.asStateFlow()

    private var interstitialAd: InterstitialAd? = null
    private var lastShownAtMs: Long = 0L

    fun initialize(context: Context) {
        if (_isSdkInitialized.value) return
        runCatching {
            MobileAds.initialize(context.applicationContext) {
                _isSdkInitialized.value = true
            }
        }.onFailure { err ->
            Log.w(TAG, "MobileAds initialization skipped/failed: ${err.message}")
        }
    }

    fun loadInterstitial(context: Context) {
        initialize(context)
        _interstitialStatus.value = "লোড হচ্ছে..."
        runCatching {
            InterstitialAd.load(
                context.applicationContext,
                AdMobConfig.activeInterstitialAdUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        _interstitialStatus.value = "প্রস্তুত"
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        _interstitialStatus.value = "লোড ব্যর্থ (${error.code})"
                    }
                }
            )
        }.onFailure {
            interstitialAd = null
            _interstitialStatus.value = "সার্ভিস অনুপলব্ধ"
        }
    }

    fun showInterstitialIfReady(
        activity: Activity,
        bypassCooldown: Boolean = false,
        onComplete: () -> Unit = {}
    ): Boolean {
        val ad = interstitialAd
        val now = System.currentTimeMillis()
        if (ad == null || (!bypassCooldown && now - lastShownAtMs < MIN_INTERSTITIAL_INTERVAL_MS)) {
            onComplete()
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                lastShownAtMs = System.currentTimeMillis()
                _interstitialStatus.value = "প্রদর্শিত হয়েছে"
                loadInterstitial(activity)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                _interstitialStatus.value = "প্রদর্শন ব্যর্থ"
                onComplete()
            }
        }
        ad.show(activity)
        return true
    }
}
