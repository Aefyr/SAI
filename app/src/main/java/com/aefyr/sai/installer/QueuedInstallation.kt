package com.aefyr.sai.installer

import android.content.Context

import com.aefyr.sai.model.apksource.ApkSource

class QueuedInstallation internal constructor(
    private val mContext: Context,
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
