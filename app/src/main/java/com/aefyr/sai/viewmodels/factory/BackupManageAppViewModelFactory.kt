package com.aefyr.sai.viewmodels.factory

import android.content.Context

import androidx.annotation.NonNull
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class BackupManageAppViewModelFactory(context: Context, pkg: String) : ViewModelProvider.Factory {

    private var mAppContext: Context
    private var mPackage: String

    init {
        mAppContext = context.getApplicationContext()
        mPackage = pkg
    }

    @NonNull
    override fun <T : ViewModel> create(@NonNull modelClass: Class<T>): T {
        try {
            return modelClass.getConstructor(Context::class.java, String::class.java).newInstance(mAppContext, mPackage)
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }
}
