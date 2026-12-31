package com.aefyr.sai.viewmodels.factory

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class BatchBackupDialogViewModelFactory(applicationContext: Context, selectedPackages: ArrayList<String>?) : ViewModelProvider.Factory {

    private var mAppContext: Context = applicationContext.applicationContext
    private var mSelectedPackages: ArrayList<String>? = selectedPackages

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        try {
            return modelClass.getConstructor(Context::class.java, ArrayList::class.java).newInstance(mAppContext, mSelectedPackages)
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }
}
