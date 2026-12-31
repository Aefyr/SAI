package com.aefyr.sai.billing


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

    override fun getTitle(): String {
        return mTitle
    }

    override fun getDescription(): String? {
        return mDesc
    }

    override fun getIconUrl(): String? {
        return mIconUrl
    }

    override fun getPrice(): String {
        return ""
    }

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
