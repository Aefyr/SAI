package com.aefyr.sai.installerx.resolver.meta

import com.aefyr.sai.installerx.common.SplitApkSourceMeta

class ApkSourceMetaResolutionResult private constructor(
    private val mSuccessful: Boolean,
    private val mMeta: SplitApkSourceMeta?,
    private val mError: ApkSourceMetaResolutionError?
) {

    fun isSuccessful(): Boolean {
        return mSuccessful
    }

    fun meta(): SplitApkSourceMeta {
        return mMeta!!
    }

    fun error(): ApkSourceMetaResolutionError {
        return mError!!
    }

    companion object {
        @JvmStatic
        fun success(meta: SplitApkSourceMeta): ApkSourceMetaResolutionResult {
            return ApkSourceMetaResolutionResult(true, meta, null)
        }

        @JvmStatic
        fun failure(error: ApkSourceMetaResolutionError): ApkSourceMetaResolutionResult {
            return ApkSourceMetaResolutionResult(false, null, error)
        }
    }

}
