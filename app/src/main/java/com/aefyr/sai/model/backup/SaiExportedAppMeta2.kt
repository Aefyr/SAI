package com.aefyr.sai.model.backup

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

import androidx.annotation.NonNull
import androidx.annotation.Nullable

import com.aefyr.sai.utils.Utils
import com.google.gson.Gson
import com.google.gson.annotations.Expose
import com.google.gson.annotations.SerializedName

import java.nio.charset.StandardCharsets
import java.util.Objects

//TODO add validation
class SaiExportedAppMeta2 private constructor() {

    @SerializedName("meta_version")
    @Expose
    private var mMetaVersion: Long? = 2L

    @SerializedName("package")
    @Expose
    private var mPackage: String? = null

    @SerializedName("label")
    @Expose
    private var mLabel: String? = null

    @SerializedName("version_name")
    @Expose
    private var mVersionName: String? = null

    @SerializedName("version_code")
    @Expose
    private var mVersionCode: Long? = null

    @SerializedName("export_timestamp")
    @Expose
    private var mExportTimestamp: Long? = null

    @Nullable
    @SerializedName("min_sdk")
    @Expose
    private var mMinSdk: Long? = null

    @Nullable
    @SerializedName("target_sdk")
    @Expose
    private var mTargetSdk: Long? = null

    @Nullable
    @SerializedName("backup_components")
    @Expose
    private var mBackupComponents: MutableList<BackupComponent>? = null

    @SerializedName("split_apk")
    @Expose
    private var mIsSplitApk: Boolean = false

    fun addBackupComponent(type: String, size: Long): SaiExportedAppMeta2 {
        if (mBackupComponents == null)
            mBackupComponents = ArrayList()

        mBackupComponents!!.add(BackupComponent(type, size))
        return this
    }

    fun metaVersion(): Long {
        return mMetaVersion!!
    }

    fun packageName(): String? {
        return mPackage
    }

    fun label(): String? {
        return mLabel
    }

    fun versionName(): String? {
        return mVersionName
    }

    fun versionCode(): Long {
        return mVersionCode ?: 0L
    }

    fun exportTime(): Long {
        return mExportTimestamp ?: 0L
    }

    @Nullable
    fun minSdk(): Long? {
        return mMinSdk
    }

    @Nullable
    fun targetSdk(): Long? {
        return mTargetSdk
    }

    fun isSplitApk(): Boolean {
        return mIsSplitApk
    }

    @Nullable
    fun backupComponents(): List<BackupComponent>? {
        return mBackupComponents
    }

    fun serialize(): ByteArray {
        return Gson().toJson(this).toByteArray(StandardCharsets.UTF_8)
    }

    class BackupComponent internal constructor(type: String, size: Long) {

        @SerializedName("type")
        @Expose
        private var mType: String? = type

        @SerializedName("size")
        @Expose
        private var mSize: Long? = size

        @NonNull
        fun type(): String {
            return Objects.requireNonNull<String>(mType)
        }

        fun size(): Long {
            return mSize ?: 0L
        }
    }

    companion object {

        const val META_FILE = "meta.sai_v2.json"
        const val ICON_FILE = SaiExportedAppMeta.ICON_FILE

        @JvmStatic
        @Throws(PackageManager.NameNotFoundException::class)
        fun createForPackage(context: Context, pkg: String, exportTimestamp: Long): SaiExportedAppMeta2 {
            val pm = context.getPackageManager()
            val packageInfo = context.getPackageManager().getPackageInfo(pkg, 0)
            val applicationInfo = packageInfo.applicationInfo!!

            val appMeta = SaiExportedAppMeta2()
            appMeta.mPackage = packageInfo.packageName
            appMeta.mLabel = applicationInfo.loadLabel(pm).toString()
            appMeta.mVersionName = packageInfo.versionName

            if (Utils.apiIsAtLeast(Build.VERSION_CODES.P)) {
                appMeta.mVersionCode = packageInfo.getLongVersionCode()
            } else {
                appMeta.mVersionCode = packageInfo.versionCode.toLong()
            }

            appMeta.mExportTimestamp = exportTimestamp

            if (Utils.apiIsAtLeast(Build.VERSION_CODES.N)) {
                appMeta.mMinSdk = applicationInfo.minSdkVersion.toLong()
                appMeta.mTargetSdk = applicationInfo.targetSdkVersion.toLong()
            }

            val splitPublicSourceDirs = applicationInfo.splitPublicSourceDirs
            appMeta.mIsSplitApk = splitPublicSourceDirs != null && splitPublicSourceDirs.size > 0

            return appMeta
        }

        @JvmStatic
        fun deserialize(serializedMeta: ByteArray): SaiExportedAppMeta2 {
            return Gson().fromJson(String(serializedMeta, StandardCharsets.UTF_8), SaiExportedAppMeta2::class.java)
        }

    }
}
