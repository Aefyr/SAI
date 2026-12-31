package com.aefyr.sai.analytics

import android.annotation.SuppressLint

import android.content.Context

import com.aefyr.sai.utils.PreferencesHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

class DefaultAnalyticsProvider private constructor(context: Context) : AnalyticsProvider {

    private val mContext: Context = context.getApplicationContext()
    private val mPrefsHelper: PreferencesHelper = PreferencesHelper.getInstance(mContext)

    init {
        sInstance = this
    }

    override fun supportsDataCollection(): Boolean {
        return true
    }

    override fun isDataCollectionEnabled(): Boolean {
        return mPrefsHelper.isAnalyticsEnabled()
    }

    @Suppress("DEPRECATION") // FirebaseApp has no replacement for this default-collection toggle; per-product toggles are set below
    override fun setDataCollectionEnabled(enabled: Boolean) {
        FirebaseApp.getInstance().setDataCollectionDefaultEnabled(enabled)
        FirebaseAnalytics.getInstance(mContext).setAnalyticsCollectionEnabled(enabled)

        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.deleteUnsentReports()
        crashlytics.setCrashlyticsCollectionEnabled(enabled)
        crashlytics.deleteUnsentReports()

        mPrefsHelper.setAnalyticsEnabled(enabled)
    }

    companion object {
        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: DefaultAnalyticsProvider? = null

        @JvmStatic
        fun getInstance(context: Context): DefaultAnalyticsProvider {
            synchronized(DefaultAnalyticsProvider::class.java) {
                return sInstance ?: DefaultAnalyticsProvider(context)
            }
        }
    }
}
