package com.aefyr.sai.analytics

import android.content.Context
import android.util.Log

class DefaultAnalyticsProvider private constructor() : AnalyticsProvider {

    init {
        sInstance = this
    }

    override fun supportsDataCollection(): Boolean {
        return false
    }

    override fun isDataCollectionEnabled(): Boolean {
        return false
    }

    override fun setDataCollectionEnabled(enabled: Boolean) {
        Log.d(TAG, "Data collection is not supported in F-Droid build; ignoring setDataCollectionEnabled($enabled)")
    }

    companion object {
        private const val TAG = "DefaultAnalyticsProvider"

        private var sInstance: DefaultAnalyticsProvider? = null

        @JvmStatic
        fun getInstance(@Suppress("unused") context: Context): DefaultAnalyticsProvider {
            synchronized(DefaultAnalyticsProvider::class.java) {
                return sInstance ?: DefaultAnalyticsProvider()
            }
        }
    }
}
