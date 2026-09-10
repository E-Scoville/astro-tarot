package com.astrotarot.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists the app's single paid entitlement: the one-time "Full Sky" unlock
 * (see docs/monetization.md). There is deliberately only one flag here — this
 * app sells one thing, not a matrix of feature flags.
 *
 * Backed by [SharedPreferences] rather than the JSON-file approach used by
 * [FileReadingHistoryStore], because this is a single small boolean written
 * rarely (once, on purchase) and read often (every gate check on the UI
 * thread); SharedPreferences' in-memory cache suits that better than parsing
 * a file on every check.
 *
 * [fullSkyUnlocked] is exposed as a [StateFlow] so UI (e.g. the spread picker
 * or a "Restore purchase" affordance) can react immediately when a purchase
 * completes, without polling or re-reading preferences by hand.
 */
class EntitlementStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _fullSkyUnlocked = MutableStateFlow(readFullSkyUnlocked())

    /** True once the user has purchased the Full Sky unlock. Never resets on its own. */
    val fullSkyUnlocked: StateFlow<Boolean> = _fullSkyUnlocked.asStateFlow()

    /** Synchronous read, for call sites that don't want to collect a flow (e.g. a one-off gate check). */
    fun isFullSkyUnlocked(): Boolean = _fullSkyUnlocked.value

    /**
     * Records the entitlement. Called by the billing layer after a purchase is
     * verified and acknowledged (see [com.astrotarot.billing.BillingManager]),
     * and by any "restore purchases" flow that re-derives entitlement from the
     * Play Billing Library's purchase history.
     *
     * Idempotent: setting the same value twice is harmless, so this is safe to
     * call defensively (e.g. on every app start after a billing library query).
     */
    fun setFullSkyUnlocked(unlocked: Boolean) {
        prefs.edit().putBoolean(KEY_FULL_SKY_UNLOCKED, unlocked).apply()
        _fullSkyUnlocked.value = unlocked
    }

    private fun readFullSkyUnlocked(): Boolean =
        prefs.getBoolean(KEY_FULL_SKY_UNLOCKED, false)

    companion object {
        private const val PREFS_NAME = "astrotarot_entitlements"
        private const val KEY_FULL_SKY_UNLOCKED = "full_sky_unlocked"
    }
}
