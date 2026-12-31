package com.aefyr.sai.billing

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.drawable.Drawable
import android.util.Log

import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.preference.PreferenceManager

import com.aefyr.sai.R
import com.aefyr.sai.ui.dialogs.SimpleAlertDialogFragment
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight

import java.util.Collections

//TODO rewrite this
class DefaultBillingManager private constructor(context: Context) : BillingManager, PurchasesUpdatedListener, BillingClientStateListener {
    private val mBillingStatus: MutableLiveData<BillingManagerStatus> = MutableLiveData(BillingManagerStatus.NOT_READY)
    private val mDonationStatus: MutableLiveData<DonationStatus> = MutableLiveData(DonationStatus.UNKNOWN)

    private val mPurchasedSkus: MutableSet<String> = HashSet()

    private val mAllProducts: MutableLiveData<List<BillingProduct>> = MutableLiveData(Collections.emptyList<BillingProduct>())
    private val mPurchasedProducts: MutableLiveData<List<BillingProduct>> = MutableLiveData(Collections.emptyList<BillingProduct>())
    private val mPurchasableProducts: MutableLiveData<List<BillingProduct>> = MutableLiveData(Collections.emptyList<BillingProduct>())

    private val mContext: Context = context.getApplicationContext()

    private lateinit var mBillingClient: BillingClient

    init {
        if (areGooglePlayServicesAvailable()) {
            mDonationStatus.setValue(getCachedDonationStatus())
            setupGooglePlayBilling()
        } else {
            mBillingStatus.setValue(BillingManagerStatus.NOT_AVAILABLE)
            mDonationStatus.setValue(DonationStatus.NOT_AVAILABLE)
        }

        sInstance = this
    }

    private fun setupGooglePlayBilling() {
        mBillingClient = BillingClient.newBuilder(mContext)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .setListener(this)
            .build()

        connectBillingService()
    }

    private fun connectBillingService() {
        if (mBillingStatus.getValue() != BillingManagerStatus.NOT_READY)
            return

        mBillingStatus.setValue(BillingManagerStatus.PREPARING)
        mBillingClient.startConnection(this)
    }

    override fun getStatus(): LiveData<BillingManagerStatus> {
        return mBillingStatus
    }

    override fun getDonationStatus(): LiveData<DonationStatus> {
        return mDonationStatus
    }

    override fun getDonationStatusRenderer(): DonationStatusRenderer {
        return GooglePlayDonationStatusRenderer()
    }

    override fun getAllProducts(): LiveData<List<BillingProduct>> {
        return mAllProducts
    }

    override fun getPurchasedProducts(): LiveData<List<BillingProduct>> {
        return mPurchasedProducts
    }

    override fun getPurchasableProducts(): LiveData<List<BillingProduct>> {
        return mPurchasableProducts
    }

    override fun launchBillingFlow(activity: Activity, product: BillingProduct) {
        if (getStatus().getValue() != BillingManagerStatus.OK) {
            if (activity is FragmentActivity) {
                SimpleAlertDialogFragment.newInstance(activity, R.string.error, R.string.donate_billing_not_available).show(activity.getSupportFragmentManager(), null)
            }
            return
        }

        val productDetails = (product as ProductDetailsBillingProduct).getProductDetails()
        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                Collections.singletonList<BillingFlowParams.ProductDetailsParams>(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .build()
                )
            )
            .build()

        mBillingClient.launchBillingFlow(activity, billingFlowParams)
    }

    override fun refresh() {
        when (getStatus().getValue()!!) {
            BillingManagerStatus.NOT_READY -> connectBillingService()
            BillingManagerStatus.OK -> {
                loadPurchases()
                loadProducts()
            }
            BillingManagerStatus.PREPARING,
            BillingManagerStatus.NOT_AVAILABLE -> {
            }
        }
    }

    private fun setDonationStatus(status: DonationStatus) {
        val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(mContext)
        prefs.edit().putString(KEY_DONATION_STATUS, status.name).apply()

        mDonationStatus.setValue(status)
    }

    private fun getCachedDonationStatus(): DonationStatus {
        try {
            val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(mContext)
            val rawStatus = prefs.getString(KEY_DONATION_STATUS, DonationStatus.NOT_DONATED.name) ?: DonationStatus.NOT_DONATED.name
            return DonationStatus.valueOf(rawStatus)
        } catch (e: IllegalArgumentException) {
            return DonationStatus.NOT_DONATED
        }
    }

    private fun areGooglePlayServicesAvailable(): Boolean {
        return GoogleApiAvailabilityLight.getInstance().isGooglePlayServicesAvailable(mContext) == ConnectionResult.SUCCESS
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, list: List<Purchase>?) {
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.SERVICE_DISCONNECTED) {
            connectBillingService()
        } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
            loadPurchases()
        } else if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            loadPurchases()
        }
    }

    private fun loadPurchases() {
        mBillingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        ) { billingResult, purchases ->
            if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, String.format("Unable to load purchases, code %d - %s", billingResult.getResponseCode(), billingResult.getDebugMessage()))
                return@queryPurchasesAsync
            }

            processPurchases(purchases)
        }
    }

    private fun processPurchases(purchases: Collection<Purchase>?) {
        if (purchases == null)
            return

        mPurchasedSkus.clear()
        var containsDonationPurchase = false
        for (purchase in purchases) {
            if (purchase.getPurchaseState() == Purchase.PurchaseState.UNSPECIFIED_STATE) {
                Log.w(TAG, String.format("Purchase in unspecified state - %s", purchase))
                continue
            }

            if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged()) {
                acknowledgePurchase(purchase)
            } else {
                val products = purchase.getProductsList().map { it.getProductId() }
                if (products.contains(SKU_DONATION)) {
                    containsDonationPurchase = true
                    if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                        setDonationStatus(DonationStatus.DONATED)
                    } else if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
                        setDonationStatus(DonationStatus.PENDING)
                    }
                }

                mPurchasedSkus.addAll(products)
            }
        }

        if (!containsDonationPurchase)
            setDonationStatus(DonationStatus.NOT_DONATED)

        invalidateProductsPurchaseStatus()
    }

    private fun acknowledgePurchase(purchase: Purchase) {
        val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.getPurchaseToken())
            .build()

        mBillingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                Log.d(TAG, String.format("Acknowledged %s", purchase.getProductsList().map { it.getProductId() }))
                loadPurchases()
                return@acknowledgePurchase
            }

            Log.w(TAG, String.format("Unable to acknowledge purchase, code %d - %s", billingResult.getResponseCode(), billingResult.getDebugMessage()))
        }
    }

    private fun loadProducts() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                Collections.singletonList<QueryProductDetailsParams.Product>(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(SKU_DONATION)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()

        mBillingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                Log.d(TAG, String.format("Unable to query product details: %d - %s", billingResult.getResponseCode(), billingResult.getDebugMessage()))
                return@queryProductDetailsAsync
            }

            val productDetailsList = queryResult.getProductDetailsList()
            val products = ArrayList<BillingProduct>(productDetailsList.size)
            for (productDetails in productDetailsList)
                products.add(ProductDetailsBillingProduct(productDetails))

            mAllProducts.setValue(products)
            invalidateProductsPurchaseStatus()
        }
    }

    private fun invalidateProductsPurchaseStatus() {
        val allProducts = mAllProducts.getValue() ?: return

        val purchasedProducts = ArrayList<BillingProduct>()
        val purchasableProducts = ArrayList<BillingProduct>()
        for (product in allProducts) {
            val detailsProduct = product as ProductDetailsBillingProduct

            val purchased = mPurchasedSkus.contains(detailsProduct.getId())
            detailsProduct.setPurchased(purchased)

            if (mPurchasedSkus.contains(product.getId()))
                purchasedProducts.add(product)
            else
                purchasableProducts.add(product)
        }

        mPurchasedProducts.setValue(purchasedProducts)
        mPurchasableProducts.setValue(purchasableProducts)

        Log.d(TAG, "Invalidated products purchase status")
    }

    override fun onBillingSetupFinished(billingResult: BillingResult) {
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
            mBillingStatus.setValue(BillingManagerStatus.OK)
            Log.d(TAG, "Billing service connected")
            loadPurchases()
            loadProducts()
        } else {
            mBillingStatus.setValue(BillingManagerStatus.NOT_AVAILABLE)
            Log.w(TAG, String.format("Unable to connect to billing service, code %d - %s", billingResult.getResponseCode(), billingResult.getDebugMessage()))
        }
    }

    override fun onBillingServiceDisconnected() {
        Log.d(TAG, "Billing service disconnected, reconnecting")
        mBillingStatus.setValue(BillingManagerStatus.NOT_READY)
        connectBillingService()
    }

    private class GooglePlayDonationStatusRenderer : DonationStatusRenderer {

        override fun getText(context: Context, donationStatus: DonationStatus): String {
            when (donationStatus) {
                DonationStatus.NOT_AVAILABLE,
                DonationStatus.UNKNOWN -> return context.getString(R.string.donate_message_unknown_or_error)
                DonationStatus.PENDING -> return context.getString(R.string.donate_message_pending)
                DonationStatus.DONATED -> return context.getString(R.string.donate_message_donated)
                DonationStatus.NOT_DONATED -> return context.getString(R.string.donate_message_not_donated)
            }

            return context.getString(R.string.donate_message_unknown_or_error)
        }

        override fun getIcon(context: Context, donationStatus: DonationStatus): Drawable? {
            when (donationStatus) {
                DonationStatus.NOT_AVAILABLE,
                DonationStatus.UNKNOWN -> return AppCompatResources.getDrawable(context, R.drawable.ic_donation_status_unknown)
                DonationStatus.PENDING -> return AppCompatResources.getDrawable(context, R.drawable.ic_donation_status_pending)
                DonationStatus.DONATED -> return AppCompatResources.getDrawable(context, R.drawable.ic_donation_status_donated)
                DonationStatus.NOT_DONATED -> return AppCompatResources.getDrawable(context, R.drawable.ic_donation_status_not_donated)
            }

            return AppCompatResources.getDrawable(context, R.drawable.ic_donation_status_unknown)
        }
    }

    companion object {
        private const val TAG = "GmsBillingManager"
        private const val KEY_DONATION_STATUS = "donation_status"
        private const val SKU_DONATION = "cola"

        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: DefaultBillingManager? = null

        @JvmStatic
        fun getInstance(context: Context): DefaultBillingManager {
            synchronized(DefaultBillingManager::class.java) {
                return sInstance ?: DefaultBillingManager(context)
            }
        }
    }
}
