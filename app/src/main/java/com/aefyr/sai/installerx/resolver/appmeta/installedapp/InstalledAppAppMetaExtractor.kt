package com.aefyr.sai.installerx.resolver.appmeta.installedapp

import android.content.Context

import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.appmeta.AppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.installerx.resolver.meta.impl.InstalledAppApkSourceFile
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.Utils

class InstalledAppAppMetaExtractor(context: Context) : AppMetaExtractor {
    private val mContext: Context = context.applicationContext

    override fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {
        val extension = Utils.getExtension(apkSourceFile.getName())
        if (InstalledAppApkSourceFile.FAKE_EXTENSION != extension)
            return null

        val pkg = Utils.getFileNameWithoutExtension(apkSourceFile.getName())
        val packageMeta = PackageMeta.forPackage(mContext, pkg!!) ?: return null

        val appMeta = AppMeta()
        appMeta.packageName = packageMeta.packageName
        appMeta.appName = packageMeta.label
        appMeta.versionCode = packageMeta.versionCode
        appMeta.versionName = packageMeta.versionName
        appMeta.iconUri = packageMeta.iconUri

        return appMeta
    }

}
