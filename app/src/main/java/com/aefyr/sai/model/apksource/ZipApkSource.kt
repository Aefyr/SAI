package com.aefyr.sai.model.apksource

import android.content.Context
import android.util.Log
import com.aefyr.sai.R
import com.aefyr.sai.model.filedescriptor.FileDescriptor
import com.aefyr.sai.utils.Utils
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

class ZipApkSource(c: Context, zipFileDescriptor: FileDescriptor) : ZipBackedApkSource {

    private val mContext: Context = c
    private val mZipFileDescriptor: FileDescriptor = zipFileDescriptor
    private var mIsOpen = false
    private var mSeenApkFiles = 0

    private var mZipInputStream: ZipInputStream? = null
    private var mCurrentZipEntry: ZipEntry? = null

    private var mWrappedStream: ZipInputStreamWrapper? = null

    override fun nextApk(): Boolean {
        if (!mIsOpen) {
            mZipInputStream = ZipInputStream(mZipFileDescriptor.open())
            mWrappedStream = ZipInputStreamWrapper(mZipInputStream!!)
            mIsOpen = true
        }

        do {
            try {
                mCurrentZipEntry = mZipInputStream!!.getNextEntry()
            } catch (e: ZipException) {
                if (e.message == "only DEFLATED entries can have EXT descriptor") {
                    throw ZipException(mContext.getString(R.string.installer_recoverable_error_use_zipfile))
                }
                throw e
            }
        } while (mCurrentZipEntry != null && (mCurrentZipEntry!!.isDirectory || !mCurrentZipEntry!!.getName().lowercase().endsWith(".apk")))

        if (mCurrentZipEntry == null) {
            mZipInputStream!!.close()

            if (mSeenApkFiles == 0)
                throw IllegalArgumentException(mContext.getString(R.string.installer_error_zip_contains_no_apks))

            return false
        }
        mSeenApkFiles++

        return true
    }

    override fun openApkInputStream(): InputStream {
        return mWrappedStream!!
    }

    override fun getApkLength(): Long {
        return mCurrentZipEntry!!.getSize()
    }

    override fun getApkName(): String {
        return Utils.getFileNameFromZipEntry(mCurrentZipEntry!!)
    }

    override fun getApkLocalPath(): String {
        return mCurrentZipEntry!!.getName()
    }

    override fun close() {
        if (mZipInputStream != null)
            mZipInputStream!!.close()
    }

    override fun getAppName(): String? {
        try {
            return mZipFileDescriptor.name()
        } catch (e: Exception) {
            Log.w("ZipApkSource", "Unable to get app name", e)
            return null
        }
    }

    override fun getEntry(): ZipEntry? {
        return mCurrentZipEntry
    }

    /**
     * Wraps ZipInputStream so it can be used as seemingly multiple InputStreams that represent each file in the archive.
     * Basically just calls closeEntry instead of close, so ZipInputStream itself won't be closed
     */
    private class ZipInputStreamWrapper(inputStream: ZipInputStream) : InputStream() {

        private val mWrappedStream: ZipInputStream = inputStream

        override fun available(): Int {
            return mWrappedStream.available()
        }

        override fun read(): Int {
            return mWrappedStream.read()
        }

        override fun read(b: ByteArray): Int {
            return mWrappedStream.read(b)
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            return mWrappedStream.read(b, off, len)
        }

        override fun close() {
            mWrappedStream.closeEntry()
        }
    }
}
