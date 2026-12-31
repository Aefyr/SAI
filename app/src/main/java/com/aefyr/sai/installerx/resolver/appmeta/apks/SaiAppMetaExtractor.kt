package com.aefyr.sai.installerx.resolver.appmeta.apks

import android.content.Context
import android.net.Uri
import android.util.Log

import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.appmeta.AppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.model.backup.SaiExportedAppMeta
import com.aefyr.sai.model.backup.SaiExportedAppMeta2
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils

import java.io.FileOutputStream
import java.io.IOException

class SaiAppMetaExtractor(context: Context) : AppMetaExtractor {
    private val mContext: Context = context.getApplicationContext()

    override fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {
        try {
            var seenMetaFile = false
            val appMeta = AppMeta()

            for (entry in apkSourceFile.listEntries()) {

                if (entry.getLocalPath() == SaiExportedAppMeta.META_FILE) {
                    if (seenMetaFile)
                        continue

                    try {
                        val meta = SaiExportedAppMeta.deserialize(IOUtils.readStream(apkSourceFile.openEntryInputStream(entry)))
                        appMeta.packageName = meta.packageName()
                        appMeta.appName = meta.label()
                        appMeta.versionName = meta.versionName()
                        appMeta.versionCode = meta.versionCode()
                        seenMetaFile = true
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to extract meta", e)
                    }
                } else if (entry.getLocalPath() == SaiExportedAppMeta2.META_FILE) {
                    try {
                        val meta = SaiExportedAppMeta2.deserialize(IOUtils.readStream(apkSourceFile.openEntryInputStream(entry)))
                        appMeta.packageName = meta.packageName()
                        appMeta.appName = meta.label()
                        appMeta.versionName = meta.versionName()
                        appMeta.versionCode = meta.versionCode()
                        seenMetaFile = true
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to extract meta", e)
                    }
                } else if (entry.getLocalPath() == SaiExportedAppMeta.ICON_FILE || entry.getLocalPath() == SaiExportedAppMeta2.ICON_FILE) {
                    val iconFile = Utils.createTempFileInCache(mContext, "SaiZipAppMetaExtractor", "png") ?: continue

                    try {
                        apkSourceFile.openEntryInputStream(entry).use { input ->
                            FileOutputStream(iconFile).use { output ->
                                IOUtils.copyStream(input, output)
                            }
                        }
                        appMeta.iconUri = Uri.fromFile(iconFile)
                    } catch (e: IOException) {
                        Log.w(TAG, "Unable to extract icon", e)
                    }
                }
            }

            if (seenMetaFile)
                return appMeta

            return null
        } catch (e: Exception) {
            Log.w(TAG, "Error while extracting meta", e)
            return null
        }
    }

    companion object {
        private const val TAG = "SaiMetaExtractor"
    }
}
