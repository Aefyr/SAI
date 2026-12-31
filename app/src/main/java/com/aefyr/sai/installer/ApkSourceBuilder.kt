package com.aefyr.sai.installer

import android.content.Context
import android.net.Uri

import com.aefyr.sai.model.apksource.ApkSource
import com.aefyr.sai.model.apksource.CopyToFileApkSource
import com.aefyr.sai.model.apksource.DefaultApkSource
import com.aefyr.sai.model.apksource.FilterApkSource
import com.aefyr.sai.model.apksource.SignerApkSource
import com.aefyr.sai.model.apksource.ZipApkSource
import com.aefyr.sai.model.apksource.ZipBackedApkSource
import com.aefyr.sai.model.apksource.ZipFileApkSource
import com.aefyr.sai.model.filedescriptor.ContentUriFileDescriptor
import com.aefyr.sai.model.filedescriptor.FileDescriptor
import com.aefyr.sai.model.filedescriptor.NormalFileDescriptor

import java.io.File
import java.util.ArrayList

class ApkSourceBuilder(private val mContext: Context) {

    private var mSourceSet: Boolean = false
    private var mApkFiles: List<File>? = null
    private var mZipFile: File? = null
    private var mZipUri: Uri? = null
    private var mApkUris: List<Uri>? = null

    private var mSigningEnabled: Boolean = false
    private var mZipExtractionEnabled: Boolean = false
    private var mReadZipViaZipFileEnabled: Boolean = false

    private var mFilteredApks: Set<String>? = null
    private var mBlacklist: Boolean = false

    fun fromApkFiles(apkFiles: List<File>): ApkSourceBuilder {
        ensureSourceSetOnce()
        mApkFiles = apkFiles
        return this
    }

    fun fromZipFile(zipFile: File): ApkSourceBuilder {
        ensureSourceSetOnce()
        mZipFile = zipFile
        return this
    }

    fun fromZipContentUri(zipUri: Uri): ApkSourceBuilder {
        ensureSourceSetOnce()
        mZipUri = zipUri
        return this
    }

    fun fromApkContentUris(uris: List<Uri>): ApkSourceBuilder {
        ensureSourceSetOnce()
        mApkUris = uris
        return this
    }

    fun setSigningEnabled(enabled: Boolean): ApkSourceBuilder {
        mSigningEnabled = enabled
        return this
    }

    fun setZipExtractionEnabled(enabled: Boolean): ApkSourceBuilder {
        mZipExtractionEnabled = enabled
        return this
    }

    fun setReadZipViaZipFileEnabled(enabled: Boolean): ApkSourceBuilder {
        mReadZipViaZipFileEnabled = enabled
        return this
    }

    fun filterApksByLocalPath(filteredApks: Set<String>, blacklist: Boolean): ApkSourceBuilder {
        mFilteredApks = filteredApks
        mBlacklist = blacklist
        return this
    }

    fun build(): ApkSource {
        var apkSource: ApkSource

        var sourceIsZip = false

        val apkFiles = mApkFiles
        val zipFile = mZipFile
        val zipUri = mZipUri
        val apkUris = mApkUris

        if (apkFiles != null) {
            val apkFileDescriptors = ArrayList<FileDescriptor>(apkFiles.size)
            for (apkFile in apkFiles)
                apkFileDescriptors.add(NormalFileDescriptor(apkFile))

            apkSource = DefaultApkSource(apkFileDescriptors)
        } else if (zipFile != null) {
            val zipBackedApkSource: ZipBackedApkSource
            if (mReadZipViaZipFileEnabled)
                zipBackedApkSource = ZipFileApkSource(mContext, NormalFileDescriptor(zipFile))
            else
                zipBackedApkSource = ZipApkSource(mContext, NormalFileDescriptor(zipFile))

            apkSource = zipBackedApkSource
            sourceIsZip = true
        } else if (zipUri != null) {
            val zipBackedApkSource: ZipBackedApkSource
            if (mReadZipViaZipFileEnabled)
                zipBackedApkSource = ZipFileApkSource(mContext, ContentUriFileDescriptor(mContext, zipUri))
            else
                zipBackedApkSource = ZipApkSource(mContext, ContentUriFileDescriptor(mContext, zipUri))

            apkSource = zipBackedApkSource
            sourceIsZip = true
        } else if (apkUris != null) {
            val apkUriDescriptors = ArrayList<FileDescriptor>(apkUris.size)
            for (apkUri in apkUris)
                apkUriDescriptors.add(ContentUriFileDescriptor(mContext, apkUri))

            apkSource = DefaultApkSource(apkUriDescriptors)
        } else {
            throw IllegalStateException("No source set")
        }

        if (mSigningEnabled)
            apkSource = SignerApkSource(mContext, apkSource)

        //Signing already uses temp files, so there's not reason to use CopyToFileApkSource with it
        if (mZipExtractionEnabled && sourceIsZip && !mSigningEnabled) {
            apkSource = CopyToFileApkSource(mContext, apkSource)
        }

        val filteredApks = mFilteredApks
        if (filteredApks != null)
            apkSource = FilterApkSource(apkSource, filteredApks, mBlacklist)

        return apkSource
    }

    private fun ensureSourceSetOnce() {
        if (mSourceSet)
            throw IllegalStateException("Source can be only be set once")
        mSourceSet = true
    }
}
