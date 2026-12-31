package com.aefyr.sai.installerx.splitmeta

import androidx.annotation.Nullable
import com.aefyr.sai.utils.TextUtils

class BaseSplitMeta(manifestAttrs: HashMap<String, String>) : SplitMeta(manifestAttrs) {

    private val mVersionName: String? = TextUtils.getNullIfEmpty(manifestAttrs[SplitMeta.ANDROID_XML_NAMESPACE + ":versionName"])

    @Nullable
    fun versionName(): String? {
        return mVersionName
    }

}
