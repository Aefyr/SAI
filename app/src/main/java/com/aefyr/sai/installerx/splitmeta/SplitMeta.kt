package com.aefyr.sai.installerx.splitmeta

import com.aefyr.sai.installerx.splitmeta.config.AbiConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.LocaleConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.ScreenDestinyConfigSplitMeta
import com.aefyr.sai.installerx.splitmeta.config.UnknownConfigSplitMeta
import com.aefyr.sai.utils.TextUtils

abstract class SplitMeta(manifestAttrs: Map<String, String>) {

    private val mPackageName: String = TextUtils.requireNonEmpty(manifestAttrs["package"])
    private val mVersionCode: Long =
        TextUtils.requireNonEmpty(manifestAttrs["$ANDROID_XML_NAMESPACE:versionCode"]).toLong()
    private val mSplitName: String? = TextUtils.getNullIfEmpty(manifestAttrs["split"])

    fun packageName(): String {
        return mPackageName
    }

    fun versionCode(): Long {
        return mVersionCode
    }

    fun splitName(): String? {
        return mSplitName
    }

    companion object {
        const val ANDROID_XML_NAMESPACE = "http://schemas.android.com/apk/res/android"

        @JvmStatic
        fun from(manifestAttrs: HashMap<String, String>): SplitMeta {
            if (!manifestAttrs.containsKey("split")) {
                return BaseSplitMeta(manifestAttrs)
            }

            if (manifestAttrs.containsKey("$ANDROID_XML_NAMESPACE:isFeatureSplit")) {
                return FeatureSplitMeta(manifestAttrs)
            }

            if (manifestAttrs.containsKey("configForSplit") || manifestAttrs["split"]!!.startsWith("config.")) {
                val splitName = TextUtils.requireNonEmpty(manifestAttrs["split"])

                if (AbiConfigSplitMeta.isAbiSplit(splitName))
                    return AbiConfigSplitMeta(manifestAttrs)

                if (ScreenDestinyConfigSplitMeta.isScreenDensitySplit(splitName))
                    return ScreenDestinyConfigSplitMeta(manifestAttrs)

                if (LocaleConfigSplitMeta.isLocaleSplit(splitName))
                    return LocaleConfigSplitMeta(manifestAttrs)

                return UnknownConfigSplitMeta(manifestAttrs)
            }

            return UnknownSplitMeta(manifestAttrs)
        }
    }

}
