package com.aefyr.sai.installerx.splitmeta.config

import com.aefyr.sai.installerx.splitmeta.SplitMeta
import com.aefyr.sai.utils.TextUtils

abstract class ConfigSplitMeta(manifestAttrs: Map<String, String>) : SplitMeta(manifestAttrs) {

    private var mModule: String? = TextUtils.getNullIfEmpty(manifestAttrs["configForSplit"])

    fun module(): String? {
        return mModule
    }

    fun isForModule(): Boolean {
        return module() != null
    }
}
