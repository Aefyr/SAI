package com.aefyr.sai.installer2.base.model

import androidx.annotation.NonNull
import com.aefyr.sai.model.apksource.ApkSource

class SaiPiSessionParams(apkSource: ApkSource) {

    private val mApkSource: ApkSource = apkSource

    @NonNull
    fun apkSource(): ApkSource {
        return mApkSource
    }
}
