package com.aefyr.sai.utils

import android.util.Log

/**
 * Mirror of android.util.Log and some of the com.crashlytics.android.Crashlytics methods
 */
class Logs {

    companion object {
        //Log.v
        @JvmStatic
        fun v(tag: String, message: String?, tr: Throwable?): Int {
            return Log.v(tag, message, tr)
        }

        @JvmStatic
        fun v(tag: String, message: String?): Int {
            return v(tag, message, null)
        }

        //Log.d
        @JvmStatic
        fun d(tag: String, message: String?, tr: Throwable?): Int {
            return Log.d(tag, message, tr)
        }

        @JvmStatic
        fun d(tag: String, message: String?): Int {
            return d(tag, message, null)
        }

        //Log.i
        @JvmStatic
        fun i(tag: String, message: String?, tr: Throwable?): Int {
            return Log.i(tag, message, tr)
        }

        @JvmStatic
        fun i(tag: String, message: String?): Int {
            return i(tag, message, null)
        }

        //Log.w
        @JvmStatic
        fun w(tag: String, message: String?, tr: Throwable?): Int {
            return Log.w(tag, message, tr)
        }

        @JvmStatic
        fun w(tag: String, message: String?): Int {
            return w(tag, message, null)
        }

        @JvmStatic
        fun w(tag: String, tr: Throwable?): Int {
            return w(tag, null, tr)
        }

        //Log.e
        @JvmStatic
        fun e(tag: String, message: String?, tr: Throwable?): Int {
            return Log.e(tag, message, tr)
        }

        @JvmStatic
        fun e(tag: String, message: String?): Int {
            return e(tag, message, null)
        }

        //Log.wtf
        @JvmStatic
        fun wtf(tag: String, message: String?, tr: Throwable?): Int {
            return Log.wtf(tag, message, tr)
        }

        @JvmStatic
        fun wtf(tag: String, message: String?): Int {
            return wtf(tag, message, null)
        }

        @JvmStatic
        fun wtf(tag: String, tr: Throwable?): Int {
            return wtf(tag, null, tr)
        }

        //Crashlytics
        @JvmStatic
        fun logException(tr: Throwable?) {
            //No Crashlytics in fdroid version, oof
            w("Oof", tr)
        }
    }
}
