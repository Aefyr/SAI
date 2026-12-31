package com.aefyr.sai.billing

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import androidx.core.content.res.ResourcesCompat
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Log

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

import com.aefyr.sai.R

import java.util.Collections

class DefaultBillingManager private constructor(context: Context) : BillingManager {

    private var mStatus: MutableLiveData<BillingManagerStatus> = MutableLiveData<BillingManagerStatus>(BillingManagerStatus.OK)
    private var mDonationStatus: MutableLiveData<DonationStatus> = MutableLiveData<DonationStatus>(DonationStatus.DONATED)

    private var mProducts: MutableLiveData<List<BillingProduct>> = MutableLiveData<List<BillingProduct>>()
    private var mPurchasedProducts: MutableLiveData<List<BillingProduct>> = MutableLiveData<List<BillingProduct>>(Collections.emptyList())

    init {
        createProducts(context.applicationContext)

        sInstance = this
    }

    private fun createProducts(c: Context) {
        val products = ArrayList<BillingProduct>()
        products.add(ExternalDonationServiceBillingProduct("yandex", c.getString(R.string.donate_non_iap_yandex_title), c.getString(R.string.donate_non_iap_yandex_desc), null, c.getString(R.string.donate_non_iap_yandex_target)))
        mProducts.value = products
    }

    override fun getStatus(): LiveData<BillingManagerStatus> {
        return mStatus
    }

    override fun getDonationStatus(): LiveData<DonationStatus> {
        return mDonationStatus
    }

    override fun getDonationStatusRenderer(): DonationStatusRenderer {
        return FDroidDonationStatusRenderer()
    }

    override fun getAllProducts(): LiveData<List<BillingProduct>> {
        return mProducts
    }

    override fun getPurchasedProducts(): LiveData<List<BillingProduct>> {
        return mPurchasedProducts
    }

    override fun getPurchasableProducts(): LiveData<List<BillingProduct>> {
        return mProducts
    }

    override fun launchBillingFlow(activity: Activity, product: BillingProduct) {
        val extProduct = product as ExternalDonationServiceBillingProduct
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(extProduct.getTargetUrl()))
            activity.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            //whatever
        }

    }

    override fun refresh() {
        Log.d(TAG, "Billing refresh is not available in F-Droid build")
    }

    private class FDroidDonationStatusRenderer : DonationStatusRenderer {

        override fun getText(context: Context, donationStatus: DonationStatus): String {
            return context.getString(R.string.donate_message_floss)
        }

        override fun getIcon(context: Context, donationStatus: DonationStatus): Drawable {
            return ResourcesCompat.getDrawable(context.resources, R.drawable.ic_donation_status_floss, context.theme)!!
        }
    }

    companion object {
        private const val TAG = "DefaultBillingManager"

        private var sInstance: DefaultBillingManager? = null

        @JvmStatic
        fun getInstance(context: Context): DefaultBillingManager {
            synchronized(DefaultBillingManager::class.java) {
                return sInstance ?: DefaultBillingManager(context)
            }
        }
    }
}
