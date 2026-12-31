package com.aefyr.sai.installerx.splitmeta

class UnknownSplitMeta(manifestAttrs: Map<String, String>) : SplitMeta(manifestAttrs) {

    private val mManifestAttrs: Map<String, String> = manifestAttrs

    fun getManifestAttrs(): Map<String, String> {
        return mManifestAttrs
    }

}
