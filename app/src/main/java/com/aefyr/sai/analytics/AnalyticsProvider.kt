package com.aefyr.sai.analytics

interface AnalyticsProvider {

    fun supportsDataCollection(): Boolean

    fun isDataCollectionEnabled(): Boolean

    fun setDataCollectionEnabled(enabled: Boolean)

}
