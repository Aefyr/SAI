package com.aefyr.sai.installerx.resolver.urimess

enum class SourceType {
    UNKNOWN,

    /**
     * MessResolutionResult with this SourceType will contain a single zip uri in [UriMessResolutionResult.uris]
     */
    ZIP,

    /**
     * MessResolutionResult with this SourceType will one o more apk file uris in [UriMessResolutionResult.uris]
     */
    APK_FILES
}
