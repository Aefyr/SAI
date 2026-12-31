package com.aefyr.sai.analytics

interface AnalyticsProvider {

    // Constant in the F-Droid flavor; the Play flavor supports data collection.
    @Suppress("SameReturnValue")
    fun supportsDataCollection(): Boolean

    @Suppress("SameReturnValue")
    fun isDataCollectionEnabled(): Boolean

    fun setDataCollectionEnabled(enabled: Boolean)

}
