package com.aefyr.sai.model.common

import android.content.ContentResolver
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Parcel
import android.os.Parcelable

import androidx.annotation.Nullable

import com.aefyr.sai.utils.Utils

class PackageMeta : Parcelable {

    @JvmField
    var packageName: String? = null
    @JvmField
    var label: String? = null
    @JvmField
    var hasSplits: Boolean = false
    @JvmField
    var isSystemApp: Boolean = false
    @JvmField
    var versionCode: Long = 0
    @JvmField
    var versionName: String? = null
    @JvmField
    var iconUri: Uri? = null
    @JvmField
    var installTime: Long = 0
    @JvmField
    var updateTime: Long = 0

    constructor(packageName: String?, label: String?) {
        this.packageName = packageName
        this.label = label
    }

    private constructor(inParcel: Parcel) {
        packageName = inParcel.readString()
        label = inParcel.readString()
        hasSplits = inParcel.readInt() == 1
        isSystemApp = inParcel.readInt() == 1
        versionCode = inParcel.readLong()
        versionName = inParcel.readString()
        iconUri = inParcel.readParcelable(Uri::class.java.classLoader)
        installTime = inParcel.readLong()
        updateTime = inParcel.readLong()
    }

    override fun describeContents(): Int {
        return 0
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(packageName)
        dest.writeString(label)
        dest.writeInt(if (hasSplits) 1 else 0)
        dest.writeInt(if (isSystemApp) 1 else 0)
        dest.writeLong(versionCode)
        dest.writeString(versionName)
        dest.writeParcelable(iconUri, 0)
        dest.writeLong(installTime)
        dest.writeLong(updateTime)
    }

    class Builder(packageName: String?) {
        private val mPackageMeta: PackageMeta = PackageMeta(packageName, "?")

        fun setLabel(label: String?): Builder {
            mPackageMeta.label = label
            return this
        }

        fun setHasSplits(hasSplits: Boolean): Builder {
            mPackageMeta.hasSplits = hasSplits
            return this
        }

        fun setIsSystemApp(isSystemApp: Boolean): Builder {
            mPackageMeta.isSystemApp = isSystemApp
            return this
        }

        fun setVersionCode(versionCode: Long): Builder {
            mPackageMeta.versionCode = versionCode
            return this
        }

        fun setVersionName(versionName: String?): Builder {
            mPackageMeta.versionName = versionName
            return this
        }

        fun setIcon(iconResId: Int): Builder {
            if (iconResId == 0) {
                mPackageMeta.iconUri = null
                return this
            }

            mPackageMeta.iconUri = Uri.Builder()
                .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                .authority(mPackageMeta.packageName)
                .path(iconResId.toString())
                .build()

            return this
        }

        fun setIconUri(iconUri: Uri?): Builder {
            mPackageMeta.iconUri = iconUri
            return this
        }

        fun setInstallTime(installTime: Long): Builder {
            mPackageMeta.installTime = installTime
            return this
        }

        fun setUpdateTime(updateTime: Long): Builder {
            mPackageMeta.updateTime = updateTime
            return this
        }

        fun build(): PackageMeta {
            return mPackageMeta
        }
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<PackageMeta> = object : Parcelable.Creator<PackageMeta> {
            override fun createFromParcel(inParcel: Parcel): PackageMeta {
                return PackageMeta(inParcel)
            }

            override fun newArray(size: Int): Array<PackageMeta?> {
                return arrayOfNulls(size)
            }
        }

        @Nullable
        @JvmStatic
        fun forPackage(context: Context, packageName: String): PackageMeta? {
            try {
                val pm = context.getPackageManager()

                val applicationInfo = pm.getApplicationInfo(packageName, 0)
                val packageInfo = pm.getPackageInfo(packageName, 0)
                val splitPublicSourceDirs = applicationInfo.splitPublicSourceDirs

                return Builder(applicationInfo.packageName)
                    .setLabel(applicationInfo.loadLabel(pm).toString())
                    .setHasSplits(splitPublicSourceDirs != null && splitPublicSourceDirs.size > 0)
                    .setIsSystemApp((applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
                    .setVersionCode(if (Utils.apiIsAtLeast(Build.VERSION_CODES.P)) packageInfo.getLongVersionCode() else packageInfo.versionCode.toLong())
                    .setVersionName(packageInfo.versionName)
                    .setIcon(applicationInfo.icon)
                    .setInstallTime(packageInfo.firstInstallTime)
                    .setUpdateTime(packageInfo.lastUpdateTime)
                    .build()

            } catch (e: PackageManager.NameNotFoundException) {
                return null
            }
        }
    }
}
