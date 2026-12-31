package com.aefyr.sai.billing

enum class DonationStatus {
    UNKNOWN, PENDING, DONATED, NOT_DONATED, NOT_AVAILABLE;

    fun unlocksThemes(): Boolean {
        return this == DONATED
    }
}
