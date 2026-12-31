package com.aefyr.sai.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

class DbgPreferencesHelper private constructor(c: Context) {
    private var mPrefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(c)

    init {
        sInstance = this
    }

    fun shouldReplaceDots(): Boolean {
        return !mPrefs.getBoolean(DbgPreferencesKeys.DONT_REPLACE_DOTS, false)
    }

    fun getCustomInstallCreateCommand(): String? {
        val command = mPrefs.getString(DbgPreferencesKeys.CUSTOM_INSTALL_CREATE, "null")
        if ("null".equals(command, ignoreCase = true))
            return null

        return command
    }

    fun addFakeTimestampToBackups(): Boolean {
        return mPrefs.getBoolean(DbgPreferencesKeys.ADD_FAKE_TIMESTAMP_TO_BACKUPS, false)
    }

    companion object {
        private var sInstance: DbgPreferencesHelper? = null

        @JvmStatic
        fun getInstance(c: Context): DbgPreferencesHelper {
            return sInstance ?: DbgPreferencesHelper(c)
        }
    }
}
