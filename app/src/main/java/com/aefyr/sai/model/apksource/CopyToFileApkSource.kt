package com.aefyr.sai.model.apksource

import android.content.Context
import com.aefyr.sai.utils.IOUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream

/**
 * An ApkSource implementation that copies APK files from the wrapped ApkSource to a temp file. Used to fix unknown APK sizes when necessary
 */
class CopyToFileApkSource(context: Context, apkSource: ApkSource) : ApkSource {

    private val mContext: Context = context.getApplicationContext()
    private val mWrappedApkSource: ApkSource = apkSource

    private var mTempDir: File? = null
    private var mCurrentApkFile: File? = null

    override fun nextApk(): Boolean {
        if (!mWrappedApkSource.nextApk())
            return false

        if (mTempDir == null)
            mTempDir = createTempDir()

        if (mCurrentApkFile != null)
            IOUtils.deleteRecursively(mCurrentApkFile!!)

        val currentApkFile = File(mTempDir!!, mWrappedApkSource.getApkName())
        mCurrentApkFile = currentApkFile

        mWrappedApkSource.openApkInputStream().use { inputStream ->
            FileOutputStream(currentApkFile).use { out ->
                IOUtils.copyStream(inputStream, out)
            }
        }

        return true
    }

    override fun openApkInputStream(): InputStream {
        return FileInputStream(mCurrentApkFile!!)
    }

    override fun getApkLength(): Long {
        return mCurrentApkFile!!.length()
    }

    override fun getApkName(): String {
        return mWrappedApkSource.getApkName()
    }

    override fun getApkLocalPath(): String {
        return mWrappedApkSource.getApkLocalPath()
    }

    override fun close() {
        var suppressedException: Exception? = null
        try {
            mWrappedApkSource.close()
        } catch (e: Exception) {
            suppressedException = e
        }

        if (mTempDir != null) {
            IOUtils.deleteRecursively(mTempDir!!)
        }

        if (suppressedException != null)
            throw suppressedException
    }

    override fun getAppName(): String? {
        return mWrappedApkSource.getAppName()
    }

    private fun createTempDir(): File {
        var tempDir = File(mContext.getFilesDir(), "CopyToFileApkSource")
        tempDir = File(tempDir, System.currentTimeMillis().toString())
        tempDir.mkdirs()
        return tempDir
    }
}
