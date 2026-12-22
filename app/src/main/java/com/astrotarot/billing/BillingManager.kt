package com.astrotarot.billing

import android.app.Activity
import android.content.Context
import com.astrotarot.data.EntitlementStore
import kotlinx.coroutines.flow.StateFlow

/**
 * Seam between the app and the billing SDK that sells the "Full Sky"
 * one-time unlock (see docs/monetization.md for the product/pricing plan).
 * Nothing in this file references a billing SDK: the interface is written
 * against Android + Kotlin stdlib only. The real implementation,
 * [PlayBillingManager] (in `PlayBillingManager.kt`), is written and is what
 * `MainActivity` constructs and drives today; this interface is what keeps
 * that concrete implementation swappable at every call site.
 *
 * Call sites should depend on this interface, never on a concrete
 * implementation, so swapping [NoopBillingManager] for the real thing is a
 * one-line change at the composition root (wherever the app wires up its
 * dependencies).
 */
interface BillingManager {

    companion object {
        /**
         * The managed one-time (INAPP) product id configured in Play Console
         * for the "Full Sky" unlock (see docs/monetization.md — Pricing).
         * [PlayBillingManager] queries/purchases this id; the Play Console
         * product itself does not exist yet, so lookups against it are
         * expected to come back empty until it's created there.
         */
        const val FULL_SKY_PRODUCT_ID = "full_sky_unlock"
    }

    /** Whether the Full Sky unlock is currently owned, mirrored from [EntitlementStore]. */
    val fullSkyUnlocked: StateFlow<Boolean>

    /**
     * Opens the connection to the billing service. Cheap to call more than
     * once; implementations should no-op if already connected/connecting.
     * Should be called before [purchaseFullSky] (e.g. from an Application or
     * top-level Activity's onCreate/onStart).
     */
    fun startConnection()

    /** Releases the billing connection. Call from onDestroy of whatever started it. */
    fun endConnection()

    /**
     * Launches the purchase flow for the Full Sky one-time product and
     * suspends until it resolves.
     *
     * [activity] is required because the real Play Billing flow renders a
     * system UI sheet on top of an Activity; the stub ignores it.
     *
     * Returns `Result.success(true)` once the purchase is completed,
     * acknowledged, and the entitlement persisted; `Result.success(false)` if
     * the user cancelled; `Result.failure` otherwise, with [PurchasePendingException],
     * [StoreUnavailableException] or [ProductUnavailableException] where one of those
     * is the reason. [purchaseMessage] turns the result into words for the reader.
     */
    suspend fun purchaseFullSky(activity: Activity): Result<Boolean>

    /**
     * Re-derives entitlement from the store's purchase history (e.g. after a
     * reinstall, or a "Restore purchase" button) and persists it to
     * [EntitlementStore]. Returns the resulting entitlement state, or a
     * [StoreUnavailableException] when the store could not be asked, so that "you have
     * no purchase" is never said on the strength of a lost connection.
     */
    suspend fun restorePurchases(): Result<Boolean>

    /** The live, localized price of the Full Sky (e.g. "$4.99"), or null if it is unknown. */
    suspend fun fullSkyPrice(): String?

    /**
     * Debug/testing hook: force the Full Sky entitlement on or off WITHOUT a
     * real purchase, so premium features (deep spreads, uncapped history, Your
     * Sky, the natal-enriched Daily Sky) can be exercised before the Play
     * Console product exists. Routes through the same [EntitlementStore] that
     * backs [fullSkyUnlocked], so the live UI flips immediately.
     *
     * This is only ever invoked from a `BuildConfig.DEBUG`-gated developer
     * control (see InfoScreen); it is never wired to any user-facing surface in
     * a release build.
     */
    fun setEntitlementForTesting(unlocked: Boolean)
}

/**
 * Stub [BillingManager], superseded by [PlayBillingManager] as the
 * implementation the app actually constructs (see `MainActivity`). Kept
 * around as the rollback path: it never talks to any store, simply mirrors
 * whatever is already recorded in [EntitlementStore], and [purchaseFullSky]
 * / [restorePurchases] both fail with [NotImplementedError] rather than
 * silently granting or denying entitlement.
 *
 * If the real integration ever needs to be pulled, swapping the
 * composition root back to this class keeps the app buildable and the gate
 * call sites (spread picker, history cap, Your Sky — see
 * docs/monetization.md) working against the same interface, with a single,
 * obvious point of failure if something tries to actually charge money
 * while this stub is active.
 */
class NoopBillingManager(context: Context) : BillingManager {

    private val entitlementStore = EntitlementStore(context)

    override val fullSkyUnlocked: StateFlow<Boolean> = entitlementStore.fullSkyUnlocked

    override fun startConnection() {
        // TODO: wire Play Billing Library 7.x
        // Real implementation:
        //   billingClient = BillingClient.newBuilder(context)
        //       .setListener(purchasesUpdatedListener)
        //       .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        //       .build()
        //   billingClient.startConnection(object : BillingClientStateListener { ... })
        // No-op here: there is no connection to open.
    }

    override fun endConnection() {
        // TODO: wire Play Billing Library 7.x — billingClient.endConnection()
        // No-op here.
    }

    override suspend fun purchaseFullSky(activity: Activity): Result<Boolean> {
        // TODO: wire Play Billing Library 7.x. The real implementation must:
        //  1. Query the one-time product details via
        //     billingClient.queryProductDetails(QueryProductDetailsParams...)
        //     for the managed in-app product configured in Play Console
        //     (see docs/monetization.md for the product id / pricing plan).
        //  2. Build BillingFlowParams with a OneTimePurchaseOfferDetails
        //     token from that ProductDetails, and call
        //     billingClient.launchBillingFlow(activity, params).
        //  3. Receive the result in the PurchasesUpdatedListener registered
        //     in startConnection(), verify the Purchase (signature / state
        //     == PURCHASED), and if not yet acknowledged call
        //     billingClient.acknowledgePurchase(...).
        //  4. On successful acknowledgement, call
        //     entitlementStore.setFullSkyUnlocked(true) and resolve this
        //     suspend function's continuation with Result.success(true).
        //  5. Resolve with Result.success(false) on user cancellation
        //     (BillingResponseCode.USER_CANCELED), Result.failure otherwise.
        return Result.failure(
            NotImplementedError("BillingManager: real Play Billing integration not wired yet")
        )
    }

    override suspend fun restorePurchases(): Result<Boolean> {
        // TODO: wire Play Billing Library 7.x. The real implementation must:
        //  1. Call billingClient.queryPurchasesAsync for ProductType.INAPP.
        //  2. If a PURCHASED, acknowledged purchase of the Full Sky product
        //     is present, call entitlementStore.setFullSkyUnlocked(true).
        //  3. If none is present, leave the existing entitlement alone
        //     rather than revoking it purely on an empty/failed query
        //     (e.g. offline) — only an explicit refund signal should revoke.
        return Result.failure(
            NotImplementedError("BillingManager: real Play Billing integration not wired yet")
        )
    }

    override suspend fun fullSkyPrice(): String? = null

    override fun setEntitlementForTesting(unlocked: Boolean) {
        entitlementStore.setFullSkyUnlocked(unlocked)
    }
}
