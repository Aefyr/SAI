package com.aefyr.sai.installerx.resolver.urimess

import android.net.Uri

import com.aefyr.sai.installerx.common.SplitApkSourceMeta

class UriMessResolutionResult private constructor(
    private val mSuccessful: Boolean,
    private val mSourceType: SourceType,
    private val mUris: List<Uri>,
    private val mMeta: SplitApkSourceMeta?,
    private val mError: UriMessResolutionError?
) {

    fun isSuccessful(): Boolean {
        return mSuccessful
    }

    fun sourceType(): SourceType {
        return mSourceType
    }

    fun uris(): List<Uri> {
        return mUris
    }

    fun meta(): SplitApkSourceMeta {
        return mMeta!!
    }

    fun error(): UriMessResolutionError {
        return mError!!
    }

    companion object {

        @JvmStatic
        fun success(sourceType: SourceType, uris: List<Uri>, meta: SplitApkSourceMeta?): UriMessResolutionResult {
            return UriMessResolutionResult(true, sourceType, uris, meta, null)
        }

        @JvmStatic
        fun failure(sourceType: SourceType, uris: List<Uri>, error: UriMessResolutionError?): UriMessResolutionResult {
            return UriMessResolutionResult(false, sourceType, uris, null, error)
        }

    }

}
