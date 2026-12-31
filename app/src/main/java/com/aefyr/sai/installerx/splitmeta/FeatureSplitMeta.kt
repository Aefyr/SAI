package com.aefyr.sai.installerx.splitmeta

import com.aefyr.sai.utils.TextUtils

class FeatureSplitMeta(manifestAttrs: Map<String, String>) : SplitMeta(manifestAttrs) {

    private val mModule: String = TextUtils.requireNonEmpty(manifestAttrs["split"])

    fun module(): String {
        return mModule
    }

}
