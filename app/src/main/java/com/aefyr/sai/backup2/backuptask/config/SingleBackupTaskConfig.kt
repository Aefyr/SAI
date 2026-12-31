package com.aefyr.sai.backup2.backuptask.config

import android.os.Parcel
import android.os.Parcelable

import com.aefyr.sai.model.common.PackageMeta

import java.io.File

class SingleBackupTaskConfig : Parcelable, BackupTaskConfig {

    private var mBackupStorageId: String
    private var mPackageMeta: PackageMeta
    private val mApksToBackup: ArrayList<File> = ArrayList()
    private var mExportMode: Boolean = false

    private constructor(backupStorageId: String, packageMeta: PackageMeta) {
        mBackupStorageId = backupStorageId
        mPackageMeta = packageMeta
    }

    internal constructor(parcel: Parcel) {
        mBackupStorageId = parcel.readString()!!
        mPackageMeta = parcel.readParcelable<PackageMeta>(PackageMeta::class.java.getClassLoader())!!

        val apkFilePaths = ArrayList<String>()
        parcel.readStringList(apkFilePaths)
        for (apkFilePath in apkFilePaths)
            mApksToBackup.add(File(apkFilePath))

        mExportMode = parcel.readByte().toInt() == 1
    }

    fun packageMeta(): PackageMeta = mPackageMeta

    fun apksToBackup(): List<File> = mApksToBackup

    fun exportMode(): Boolean = mExportMode

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(mBackupStorageId)
        dest.writeParcelable(mPackageMeta, flags)

        val apkFilePaths = ArrayList<String>()
        for (apkFile in mApksToBackup)
            apkFilePaths.add(apkFile.getAbsolutePath())
        dest.writeStringList(apkFilePaths)

        dest.writeByte((if (mExportMode) 1 else 0).toByte())
    }

    override fun getBackupStorageId(): String = mBackupStorageId

    class Builder(backupStorageId: String, packageMeta: PackageMeta) {
        private val mConfig: SingleBackupTaskConfig = SingleBackupTaskConfig(backupStorageId, packageMeta)

        fun addApk(apkFile: File): Builder {
            mConfig.mApksToBackup.add(apkFile)
            return this
        }

        fun addAllApks(apkFiles: Collection<File>): Builder {
            mConfig.mApksToBackup.addAll(apkFiles)
            return this
        }

        fun setExportMode(exportMode: Boolean): Builder {
            mConfig.mExportMode = exportMode
            return this
        }

        fun build(): SingleBackupTaskConfig = mConfig
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<SingleBackupTaskConfig> = object : Parcelable.Creator<SingleBackupTaskConfig> {
            override fun createFromParcel(source: Parcel): SingleBackupTaskConfig = SingleBackupTaskConfig(source)

            override fun newArray(size: Int): Array<SingleBackupTaskConfig?> = arrayOfNulls(size)
        }
    }
}
