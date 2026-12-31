package com.aefyr.sai.billing

import androidx.annotation.NonNull
import androidx.annotation.Nullable

interface BillingProduct {

    @NonNull
    fun getTitle(): String

    @Nullable
    fun getDescription(): String?

    @Nullable
    fun getIconUrl(): String?

    @NonNull
    fun getPrice(): String

    @NonNull
    fun getId(): String

    fun isPurchased(): Boolean

}
