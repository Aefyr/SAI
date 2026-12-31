package com.aefyr.sai.installerx.resolver.urimess

class UriMessResolutionError(message: String?, doesTryingToInstallNonethelessMakeSense: Boolean) {

    private val mMessage: String? = message
    private val mDoesTryingToInstallNonethelessMakeSense: Boolean = doesTryingToInstallNonethelessMakeSense

    fun message(): String? {
        return mMessage
    }

    fun doesTryingToInstallNonethelessMakeSense(): Boolean {
        return mDoesTryingToInstallNonethelessMakeSense
    }

}
