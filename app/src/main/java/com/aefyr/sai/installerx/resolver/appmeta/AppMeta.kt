package com.aefyr.sai.installerx.resolver.appmeta

import android.net.Uri

class AppMeta {

    @JvmField
    var packageName: String? = null
    @JvmField
    var appName: String? = null
    @JvmField
    var versionCode: Long = 0
    @JvmField
    var versionName: String? = null
    @JvmField
    var iconUri: Uri? = null

    class Builder {
        private val mMeta: AppMeta = AppMeta()

        fun setPackageName(packageName: String?): Builder {
            mMeta.packageName = packageName
            return this
        }

        fun setAppName(appName: String?): Builder {
            mMeta.appName = appName
            return this
        }

        fun setVersionCode(versionCode: Long): Builder {
            mMeta.versionCode = versionCode
            return this
        }

        fun setVersionName(versionName: String?): Builder {
            mMeta.versionName = versionName
            return this
        }

        fun setIconUri(iconUri: Uri?): Builder {
            mMeta.iconUri = iconUri
            return this
        }

        fun build(): AppMeta {
            return mMeta
        }
    }

}
