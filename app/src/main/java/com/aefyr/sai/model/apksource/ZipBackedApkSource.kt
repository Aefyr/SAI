package com.aefyr.sai.model.apksource

import java.util.zip.ZipEntry

/**
 * An ApkSource backed by a zip archive
 */
interface ZipBackedApkSource : ApkSource {

    /**
     * @return ZipEntry for the current APK
     */
    fun getEntry(): ZipEntry?

}
