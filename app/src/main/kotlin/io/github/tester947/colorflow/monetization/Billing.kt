package io.github.tester947.colorflow.monetization

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The one-time Pro purchase: no ads and unlimited hints. */
interface Billing {
    /** Localized price, or null while Pro can't be bought. */
    val price: StateFlow<String?>

    fun start()
    fun buy(activity: Activity)
    fun restore()
}

/** Used by tests. */
class FakeBilling(price: String? = null) : Billing {
    override val price = MutableStateFlow(price)
    override fun start() = Unit
    override fun buy(activity: Activity) = Unit
    override fun restore() = Unit
}

class PlayBilling(context: Context, private val onPro: (Boolean) -> Unit) : Billing {
    private var product: ProductDetails? = null
    override val price = MutableStateFlow<String?>(null)

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            if (result.isOk && purchases != null && purchases.any(::isPro)) grant(purchases)
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override fun start() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (!result.isOk) return
                loadProduct()
                restore()
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    private fun loadProduct() {
        val query = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRO_ID)
                    .setProductType(ProductType.INAPP)
                    .build(),
            ),
        ).build()
        client.queryProductDetailsAsync(query) { result, found ->
            if (!result.isOk) return@queryProductDetailsAsync
            product = found.productDetailsList.firstOrNull()
            price.value = product?.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    override fun buy(activity: Activity) {
        val details = product ?: return
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        details.oneTimePurchaseOfferDetails?.offerToken?.let(item::setOfferToken)
        client.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item.build())).build(),
        )
    }

    /** Play is the source of truth, so a refund also turns Pro off. */
    override fun restore() {
        val query = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        client.queryPurchasesAsync(query) { result, purchases ->
            if (!result.isOk) return@queryPurchasesAsync
            if (purchases.any(::isPro)) grant(purchases) else onPro(false)
        }
    }

    private fun grant(purchases: List<Purchase>) {
        onPro(true)
        // Play refunds a purchase that is not acknowledged within three days.
        purchases.filter { isPro(it) && !it.isAcknowledged }.forEach {
            val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build()
            client.acknowledgePurchase(params) {}
        }
    }

    private fun isPro(purchase: Purchase) =
        purchase.productsList.any { it.productId == PRO_ID } &&
            purchase.purchaseState == Purchase.PurchaseState.PURCHASED

    private val BillingResult.isOk get() = responseCode == BillingResponseCode.OK

    companion object {
        const val PRO_ID = "pro_upgrade"
    }
}
