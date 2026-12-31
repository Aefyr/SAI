package com.aefyr.sai.model.apksource

import java.io.InputStream

interface ApkSource : AutoCloseable {

    fun nextApk(): Boolean

    fun openApkInputStream(): InputStream

    fun getApkLength(): Long

    fun getApkName(): String

    fun getApkLocalPath(): String

    override fun close() {

    }

    /**
     * Returns the name of the app this ApkSource will install or null if unknown
     *
     * @return name of the app this ApkSource will install or null if unknown
     */
    fun getAppName(): String? {
        return null
    }
}
