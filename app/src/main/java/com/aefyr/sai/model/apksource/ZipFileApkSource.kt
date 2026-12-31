package com.aefyr.sai.model.apksource

import android.content.Context
import com.aefyr.sai.R
import com.aefyr.sai.model.filedescriptor.FileDescriptor
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Enumeration
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * An ApkSource implementation that copies given zip file FileDescriptor to a temp file and uses [ZipFile] API to read APKs from it.
 * Used to read zip archives that are not compatible with ZipInputStream.
 */
class ZipFileApkSource(context: Context, zipFileDescriptor: FileDescriptor) : ZipBackedApkSource {

    private val mContext: Context = context.getApplicationContext()
    private val mZipFileDescriptor: FileDescriptor = zipFileDescriptor

    private var mTempFile: File? = null
    private var mZipFile: ZipFile? = null

    private var mZipEntries: Enumeration<out ZipEntry>? = null

    private var mCurrentEntry: ZipEntry? = null

    private var mSeenApkFile = false

    override fun nextApk(): Boolean {
        if (mZipFile == null)
            copyAndOpenZip()

        mCurrentEntry = null
        while (mCurrentEntry == null && mZipEntries!!.hasMoreElements()) {
            val nextEntry = mZipEntries!!.nextElement()
            if (!nextEntry.isDirectory && nextEntry.getName().lowercase().endsWith(".apk")) {
                mCurrentEntry = nextEntry
                mSeenApkFile = true
            }
        }

        if (mCurrentEntry == null) {
            if (!mSeenApkFile)
                throw IllegalArgumentException(mContext.getString(R.string.installer_error_zip_contains_no_apks))

            return false
        }

        return true
    }

    private fun copyAndOpenZip() {
        val tempFile = createTempFile()
        mTempFile = tempFile

        mZipFileDescriptor.open().use { inputStream ->
            FileOutputStream(tempFile).use { out ->
                IOUtils.copyStream(inputStream, out)
            }
        }

        mZipFile = ZipFile(tempFile)
        mZipEntries = mZipFile!!.entries()
    }

    override fun openApkInputStream(): InputStream {
        return mZipFile!!.getInputStream(mCurrentEntry!!)
    }

    override fun getApkLength(): Long {
        return mCurrentEntry!!.getSize()
    }

    override fun getApkName(): String {
        return Utils.getFileNameFromZipEntry(mCurrentEntry!!)
    }

    override fun getApkLocalPath(): String {
        return mCurrentEntry!!.getName()
    }

    override fun close() {
        if (mZipFile != null)
            mZipFile!!.close()

        if (mTempFile != null)
            IOUtils.deleteRecursively(mTempFile!!)
    }

    override fun getAppName(): String? {
        try {
            return mZipFileDescriptor.name()
        } catch (e: Exception) {
            return null
        }
    }

    private fun createTempFile(): File {
        var tempFile = File(mContext.getFilesDir(), "ZipFileApkSource")
        tempFile.mkdir()
        tempFile = File(tempFile, System.currentTimeMillis().toString() + ".zip")
        return tempFile
    }

    override fun getEntry(): ZipEntry? {
        return mCurrentEntry
    }
}
