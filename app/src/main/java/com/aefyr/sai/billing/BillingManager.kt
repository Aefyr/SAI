package com.aefyr.sai.billing

import android.app.Activity
import androidx.lifecycle.LiveData

interface BillingManager {

    fun getStatus(): LiveData<BillingManagerStatus>

    fun getDonationStatus(): LiveData<DonationStatus>

    fun getDonationStatusRenderer(): DonationStatusRenderer

    fun getAllProducts(): LiveData<List<BillingProduct>>

    fun getPurchasedProducts(): LiveData<List<BillingProduct>>

    fun getPurchasableProducts(): LiveData<List<BillingProduct>>

    fun launchBillingFlow(activity: Activity, product: BillingProduct)

    fun refresh()

}
