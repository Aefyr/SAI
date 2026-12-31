package com.aefyr.sai.shizuku

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.util.Log

import com.aefyr.sai.BuildConfig
import com.aefyr.sai.utils.Utils

import rikka.sui.Sui

class SuiInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        if (Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
            Log.d(TAG, String.format("Sui.init = %s", Sui.init(BuildConfig.APPLICATION_ID)))
        }

        return true
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? {
        return null
    }

    override fun getType(uri: Uri): String? {
        return null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        return null
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        return 0
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int {
        return 0
    }

    companion object {
        const val TAG = "SuiInitProvider"
    }
}
