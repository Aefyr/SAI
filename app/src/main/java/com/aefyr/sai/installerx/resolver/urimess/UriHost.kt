package com.aefyr.sai.installerx.resolver.urimess

import android.net.Uri

import java.io.File
import java.io.InputStream

interface UriHost {

    fun getFileNameFromUri(uri: Uri): String

    fun getFileSizeFromUri(uri: Uri): Long

    @Throws(Exception::class)
    fun openUriAsFile(uri: Uri): UriAsFile

    @Throws(Exception::class)
    fun openUriInputStream(uri: Uri): InputStream

    interface UriAsFile : AutoCloseable {

        fun file(): File

    }

}
