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
                Integer.parseInt(Objects.requireNonNull(Utils.getSystemProperty("ro.miui.ui.version.code")))
            } catch (e: Exception) {
                -1
            }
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
         * Compares `Build.VERSION.INCREMENTAL` with [version].
         *
         * @return 0 if versions are equal, values less than 0 if actual version is lower than [version], value more than 0 if actual version is higher than [version]
         */
        private fun compareWithActualMiuiVersion(version: String): Int {
            val actualVersion = Build.VERSION.INCREMENTAL
            if (actualVersion == version)
                return 0

            val actualVersionParts = parseVersionIntoParts(actualVersion)
            val versionParts = parseVersionIntoParts(version)

            for (i in versionParts.indices) {
                if (i >= actualVersionParts.size)
                    return -1

                if (actualVersionParts[i] < versionParts[i])
                    return -1

                if (actualVersionParts[i] > versionParts[i])
                    return 1
            }

            return 1
        }

        @JvmStatic
        fun isActualMiuiVersionAtLeast(targetVer: String): Boolean {
            return compareWithActualMiuiVersion(targetVer) >= 0
        }

        @SuppressLint("PrivateApi")
        @JvmStatic
        fun isMiuiOptimizationDisabled(): Boolean {
            return "0" == Utils.getSystemProperty("persist.sys.miui_optimization") || try {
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
