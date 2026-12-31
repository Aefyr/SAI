package com.aefyr.sai.viewmodels

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

import com.aefyr.sai.backup2.BackupManager
import com.aefyr.sai.backup2.backuptask.config.BatchBackupTaskConfig
import com.aefyr.sai.backup2.backuptask.config.SingleBackupTaskConfig
import com.aefyr.sai.backup2.impl.DefaultBackupManager
import com.aefyr.sai.model.common.PackageMeta

import java.util.ArrayList

class BatchBackupDialogViewModel(
    applicationContext: Context,
    selectedPackages: ArrayList<String>?
) : ViewModel() {

    @SuppressLint("StaticFieldLeak") // factory passes application context
    private val mContext: Context = applicationContext

    private val mBackupManager: BackupManager = DefaultBackupManager.getInstance(mContext)

    private val mIsPreparing: MutableLiveData<Boolean> = MutableLiveData()
    private val mIsBackupEnqueued: MutableLiveData<Boolean> = MutableLiveData()

    private val mSelectedPackages: ArrayList<String>? = selectedPackages

    init {
        mIsPreparing.value = false
        mIsBackupEnqueued.value = false
    }

    fun getIsPreparing(): LiveData<Boolean> {
        return mIsPreparing
    }

    fun getIsBackupEnqueued(): LiveData<Boolean> {
        return mIsBackupEnqueued
    }

    fun enqueueBackup() {
        if (mIsPreparing.getValue() == true)
            return

        mIsPreparing.value = true
        Thread {
            if (mSelectedPackages != null) {
                backupSelectedApps()
            } else {
                backupLiterallyAllSplits()
            }

            mIsBackupEnqueued.postValue(true)
            mIsPreparing.postValue(false)
        }.start()
    }

    private fun backupLiterallyAllSplits() {
        val packages =
            DefaultBackupManager.getInstance(mContext).getInstalledPackages().getValue() ?: return

        val storageId = mBackupManager.getDefaultBackupStorageProvider().getId()
        val configs = ArrayList<SingleBackupTaskConfig>()
        for (packageMeta in packages) {
            if (!packageMeta.hasSplits)
                continue

            configs.add(SingleBackupTaskConfig.Builder(storageId, packageMeta).build())
        }
        mBackupManager.enqueueBackup(BatchBackupTaskConfig(storageId, configs))
    }

    private fun backupSelectedApps() {

        val storageId = mBackupManager.getDefaultBackupStorageProvider().getId()
        val configs = ArrayList<SingleBackupTaskConfig>()
        for (pkg in mSelectedPackages!!) {
            val packageMeta = PackageMeta.forPackage(mContext, pkg)
            if (packageMeta == null) {
                Log.d(TAG, "PackageMeta is null for $pkg")
                continue
            }

            configs.add(SingleBackupTaskConfig.Builder(storageId, packageMeta).build())
        }

        if (configs.size == 1) {
            mBackupManager.enqueueBackup(configs[0])
        } else {
            mBackupManager.enqueueBackup(BatchBackupTaskConfig(storageId, configs))
        }
    }

    fun getApkCount(): Int {
        return mSelectedPackages?.size ?: -1
    }

    companion object {
        private const val TAG = "BatchBackupVM"
    }

}
