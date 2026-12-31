package com.aefyr.sai.installerx.splitmeta.config

import com.aefyr.sai.utils.TextUtils
import java.util.Locale

class LocaleConfigSplitMeta(manifestAttrs: Map<String, String>) : ConfigSplitMeta(manifestAttrs) {

    private val mLocale: Locale

    init {
        mLocale = buildLocaleFromSplitName(TextUtils.requireNonEmpty(splitName()))!!
    }

    fun locale(): Locale {
        return mLocale
    }

    companion object {
        @JvmStatic
        fun isLocaleSplit(splitName: String): Boolean {
            return isLocaleValid(buildLocaleFromSplitName(splitName))
        }

        private fun buildLocaleFromSplitName(splitName: String): Locale? {
            val configPartIndex = splitName.lastIndexOf("config.")
            if (configPartIndex == -1 || (configPartIndex != 0 && splitName[configPartIndex - 1] != '.'))
                return null

            val localeTag = splitName.substring(configPartIndex + "config.".length)
            return Locale.Builder().setLanguageTag(localeTag).build()
        }

        private fun isLocaleValid(locale: Locale?): Boolean {
            if (locale == null)
                return false

            for (validLocale in Locale.getAvailableLocales()) {
                if (validLocale == locale)
                    return true
            }
            return false
        }
    }
}
