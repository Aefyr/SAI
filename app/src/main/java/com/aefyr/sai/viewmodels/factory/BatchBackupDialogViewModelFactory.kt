package com.aefyr.sai.viewmodels.factory

import android.content.Context

import androidx.annotation.NonNull
import androidx.annotation.Nullable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class BatchBackupDialogViewModelFactory(@NonNull applicationContext: Context, @Nullable selectedPackages: ArrayList<String>?) : ViewModelProvider.Factory {

    private var mAppContext: Context
    private var mSelectedPackages: ArrayList<String>?

    init {
        mAppContext = applicationContext.getApplicationContext()
        mSelectedPackages = selectedPackages
    }

    @NonNull
    override fun <T : ViewModel> create(@NonNull modelClass: Class<T>): T {
        try {
            return modelClass.getConstructor(Context::class.java, ArrayList::class.java).newInstance(mAppContext, mSelectedPackages)
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }
}
