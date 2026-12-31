package com.aefyr.sai.backup2.impl.local.ui.viewmodels

import android.app.Application
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.aefyr.sai.backup2.impl.local.LocalBackupStorageProvider

class LocalBackupStorageSetupViewModel(application: Application) : AndroidViewModel(application), LocalBackupStorageProvider.OnConfigChangeListener {

    private var mProvider: LocalBackupStorageProvider = LocalBackupStorageProvider.getInstance(getApplication())

    private var mBackupDirUriLiveData: MutableLiveData<Uri?> = MutableLiveData()

    init {

        mProvider.addOnConfigChangeListener(this, Handler(Looper.getMainLooper()))
        mBackupDirUriLiveData.value = mProvider.getBackupDirUri()
    }

    fun setBackupDir(backupDirUri: Uri) {
        mProvider.setBackupDirUri(backupDirUri)
    }

    override fun onCleared() {
        mProvider.removeOnConfigChangeListener(this)
    }

    override fun onBackupDirChanged() {
        mBackupDirUriLiveData.value = mProvider.getBackupDirUri()
    }
}
