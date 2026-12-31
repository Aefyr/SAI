package com.aefyr.sai.analytics

import android.content.Context

class DefaultAnalyticsProvider private constructor(context: Context) : AnalyticsProvider {

    private val mContext: Context? = context.getApplicationContext()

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

    }

    companion object {
        private var sInstance: DefaultAnalyticsProvider? = null

        @JvmStatic
        fun getInstance(context: Context): DefaultAnalyticsProvider {
            synchronized(DefaultAnalyticsProvider::class.java) {
                return sInstance ?: DefaultAnalyticsProvider(context)
            }
        }
    }
}
