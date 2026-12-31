package com.aefyr.sai.model.apksource

import android.content.Context
import android.util.Log
import com.aefyr.sai.R
import com.aefyr.sai.model.filedescriptor.FileDescriptor
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * @deprecated Use [ZipApkSource] wrapped in a [CopyToFileApkSource] instead
 */
@Deprecated("Use ZipApkSource wrapped in a CopyToFileApkSource instead")
class ZipExtractorApkSource(c: Context, zipFileDescriptor: FileDescriptor) : ApkSource {

    private val mContext: Context = c
    private val mZipFileDescriptor: FileDescriptor = zipFileDescriptor
    private var mIsOpen = false
    private var mSeenApkFiles = 0

    private var mZipInputStream: ZipInputStream? = null
    private var mCurrentZipEntry: ZipEntry? = null
    private val mExtractedFilesDir: File
    private var mCurrentExtractedZipEntryFile: File? = null

    init {
        val extractedApksDir = File(c.getFilesDir(), "extractedApks")
        extractedApksDir.mkdirs()
        mExtractedFilesDir = File(extractedApksDir, System.currentTimeMillis().toString())
        mExtractedFilesDir.mkdirs()
    }

    override fun nextApk(): Boolean {
        if (!mIsOpen) {
            mZipInputStream = ZipInputStream(mZipFileDescriptor.open())
            mIsOpen = true
        }

        var entry: ZipEntry?
        do {
            entry = mZipInputStream!!.getNextEntry()
        } while (entry != null && (entry.isDirectory || !entry.getName().endsWith(".apk")))

        mCurrentZipEntry = entry

        if (entry == null) {
            mZipInputStream!!.close()

            if (mSeenApkFiles == 0)
                throw IllegalArgumentException(mContext.getString(R.string.installer_error_zip_contains_no_apks))

            return false
        }
        mSeenApkFiles++

        extractCurrentEntry()

        return true
    }

    override fun openApkInputStream(): InputStream {
        return FileInputStream(mCurrentExtractedZipEntryFile!!)
    }

    override fun getApkLength(): Long {
        return mCurrentExtractedZipEntryFile!!.length()
    }

    override fun getApkName(): String {
        return mCurrentExtractedZipEntryFile!!.getName()
    }

    override fun getApkLocalPath(): String {
        return mCurrentZipEntry!!.getName()
    }

    override fun close() {
        IOUtils.deleteRecursively(mExtractedFilesDir)
    }

    override fun getAppName(): String? {
        try {
            return mZipFileDescriptor.name()
        } catch (e: Exception) {
            Log.w("ZipExtractorApkSource", "Unable to get app name", e)
            return null
        }
    }

    private fun extractCurrentEntry() {
        val extractedFile = File(mExtractedFilesDir, Utils.getFileNameFromZipEntry(mCurrentZipEntry!!))
        mCurrentExtractedZipEntryFile = extractedFile
        FileOutputStream(extractedFile).use { fileOutputStream ->
            IOUtils.copyStream(mZipInputStream!!, fileOutputStream)
        }
    }
}
