package com.aefyr.sai.backup2

import android.net.Uri
import android.os.Handler
import androidx.annotation.Nullable
import androidx.lifecycle.LiveData
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.model.common.PackageMeta

interface BackupManager {

    fun getInstalledPackages(): LiveData<List<PackageMeta>>

    fun getApps(): LiveData<List<BackupApp>>

    fun enqueueBackup(config: SingleBackupTaskConfig)

    fun enqueueBackup(config: BatchBackupTaskConfig)

    fun reindex()

    fun getIndexingStatus(): LiveData<IndexingStatus>

    fun getAppDetails(pkg: String): LiveData<BackupAppDetails>

    fun deleteBackup(backupUri: Uri, @Nullable callback: BackupDeletionCallback?, @Nullable callbackHandler: Handler?)

    fun deleteBackup(backup: Backup, @Nullable callback: BackupDeletionCallback?, @Nullable callbackHandler: Handler?) {
        deleteBackup(backup.uri(), callback, callbackHandler)
    }

    fun restoreBackup(backupUri: Uri)

    fun getBackupStorageProviders(): List<BackupStorageProvider>

    fun getBackupStorageProvider(storageId: String): BackupStorageProvider

    fun getDefaultBackupStorageProvider(): BackupStorageProvider

    class IndexingStatus {
        private var mInProgress: Boolean = false
        private var mProgress: Int = 0
        private var mGoal: Int = 0

        constructor(progress: Int, goal: Int) {
            mInProgress = true
            mProgress = progress
            mGoal = goal
        }

        constructor() {
        }

        fun isInProgress(): Boolean {
            return mInProgress
        }

        fun progress(): Int {
            return mProgress
        }

        fun goal(): Int {
            return mGoal
        }
    }

    interface BackupDeletionCallback {

        fun onBackupDeleted(backupUri: Uri)

        fun onFailedToDeleteBackup(backupUri: Uri, e: Exception)
    }
}
