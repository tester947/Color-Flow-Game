package io.github.tester947.colorflow.monetization

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface Ads {
    /** True once consent allows ads and the SDK is running. */
    val ready: StateFlow<Boolean>
    val privacyOptionsRequired: StateFlow<Boolean>

    fun start(activity: Activity)

    /** Shows an interstitial if one is due, then calls [then] either way. */
    fun afterLevel(activity: Activity, then: () -> Unit)

    /** [onResult] gets true only if the player earned the reward. */
    fun showRewarded(activity: Activity, onResult: (Boolean) -> Unit)

    fun showPrivacyOptions(activity: Activity)

    @Composable
    fun Banner(modifier: Modifier)
}

/** Used by tests. Rewarded ads always pay out. */
class FakeAds : Ads {
    override val ready = MutableStateFlow(false)
    override val privacyOptionsRequired = MutableStateFlow(false)
    override fun start(activity: Activity) = Unit
    override fun afterLevel(activity: Activity, then: () -> Unit) = then()
    override fun showRewarded(activity: Activity, onResult: (Boolean) -> Unit) = onResult(true)
    override fun showPrivacyOptions(activity: Activity) = Unit

    @Composable
    override fun Banner(modifier: Modifier) = Unit
}

/** Spaces interstitials out so that they stay rare and never hit a new player. */
class InterstitialPacer(private val graceLevels: Int = 5, private val every: Int = 3) {
    private var completed = 0

    fun isDue(): Boolean {
        completed++
        return completed > graceLevels && (completed - graceLevels) % every == 0
    }
}
