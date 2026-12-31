package com.aefyr.sai.installerx.resolver.appmeta.xapk

import android.content.Context
import android.net.Uri
import android.util.Log
import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.appmeta.AppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils
import org.json.JSONObject
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets

//TODO handle manifest.json versions
class XapkAppMetaExtractor(context: Context) : AppMetaExtractor {
    private val mContext: Context = context.applicationContext

    override fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {
        try {
            var seenMetaFile = false
            val appMeta = AppMeta()

            for (entry in apkSourceFile.listEntries()) {

                if (entry.getLocalPath() == META_FILE) {
                    val metaJson = JSONObject(IOUtils.readStream(apkSourceFile.openEntryInputStream(entry), StandardCharsets.UTF_8))
                    appMeta.packageName = metaJson.optString("package_name")
                    appMeta.appName = metaJson.optString("name")
                    appMeta.versionName = metaJson.optString("version_name")
                    appMeta.versionCode = metaJson.optLong("version_code")
                    seenMetaFile = true
                } else if (entry.getLocalPath() == ICON_FILE) {
                    val iconFile = Utils.createTempFileInCache(mContext, "XapkZipAppMetaExtractor", "png") ?: continue

                    try {
                        apkSourceFile.openEntryInputStream(entry).use { inputStream ->
                            FileOutputStream(iconFile).use { outputStream ->
                                IOUtils.copyStream(inputStream, outputStream)
                                appMeta.iconUri = Uri.fromFile(iconFile)
                            }
                        }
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
        private const val TAG = "XapkMetaExtractor"

        private const val META_FILE = "manifest.json"
        private const val ICON_FILE = "icon.png"
    }
}
