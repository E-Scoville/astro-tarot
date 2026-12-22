package com.astrotarot.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.astrotarot.data.EntitlementStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Real Google Play Billing Library 9.x implementation of [BillingManager].
 *
 * Sells exactly one thing — the one-time (non-consumable, `INAPP`) "Full Sky"
 * unlock, [BillingManager.FULL_SKY_PRODUCT_ID] — per docs/monetization.md.
 * No subscriptions, no consumables, no other products.
 *
 * The managed product does not exist in Play Console yet (see the wiring
 * checklist in docs/monetization.md). Every entry point here is written to
 * degrade gracefully rather than crash when that's true:
 *  - [startConnection] simply won't reach a ready client if Play Billing
 *    itself is unavailable on the device; every other call checks
 *    [BillingClient.isReady] rather than assuming a live connection.
 *  - [purchaseFullSky] treats "product query succeeded but returned zero
 *    results" (the exact shape of "id not configured yet") as an ordinary
 *    `Result.failure`, not a crash.
 *  - [restorePurchases] never revokes an existing local entitlement on a
 *    failed/empty query (e.g. offline) — only an explicit owned, purchased
 *    record for the Full Sky product ever grants it, and absence of one is
 *    never treated as evidence of a refund.
 */
class PlayBillingManager(context: Context) : BillingManager {

    private val appContext = context.applicationContext
    private val entitlementStore = EntitlementStore(appContext)

    override val fullSkyUnlocked: StateFlow<Boolean> = entitlementStore.fullSkyUnlocked

    override fun setEntitlementForTesting(unlocked: Boolean) {
        entitlementStore.setFullSkyUnlocked(unlocked)
    }

    private var billingClient: BillingClient? = null
    private var connecting = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** The purchase flow currently awaiting a [PurchasesUpdatedListener] callback, if any. */
    private var pendingPurchaseDeferred: CompletableDeferred<Result<Boolean>>? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases
                if (list.isNullOrEmpty()) {
                    completePending(Result.success(false))
                } else {
                    list.forEach(::handlePurchase)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                completePending(Result.success(false))
            }
            else -> {
                completePending(
                    Result.failure(
                        IllegalStateException(
                            billingResult.debugMessage.ifBlank { "Billing error ${billingResult.responseCode}" }
                        )
                    )
                )
            }
        }
    }

    private fun completePending(result: Result<Boolean>) {
        pendingPurchaseDeferred?.complete(result)
        pendingPurchaseDeferred = null
    }

    private fun newBillingClient(): BillingClient =
        BillingClient.newBuilder(appContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()

    override fun startConnection() {
        val existing = billingClient
        if (connecting) return
        if (existing != null && existing.isReady) {
            // Already connected, so just ask again: a pending payment may have cleared.
            scope.launch { restorePurchases() }
            return
        }
        connecting = true
        val client = existing ?: newBillingClient().also { billingClient = it }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                connecting = false
                // Pick up anything already owned: a purchase from before a reinstall,
                // or a pending payment that has cleared since the app was last open.
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { restorePurchases() }
                }
            }

            override fun onBillingServiceDisconnected() {
                connecting = false
                // Left disconnected rather than auto-retried; the next call that
                // needs a connection (purchaseFullSky/restorePurchases) reconnects
                // via ensureConnected().
            }
        })
    }

    override fun endConnection() {
        scope.coroutineContext.cancelChildren()
        billingClient?.endConnection()
        billingClient = null
        connecting = false
    }

    /** Ensures a ready [BillingClient], reconnecting if needed. Never throws. */
    private suspend fun ensureConnected(): Boolean {
        val existing = billingClient
        if (existing != null && existing.isReady) return true
        return suspendCancellableCoroutine { cont ->
            val client = existing ?: newBillingClient().also { billingClient = it }
            connecting = true
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    connecting = false
                    if (cont.isActive) {
                        cont.resume(billingResult.responseCode == BillingClient.BillingResponseCode.OK, null)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    connecting = false
                    if (cont.isActive) cont.resume(false, null)
                }
            })
        }
    }

    /**
     * Looks up the Full Sky product's [ProductDetails]. Returns
     * `Result.success(null)` — not a failure — when Play Billing responds OK
     * with an empty list, which is exactly what happens while the product id
     * isn't configured in Play Console yet.
     */
    private suspend fun queryFullSkyProductDetails(): Result<ProductDetails?> {
        val client = billingClient
            ?: return Result.failure(IllegalStateException("Billing client not connected"))
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BillingManager.FULL_SKY_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        return suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { billingResult, queryResult ->
                if (!cont.isActive) return@queryProductDetailsAsync
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(Result.success(queryResult.productDetailsList.firstOrNull()), null)
                } else {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                billingResult.debugMessage.ifBlank { "Billing error ${billingResult.responseCode}" }
                            )
                        ),
                        null,
                    )
                }
            }
        }
    }

    override suspend fun purchaseFullSky(activity: Activity): Result<Boolean> {
        if (pendingPurchaseDeferred?.isActive == true) {
            return Result.failure(IllegalStateException("A Full Sky purchase is already in progress"))
        }
        if (!ensureConnected()) {
            return Result.failure(StoreUnavailableException())
        }

        val productDetails = queryFullSkyProductDetails()
            .getOrElse { return Result.failure(StoreUnavailableException()) }
            ?: return Result.failure(
                ProductUnavailableException()
            )

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val deferred = CompletableDeferred<Result<Boolean>>()
        pendingPurchaseDeferred = deferred

        val client = billingClient
        val launchResult = client?.launchBillingFlow(activity, flowParams)
        if (client == null || launchResult == null || launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            pendingPurchaseDeferred = null
            return Result.failure(
                IllegalStateException(
                    "Could not open the purchase flow: ${launchResult?.debugMessage ?: "billing client not connected"}"
                )
            )
        }

        // Resolved later by purchasesUpdatedListener -> handlePurchase/completePending.
        return deferred.await()
    }

    /** Acknowledges [purchase] if needed, then grants/persists entitlement and resolves the pending purchase. */
    private fun handlePurchase(purchase: Purchase) {
        if (!purchase.products.contains(BillingManager.FULL_SKY_PRODUCT_ID)) return

        when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (purchase.isAcknowledged) {
                    entitlementStore.setFullSkyUnlocked(true)
                    completePending(Result.success(true))
                    return
                }
                val client = billingClient
                if (client == null) {
                    completePending(Result.failure(IllegalStateException("Billing client not connected")))
                    return
                }
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                client.acknowledgePurchase(ackParams) { ackResult ->
                    if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        entitlementStore.setFullSkyUnlocked(true)
                        completePending(Result.success(true))
                    } else {
                        completePending(
                            Result.failure(
                                IllegalStateException(
                                    ackResult.debugMessage.ifBlank { "Could not confirm the purchase" }
                                )
                            )
                        )
                    }
                }
            }
            Purchase.PurchaseState.PENDING -> {
                // Payment not yet finalized (e.g. a pending cash-based method).
                // Entitlement is only granted once Play reports PURCHASED — this
                // is neither a cancellation nor an error, just "not yet," and the
                // reader is told so.
                completePending(Result.failure(PurchasePendingException()))
            }
            else -> completePending(Result.success(false))
        }
    }

    override suspend fun restorePurchases(): Result<Boolean> {
        val currentEntitlement = entitlementStore.isFullSkyUnlocked()
        if (!ensureConnected()) {
            // Guardrail: an unreachable billing service must never revoke an
            // existing local entitlement — only ever leave it exactly as-is.
            return Result.failure(StoreUnavailableException())
        }
        val client = billingClient ?: return Result.failure(StoreUnavailableException())

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        val queried = suspendCancellableCoroutine<Pair<BillingResult, List<Purchase>>> { cont ->
            client.queryPurchasesAsync(params) { billingResult, purchases ->
                if (cont.isActive) cont.resume(billingResult to purchases, null)
            }
        }
        val (billingResult, purchases) = queried

        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            // Query failed (e.g. offline). Per docs/monetization.md's ethical
            // guardrails: never revoke on a failed/empty query — only an
            // explicit, verified owned purchase ever changes entitlement here.
            return Result.failure(StoreUnavailableException())
        }

        val fullSkyPurchase = purchases.firstOrNull {
            it.products.contains(BillingManager.FULL_SKY_PRODUCT_ID) &&
                it.purchaseState == Purchase.PurchaseState.PURCHASED
        }

        if (fullSkyPurchase == null) {
            // Not found this query — could be a fresh install with no history,
            // or a transient gap. Either way, leave any existing entitlement
            // untouched rather than inferring a revocation from absence.
            return Result.success(currentEntitlement)
        }

        if (fullSkyPurchase.isAcknowledged) {
            entitlementStore.setFullSkyUnlocked(true)
            return Result.success(true)
        }

        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(fullSkyPurchase.purchaseToken)
            .build()
        val ackResult = suspendCancellableCoroutine<BillingResult> { cont ->
            client.acknowledgePurchase(ackParams) { result ->
                if (cont.isActive) cont.resume(result, null)
            }
        }
        return if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
            entitlementStore.setFullSkyUnlocked(true)
            Result.success(true)
        } else {
            // Couldn't confirm acknowledgement this time; don't grant yet, and
            // don't revoke whatever was already recorded.
            Result.failure(StoreUnavailableException())
        }
    }

    override suspend fun fullSkyPrice(): String? {
        if (!ensureConnected()) return null
        return queryFullSkyProductDetails().getOrNull()
            ?.oneTimePurchaseOfferDetails
            ?.formattedPrice
    }
}
