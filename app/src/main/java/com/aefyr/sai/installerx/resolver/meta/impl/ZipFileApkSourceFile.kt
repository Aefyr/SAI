package com.aefyr.sai.installerx.resolver.meta.impl

import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile
import com.aefyr.sai.utils.IOUtils
import com.aefyr.sai.utils.Utils

import java.io.File
import java.io.InputStream
import java.util.ArrayList
import java.util.Enumeration
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

class ZipFileApkSourceFile(zipFile: File, originalFileName: String) : ApkSourceFile {


    private val mFile: File = zipFile
    private val mName: String = originalFileName

    private var mZipFile: ZipFile? = null

    @Throws(Exception::class)
    override fun listEntries(): List<ApkSourceFile.Entry> {
        if (mZipFile == null) {
            mZipFile = ZipFile(mFile)
        }

        val entries = ArrayList<ApkSourceFile.Entry>()
        val zipEntries: Enumeration<out ZipEntry> = mZipFile!!.entries()

        while (zipEntries.hasMoreElements()) {
            val zipEntry = zipEntries.nextElement()
            entries.add(InternalEntry(zipEntry, Utils.getFileNameFromZipEntry(zipEntry), zipEntry.getName(), zipEntry.getSize()))
        }

        return entries
    }

    @Throws(Exception::class)
    override fun openEntryInputStream(entry: ApkSourceFile.Entry): InputStream {
        return mZipFile!!.getInputStream((entry as InternalEntry).mZipEntry)
    }

    override fun getName(): String {
        return mName
    }

    override fun close() {
        mZipFile?.let { IOUtils.closeSilently(it) }
    }

    private class InternalEntry(zipEntry: ZipEntry, name: String, localPath: String, size: Long) : ApkSourceFile.Entry(name, localPath, size) {

        val mZipEntry: ZipEntry = zipEntry

    }
}
