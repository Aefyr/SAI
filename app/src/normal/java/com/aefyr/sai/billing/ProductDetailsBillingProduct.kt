package com.aefyr.sai.billing

import com.android.billingclient.api.ProductDetails

class ProductDetailsBillingProduct(private val mProductDetails: ProductDetails) : BillingProduct {

    private var mIsPurchased: Boolean = false

    override fun getTitle(): String = mProductDetails.getTitle()

    override fun getDescription(): String? = mProductDetails.getDescription()

    override fun getIconUrl(): String? = mProductDetails.getIconUrl()

    override fun getPrice(): String {
        val offerDetails = mProductDetails.getOneTimePurchaseOfferDetails()
        return if (offerDetails != null) offerDetails.getFormattedPrice() else ""
    }

    override fun getId(): String = mProductDetails.getProductId()

    internal fun setPurchased(purchased: Boolean) {
        mIsPurchased = purchased
    }

    override fun isPurchased(): Boolean = mIsPurchased

    fun getProductDetails(): ProductDetails = mProductDetails
}
