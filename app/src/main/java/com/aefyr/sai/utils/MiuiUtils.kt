package com.aefyr.sai.utils

import android.annotation.SuppressLint
import android.os.Build
import android.text.TextUtils

import java.util.Objects

class MiuiUtils {

    companion object {
        @JvmStatic
        fun isMiui(): Boolean {
            return !TextUtils.isEmpty(Utils.getSystemProperty("ro.miui.ui.version.name"))
        }

        @JvmStatic
        fun getMiuiVersionName(): String {
            val versionName = Utils.getSystemProperty("ro.miui.ui.version.name")
            return if (!TextUtils.isEmpty(versionName)) versionName!! else "???"
        }

        @JvmStatic
        fun getMiuiVersionCode(): Int {
            return try {
                Integer.parseInt(Objects.requireNonNull(Utils.getSystemProperty("ro.miui.ui.version.code"))!!)
            } catch (e: Exception) {
                -1
            }
        }

        @JvmStatic
        fun getActualMiuiVersion(): String {
            return Build.VERSION.INCREMENTAL
        }

        private fun parseVersionIntoParts(version: String): IntArray {
            return try {
                val versionParts = version.split("\\.".toRegex())
                val intVersionParts = IntArray(versionParts.size)

                for (i in versionParts.indices)
                    intVersionParts[i] = Integer.parseInt(versionParts[i])

                intVersionParts
            } catch (e: Exception) {
                intArrayOf(-1)
            }
        }

        /**
         * @return 0 if versions are equal, values less than 0 if ver1 is lower than ver2, value more than 0 if ver1 is higher than ver2
         */
        private fun compareVersions(version1: String, version2: String): Int {
            if (version1 == version2)
                return 0

            val version1Parts = parseVersionIntoParts(version1)
            val version2Parts = parseVersionIntoParts(version2)

            for (i in version2Parts.indices) {
                if (i >= version1Parts.size)
                    return -1

                if (version1Parts[i] < version2Parts[i])
                    return -1

                if (version1Parts[i] > version2Parts[i])
                    return 1
            }

            return 1
        }

        @JvmStatic
        fun isActualMiuiVersionAtLeast(targetVer: String): Boolean {
            return compareVersions(getActualMiuiVersion(), targetVer) >= 0
        }

        @SuppressLint("PrivateApi")
        @JvmStatic
        fun isMiuiOptimizationDisabled(): Boolean {
            if ("0" == Utils.getSystemProperty("persist.sys.miui_optimization"))
                return true

            return try {
                Class.forName("android.miui.AppOpsUtils")
                    .getDeclaredMethod("isXOptMode")
                    .invoke(null) as Boolean
            } catch (e: Exception) {
                false
            }
        }

        @JvmStatic
        fun isFixedMiui(): Boolean {
            return isActualMiuiVersionAtLeast("20.2.20") || isMiuiOptimizationDisabled()
        }
    }
}
