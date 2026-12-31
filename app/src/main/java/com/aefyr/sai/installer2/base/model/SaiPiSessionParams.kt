package com.aefyr.sai.installer2.base.model

import com.aefyr.sai.model.apksource.ApkSource

class SaiPiSessionParams(apkSource: ApkSource) {

    private val mApkSource: ApkSource = apkSource

    fun apkSource(): ApkSource {
        return mApkSource
    }
}
