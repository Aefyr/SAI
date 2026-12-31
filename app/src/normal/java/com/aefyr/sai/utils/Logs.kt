package com.aefyr.sai.utils

import android.content.Context
import android.util.Log

import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Mirror of android.util.Log and some of the com.crashlytics.android.Crashlytics methods
 */
class Logs {

    private enum class LogLevel(private val mName: String) {
        VERBOSE("V"),
        DEBUG("D"),
        INFO("I"),
        WARN("W"),
        ERROR("E"),
        ASSERT("A");

        fun format(): String {
            return mName
        }

    }

    companion object {
        private lateinit var sPrefsHelper: PreferencesHelper
        private lateinit var sCrashlytics: FirebaseCrashlytics

        @JvmStatic
        fun init(context: Context) {
            sPrefsHelper = PreferencesHelper.getInstance(context.getApplicationContext())
            sCrashlytics = FirebaseCrashlytics.getInstance()
        }

        //Log.v
        @JvmStatic
        fun v(tag: String, message: String?, tr: Throwable?): Int {
            if (isCrashlyticsAvailable() && message != null)
                log(LogLevel.VERBOSE, tag, message)

            if (tr != null)
                logException(tr)

            return Log.v(tag, message, tr)
        }

        @JvmStatic
        fun v(tag: String, message: String?): Int {
            return v(tag, message, null)
        }

        //Log.d
        @JvmStatic
        fun d(tag: String, message: String?, tr: Throwable?): Int {
            if (isCrashlyticsAvailable() && message != null)
                log(LogLevel.DEBUG, tag, message)

            if (tr != null)
                logException(tr)

            return Log.d(tag, message, tr)
        }

        @JvmStatic
        fun d(tag: String, message: String?): Int {
            return d(tag, message, null)
        }

        //Log.i
        @JvmStatic
        fun i(tag: String, message: String?, tr: Throwable?): Int {
            if (isCrashlyticsAvailable() && message != null)
                log(LogLevel.INFO, tag, message)

            if (tr != null)
                logException(tr)

            return Log.i(tag, message, tr)
        }

        @JvmStatic
        fun i(tag: String, message: String?): Int {
            return i(tag, message, null)
        }

        //Log.w
        @JvmStatic
        fun w(tag: String, message: String?, tr: Throwable?): Int {
            if (isCrashlyticsAvailable() && message != null)
                log(LogLevel.WARN, tag, message)

            if (tr != null)
                logException(tr)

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
            if (isCrashlyticsAvailable() && message != null)
                log(LogLevel.ERROR, tag, message)

            if (tr != null)
                logException(tr)

            return Log.e(tag, message, tr)
        }

        @JvmStatic
        fun e(tag: String, message: String?): Int {
            return e(tag, message, null)
        }

        //Log.wtf
        @JvmStatic
        fun wtf(tag: String, message: String?, tr: Throwable?): Int {
            if (isCrashlyticsAvailable() && message != null)
                log(LogLevel.ASSERT, tag, message)

            if (tr != null)
                logException(tr)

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
        private fun log(level: LogLevel, tag: String, message: String) {
            sCrashlytics.log(String.format("%s/%s %s", level.format(), tag, message))
        }

        @JvmStatic
        fun logException(tr: Throwable) {
            if (isCrashlyticsAvailable())
                sCrashlytics.recordException(tr)
        }

        private fun isCrashlyticsAvailable(): Boolean {
            return sPrefsHelper.isAnalyticsEnabled()
        }
    }
}
