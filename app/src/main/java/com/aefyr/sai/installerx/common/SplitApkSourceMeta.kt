package com.aefyr.sai.installerx.common

import com.aefyr.sai.installerx.resolver.appmeta.AppMeta
import com.aefyr.sai.installerx.resolver.meta.Notice

import java.util.ArrayList

class SplitApkSourceMeta(
    appMeta: AppMeta?,
    splits: List<SplitCategory>,
    notices: List<Notice>
) {

    private var mAppMeta: AppMeta? = appMeta
    private var mSplits: List<SplitCategory> = splits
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

    fun notices(): List<Notice> {
        return mNotices
    }

}
