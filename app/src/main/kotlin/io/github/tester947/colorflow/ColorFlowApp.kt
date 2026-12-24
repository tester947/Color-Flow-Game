package io.github.tester947.colorflow

import android.app.Application
import io.github.tester947.colorflow.data.GameDao
import io.github.tester947.colorflow.data.GameDatabase
import io.github.tester947.colorflow.data.LevelSource
import io.github.tester947.colorflow.monetization.AdMobAds
import io.github.tester947.colorflow.monetization.Ads
import io.github.tester947.colorflow.monetization.Billing
import io.github.tester947.colorflow.monetization.PlayBilling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Everything the screens depend on. Tests build their own. */
class AppContainer(
    val dao: GameDao,
    val levels: LevelSource,
    val ads: Ads,
    val billing: Billing,
)

class ColorFlowApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val container: AppContainer by lazy {
        val dao = GameDatabase.open(this).dao()
        AppContainer(
            dao = dao,
            levels = LevelSource(this),
            ads = AdMobAds(this),
            billing = PlayBilling(this) { pro -> scope.launch { dao.updatePlayer { it.copy(pro = pro) } } },
        )
    }
}
