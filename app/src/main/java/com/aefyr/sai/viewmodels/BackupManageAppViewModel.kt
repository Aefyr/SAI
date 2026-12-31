package com.aefyr.sai.viewmodels

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.aefyr.sai.backup2.Backup
import com.aefyr.sai.backup2.BackupAppDetails
import com.aefyr.sai.backup2.BackupManager
import com.aefyr.sai.backup2.impl.DefaultBackupManager

class BackupManageAppViewModel(appContext: Context, pkg: String) : ViewModel() {

    private val mContext: Context = appContext
    private val mPackage: String = pkg

    private val mBackupManager: BackupManager = DefaultBackupManager.getInstance(mContext)

    private val mDetailsLiveData: LiveData<BackupAppDetails> = mBackupManager.getAppDetails(pkg)

    fun getDetails(): LiveData<BackupAppDetails> {
        return mDetailsLiveData
    }

    fun getPackage(): String {
        return mPackage
    }

    fun getLatestBackup(): Backup? {
        val details = mDetailsLiveData.getValue()
        if (details == null)
            return null

        if (details.backups().size > 0)
            return details.backups()[0]

        return null
    }
}
