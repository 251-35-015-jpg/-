package com.example.data.ads

import com.example.BuildConfig

/**
 * AdMob Configuration for Bondhumela.
 * Uses official Google Test Ad Unit IDs exclusively in debug builds or whenever
 * production Secrets are not overridden, preventing invalid traffic policy violations.
 */
object AdMobConfig {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"

    private fun resolveAdId(secretValue: String, testFallback: String): String {
        val clean = secretValue.trim()
        if (BuildConfig.DEBUG || clean.isBlank()) return testFallback
        return clean
    }

    val activeAppId: String
        get() = resolveAdId(BuildConfig.ADMOB_APP_ID, TEST_APP_ID)

    val activeBannerAdUnitId: String
        get() = resolveAdId(BuildConfig.ADMOB_BANNER_AD_UNIT_ID, TEST_BANNER_AD_UNIT_ID)

    val activeInterstitialAdUnitId: String
        get() = resolveAdId(BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID, TEST_INTERSTITIAL_AD_UNIT_ID)

    val activeNativeAdUnitId: String
        get() = resolveAdId(BuildConfig.ADMOB_NATIVE_AD_UNIT_ID, TEST_NATIVE_AD_UNIT_ID)

    val hasCustomReleaseSecrets: Boolean
        get() = BuildConfig.ADMOB_APP_ID.isNotBlank() &&
            BuildConfig.ADMOB_APP_ID != TEST_APP_ID &&
            BuildConfig.ADMOB_BANNER_AD_UNIT_ID.isNotBlank() &&
            BuildConfig.ADMOB_BANNER_AD_UNIT_ID != TEST_BANNER_AD_UNIT_ID

    val IS_TEST_MODE: Boolean
        get() = BuildConfig.DEBUG || activeBannerAdUnitId == TEST_BANNER_AD_UNIT_ID
}
