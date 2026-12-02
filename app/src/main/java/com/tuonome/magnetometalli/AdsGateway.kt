package com.tuonome.magnetometalli

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AdsGateway(private val activity: Activity, private val settings: SettingsStore) {
    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    private val mutableReady = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = mutableReady
    private val mutablePrivacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = mutablePrivacyOptionsRequired
    private val mutableMessage = MutableStateFlow("")
    val message: StateFlow<String> = mutableMessage
    private var initialized = false
    private var rewardedBusy = false

    fun requestConsent() {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                if (error != null) mutableMessage.value = error.message
                refreshStatus()
            }
            // A prior session may already permit ads.
            refreshStatus()
        }, { error ->
            mutableMessage.value = error.message
            refreshStatus()
        })
    }

    private fun refreshStatus() {
        mutablePrivacyOptionsRequired.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        mutableReady.value = consent.canRequestAds()
        if (mutableReady.value && !initialized) {
            initialized = true
            MobileAds.initialize(activity)
        }
    }

    fun showPrivacyOptions() {
        if (!mutablePrivacyOptionsRequired.value) return
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) mutableMessage.value = error.message
            refreshStatus()
        }
    }

    fun reward24Hours() {
        if (!mutableReady.value || rewardedBusy || settings.adsSuppressed()) return
        rewardedBusy = true
        RewardedAd.load(
            activity, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedBusy = false
                    ad.show(activity) { _: RewardItem ->
                        settings.grantNoAds24Hours()
                    }
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedBusy = false
                    mutableMessage.value = error.message
                }
            }
        )
    }
}

@Composable
fun MagnetometerBanner(visible: Boolean, allowed: Boolean) {
    if (!visible || !allowed) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val ad = remember(context) {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = BuildConfig.ADMOB_BANNER_ID
        }
    }
    DisposableEffect(ad) {
        ad.loadAd(AdRequest.Builder().build())
        onDispose { ad.destroy() }
    }
    AndroidView(factory = { ad }, modifier = Modifier.fillMaxWidth())
}
