package io.github.tester947.colorflow.monetization

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import io.github.tester947.colorflow.BuildConfig
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow

/** AdMob through the Next-Gen SDK. The SDK calls back on its own threads, so results are posted. */
class AdMobAds(context: Context) : Ads {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val pacer = InterstitialPacer()
    private var initializing = false
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    override val ready = MutableStateFlow(false)
    override val privacyOptionsRequired = MutableStateFlow(false)

    /** Asks for consent where the law requires it, and loads ads only after that. */
    override fun start(activity: Activity) {
        val consent = UserMessagingPlatform.getConsentInformation(app)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { onConsent(consent) }
            },
            { onConsent(consent) },
        )
        // Consent from an earlier session is enough to start right away.
        onConsent(consent)
    }

    private fun onConsent(consent: ConsentInformation) {
        privacyOptionsRequired.value = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!consent.canRequestAds() || initializing) return
        initializing = true
        thread(name = "ads-init") {
            MobileAds.initialize(app, InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build()) {
                main.post {
                    ready.value = true
                    loadInterstitial()
                    loadRewarded()
                }
            }
        }
    }

    private fun loadInterstitial() {
        InterstitialAd.load(
            AdRequest.Builder(BuildConfig.ADMOB_INTERSTITIAL_ID).build(),
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    main.post { interstitial = ad }
                }
            },
        )
    }

    private fun loadRewarded() {
        RewardedAd.load(
            AdRequest.Builder(BuildConfig.ADMOB_REWARDED_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    main.post { rewarded = ad }
                }
            },
        )
    }

    override fun afterLevel(activity: Activity, then: () -> Unit) {
        if (!pacer.isDue()) return then()
        val ad = interstitial
        interstitial = null
        if (ad == null) {
            if (ready.value) loadInterstitial()
            return then()
        }
        fun finish() {
            main.post {
                loadInterstitial()
                then()
            }
        }
        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = finish()
        }
        ad.show(activity)
    }

    override fun showRewarded(activity: Activity, onResult: (Boolean) -> Unit) {
        val ad = rewarded
        rewarded = null
        if (ad == null) {
            if (ready.value) loadRewarded()
            return onResult(false)
        }
        var earned = false
        fun finish() {
            main.post {
                loadRewarded()
                onResult(earned)
            }
        }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = finish()
        }
        ad.show(activity) { main.post { earned = true } }
    }

    override fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            onConsent(UserMessagingPlatform.getConsentInformation(app))
        }
    }

    @Composable
    override fun Banner(modifier: Modifier) {
        val isReady by ready.collectAsState()
        if (!isReady) return
        val context = LocalContext.current
        val width = LocalConfiguration.current.screenWidthDp
        key(width) {
            val size = remember { AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, width) }
            AndroidView(
                modifier = modifier.fillMaxWidth().height(size.height.dp),
                factory = {
                    AdView(it).apply {
                        loadAd(
                            BannerAdRequest.Builder(BuildConfig.ADMOB_BANNER_ID, size).build(),
                            object : AdLoadCallback<BannerAd> {},
                        )
                    }
                },
                onRelease = AdView::destroy,
            )
        }
    }
}
