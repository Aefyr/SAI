package com.aefyr.sai.billing

// Several states are only produced by the Play flavor's billing implementation.
@Suppress("unused")
enum class BillingManagerStatus {
    NOT_READY, PREPARING, OK, NOT_AVAILABLE
}
