package com.aefyr.sai.utils

import android.util.Log

/**
 * Mirror of android.util.Log and some of the com.crashlytics.android.Crashlytics methods
 */
class Logs {

    companion object {
        @JvmStatic
        fun d(tag: String, message: String?): Int {
            return Log.d(tag, message, null)
        }

        //Crashlytics
        @JvmStatic
        fun logException(tr: Throwable?) {
            //No Crashlytics in fdroid version, oof
            Log.w("Oof", tr)
        }
    }
}
