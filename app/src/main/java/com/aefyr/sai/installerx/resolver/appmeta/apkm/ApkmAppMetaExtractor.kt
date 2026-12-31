package com.aefyr.sai.installerx.resolver.appmeta.apkm

import android.content.Context
import android.net.Uri
import android.util.Log

import androidx.annotation.Nullable

import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.appmeta.AppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils

import org.json.JSONObject

import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets

class ApkmAppMetaExtractor(context: Context) : AppMetaExtractor {

    private val mContext: Context = context.getApplicationContext()

    @Nullable
    override fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {
        try {
            var seenMetaFile = false
            val appMeta = AppMeta()

            for (entry in apkSourceFile.listEntries()) {

                if (entry.getLocalPath() == META_FILE) {
                    val metaJson = JSONObject(IOUtils.readStream(apkSourceFile.openEntryInputStream(entry), StandardCharsets.UTF_8))

                    when (metaJson.getInt("apkm_version")) {
                        5 -> {
                            extractMetaV5(metaJson, appMeta)
                            seenMetaFile = true
                        }
                    }

                } else if (entry.getLocalPath() == ICON_FILE) {
                    val iconFile = Utils.createTempFileInCache(mContext, "ApkmAppMetaExtractor", "png")
                    if (iconFile == null)
                        continue

                    try {
                        apkSourceFile.openEntryInputStream(entry).use { input ->
                            FileOutputStream(iconFile).use { output ->
                                IOUtils.copyStream(input, output)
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
            Log.w(TAG, "Unable to extract meta", e)
            return null
        }
    }

    private fun extractMetaV5(infoJson: JSONObject, appMeta: AppMeta) {
        appMeta.packageName = infoJson.optString("pname")
        appMeta.appName = infoJson.optString("app_name")
        appMeta.versionName = infoJson.optString("release_version")
        appMeta.versionCode = infoJson.optLong("versioncode")
    }

    companion object {
        private const val TAG = "ApkmAppMetaExtractor"

        private const val META_FILE = "info.json"
        private const val ICON_FILE = "icon.png"
    }
}
