package com.aefyr.sai.installerx.resolver.meta

interface SplitApkSourceMetaResolver {

    //TODO resolution progress listener would be nice

    /**
     * @param apkSourceFile apk source file
     * @return
     * @throws Exception
     */
    @Throws(Exception::class)
    fun resolveFor(apkSourceFile: ApkSourceFile): ApkSourceMetaResolutionResult

}
