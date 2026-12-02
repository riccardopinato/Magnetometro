package com.tuonome.magnetometalli

import android.app.Activity
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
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

class BillingGateway(private val activity: Activity, private val settings: SettingsStore) {
    companion object { const val PRO_ID = "magnetometalli_pro" }

    private val mutableMessage = MutableStateFlow("")
    val message: StateFlow<String> = mutableMessage
    private val mutablePrice = MutableStateFlow<String?>(null)
    val price: StateFlow<String?> = mutablePrice
    private var product: ProductDetails? = null
    private var selectedOfferToken: String? = null
    private var ready = false

    private val client = BillingClient.newBuilder(activity)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases?.forEach(::handlePurchase)
            } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
                mutableMessage.value = "Google Play: ${result.debugMessage}"
            }
        }
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    fun connect() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                ready = result.responseCode == BillingClient.BillingResponseCode.OK
                if (ready) {
                    queryProduct()
                    restore()
                } else mutableMessage.value = "Play Billing: ${result.debugMessage}"
            }
            override fun onBillingServiceDisconnected() { ready = false }
        })
    }

    private fun queryProduct() {
        if (!ready) return
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRO_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )).build()
        client.queryProductDetailsAsync(params) { result, response ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                product = response.productDetailsList.firstOrNull { it.productId == PRO_ID }
                val offer = product?.oneTimePurchaseOfferDetailsList?.firstOrNull()
                selectedOfferToken = offer?.offerToken
                mutablePrice.value = offer?.formattedPrice
            } else mutableMessage.value = "Pro product unavailable: ${result.debugMessage}"
        }
    }

    fun buy() {
        if (!ready) {
            mutableMessage.value = "Google Play not connected"
            return
        }
        val details = product ?: run {
            queryProduct()
            mutableMessage.value = "Product details not ready"
            return
        }
        val option = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        selectedOfferToken?.takeIf { it.isNotBlank() }?.let { option.setOfferToken(it) }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(option.build())).build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            mutableMessage.value = result.debugMessage
        }
    }

    fun restore() {
        if (!ready) return // Offline: keep only prior Play-confirmed cache.
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val owned = purchases.filter {
                    PRO_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                if (owned.isEmpty()) settings.setVerifiedPro(false)
                else owned.forEach(::handlePurchase)
            } else {
                mutableMessage.value = "Restore failed: ${result.debugMessage}"
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (PRO_ID !in purchase.products) return
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> mutableMessage.value = "Purchase pending"
            Purchase.PurchaseState.PURCHASED -> {
                // Play client state is reconciled on launch/resume. A production backend
                // should independently verify purchase tokens before fulfillment.
                if (purchase.isAcknowledged) {
                    settings.setVerifiedPro(true)
                    mutableMessage.value = "Pro activated"
                } else {
                    val params = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken).build()
                    client.acknowledgePurchase(params) { result ->
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            settings.setVerifiedPro(true)
                            mutableMessage.value = "Pro activated"
                        } else mutableMessage.value = "Purchase acknowledgement failed"
                    }
                }
            }
        }
    }

    fun close() { client.endConnection() }
}
