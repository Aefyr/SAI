package com.aefyr.sai.billing

import android.content.Context
import android.graphics.drawable.Drawable

interface DonationStatusRenderer {

    fun getText(context: Context, donationStatus: DonationStatus): String

    fun getIcon(context: Context, donationStatus: DonationStatus): Drawable?

}
