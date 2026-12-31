package com.aefyr.sai.billing

// PENDING and NOT_DONATED are only produced by the Play flavor's billing implementation.
@Suppress("unused")
enum class DonationStatus {
    UNKNOWN, PENDING, DONATED, NOT_DONATED, NOT_AVAILABLE;

    fun unlocksThemes(): Boolean {
        return this == DONATED
    }
}
