package com.aefyr.sai.installerx.resolver.appmeta


import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile

/**
 * A class that helps to extract some metadata about the app in an ApkSourceFile
 */
interface AppMetaExtractor {

    fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta?

}
