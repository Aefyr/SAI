package com.aefyr.sai.installerx.resolver.urimess.impl

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.aefyr.sai.R
import com.aefyr.sai.installerx.resolver.urimess.UriHost
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Logs
import com.aefyr.sai.utils.Utils
import com.aefyr.sai.utils.saf.SafUtils
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

class AndroidUriHost(private val mContext: Context) : UriHost {

    override fun getFileNameFromUri(uri: Uri): String {
        return SafUtils.getFileNameFromContentUri(mContext, uri)!!
    }

    override fun getFileSizeFromUri(uri: Uri): Long {
        val documentFile = SafUtils.docFileFromSingleUriOrFileUri(mContext, uri)

        if (documentFile != null)
            return documentFile.length()
        else
            return -1
    }

    override fun openUriAsFile(uri: Uri): UriHost.UriAsFile {
        try {
            return ProcSelfFdUriAsFile(uri)
        } catch (e: Exception) {
            var hasReadExternalStoragePermission = true
            if (Utils.apiIsAtLeast(Build.VERSION_CODES.M)) {
                hasReadExternalStoragePermission = mContext.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }

            Logs.logException(IOException(String.format("Unable to use /proc/self/fd, READ_EXTERNAL_STORAGE permission = %s", hasReadExternalStoragePermission)))
            return CopyFileUriAsFile(uri, MAX_FILE_LENGTH_FOR_COPY)
        }
    }

    override fun openUriInputStream(uri: Uri): InputStream {
        return mContext.getContentResolver().openInputStream(uri)!!
    }

    private inner class ProcSelfFdUriAsFile(uri: Uri) : UriHost.UriAsFile {

        private var mFd: ParcelFileDescriptor? = mContext.getContentResolver().openFileDescriptor(uri, "r")

        init {
            if (!file().canRead())
                throw IOException("Can't read /proc/self/fd/" + mFd!!.getFd())
        }

        override fun file(): File {
            return SafUtils.parcelFdToFile(mFd!!)
        }

        override fun close() {
            if (mFd != null)
                mFd!!.close()
        }
    }

    private inner class CopyFileUriAsFile(uri: Uri, maxFileLength: Long) : UriHost.UriAsFile {

        private var mTempFile: File? = null

        init {
            if (SafUtils.getFileLengthFromContentUri(mContext, uri) > maxFileLength) {
                throw IOException(mContext.getString(R.string.installerx_android_uri_host_file_too_big))
            }

            val tempFile = Utils.createTempFileInCache(mContext, "AndroidUriHost.CopyFileUriAsFile", "tmp")
            mTempFile = tempFile
            mContext.getContentResolver().openInputStream(uri)!!.use { inputStream ->
                FileOutputStream(tempFile!!).use { out ->
                    IOUtils.copyStream(inputStream, out)
                }
            }
        }

        override fun file(): File {
            return mTempFile!!
        }

        override fun close() {
            mTempFile!!.delete()
        }
    }

    companion object {
        private const val MAX_FILE_LENGTH_FOR_COPY = 1024L * 1024 * 100
    }
}
