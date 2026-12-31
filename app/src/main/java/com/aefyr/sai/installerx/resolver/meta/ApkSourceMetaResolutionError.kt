package com.aefyr.sai.installerx.resolver.meta

class ApkSourceMetaResolutionError(message: String, doesTryingToInstallNonethelessMakeSense: Boolean) {

    internal var mMessage: String = message
    internal var mDoesTryingToInstallNonethelessMakeSense: Boolean = doesTryingToInstallNonethelessMakeSense

    fun message(): String {
        return mMessage
    }

    fun doesTryingToInstallNonethelessMakeSense(): Boolean {
        return mDoesTryingToInstallNonethelessMakeSense
    }

}
