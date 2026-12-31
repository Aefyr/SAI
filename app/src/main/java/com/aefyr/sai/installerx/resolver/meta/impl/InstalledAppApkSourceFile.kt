package com.aefyr.sai.installerx.resolver.meta.impl

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile

import java.io.File
import java.io.FileInputStream
import java.io.InputStream

class InstalledAppApkSourceFile(context: Context, pkg: String) : ApkSourceFile {

    private val mContext: Context = context.applicationContext
    private val mPackage: String = pkg

    private var mApkFiles: MutableList<File>? = null

    @Throws(Exception::class)
    override fun listEntries(): List<ApkSourceFile.Entry> {
        if (mApkFiles == null) {
            val apkFiles = ArrayList<File>()

            val pm: PackageManager = mContext.getPackageManager()
            val appInfo: ApplicationInfo = pm.getApplicationInfo(mPackage, 0)

            apkFiles.add(File(appInfo.publicSourceDir))

            if (appInfo.splitPublicSourceDirs != null) {
                for (splitPath in appInfo.splitPublicSourceDirs) {
                    apkFiles.add(File(splitPath))
                }
            }

            mApkFiles = apkFiles
        }

        val entries = ArrayList<ApkSourceFile.Entry>()
        for (apkFile in mApkFiles!!) {
            entries.add(ApkSourceFile.Entry(apkFile.getName(), apkFile.getAbsolutePath(), apkFile.length()))
        }

        return entries
    }

    @Throws(Exception::class)
    override fun openEntryInputStream(entry: ApkSourceFile.Entry): InputStream {
        return FileInputStream(entry.getLocalPath())
    }

    override fun getName(): String {
        return mPackage + "." + FAKE_EXTENSION
    }

    companion object {
        const val FAKE_EXTENSION = "installedApp"
    }

}
