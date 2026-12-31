package com.aefyr.sai.installerx.common

enum class Category(private val mId: String) {
    BASE_APK("base"),
    FEATURE("feature"),
    CONFIG_ABI("config_abi"),
    CONFIG_DENSITY("config_dpi"),
    CONFIG_LOCALE("config_locale"),
    UNKNOWN("unknown");

    fun id(): String {
        return mId
    }
}
