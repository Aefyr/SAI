package com.aefyr.sai.installerx.resolver.urimess.impl

import android.content.Context
import android.net.Uri
import android.util.Log
import com.aefyr.sai.R
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.installerx.resolver.meta.ApkSourceMetaResolutionResult
import com.aefyr.sai.installerx.resolver.meta.SplitApkSourceMetaResolver
import com.aefyr.sai.installerx.resolver.meta.impl.ZipFileApkSourceFile
import com.aefyr.sai.installerx.resolver.urimess.SourceType
import com.aefyr.sai.installerx.resolver.urimess.UriHost
import com.aefyr.sai.installerx.resolver.urimess.UriMessResolutionError
import com.aefyr.sai.installerx.resolver.urimess.UriMessResolutionResult
import com.aefyr.sai.installerx.resolver.urimess.UriMessResolver
import com.aefyr.sai.utils.Utils
import java.io.InputStream
import java.util.ArrayList
import java.util.Collections

class DefaultUriMessResolver(context: Context, metaResolver: SplitApkSourceMetaResolver) : UriMessResolver {

    private val mContext: Context = context
    private val mMetaResolver: SplitApkSourceMetaResolver = metaResolver

    override fun resolve(uris: Collection<Uri>, uriHost: UriHost): List<UriMessResolutionResult> {

        val results: MutableList<UriMessResolutionResult> = ArrayList()
        val apkFileUris: MutableList<Uri> = ArrayList()

        for (uri in uris) {
            val fileName = uriHost.getFileNameFromUri(uri)
            val extension = Utils.getExtension(fileName)
            if (extension == null) {
                Log.w(TAG, "Unable to get extension for uri $uri")
                continue
            }

            when (extension.lowercase()) {
                "zip", "apks", "xapk", "apkm" -> {
                    try {
                        uriHost.openUriAsFile(uri).use { uriAsFile ->
                            val resolutionResult: ApkSourceMetaResolutionResult = mMetaResolver.resolveFor(ZipFileApkSourceFile(uriAsFile.file(), fileName))
                            if (resolutionResult.isSuccessful())
                                results.add(UriMessResolutionResult.success(SourceType.ZIP, Collections.singletonList(uri), resolutionResult.meta()))
                            else
                                results.add(UriMessResolutionResult.failure(SourceType.ZIP, Collections.singletonList(uri), UriMessResolutionError(resolutionResult.error().message(), resolutionResult.error().doesTryingToInstallNonethelessMakeSense())))
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Exception while resolving split meta", e)
                        results.add(UriMessResolutionResult.failure(SourceType.ZIP, Collections.singletonList(uri), UriMessResolutionError(e.localizedMessage, true)))
                    }
                }
                "apk" -> {
                    apkFileUris.add(uri)
                }
                else -> {
                    results.add(UriMessResolutionResult.failure(SourceType.UNKNOWN, Collections.singletonList(uri), UriMessResolutionError(mContext.getString(R.string.installerx_default_mess_resolver_error_unknown_extension, extension), false)))
                }
            }
        }

        //TODO maybe group single apks by package
        if (apkFileUris.isNotEmpty()) {
            try {
                val resolutionResult: ApkSourceMetaResolutionResult = mMetaResolver.resolveFor(MultipleApkFilesApkSourceFile(apkFileUris, uriHost))
                if (resolutionResult.isSuccessful())
                    results.add(UriMessResolutionResult.success(SourceType.APK_FILES, apkFileUris, resolutionResult.meta()))
                else
                    results.add(UriMessResolutionResult.failure(SourceType.APK_FILES, apkFileUris, UriMessResolutionError(resolutionResult.error().message(), resolutionResult.error().doesTryingToInstallNonethelessMakeSense())))
            } catch (e: Exception) {
                Log.w(TAG, "Exception while resolving split meta", e)
                results.add(UriMessResolutionResult.failure(SourceType.APK_FILES, apkFileUris, UriMessResolutionError(e.message, true)))
            }
        }

        return results
    }

    private class MultipleApkFilesApkSourceFile(uris: List<Uri>, uriHost: UriHost) : ApkSourceFile {

        private val mUris: List<Uri> = uris
        private val mUriHost: UriHost = uriHost

        override fun listEntries(): List<ApkSourceFile.Entry> {
            val entries: MutableList<ApkSourceFile.Entry> = ArrayList()
            for (uri in mUris) {
                val name = mUriHost.getFileNameFromUri(uri)
                entries.add(InternalEntry(uri, name, name, mUriHost.getFileSizeFromUri(uri)))
            }

            return entries
        }

        override fun openEntryInputStream(entry: ApkSourceFile.Entry): InputStream {
            return mUriHost.openUriInputStream((entry as InternalEntry).mUri)
        }

        override fun getName(): String {
            return "whatever.whatever"
        }

        private class InternalEntry(val mUri: Uri, name: String, localPath: String, size: Long) : ApkSourceFile.Entry(name, localPath, size)
    }

    companion object {
        private const val TAG = "DefaultMessResolver"
    }
}
