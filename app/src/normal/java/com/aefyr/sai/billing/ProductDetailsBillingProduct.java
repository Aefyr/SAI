package com.aefyr.sai.billing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.billingclient.api.ProductDetails;

public class ProductDetailsBillingProduct implements BillingProduct {

    private ProductDetails mProductDetails;
    private boolean mIsPurchased;

    public ProductDetailsBillingProduct(ProductDetails productDetails) {
        mProductDetails = productDetails;
    }

    @NonNull
    @Override
    public String getTitle() {
        return mProductDetails.getTitle();
    }

    @Nullable
    @Override
    public String getDescription() {
        return mProductDetails.getDescription();
    }

    @Nullable
    @Override
    public String getIconUrl() {
        return mProductDetails.getIconUrl();
    }

    @NonNull
    @Override
    public String getPrice() {
        ProductDetails.OneTimePurchaseOfferDetails offerDetails = mProductDetails.getOneTimePurchaseOfferDetails();
        return offerDetails != null ? offerDetails.getFormattedPrice() : "";
    }

    @NonNull
    @Override
    public String getId() {
        return mProductDetails.getProductId();
    }

    void setPurchased(boolean purchased) {
        mIsPurchased = purchased;
    }

    @Override
    public boolean isPurchased() {
        return mIsPurchased;
    }

    public ProductDetails getProductDetails() {
        return mProductDetails;
    }
}
