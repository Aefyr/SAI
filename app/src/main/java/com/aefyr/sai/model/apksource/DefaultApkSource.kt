package com.aefyr.sai.model.apksource

import android.util.Log
import com.aefyr.sai.model.filedescriptor.FileDescriptor
import java.io.InputStream

class DefaultApkSource(apkFileDescriptors: List<FileDescriptor>) : ApkSource {

    @Suppress("UNCHECKED_CAST")
    private val mApkFileDescriptors: MutableList<FileDescriptor> = apkFileDescriptors as MutableList<FileDescriptor>
    private var mCurrentApk: FileDescriptor? = null

    override fun nextApk(): Boolean {
        if (mApkFileDescriptors.size == 0)
            return false

        mCurrentApk = mApkFileDescriptors.removeAt(0)
        return true
    }

    override fun openApkInputStream(): InputStream {
        return mCurrentApk!!.open()
    }

    override fun getApkLength(): Long {
        return mCurrentApk!!.length()
    }

    override fun getApkName(): String {
        return mCurrentApk!!.name()
    }

    override fun getApkLocalPath(): String {
        return mCurrentApk!!.name()
    }

    override fun getAppName(): String? {
        return try {
            if (mApkFileDescriptors.size == 1) mApkFileDescriptors.get(0).name() else null
        } catch (e: Exception) {
            Log.w("DefaultApkSource", "Unable to get app name", e)
            null
        }
    }
}
