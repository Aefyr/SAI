package com.aefyr.sai.installerx.common

import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.meta.Notice
import com.aefyr.sai.installerx.resolver.meta.SplitApkSourceMetaResolver

import java.util.ArrayList

class SplitApkSourceMeta(
    appMeta: AppMeta?,
    splits: List<SplitCategory>,
    hiddenSplits: List<SplitPart>,
    notices: List<Notice>
) {

    private var mAppMeta: AppMeta? = appMeta
    private var mSplits: List<SplitCategory> = splits
    private var mHiddenSplits: List<SplitPart> = hiddenSplits
    private var mNotices: List<Notice> = notices

    fun appMeta(): AppMeta? {
        return mAppMeta
    }

    /**
     * @return splits that may be shown to user for toggling non-required ones
     */
    fun splits(): List<SplitCategory> {
        return mSplits
    }

    fun flatSplits(): List<SplitPart> {
        val parts = ArrayList<SplitPart>()

        for (category in splits()) {
            parts.addAll(category.parts())
        }

        return parts
    }

    /**
     * @return splits that shouldn't be shown to user if a [SplitApkSourceMetaResolver] decides so
     */
    fun hiddenSplits(): List<SplitPart> {
        return mHiddenSplits
    }

    fun notices(): List<Notice> {
        return mNotices
    }

}
