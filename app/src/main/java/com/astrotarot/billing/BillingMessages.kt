package com.astrotarot.billing

/** Google Play could not be reached, so nothing is known about the purchase. */
class StoreUnavailableException : Exception("Google Play could not be reached")

/** Google Play answered, but does not offer the Full Sky on this account or in this build. */
class ProductUnavailableException : Exception("The Full Sky is not on sale")

/** The purchase was made with a payment that has not cleared yet (cash, bank transfer). */
class PurchasePendingException : Exception("The payment has not cleared")

/**
 * What to tell the reader after a purchase attempt. Every outcome gets an answer except
 * their own cancellation, which needs none.
 */
fun purchaseMessage(result: Result<Boolean>): String? = result.fold(
    onSuccess = { unlocked -> if (unlocked) "The Full Sky is yours. Thank you." else null },
    onFailure = { e ->
        when (e) {
            is PurchasePendingException ->
                "Your payment is still going through. The Full Sky opens by itself once it clears."
            is StoreUnavailableException ->
                "Google Play couldn't be reached, so nothing was charged. Check your connection and try again."
            is ProductUnavailableException ->
                "The Full Sky isn't on sale here yet. Nothing was charged."
            else ->
                "The purchase didn't go through. If you were charged, tap Restore purchase."
        }
    },
)

/** What to tell the reader after "Restore purchase". */
fun restoreMessage(result: Result<Boolean>): String = result.fold(
    onSuccess = { unlocked ->
        if (unlocked) "Your purchase is restored. The Full Sky is open."
        else "No earlier purchase was found on this Google account."
    },
    onFailure = { "Google Play couldn't be reached. Check your connection and try again." },
)
