package com.aefyr.sai.installer

import com.aefyr.sai.model.apksource.ApkSource

class QueuedInstallation internal constructor(
    private val mApkSource: ApkSource,
    private val mId: Long
) {

    fun getId(): Long {
        return mId
    }

    internal fun getApkSource(): ApkSource {
        return mApkSource
    }
}
