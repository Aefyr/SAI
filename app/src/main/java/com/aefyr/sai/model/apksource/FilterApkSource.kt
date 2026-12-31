package com.aefyr.sai.model.apksource

import java.io.InputStream

/**
 * An ApkSource that can filter out APK files from the backing ZipBackedApkSource
 */
class FilterApkSource(
    private val mWrappedApkSource: ApkSource,
    private val mFilteredEntries: Set<String>,
    private val mBlacklist: Boolean
) : ApkSource {

    override fun nextApk(): Boolean {
        if (!mWrappedApkSource.nextApk())
            return false

        while (shouldSkip(getApkLocalPath())) {
            if (!mWrappedApkSource.nextApk())
                return false
        }

        return true
    }

    private fun shouldSkip(localPath: String): Boolean {
        return if (mBlacklist)
            mFilteredEntries.contains(localPath)
        else
            !mFilteredEntries.contains(localPath)
    }

    override fun openApkInputStream(): InputStream {
        return mWrappedApkSource.openApkInputStream()
    }

    override fun getApkLength(): Long {
        return mWrappedApkSource.getApkLength()
    }

    override fun getApkName(): String {
        return mWrappedApkSource.getApkName()
    }

    override fun getApkLocalPath(): String {
        return mWrappedApkSource.getApkLocalPath()
    }

    override fun close() {
        mWrappedApkSource.close()
    }

    override fun getAppName(): String? {
        return mWrappedApkSource.getAppName()
    }
}
