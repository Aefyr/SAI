package com.aefyr.sai.legal

import android.annotation.SuppressLint

import android.content.Context

class DefaultLegalStuffProvider private constructor(context: Context) : LegalStuffProvider {

    private val mContext: Context

    init {
        mContext = context.applicationContext

        sInstance = this
    }

    override fun hasPrivacyPolicy(): Boolean {
        return true
    }

    override fun getPrivacyPolicyUrl(): String {
        return "https://aefyr.github.io/sai/privacy_en.html"
    }

    override fun hasEula(): Boolean {
        return true
    }

    override fun getEulaUrl(): String {
        return "https://aefyr.github.io/sai/eula_en"
    }

    companion object {

        @SuppressLint("StaticFieldLeak") // application context only
        private var sInstance: DefaultLegalStuffProvider? = null

        @JvmStatic
        fun getInstance(context: Context): DefaultLegalStuffProvider {
            synchronized(DefaultLegalStuffProvider::class.java) {
                return sInstance ?: DefaultLegalStuffProvider(context)
            }
        }

    }
}
