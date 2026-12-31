package com.aefyr.sai.billing


interface BillingProduct {

    fun getTitle(): String

    fun getDescription(): String?

    fun getIconUrl(): String?

    // Constant in the F-Droid implementation; the Play flavor reads product details.
    @Suppress("SameReturnValue")
    fun getPrice(): String

    fun getId(): String

    // Constant in the F-Droid implementation; the Play flavor tracks purchases.
    @Suppress("SameReturnValue")
    fun isPurchased(): Boolean

}
