package com.aefyr.sai.installerx.splitmeta

import com.aefyr.sai.utils.TextUtils

class BaseSplitMeta(manifestAttrs: HashMap<String, String>) : SplitMeta(manifestAttrs) {

    private val mVersionName: String? = TextUtils.getNullIfEmpty(manifestAttrs["$ANDROID_XML_NAMESPACE:versionName"])

    fun versionName(): String? {
        return mVersionName
    }

}
