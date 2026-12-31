package com.aefyr.sai.backup2.impl.local.ui.viewmodels

import android.app.Application
import android.net.Uri
import android.os.Handler
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.aefyr.sai.backup2.impl.local.LocalBackupStorageProvider

class LocalBackupStorageSetupViewModel(application: Application) : AndroidViewModel(application), LocalBackupStorageProvider.OnConfigChangeListener {

    private var mProvider: LocalBackupStorageProvider

    private var mBackupDirUriLiveData: MutableLiveData<Uri?> = MutableLiveData()

    init {
        mProvider = LocalBackupStorageProvider.getInstance(getApplication<Application>())

        mProvider.addOnConfigChangeListener(this, Handler())
        mBackupDirUriLiveData.setValue(mProvider.getBackupDirUri())
    }

    fun setBackupDir(backupDirUri: Uri) {
        mProvider.setBackupDirUri(backupDirUri)
    }

    protected override fun onCleared() {
        mProvider.removeOnConfigChangeListener(this)
    }

    override fun onBackupDirChanged() {
        mBackupDirUriLiveData.setValue(mProvider.getBackupDirUri())
    }
}
