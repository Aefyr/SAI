package com.aefyr.sai.installerx.resolver.appmeta.brute

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.Nullable
import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.appmeta.AppMetaExtractor
import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.model.backup.SaiExportedAppMeta
import com.aefyr.sai.model.common.PackageMeta
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.PreferencesHelper
import com.aefyr.sai.utils.Utils
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.Objects

/**
 * Extracts AppMeta from an APK directly, currently not very efficient since it copies the APK to a temp file
 */
//TODO probably make a shared cache for all app meta extractors
class BruteAppMetaExtractor(c: Context) : AppMetaExtractor {
    private val mContext: Context = c.getApplicationContext()

    //TODO maybe cache meta somehow
    @Nullable
    override fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {
        try {
            val cachedAppMeta = findCachedMeta(apkSourceFile, baseApkEntry)
            if (cachedAppMeta != null)
                return cachedAppMeta

            if (!PreferencesHelper.getInstance(mContext).isBruteParserEnabled() || baseApkEntry.getSize() >= 100L * 1000L * 1000L) {
                Log.i(TAG, "Brute parser disabled or base apk entry size is more than 100MBs")
                return null
            }

            return extractAppMeta(apkSourceFile, baseApkEntry)
        } catch (e: Exception) {
            Log.w(TAG, e)
            return null
        }
    }

    @Nullable
    private fun findCachedMeta(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta? {
        val apkHash = getStreamHash(apkSourceFile.openEntryInputStream(baseApkEntry))

        synchronized(getLockForHash(apkHash)) {
            val metaFile = getMetaFileForHash(apkHash)
            val iconFile = getIconFileForHash(apkHash)

            if (!metaFile.exists() || !iconFile.exists())
                return null

            val saiExportedAppMeta = try {
                SaiExportedAppMeta.deserialize(IOUtils.readFile(metaFile))
            } catch (e: Exception) {
                Log.w(TAG, String.format("Unable to read meta for hash %s, deleting meta files", apkHash))
                metaFile.delete()
                iconFile.delete()
                return null
            }

            val appMeta = AppMeta()
            appMeta.packageName = saiExportedAppMeta.packageName()
            appMeta.appName = saiExportedAppMeta.label()
            appMeta.versionName = saiExportedAppMeta.versionName()
            appMeta.versionCode = saiExportedAppMeta.versionCode()
            appMeta.iconUri = Uri.fromFile(iconFile)

            Log.i(TAG, String.format("Cache hit for file %s, apk hash is %s", apkSourceFile.getName(), apkHash))

            return appMeta
        }
    }

    private fun extractAppMeta(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta {
        var apkFile: File? = null
        try {
            val file = Utils.createTempFileInCache(mContext, "BruteAppMetaExtractor", "apk")
                ?: throw IOException("Unable to create temp file")
            apkFile = file

            val messageDigest = MessageDigest.getInstance(HASH_ALGORITHM)
            DigestInputStream(apkSourceFile.openEntryInputStream(baseApkEntry), messageDigest).use { inStream ->
                FileOutputStream(file).use { outStream ->
                    IOUtils.copyStream(inStream, outStream)
                }
            }
            val apkHash = Utils.bytesToHex(messageDigest.digest())

            val pm = mContext.getPackageManager()
            val packageInfo = Objects.requireNonNull(pm.getPackageArchiveInfo(file.getAbsolutePath(), 0))!!

            val applicationInfo = packageInfo.applicationInfo!!
            applicationInfo.sourceDir = file.getAbsolutePath()
            applicationInfo.publicSourceDir = file.getAbsolutePath()

            val label = applicationInfo.loadLabel(pm).toString()

            var iconUri: Uri? = null
            synchronized(getLockForHash(apkHash)) {
                val iconFile = getIconFileForHash(apkHash)
                if (!iconFile.exists()) {
                    try {
                        val iconDrawable = applicationInfo.loadIcon(pm)
                        Utils.saveDrawableAsPng(iconDrawable, iconFile)
                        iconUri = Uri.fromFile(iconFile)
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to save icon to a file", e)
                        iconFile.delete()
                    }
                }
            }

            val appMeta = AppMeta.Builder()
                .setPackageName(packageInfo.packageName)
                .setVersionCode(packageInfo.versionCode.toLong())
                .setVersionName(packageInfo.versionName)
                .setAppName(label)
                .setIconUri(iconUri)
                .build()

            cacheAppMeta(apkHash, appMeta)

            Log.i(TAG, String.format("Extracted app meta for file %s, apk hash is %s", apkSourceFile.getName(), apkHash))

            return appMeta
        } finally {
            if (apkFile != null)
                apkFile.delete()
        }
    }

    private fun cacheAppMeta(apkHash: String, appMeta: AppMeta) {
        val appMetaFile = getMetaFileForHash(apkHash)
        synchronized(getLockForHash(apkHash)) {
            if (appMetaFile.exists())
                return

            try {
                val packageMeta = PackageMeta.Builder(appMeta.packageName!!)
                    .setLabel(appMeta.appName!!)
                    .setVersionCode(appMeta.versionCode)
                    .setVersionName(appMeta.versionName!!)
                    .build()

                val saiExportedAppMeta = SaiExportedAppMeta.fromPackageMeta(packageMeta, System.currentTimeMillis())

                FileOutputStream(appMetaFile).use { outputStream ->
                    outputStream.write(saiExportedAppMeta.serialize())
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to cache AppMeta for apkHash $apkHash", e)
                appMetaFile.delete()
            }
        }
    }

    private fun getLockForHash(hash: String): Any {
        synchronized(mHashLocks) {
            val lock = mHashLocks[hash]
            if (lock != null)
                return lock

            val newLock = Any()
            mHashLocks[hash] = newLock
            return newLock
        }
    }

    private fun getStreamHash(inputStream: InputStream): String {
        return Utils.bytesToHex(IOUtils.hashStream(inputStream, MessageDigest.getInstance(HASH_ALGORITHM)))
    }

    private fun getCacheDir(): File {
        val cacheDir = File(mContext.getCacheDir(), "BruteAppMetaExtractor.CachedMeta")
        if (!cacheDir.exists() && !cacheDir.mkdir())
            throw RuntimeException("Unable to create cache dir")

        return cacheDir
    }

    private fun getIconFileForHash(hash: String): File {
        return File(getCacheDir(), "$hash.png")
    }

    private fun getMetaFileForHash(hash: String): File {
        return File(getCacheDir(), "$hash.json")
    }

    companion object {
        private const val TAG = "BruteAppMetaExtractor"
        private const val HASH_ALGORITHM = "SHA-256"

        private val mHashLocks: MutableMap<String, Any> = HashMap()
    }
}
