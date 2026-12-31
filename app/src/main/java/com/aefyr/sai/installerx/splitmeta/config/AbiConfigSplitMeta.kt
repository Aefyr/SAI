package com.aefyr.sai.installerx.splitmeta.config

import com.aefyr.sai.utils.TextUtils

class AbiConfigSplitMeta(manifestAttrs: Map<String, String>) : ConfigSplitMeta(manifestAttrs) {

    companion object {
        const val ARMEABI = "armeabi"
        const val ARMEABI_V7A = "armeabi_v7a"
        const val ARM64_V8A = "arm64_v8a"
        const val X86 = "x86"
        const val X86_64 = "x86_64"
        const val MIPS = "mips"
        const val MIPS64 = "mips64"

        private val ALL_ABIS: Set<String> = HashSet<String>().apply {
            add(ARMEABI)
            add(ARMEABI_V7A)
            add(ARM64_V8A)
            add(X86)
            add(X86_64)
            add(MIPS)
            add(MIPS64)
        }

        @JvmStatic
        fun isAbiSplit(splitName: String): Boolean {
            return getAbiFromSplitName(splitName) != null
        }

        private fun getAbiFromSplitName(splitName: String): String? {
            val configPartIndex = splitName.lastIndexOf("config.")
            if (configPartIndex == -1 || (configPartIndex != 0 && splitName[configPartIndex - 1] != '.'))
                return null

            val abi = splitName.substring(configPartIndex + "config.".length)
            if (ALL_ABIS.contains(abi))
                return abi

            return null
        }
    }

    private val mAbi: String

    init {
        mAbi = TextUtils.requireNonEmpty(getAbiFromSplitName(TextUtils.requireNonEmpty(splitName())))
    }

    fun abi(): String {
        return mAbi
    }
}
