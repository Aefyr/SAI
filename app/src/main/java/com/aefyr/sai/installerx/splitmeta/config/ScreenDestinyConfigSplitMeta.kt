package com.aefyr.sai.installerx.splitmeta.config

import android.util.DisplayMetrics

class ScreenDestinyConfigSplitMeta(manifestAttrs: Map<String, String>) : ConfigSplitMeta(manifestAttrs) {

    companion object {
        private const val LDPI = "ldpi"
        private const val MDPI = "mdpi"
        private const val TVDPI = "tvdpi"
        private const val HDPI = "hdpi"
        private const val XHDPI = "xhdpi"
        private const val XXHDPI = "xxhdpi"
        private const val XXXHDPI = "xxxhdpi"

        private val DENSITY_NAME_TO_DENSITY: Map<String, Int> = HashMap<String, Int>().apply {
            put(LDPI, DisplayMetrics.DENSITY_LOW)
            put(MDPI, DisplayMetrics.DENSITY_MEDIUM)
            put(TVDPI, DisplayMetrics.DENSITY_TV)
            put(HDPI, DisplayMetrics.DENSITY_HIGH)
            put(XHDPI, DisplayMetrics.DENSITY_XHIGH)
            put(XXHDPI, DisplayMetrics.DENSITY_XXHIGH)
            put(XXXHDPI, DisplayMetrics.DENSITY_XXXHIGH)
        }

        @JvmStatic
        fun isScreenDensitySplit(splitName: String): Boolean {
            return getDensityFromSplitName(splitName) != null
        }

        @JvmStatic
        fun getDensityFromSplitName(splitName: String): String? {
            val configPartIndex = splitName.lastIndexOf("config.")
            if (configPartIndex == -1 || (configPartIndex != 0 && splitName[configPartIndex - 1] != '.'))
                return null

            val densityName = splitName.substring(configPartIndex + "config.".length)
            if (DENSITY_NAME_TO_DENSITY.containsKey(densityName))
                return densityName

            return null
        }
    }

    private val mDensityName: String
    private val mDensity: Int

    init {
        mDensityName = getDensityFromSplitName(splitName()!!)!!
        mDensity = DENSITY_NAME_TO_DENSITY[mDensityName]!!
    }

    fun density(): Int {
        return mDensity
    }

    fun densityName(): String {
        return mDensityName
    }
}
