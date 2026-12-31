package com.aefyr.sai.flavor

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri

import androidx.annotation.NonNull
import androidx.annotation.Nullable

import com.aefyr.sai.utils.Logs

import java.util.Objects

class FlavorInitProvider : ContentProvider() {

    @NonNull
    protected fun compatRequireContext(): Context {
        return Objects.requireNonNull(getContext(), "context is null")!!
    }

    override fun onCreate(): Boolean {
        Logs.init(compatRequireContext())
        return true
    }

    @Nullable
    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? {
        return null
    }

    @Nullable
    override fun getType(uri: Uri): String? {
        return null
    }

    @Nullable
    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        return null
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        return 0
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int {
        return 0
    }
}
