package com.aefyr.sai.billing

import android.content.Context
import android.graphics.drawable.Drawable

// donationStatus is ignored by the F-Droid renderer but used by the Play flavor implementation.
@Suppress("unused", "UNUSED_PARAMETER")
interface DonationStatusRenderer {

    fun getText(context: Context, donationStatus: DonationStatus): String

    fun getIcon(context: Context, donationStatus: DonationStatus): Drawable?

}
