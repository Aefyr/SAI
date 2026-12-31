package com.aefyr.sai.installerx.resolver.appmeta

import androidx.annotation.Nullable

import com.aefyr.sai.installerx.resolver.meta.ApkSourceFile

/**
 * A class that helps to extract some metadata about the app in an ApkSourceFile
 */
interface AppMetaExtractor {

    @Nullable
    fun extract(apkSourceFile: ApkSourceFile, baseApkEntry: ApkSourceFile.Entry): AppMeta?

}
