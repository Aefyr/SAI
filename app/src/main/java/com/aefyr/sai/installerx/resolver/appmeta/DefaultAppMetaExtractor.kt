package com.aefyr.sai.installerx.resolver.appmeta

import android.content.Context
import android.util.Log

import androidx.annotation.Nullable

import com.aefyr.sai.installerx.resolver.appmeta.apkm.ApkmAppMetaExtractor
import com.aefyr.sai.installerx.resolver.appmeta.apks.SaiAppMetaExtractor
import com.aefyr.sai.installerx.resolver.appmeta.brute.BruteAppMetaExtractor
import com.aefyr.sai.installerx.resolver.appmeta.xapk.XapkAppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.utils.Utils

class DefaultAppMetaExtractor(context: Context) : AppMetaExtractor {
    private val mContext: Context = context.getApplicationContext()

    @Nullable
    override fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {

        var appMeta: AppMeta? = null

        val appMetaExtractor = fromArchiveExtension(Utils.getExtension(apkSourceFile.getName()))
        if (appMetaExtractor != null) {
            Log.i(TAG, String.format("Using %s to extract meta from %s", appMetaExtractor.javaClass.getSimpleName(), apkSourceFile.getName()))
            appMeta = appMetaExtractor.extract(apkSourceFile, baseApkEntry)
        }

        if (appMeta == null) {
            Log.i(TAG, String.format("Using BruteAppMetaExtractor to extract meta from %s", apkSourceFile.getName()))
            appMeta = BruteAppMetaExtractor(mContext).extract(apkSourceFile, baseApkEntry)
        }

        return appMeta
    }

    @Nullable
    private fun fromArchiveExtension(archiveExtension: String?): AppMetaExtractor? {
        if (archiveExtension == null)
            return null

        return when (archiveExtension.lowercase()) {
            "xapk" -> XapkAppMetaExtractor(mContext)
            "apks" -> SaiAppMetaExtractor(mContext)
            "apkm" -> ApkmAppMetaExtractor(mContext)
            else -> null
        }
    }

    companion object {
        private const val TAG = "DefaultAppMetaExtractor"
    }
}
