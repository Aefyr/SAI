package com.aefyr.sai.billing

import androidx.annotation.NonNull
import androidx.annotation.Nullable

class ExternalDonationServiceBillingProduct(
    id: String,
    title: String,
    description: String?,
    iconUri: String?,
    targetUrl: String
) : BillingProduct {

    private val mId: String = id
    private val mTitle: String = title
    private val mDesc: String? = description
    private val mIconUrl: String? = iconUri
    private val mTargetUrl: String = targetUrl

    @NonNull
    override fun getTitle(): String {
        return mTitle
    }

    @Nullable
    override fun getDescription(): String? {
        return mDesc
    }

    @Nullable
    override fun getIconUrl(): String? {
        return mIconUrl
    }

    @NonNull
    override fun getPrice(): String {
        return ""
    }

    @NonNull
    override fun getId(): String {
        return mId
    }

    override fun isPurchased(): Boolean {
        return false
    }

    fun getTargetUrl(): String {
        return mTargetUrl
    }
}
